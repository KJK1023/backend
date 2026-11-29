package com.tomo.todo.service;

import com.tomo.common.auth.exception.AuthErrorCode;
import com.tomo.common.exception.BusinessException;
import com.tomo.common.exception.CommonErrorCode;
import com.tomo.todo.entity.Todo;
import com.tomo.todo.exception.InvalidTodoEstimateException;
import com.tomo.todo.exception.InvalidTodoIdException;
import com.tomo.todo.exception.TodoAccessDeniedException;
import com.tomo.todo.exception.TodoErrorCode;
import com.tomo.todo.exception.TodoNotFoundException;
import com.tomo.todo.repository.TodoRepository;
import com.tomo.todo.service.command.CreateTodoCommand;
import com.tomo.todo.service.command.TodoFieldChange;
import com.tomo.todo.service.command.UpdateTodoCommand;
import com.tomo.todo.service.model.TodoUpdateSnapshot;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** To-do 생성과 수정 업무를 수행한다. */
@Service
public class TodoCommandService {
  private final TodoRepository todoRepository;
  private final Clock clock;

  /**
   * To-do 저장소와 생성 기준 시계를 주입받는다.
   *
   * @param todoRepository To-do 저장소
   * @param clock 생성 기준 시계
   */
  public TodoCommandService(TodoRepository todoRepository, Clock clock) {
    this.todoRepository = todoRepository;
    this.clock = clock;
  }

  /**
   * 인증 사용자에게 속하는 To-do를 저장한다. 알림 시각은 UTC로 변환한다.
   *
   * @param command 생성 입력 값
   * @throws BusinessException 인증 정보 또는 생성 입력 값이 유효하지 않은 경우
   */
  @Transactional
  public void createTodo(CreateTodoCommand command) {
    validate(command);
    LocalDateTime now =
        LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    LocalDateTime reminderAt =
        command.reminderAt() == null
            ? null
            : LocalDateTime.ofInstant(command.reminderAt().toInstant(), ZoneOffset.UTC)
                .truncatedTo(ChronoUnit.MICROS);
    Todo todo =
        Todo.create(
            command.userId(),
            command.title(),
            command.category(),
            command.priority(),
            command.dueDate(),
            command.estimatedMinutes(),
            reminderAt,
            now);
    todoRepository.save(todo);
  }

  /**
   * 전달한 필드만 수정한다. 조회 이후 변경된 대상은 충돌로 처리한다.
   *
   * @param command 수정 입력 값
   * @throws InvalidTodoIdException 식별자가 없거나 양수가 아닌 경우
   * @throws TodoAccessDeniedException 다른 사용자의 To-do인 경우
   * @throws BusinessException 인증, 입력 또는 동시 수정 검증 실패 시
   */
  @Transactional
  public void updateTodo(UpdateTodoCommand command) {
    if (command == null) {
      throw new BusinessException(CommonErrorCode.INVALID_REQUEST);
    }
    if (command.userId() == null || command.userId().isBlank()) {
      throw new BusinessException(AuthErrorCode.INVALID_ACCESS_TOKEN);
    }
    if (command.todoId() == null || command.todoId() <= 0) {
      throw new InvalidTodoIdException();
    }
    validateChanges(command);
    TodoUpdateSnapshot current =
        todoRepository.findUpdateSnapshot(command.todoId()).orElseThrow(TodoNotFoundException::new);
    if (!command.userId().equals(current.userId())) {
      throw new TodoAccessDeniedException(TodoErrorCode.TODO_UPDATE_FORBIDDEN);
    }
    LocalDateTime updatedAt =
        LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    if (!updatedAt.isAfter(current.updatedAt())) {
      updatedAt = current.updatedAt().plus(1, ChronoUnit.MICROS);
    }
    LocalDateTime reminderAt = current.reminderAt();
    if (command.reminderAt().present()) {
      reminderAt =
          command.reminderAt().value() == null
              ? null
              : LocalDateTime.ofInstant(command.reminderAt().value().toInstant(), ZoneOffset.UTC)
                  .truncatedTo(ChronoUnit.MICROS);
    }
    int changed =
        todoRepository.updateIfUnchanged(
            command.todoId(),
            command.userId(),
            current.updatedAt(),
            valueOr(command.title(), current.title()),
            valueOr(command.category(), current.categoryName()),
            valueOr(command.priority(), current.priority()),
            valueOr(command.dueDate(), current.dueDate()),
            valueOr(command.estimatedMinutes(), current.estimatedMinutes()),
            reminderAt,
            updatedAt);
    if (changed != 1) {
      throw new BusinessException(TodoErrorCode.TODO_UPDATE_CONFLICT);
    }
  }

  private static <T> T valueOr(TodoFieldChange<T> change, T original) {
    return change.present() ? change.value() : original;
  }

  private static void validateChanges(UpdateTodoCommand command) {
    if (command.title() == null
        || command.category() == null
        || command.priority() == null
        || command.dueDate() == null
        || command.estimatedMinutes() == null
        || command.reminderAt() == null) {
      throw new BusinessException(CommonErrorCode.INVALID_REQUEST);
    }
    boolean hasChanges =
        command.title().present()
            || command.category().present()
            || command.priority().present()
            || command.dueDate().present()
            || command.estimatedMinutes().present()
            || command.reminderAt().present();
    if (!hasChanges
        || invalidText(command.title(), 200)
        || invalidText(command.category(), 100)
        || (command.priority().present() && command.priority().value() == null)
        || (command.dueDate().present() && command.dueDate().value() == null)
        || (command.estimatedMinutes().present()
            && (command.estimatedMinutes().value() == null
                || command.estimatedMinutes().value() <= 0))) {
      throw new BusinessException(CommonErrorCode.INVALID_REQUEST);
    }
  }

  private static boolean invalidText(TodoFieldChange<String> change, int maxLength) {
    return change.present()
        && (change.value() == null
            || change.value().isBlank()
            || change.value().length() > maxLength);
  }

  private static void validate(CreateTodoCommand command) {
    if (command == null) {
      throw new BusinessException(CommonErrorCode.INVALID_REQUEST);
    }
    if (command.userId() == null || command.userId().isBlank()) {
      throw new BusinessException(AuthErrorCode.INVALID_ACCESS_TOKEN);
    }
    if (command.title() == null
        || command.title().isBlank()
        || command.title().length() > 200
        || command.category() == null
        || command.category().isBlank()
        || command.category().length() > 100
        || command.priority() == null
        || command.dueDate() == null
        || command.estimatedMinutes() == null) {
      throw new BusinessException(CommonErrorCode.INVALID_REQUEST);
    }
    if (command.estimatedMinutes() <= 0) {
      throw new InvalidTodoEstimateException();
    }
  }
}
