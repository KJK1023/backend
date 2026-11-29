package com.tomo.todo.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.tomo.common.config.JacksonConfig;
import com.tomo.common.exception.GlobalExceptionHandler;
import com.tomo.todo.entity.Todo;
import com.tomo.todo.repository.TodoRepository;
import com.tomo.todo.service.TodoAccessService;
import com.tomo.todo.service.TodoCommandService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@ExtendWith(MockitoExtension.class)
class TodoControllerTest {
  @Mock private TodoRepository repository;
  private final ObjectMapper mapper =
      requestMapper()
          .disable(
              com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
  private MockMvc mvc;
  private LocalValidatorFactoryBean validator;

  @BeforeEach
  void setUp() {
    validator = new LocalValidatorFactoryBean();
    validator.afterPropertiesSet();
    TodoCommandService service =
        new TodoCommandService(
            repository,
            Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC),
            new TodoAccessService(repository));
    mvc =
        MockMvcBuilders.standaloneSetup(new TodoController(service))
            .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
            .setControllerAdvice(new GlobalExceptionHandler())
            .setMessageConverters(new MappingJackson2HttpMessageConverter(mapper))
            .setValidator(validator)
            .build();
    SecurityContextHolder.getContext()
        .setAuthentication(
            new UsernamePasswordAuthenticationToken("owner", null, java.util.List.of()));
  }

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
    validator.close();
  }

  @Test
  @DisplayName("생성 요청은 인증 사용자를 사용하고 UTC로 저장하며 data 없는 성공 응답을 반환한다")
  void createsTodo() throws Exception {
    // given
    Map<String, Object> body = body();
    body.put("userId", "attacker");
    body.put("reminderAt", "2026-12-01T18:00:00+09:00");
    // when
    // then
    mvc.perform(
            post("/api/v1/todos")
                .accept(MediaType.APPLICATION_JSON)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsBytes(body)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data").doesNotExist())
        .andExpect(jsonPath("$.meta.requestId").exists())
        .andExpect(jsonPath("$.meta.timestamp").isNotEmpty());
    ArgumentCaptor<Todo> captor = ArgumentCaptor.forClass(Todo.class);
    verify(repository).save(captor.capture());
    assertThat(captor.getValue().getUserId()).isEqualTo("owner");
    assertThat(captor.getValue().getReminderAt())
        .isEqualTo(LocalDateTime.parse("2026-12-01T09:00:00"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"omitted", "null"})
  @DisplayName("선택 알림 시각은 누락하거나 null로 전달할 수 있다")
  void acceptsAbsentReminder(String mode) throws Exception {
    // given
    Map<String, Object> body = body();
    if ("null".equals(mode)) {
      body.put("reminderAt", null);
    }
    // when
    // then
    mvc.perform(
            post("/api/v1/todos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsBytes(body)))
        .andExpect(status().isCreated());
    ArgumentCaptor<Todo> captor = ArgumentCaptor.forClass(Todo.class);
    verify(repository).save(captor.capture());
    assertThat(captor.getValue().getReminderAt()).isNull();
  }

  @ParameterizedTest
  @ValueSource(strings = {"title", "category", "priority", "dueDate", "estimatedMinutes"})
  @DisplayName("필수 필드가 누락되면 저장 없이 400 INVALID_REQUEST를 반환한다")
  void rejectsMissingField(String field) throws Exception {
    // given
    Map<String, Object> body = body();
    body.remove(field);
    // when
    // then
    assertInvalid(body);
  }

  @ParameterizedTest
  @MethodSource("invalidFields")
  @DisplayName("잘못된 필드 타입·범위·형식은 저장 없이 400 INVALID_REQUEST로 처리한다")
  void rejectsInvalidField(String field, Object value) throws Exception {
    // given
    Map<String, Object> body = body();
    body.put(field, value);
    // when
    // then
    assertInvalid(body);
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "{", "null", "[]"})
  @DisplayName("본문 누락과 잘못된 JSON은 저장 없이 요청 오류로 처리한다")
  void rejectsInvalidBody(String body) throws Exception {
    // when
    // then
    mvc.perform(post("/api/v1/todos").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
    verifyNoInteractions(repository);
  }

  @Test
  @DisplayName("인증 사용자 없이 서비스를 호출하는 HTTP 경로도 저장 전에 인증 오류로 거부한다")
  void rejectsMissingPrincipal() throws Exception {
    // given
    SecurityContextHolder.clearContext();
    // when
    // then
    mvc.perform(
            post("/api/v1/todos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsBytes(body())))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.error.code").value("INVALID_ACCESS_TOKEN"));
    verifyNoInteractions(repository);
  }

  @Test
  @DisplayName("저장소의 예상하지 못한 오류는 내부 메시지 없이 공통 500 응답으로 처리한다")
  void hidesStorageFailure() throws Exception {
    // given
    doThrow(new IllegalStateException("internal storage failure"))
        .when(repository)
        .save(any(Todo.class));
    // when
    // then
    mvc.perform(
            post("/api/v1/todos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsBytes(body())))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.error.code").value("INTERNAL_SERVER_ERROR"));
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
  @DisplayName("양수가 아닌 예상 시간은 문서에 맞는 INVALID_REQUEST를 반환한다")
  void rejectsNonpositiveEstimate(int minutes) throws Exception {
    Map<String, Object> body = body();
    body.put("estimatedMinutes", minutes);
    mvc.perform(
            post("/api/v1/todos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsBytes(body)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
    verifyNoInteractions(repository);
  }

  @Test
  @DisplayName("제목 200자와 카테고리 100자의 보충 Unicode 문자를 허용한다")
  void acceptsUnicodeCharacterLimits() throws Exception {
    Map<String, Object> body = body();
    body.put("title", "😀".repeat(200));
    body.put("category", "😀".repeat(100));
    mvc.perform(
            post("/api/v1/todos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsBytes(body)))
        .andExpect(status().isCreated());
    ArgumentCaptor<Todo> captor = ArgumentCaptor.forClass(Todo.class);
    verify(repository).save(captor.capture());
    assertThat(captor.getValue().getTitle()).isEqualTo("😀".repeat(200));
    assertThat(captor.getValue().getCategoryName()).isEqualTo("😀".repeat(100));
  }

  @ParameterizedTest
  @ValueSource(strings = {"1000-01-01", "9999-12-31"})
  @DisplayName("DB 날짜의 양 끝 경계는 허용한다")
  void acceptsDateBoundaries(String date) throws Exception {
    Map<String, Object> body = body();
    body.put("dueDate", date);
    body.put("reminderAt", date + "T00:00:00Z");
    mvc.perform(
            post("/api/v1/todos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsBytes(body)))
        .andExpect(status().isCreated());
  }

  private void assertInvalid(Map<String, Object> body) throws Exception {
    mvc.perform(
            post("/api/v1/todos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsBytes(body)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
    verifyNoInteractions(repository);
  }

  private static Map<String, Object> body() {
    return new LinkedHashMap<>(
        Map.of(
            "title",
            "자료구조",
            "category",
            "전공",
            "priority",
            "HIGH",
            "dueDate",
            "2026-12-01",
            "estimatedMinutes",
            60));
  }

  private static Stream<Arguments> invalidFields() {
    return Stream.of(
        Arguments.of("title", null),
        Arguments.of("title", 123),
        Arguments.of("title", true),
        Arguments.of("title", "😀".repeat(201)),
        Arguments.of("category", 123),
        Arguments.of("category", false),
        Arguments.of("category", "😀".repeat(101)),
        Arguments.of("priority", 0),
        Arguments.of("priority", 1),
        Arguments.of("priority", "0"),
        Arguments.of("estimatedMinutes", 1.9),
        Arguments.of("estimatedMinutes", 1.0),
        Arguments.of("estimatedMinutes", "60"),
        Arguments.of("estimatedMinutes", true),
        Arguments.of("dueDate", "0999-12-31"),
        Arguments.of("dueDate", "+10000-01-01"),
        Arguments.of("reminderAt", "1000-01-01T00:00:00+01:00"),
        Arguments.of("reminderAt", "9999-12-31T23:59:59-01:00"),
        Arguments.of("reminderAt", "+10000-01-01T00:00:00Z"),
        Arguments.of("title", " "),
        Arguments.of("title", "가".repeat(201)),
        Arguments.of("category", null),
        Arguments.of("category", " "),
        Arguments.of("category", "나".repeat(101)),
        Arguments.of("priority", null),
        Arguments.of("priority", "URGENT"),
        Arguments.of("dueDate", null),
        Arguments.of("dueDate", "2026-02-30"),
        Arguments.of("estimatedMinutes", null),
        Arguments.of("estimatedMinutes", 2147483648L),
        Arguments.of("estimatedMinutes", "abc"),
        Arguments.of("reminderAt", "invalid"),
        Arguments.of("reminderAt", "2026-12-01T18:00:00"));
  }

  private static ObjectMapper requestMapper() {
    Jackson2ObjectMapperBuilder builder = new Jackson2ObjectMapperBuilder();
    builder.modules(new JavaTimeModule());
    new JacksonConfig().strictRequestTypes().customize(builder);
    return builder.build();
  }
}
