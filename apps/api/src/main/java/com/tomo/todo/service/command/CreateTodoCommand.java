package com.tomo.todo.service.command;

import com.tomo.todo.entity.TodoPriority;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * To-do 생성 업무에 필요한 입력 값. REQ-010, FNC-010에 대응한다.
 *
 * @param userId 인증된 사용자 식별자
 * @param title 제목
 * @param category 공부 카테고리명
 * @param priority 우선순위
 * @param dueDate 마감일
 * @param estimatedMinutes 예상 학습시간(분)
 * @param reminderAt 시간대 정보를 포함한 알림 시각
 */
public record CreateTodoCommand(
    String userId,
    String title,
    String category,
    TodoPriority priority,
    LocalDate dueDate,
    Integer estimatedMinutes,
    OffsetDateTime reminderAt) {}
