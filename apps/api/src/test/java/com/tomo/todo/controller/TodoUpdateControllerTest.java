package com.tomo.todo.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.tomo.common.config.JacksonConfig;
import com.tomo.common.exception.GlobalExceptionHandler;
import com.tomo.todo.entity.TodoPriority;
import com.tomo.todo.repository.TodoRepository;
import com.tomo.todo.service.TodoAccessService;
import com.tomo.todo.service.TodoCommandService;
import com.tomo.todo.service.model.TodoUpdateSnapshot;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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

@ExtendWith(MockitoExtension.class)
class TodoUpdateControllerTest {
  @Mock private TodoRepository repository;
  private MockMvc mvc;
  private static final LocalDateTime NOW = LocalDateTime.parse("2026-12-01T00:00:00");

  @BeforeEach
  void setUp() {
    ObjectMapper mapper =
        requestMapper()
            .disable(
                com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    mvc =
        MockMvcBuilders.standaloneSetup(
                new TodoController(
                    new TodoCommandService(
                        repository,
                        Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC),
                        new TodoAccessService(repository))))
            .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
            .setControllerAdvice(new GlobalExceptionHandler())
            .setMessageConverters(new MappingJackson2HttpMessageConverter(mapper))
            .build();
    SecurityContextHolder.getContext()
        .setAuthentication(
            new UsernamePasswordAuthenticationToken("owner", null, java.util.List.of()));
  }

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
  }

  private TodoUpdateSnapshot snapshot(String userId) {
    return new TodoUpdateSnapshot(
        userId,
        "original",
        "study",
        TodoPriority.HIGH,
        LocalDate.of(2026, 12, 1),
        60,
        NOW.plusHours(3),
        NOW);
  }

  private void succeeds() {
    when(repository.findUpdateSnapshot(1L)).thenReturn(Optional.of(snapshot("owner")));
    when(repository.updateIfUnchanged(
            anyLong(),
            anyString(),
            any(),
            anyString(),
            anyString(),
            any(),
            any(),
            anyInt(),
            nullable(LocalDateTime.class),
            any()))
        .thenReturn(1);
  }

  @Test
  @DisplayName("제목만 수정하면 누락 필드를 유지하고 같은 시계에서도 수정 시각을 증가시킨다")
  void updatesOnlyTitle() throws Exception {
    // given
    succeeds();
    // when
    // then
    mvc.perform(
            patch("/api/v1/todos/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"changed\",\"userId\":\"attacker\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data").doesNotExist())
        .andExpect(jsonPath("$.meta.requestId").exists())
        .andExpect(jsonPath("$.meta.timestamp").isNotEmpty());
    verify(repository)
        .updateIfUnchanged(
            1L,
            "owner",
            NOW,
            "changed",
            "study",
            TodoPriority.HIGH,
            LocalDate.of(2026, 12, 1),
            60,
            NOW.plusHours(3),
            NOW.plusNanos(1000));
  }

  @Test
  @DisplayName("알림의 명시적 null만 알림을 해제한다")
  void clearsReminder() throws Exception {
    succeeds();
    mvc.perform(
            patch("/api/v1/todos/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reminderAt\":null}"))
        .andExpect(status().isOk());
    verify(repository)
        .updateIfUnchanged(
            1L,
            "owner",
            NOW,
            "original",
            "study",
            TodoPriority.HIGH,
            LocalDate.of(2026, 12, 1),
            60,
            null,
            NOW.plusNanos(1000));
  }

  @Test
  @DisplayName("전체 필드 수정 시 알림 오프셋을 UTC로 변환한다")
  void updatesAllFields() throws Exception {
    succeeds();
    mvc.perform(
            patch("/api/v1/todos/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"title":"changed","category":"major","priority":"LOW","dueDate":"2026-12-02",
                     "estimatedMinutes":1,"reminderAt":"2026-12-02T18:00:00.123456789+09:00"}
                    """))
        .andExpect(status().isOk());
    verify(repository)
        .updateIfUnchanged(
            1L,
            "owner",
            NOW,
            "changed",
            "major",
            TodoPriority.LOW,
            LocalDate.of(2026, 12, 2),
            1,
            LocalDateTime.parse("2026-12-02T09:00:00.123456"),
            NOW.plusNanos(1000));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{}",
        "{\"unknown\":1}",
        "{\"title\":null}",
        "{\"title\":\" \"}",
        "{\"category\":null}",
        "{\"category\":\"\"}",
        "{\"priority\":null}",
        "{\"dueDate\":null}",
        "{\"estimatedMinutes\":null}",
        "{\"estimatedMinutes\":0}",
        "{\"estimatedMinutes\":-1}",
        "{\"priority\":\"INVALID\"}",
        "{\"dueDate\":\"invalid\"}",
        "{\"reminderAt\":\"2026-12-01T18:00:00\"}",
        "{",
        "null",
        ""
      })
  @DisplayName("빈 요청과 잘못된 필드는 공통 400이며 저장소에 접근하지 않는다")
  void rejectsInvalidBody(String body) throws Exception {
    mvc.perform(patch("/api/v1/todos/1").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
    verifyNoInteractions(repository);
  }

  @ParameterizedTest
  @ValueSource(strings = {"title", "category"})
  @DisplayName("제목과 카테고리 최대 길이를 초과하면 거부한다")
  void rejectsLongText(String field) throws Exception {
    mvc.perform(
            patch("/api/v1/todos/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\""
                        + field
                        + "\":\""
                        + "a".repeat(field.equals("title") ? 201 : 101)
                        + "\"}"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(repository);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{\"estimatedMinutes\":1.9}",
        "{\"title\":\"changed\",\"dueDate\":\"\"}",
        "{\"title\":\"changed\",\"priority\":\"\"}",
        "{\"title\":\"changed\",\"estimatedMinutes\":\"\"}",
        "{\"title\":\"changed\",\"reminderAt\":\"\"}",
        "{\"estimatedMinutes\":1.0}",
        "{\"estimatedMinutes\":\"60\"}",
        "{\"estimatedMinutes\":true}",
        "{\"title\":123}",
        "{\"title\":true}",
        "{\"category\":123}",
        "{\"category\":false}",
        "{\"priority\":0}",
        "{\"priority\":1}",
        "{\"priority\":\"0\"}",
        "{\"dueDate\":\"0999-12-31\"}",
        "{\"dueDate\":\"+10000-01-01\"}",
        "{\"reminderAt\":\"1000-01-01T00:00:00+01:00\"}",
        "{\"reminderAt\":\"9999-12-31T23:59:59-01:00\"}"
      })
  @DisplayName("수정 필드의 타입 강제 변환과 UTC 날짜 범위 이탈을 거부한다")
  void rejectsCoercionsAndDateOverflow(String body) throws Exception {
    mvc.perform(patch("/api/v1/todos/1").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
    verifyNoInteractions(repository);
  }

  @ParameterizedTest
  @ValueSource(strings = {"title", "category"})
  @DisplayName("보충 Unicode 문자가 최대 문자 수를 초과하면 수정하지 않는다")
  void rejectsUnicodeOverflow(String field) throws Exception {
    int count = field.equals("title") ? 201 : 101;
    String body = "{\"" + field + "\":\"" + "😀".repeat(count) + "\"}";
    mvc.perform(patch("/api/v1/todos/1").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(repository);
  }

  @Test
  @DisplayName("수정에서도 보충 Unicode 문자를 코드 포인트 기준으로 계산한다")
  void acceptsUnicodeLimits() throws Exception {
    succeeds();
    String body =
        "{\"title\":\"" + "😀".repeat(200) + "\",\"category\":\"" + "😀".repeat(100) + "\"}";
    mvc.perform(patch("/api/v1/todos/1").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isOk());
  }

  @Test
  @DisplayName("타인 소유 To-do 수정은 403으로 처리한다")
  void forbidsOtherOwner() throws Exception {
    when(repository.findUpdateSnapshot(1L)).thenReturn(Optional.of(snapshot("other")));
    mvc.perform(
            patch("/api/v1/todos/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"changed\"}"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.error.code").value("TODO_UPDATE_FORBIDDEN"));
    verify(repository, never())
        .updateIfUnchanged(any(), any(), any(), any(), any(), any(), any(), anyInt(), any(), any());
  }

  @Test
  @DisplayName("없거나 삭제되어 조회되지 않는 To-do는 404로 처리한다")
  void missingTodo() throws Exception {
    when(repository.findUpdateSnapshot(1L)).thenReturn(Optional.empty());
    mvc.perform(
            patch("/api/v1/todos/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"changed\"}"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.error.code").value("TODO_NOT_FOUND"));
  }

  @Test
  @DisplayName("조회 이후 다른 수정이 선행하면 409로 처리한다")
  void conflictsOnConcurrentChange() throws Exception {
    when(repository.findUpdateSnapshot(1L)).thenReturn(Optional.of(snapshot("owner")));
    mvc.perform(
            patch("/api/v1/todos/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"changed\"}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.error.code").value("TODO_UPDATE_CONFLICT"));
  }

  @Test
  @DisplayName("인증 사용자 정보가 없으면 401로 처리한다")
  void rejectsMissingPrincipal() throws Exception {
    SecurityContextHolder.clearContext();
    mvc.perform(
            patch("/api/v1/todos/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"changed\"}"))
        .andExpect(status().isUnauthorized());
    verifyNoInteractions(repository);
  }

  private static ObjectMapper requestMapper() {
    Jackson2ObjectMapperBuilder builder = new Jackson2ObjectMapperBuilder();
    builder.modules(new JavaTimeModule());
    new JacksonConfig().strictRequestTypes().customize(builder);
    return builder.build();
  }
}
