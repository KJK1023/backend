package com.tomo.todo.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.tomo.common.validation.DateRange;
import com.tomo.todo.entity.TodoPriority;
import com.tomo.todo.service.command.UpdateTodoCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.hibernate.validator.constraints.CodePointLength;

/** 누락 필드는 유지하고 명시적 null로 알림을 해제하는 부분 수정 요청. */
public class TodoUpdateRequest {
  @Pattern(regexp = "(?s).*[^\\p{javaWhitespace}].*")
  @CodePointLength(max = 200)
  @Schema(description = "제목. 생략 시 유지하며 null은 허용하지 않습니다.", maxLength = 200)
  private String title;

  @Pattern(regexp = "(?s).*[^\\p{javaWhitespace}].*")
  @CodePointLength(max = 100)
  @Schema(description = "카테고리. 생략 시 유지하며 null은 허용하지 않습니다.", maxLength = 100)
  private String category;

  @Schema(description = "우선순위. 생략 시 유지합니다.")
  private TodoPriority priority;

  @DateRange
  @Schema(description = "마감일. 생략 시 유지합니다.")
  private LocalDate dueDate;

  @Positive
  @Schema(description = "예상 학습시간. 생략 시 유지합니다.")
  private Integer estimatedMinutes;

  @DateRange
  @Schema(description = "알림 시각. 생략 시 유지하고 명시적 null이면 해제합니다.", nullable = true)
  private OffsetDateTime reminderAt;

  @JsonIgnore private boolean reminderAtPresent;

  /**
   * 전달한 제목 값을 보관한다.
   *
   * @param value 제목
   */
  @JsonSetter(value = "title", nulls = Nulls.FAIL)
  public void setTitle(String value) {
    title = value;
  }

  /**
   * 전달한 카테고리 값을 보관한다.
   *
   * @param value 카테고리
   */
  @JsonSetter(value = "category", nulls = Nulls.FAIL)
  public void setCategory(String value) {
    category = value;
  }

  /**
   * 전달한 우선순위 값을 보관한다.
   *
   * @param value 우선순위
   */
  @JsonSetter(value = "priority", nulls = Nulls.FAIL)
  public void setPriority(TodoPriority value) {
    priority = value;
  }

  /**
   * 전달한 마감일 값을 보관한다.
   *
   * @param value 마감일
   */
  @JsonSetter(value = "dueDate", nulls = Nulls.FAIL)
  public void setDueDate(LocalDate value) {
    dueDate = value;
  }

  /**
   * 전달한 예상 학습시간 값을 보관한다.
   *
   * @param value 예상 학습시간
   */
  @JsonSetter(value = "estimatedMinutes", nulls = Nulls.FAIL)
  public void setEstimatedMinutes(Integer value) {
    estimatedMinutes = value;
  }

  /**
   * 전달한 알림 시각 값을 보관한다.
   *
   * @param value 알림 시각
   */
  @JsonSetter(value = "reminderAt")
  public void setReminderAt(OffsetDateTime value) {
    reminderAt = value;
    reminderAtPresent = true;
  }

  /**
   * 요청과 인증 정보를 부분 수정 입력으로 변환한다.
   *
   * @param userId 인증 사용자 식별자
   * @param todoId To-do 식별자
   * @return 부분 수정 입력
   */
  public UpdateTodoCommand toCommand(String userId, Long todoId) {
    return new UpdateTodoCommand(
        userId,
        todoId,
        title,
        category,
        priority,
        dueDate,
        estimatedMinutes,
        reminderAt,
        reminderAtPresent);
  }
}
