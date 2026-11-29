package com.tomo.todo.dto.request;

import com.tomo.todo.entity.TodoPriority;
import com.tomo.todo.service.command.CreateTodoCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.OffsetDateTime;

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
            description = "To-do 제목, 최대 200자",
            example = "자료구조 2장 학습",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Size(max = 200)
        String title,
    @Schema(
            description = "공부 카테고리명, 최대 100자",
            example = "전공",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Size(max = 100)
        String category,
    @Schema(description = "우선순위", example = "HIGH", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        TodoPriority priority,
    @Schema(
            description = "마감일",
            example = "2026-12-01",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        LocalDate dueDate,
    @Schema(
            description = "예상 학습시간(분), 1 이상",
            example = "60",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        @Positive
        Integer estimatedMinutes,
    @Schema(description = "알림 시각, 미설정 시 null", example = "2026-12-01T18:00:00+09:00")
        OffsetDateTime reminderAt) {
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
