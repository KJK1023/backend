package com.tomo.todo.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tomo.common.auth.config.SecurityConfig;
import com.tomo.common.auth.session.AccessSessionValidator;
import com.tomo.common.auth.token.AccessTokenProvider;
import com.tomo.todo.service.TodoCommandService;
import io.jsonwebtoken.Jwts;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TodoController.class)
@Import({
  com.tomo.common.config.JacksonConfig.class,
  SecurityConfig.class,
  TodoEndpointSecurityTest.JwtTestConfig.class
})
@ActiveProfiles("test")
class TodoEndpointSecurityTest {
  private static final Instant NOW = Instant.parse("2026-12-01T00:00:00Z");
  private static final String BODY =
      """
      {"title":"공부","category":"전공","priority":"HIGH","dueDate":"2026-12-01","estimatedMinutes":60}
      """;
  @Autowired private MockMvc mvc;
  @Autowired private AccessTokenProvider tokens;
  @MockitoBean private AccessSessionValidator sessions;
  @MockitoBean private TodoCommandService service;

  @Test
  @DisplayName("유효한 JWT와 세션으로 생성하면 토큰의 사용자로 서비스를 호출한다")
  void acceptsValidToken() throws Exception {
    // given
    when(sessions.isValidAccessSession("owner", 10L)).thenReturn(true);
    String token = tokens.issue("owner", 10L, NOW.plusSeconds(600));
    // when
    // then
    mvc.perform(
            post("/api/v1/todos")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.success").value(true));
    verify(service)
        .createTodo(
            new com.tomo.todo.service.command.CreateTodoCommand(
                "owner",
                "공부",
                "전공",
                com.tomo.todo.entity.TodoPriority.HIGH,
                java.time.LocalDate.of(2026, 12, 1),
                60,
                null));
  }

  @Test
  @DisplayName("토큰이 없으면 잘못된 본문보다 인증 실패를 먼저 처리한다")
  void rejectsMissingToken() throws Exception {
    // when
    // then
    mvc.perform(post("/api/v1/todos").contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.error.code").value("INVALID_ACCESS_TOKEN"));
    verifyNoInteractions(service);
  }

  @Test
  @DisplayName("위조 토큰은 생성 서비스 호출 전에 거부한다")
  void rejectsInvalidToken() throws Exception {
    // when
    // then
    mvc.perform(
            post("/api/v1/todos")
                .header("Authorization", "Bearer invalid")
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.error.code").value("INVALID_ACCESS_TOKEN"));
    verifyNoInteractions(service);
  }

  @Test
  @DisplayName("폐기된 로그인 세션은 유효한 서명 토큰이어도 생성 요청을 거부한다")
  void rejectsInvalidSession() throws Exception {
    // given
    String token = tokens.issue("owner", 10L, NOW.plusSeconds(600));
    when(sessions.isValidAccessSession("owner", 10L)).thenReturn(false);
    // when
    // then
    mvc.perform(
            post("/api/v1/todos")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.error.code").value("INVALID_ACCESS_TOKEN"));
    verifyNoInteractions(service);
  }

  @Test
  @DisplayName("유효한 JWT로 수정하면 토큰 사용자의 수정 입력을 서비스에 전달한다")
  void updatesWithValidToken() throws Exception {
    when(sessions.isValidAccessSession("owner", 10L)).thenReturn(true);
    String token = tokens.issue("owner", 10L, NOW.plusSeconds(600));
    mvc.perform(
            patch("/api/v1/todos/1")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"changed\"}"))
        .andExpect(status().isOk());
    org.mockito.ArgumentCaptor<com.tomo.todo.service.command.UpdateTodoCommand> command =
        org.mockito.ArgumentCaptor.forClass(com.tomo.todo.service.command.UpdateTodoCommand.class);
    verify(service).updateTodo(command.capture());
    org.assertj.core.api.Assertions.assertThat(command.getValue().userId()).isEqualTo("owner");
    org.assertj.core.api.Assertions.assertThat(command.getValue().todoId()).isEqualTo(1L);
    org.assertj.core.api.Assertions.assertThat(command.getValue().title()).isEqualTo("changed");
  }

  @Test
  @DisplayName("수정 요청의 토큰이 없으면 잘못된 본문보다 인증 실패를 먼저 반환한다")
  void rejectsUnauthenticatedPatch() throws Exception {
    mvc.perform(patch("/api/v1/todos/1").contentType(MediaType.APPLICATION_JSON).content("{"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.error.code").value("INVALID_ACCESS_TOKEN"));
    verifyNoInteractions(service);
  }

  @Test
  @DisplayName("인증된 PATCH의 범위 오류는 DTO 검증에서 거부하고 서비스를 호출하지 않는다")
  void validatesPatchAtBoundary() throws Exception {
    when(sessions.isValidAccessSession("owner", 10L)).thenReturn(true);
    String token = tokens.issue("owner", 10L, NOW.plusSeconds(600));
    mvc.perform(
            patch("/api/v1/todos/1")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"estimatedMinutes\":0}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
    verifyNoInteractions(service);
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class JwtTestConfig {
    @Bean
    AccessTokenProvider accessTokenProvider() {
      return new AccessTokenProvider(
          Jwts.SIG.HS256.key().build(), Clock.fixed(NOW, ZoneOffset.UTC));
    }
  }
}
