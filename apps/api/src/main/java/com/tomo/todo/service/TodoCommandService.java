package com.tomo.todo.service;

import com.tomo.common.auth.exception.AuthErrorCode;
import com.tomo.common.exception.BusinessException;
import com.tomo.common.exception.CommonErrorCode;
import com.tomo.todo.entity.Todo;
import com.tomo.todo.exception.InvalidTodoEstimateException;
import com.tomo.todo.repository.TodoRepository;
import com.tomo.todo.service.command.CreateTodoCommand;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** To-do 생성 업무를 수행한다. */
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
