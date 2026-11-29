package com.tomo.todo.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.tomo.todo.dto.deserializer.TodoIntegerDeserializer;
import com.tomo.todo.dto.deserializer.TodoPriorityDeserializer;
import com.tomo.todo.dto.deserializer.TodoStringDeserializer;
import com.tomo.todo.entity.TodoPriority;
import com.tomo.todo.service.command.TodoFieldChange;
import com.tomo.todo.service.command.UpdateTodoCommand;
import com.tomo.todo.validation.TodoInputValidation;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/** 누락 필드는 유지하고 알림 시각의 명시적 null은 알림을 해제하는 수정 요청. */
@Schema(description = "누락 필드는 유지합니다. reminderAt만 null로 해제할 수 있으며 빈 요청은 허용하지 않습니다.")
public class TodoUpdateRequest {
  @JsonIgnore private TodoFieldChange<String> title = new TodoFieldChange<>(false, null);
  @JsonIgnore private TodoFieldChange<String> category = new TodoFieldChange<>(false, null);
  @JsonIgnore private TodoFieldChange<TodoPriority> priority = new TodoFieldChange<>(false, null);
  @JsonIgnore private TodoFieldChange<LocalDate> dueDate = new TodoFieldChange<>(false, null);

  @JsonIgnore
  private TodoFieldChange<Integer> estimatedMinutes = new TodoFieldChange<>(false, null);

  @JsonIgnore
  private TodoFieldChange<OffsetDateTime> reminderAt = new TodoFieldChange<>(false, null);

  /**
   * 전달된 제목 변경 값을 보관한다.
   *
   * @param value 제목 변경 값
   */
  @JsonSetter("title")
  @Schema(description = "제목. 생략 시 유지하며 null은 허용하지 않습니다.", minLength = 1, maxLength = 200)
  @JsonDeserialize(using = TodoStringDeserializer.class)
  public void setTitle(String value) {
    title = new TodoFieldChange<>(true, value);
  }

  /**
   * 전달된 카테고리 변경 값을 보관한다.
   *
   * @param value 카테고리 변경 값
   */
  @JsonSetter("category")
  @Schema(description = "카테고리. 생략 시 유지하며 null은 허용하지 않습니다.", minLength = 1, maxLength = 100)
  @JsonDeserialize(using = TodoStringDeserializer.class)
  public void setCategory(String value) {
    category = new TodoFieldChange<>(true, value);
  }

  /**
   * 전달된 우선순위 변경 값을 보관한다.
   *
   * @param value 우선순위 변경 값
   */
  @JsonSetter("priority")
  @Schema(description = "우선순위. 생략 시 유지합니다.")
  @JsonDeserialize(using = TodoPriorityDeserializer.class)
  public void setPriority(TodoPriority value) {
    priority = new TodoFieldChange<>(true, value);
  }

  /**
   * 전달된 마감일 변경 값을 보관한다.
   *
   * @param value 마감일 변경 값
   */
  @JsonSetter("dueDate")
  @Schema(description = "마감일. 생략 시 유지합니다.")
  public void setDueDate(LocalDate value) {
    dueDate = new TodoFieldChange<>(true, value);
  }

  /**
   * 전달된 예상 학습시간 변경 값을 보관한다.
   *
   * @param value 예상 학습시간 변경 값
   */
  @JsonSetter("estimatedMinutes")
  @Schema(description = "예상 학습시간(분). 생략 시 유지하며 null은 허용하지 않습니다.", minimum = "1")
  @JsonDeserialize(using = TodoIntegerDeserializer.class)
  public void setEstimatedMinutes(Integer value) {
    estimatedMinutes = new TodoFieldChange<>(true, value);
  }

  /**
   * 전달된 알림 시각 변경 값을 보관한다.
   *
   * @param value 알림 시각 변경 값
   */
  @JsonSetter("reminderAt")
  @Schema(description = "알림 시각. 생략 시 유지하고 명시적 null이면 해제합니다.", nullable = true)
  public void setReminderAt(OffsetDateTime value) {
    reminderAt = new TodoFieldChange<>(true, value);
  }

  /**
   * 전달된 필드의 null, 길이, 범위와 빈 요청 여부를 확인한다.
   *
   * @return 수정 요청이 유효하면 true
   */
  @JsonIgnore
  @Schema(hidden = true)
  @AssertTrue(message = "수정 요청 필드가 올바르지 않습니다.")
  public boolean isValidChanges() {
    boolean hasChanges =
        title.present()
            || category.present()
            || priority.present()
            || dueDate.present()
            || estimatedMinutes.present()
            || reminderAt.present();
    return hasChanges
        && (!title.present() || TodoInputValidation.isValidText(title.value(), 200))
        && (!category.present() || TodoInputValidation.isValidText(category.value(), 100))
        && (!priority.present() || priority.value() != null)
        && (!dueDate.present() || TodoInputValidation.isSupportedDate(dueDate.value()))
        && (!estimatedMinutes.present()
            || (estimatedMinutes.value() != null && estimatedMinutes.value() > 0))
        && (!reminderAt.present() || TodoInputValidation.isSupportedReminder(reminderAt.value()));
  }

  /**
   * 인증 정보와 경로 식별자를 포함한 업무 입력을 생성한다.
   *
   * @param userId 인증된 사용자 식별자
   * @param todoId To-do 식별자
   * @return 수정 업무 입력
   */
  public UpdateTodoCommand toCommand(String userId, Long todoId) {
    return new UpdateTodoCommand(
        userId, todoId, title, category, priority, dueDate, estimatedMinutes, reminderAt);
  }
}
