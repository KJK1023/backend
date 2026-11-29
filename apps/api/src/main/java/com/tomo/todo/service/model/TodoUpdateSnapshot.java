package com.tomo.todo.service.model;

import com.tomo.todo.entity.TodoPriority;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 조건부 수정에 사용하는 불변 조회 결과.
 *
 * @param userId 소유자 식별자
 * @param title 제목
 * @param categoryName 카테고리명
 * @param priority 우선순위
 * @param dueDate 마감일
 * @param estimatedMinutes 예상 학습시간
 * @param reminderAt 알림 시각
 * @param updatedAt 조회 당시 수정 시각
 */
public record TodoUpdateSnapshot(
    String userId,
    String title,
    String categoryName,
    TodoPriority priority,
    LocalDate dueDate,
    int estimatedMinutes,
    LocalDateTime reminderAt,
    LocalDateTime updatedAt) {}
