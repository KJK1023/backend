package com.tomo.todo.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.tomo.todo.dto.deserializer.TodoIntegerDeserializer;
import com.tomo.todo.dto.deserializer.TodoPriorityDeserializer;
import com.tomo.todo.dto.deserializer.TodoStringDeserializer;
import com.tomo.todo.entity.TodoPriority;
import com.tomo.todo.service.command.CreateTodoCommand;
import com.tomo.todo.validation.TodoInputValidation;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.hibernate.validator.constraints.CodePointLength;

/**
 * To-do 생성 요청. REQ-010, FNC-010, IA-005에 대응한다.
 *
 * @param title 제목
 * @param category 공부 카테고리명
 * @param priority 우선순위
 * @param dueDate 마감일
 * @param estimatedMinutes 예상 학습시간(분)
 * @param reminderAt 시간대 정보를 포함한 알림 시각
 */
@Schema(description = "To-do 생성 요청")
public record TodoCreateRequest(
    @Schema(
            description = "To-do 제목, 최대 200 Unicode 코드 포인트",
            maxLength = 200,
            example = "자료구조 2장 학습",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @CodePointLength(max = 200)
        @JsonDeserialize(using = TodoStringDeserializer.class)
        String title,
    @Schema(
            description = "공부 카테고리명, 최대 100 Unicode 코드 포인트",
            maxLength = 100,
            example = "전공",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @CodePointLength(max = 100)
        @JsonDeserialize(using = TodoStringDeserializer.class)
        String category,
    @Schema(description = "우선순위", example = "HIGH", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        @JsonDeserialize(using = TodoPriorityDeserializer.class)
        TodoPriority priority,
    @Schema(
            description = "마감일",
            example = "2026-12-01",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        LocalDate dueDate,
    @Schema(
            description = "예상 학습시간(분), 1 이상",
            minimum = "1",
            example = "60",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        @JsonDeserialize(using = TodoIntegerDeserializer.class)
        Integer estimatedMinutes,
    @Schema(description = "알림 시각, 미설정 시 null", example = "2026-12-01T18:00:00+09:00")
        OffsetDateTime reminderAt) {
  /**
   * 저장 가능한 마감일과 UTC 알림 시각 범위인지 확인한다.
   *
   * @return 날짜가 유효하면 true
   */
  @JsonIgnore
  @Schema(hidden = true)
  @AssertTrue(message = "저장할 수 없는 날짜 범위입니다.")
  public boolean isSupportedDates() {
    return TodoInputValidation.isSupportedDate(dueDate)
        && TodoInputValidation.isSupportedReminder(reminderAt);
  }

  /**
   * 요청 본문과 인증 사용자 식별자를 생성 Command로 변환한다.
   *
   * @param userId 인증된 사용자 식별자
   * @return To-do 생성 Command
   */
  public CreateTodoCommand toCommand(String userId) {
    return new CreateTodoCommand(
        userId, title, category, priority, dueDate, estimatedMinutes, reminderAt);
  }
}
