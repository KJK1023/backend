package com.tomo.todo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.tomo.common.auth.exception.AuthErrorCode;
import com.tomo.common.exception.BusinessException;
import com.tomo.common.exception.CommonErrorCode;
import com.tomo.todo.entity.Todo;
import com.tomo.todo.entity.TodoPriority;
import com.tomo.todo.exception.TodoErrorCode;
import com.tomo.todo.repository.TodoRepository;
import com.tomo.todo.service.command.CreateTodoCommand;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TodoCommandServiceTest {
  @Mock private TodoRepository repository;
  private TodoCommandService service;

  @BeforeEach
  void setUp() {
    service =
        new TodoCommandService(
            repository,
            Clock.fixed(Instant.parse("2026-12-01T00:00:00.123456789Z"), ZoneOffset.ofHours(9)));
  }

  @Test
  @DisplayName("인증 사용자의 입력을 저장하고 알림과 생성 시각을 UTC 마이크로초로 맞춘다")
  void createsWithUtcTimes() {
    // given
    CreateTodoCommand command =
        command(
            "owner",
            "공부",
            "전공",
            TodoPriority.HIGH,
            LocalDate.of(2026, 12, 1),
            60,
            OffsetDateTime.parse("2026-12-01T18:00:00.123456789+09:00"));
    // when
    service.createTodo(command);
    // then
    ArgumentCaptor<Todo> captor = ArgumentCaptor.forClass(Todo.class);
    verify(repository).save(captor.capture());
    Todo saved = captor.getValue();
    assertThat(saved.getUserId()).isEqualTo("owner");
    assertThat(saved.getTitle()).isEqualTo("공부");
    assertThat(saved.getCategoryName()).isEqualTo("전공");
    assertThat(saved.getPriority()).isEqualTo(TodoPriority.HIGH);
    assertThat(saved.getDueDate()).isEqualTo(LocalDate.of(2026, 12, 1));
    assertThat(saved.getEstimatedMinutes()).isEqualTo(60);
    assertThat(saved.getReminderAt()).isEqualTo(LocalDateTime.parse("2026-12-01T09:00:00.123456"));
    assertThat(saved.getCreatedAt()).isEqualTo(LocalDateTime.parse("2026-12-01T00:00:00.123456"));
    assertThat(saved.getUpdatedAt()).isEqualTo(saved.getCreatedAt());
    assertThat(saved.getCompletedAt()).isNull();
    assertThat(saved.getDeletedAt()).isNull();
  }

  @Test
  @DisplayName("카테고리 존재 여부 검사 없이 최대 길이와 최소 예상 시간으로 알림 없이 저장한다")
  void acceptsBoundariesWithoutReminder() {
    // when
    service.createTodo(
        command(
            "owner",
            "가".repeat(200),
            "나".repeat(100),
            TodoPriority.LOW,
            LocalDate.of(2026, 12, 1),
            1,
            null));
    // then
    ArgumentCaptor<Todo> captor = ArgumentCaptor.forClass(Todo.class);
    verify(repository).save(captor.capture());
    assertThat(captor.getValue().getReminderAt()).isNull();
    assertThat(captor.getValue().getTitle()).hasSize(200);
    assertThat(captor.getValue().getCategoryName()).hasSize(100);
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {" "})
  @DisplayName("인증 사용자 식별자가 없으면 저장하지 않고 인증 오류를 반환한다")
  void rejectsMissingUser(String userId) {
    // when
    // then
    assertThatThrownBy(
            () ->
                service.createTodo(
                    command(
                        userId,
                        "공부",
                        "전공",
                        TodoPriority.HIGH,
                        LocalDate.of(2026, 12, 1),
                        60,
                        null)))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(AuthErrorCode.INVALID_ACCESS_TOKEN);
    verifyNoInteractions(repository);
  }

  @ParameterizedTest
  @MethodSource("invalidCommands")
  @DisplayName("필수값 누락과 문자열 길이 초과는 저장 전에 요청 오류로 거부한다")
  void rejectsInvalidInputs(CreateTodoCommand command) {
    // when
    // then
    assertThatThrownBy(() -> service.createTodo(command))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(CommonErrorCode.INVALID_REQUEST);
    verifyNoInteractions(repository);
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
  @DisplayName("서비스 직접 호출에서도 양수가 아닌 예상 시간은 전용 오류로 거부한다")
  void rejectsInvalidEstimate(int minutes) {
    // when
    // then
    assertThatThrownBy(
            () ->
                service.createTodo(
                    command(
                        "owner",
                        "공부",
                        "전공",
                        TodoPriority.HIGH,
                        LocalDate.of(2026, 12, 1),
                        minutes,
                        null)))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(TodoErrorCode.INVALID_TODO_ESTIMATE);
    verifyNoInteractions(repository);
  }

  private static Stream<CreateTodoCommand> invalidCommands() {
    LocalDate date = LocalDate.of(2026, 12, 1);
    return Stream.of(
        null,
        command("owner", null, "전공", TodoPriority.HIGH, date, 1, null),
        command("owner", " ", "전공", TodoPriority.HIGH, date, 1, null),
        command("owner", "가".repeat(201), "전공", TodoPriority.HIGH, date, 1, null),
        command("owner", "공부", null, TodoPriority.HIGH, date, 1, null),
        command("owner", "공부", " ", TodoPriority.HIGH, date, 1, null),
        command("owner", "공부", "나".repeat(101), TodoPriority.HIGH, date, 1, null),
        command("owner", "공부", "전공", null, date, 1, null),
        command("owner", "공부", "전공", TodoPriority.HIGH, null, 1, null),
        command("owner", "공부", "전공", TodoPriority.HIGH, date, null, null));
  }

  private static CreateTodoCommand command(
      String userId,
      String title,
      String category,
      TodoPriority priority,
      LocalDate date,
      Integer minutes,
      OffsetDateTime reminderAt) {
    return new CreateTodoCommand(userId, title, category, priority, date, minutes, reminderAt);
  }
}
