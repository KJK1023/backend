package com.tomo.todo.service.command;

import com.tomo.todo.entity.TodoPriority;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * To-do 부분 수정 입력 값.
 *
 * @param userId 인증된 사용자 식별자
 * @param todoId To-do 식별자
 * @param title 제목 변경 값
 * @param category 카테고리 변경 값
 * @param priority 우선순위 변경 값
 * @param dueDate 마감일 변경 값
 * @param estimatedMinutes 예상 학습시간 변경 값
 * @param reminderAt 알림 시각 변경 값
 */
public record UpdateTodoCommand(
    String userId,
    Long todoId,
    TodoFieldChange<String> title,
    TodoFieldChange<String> category,
    TodoFieldChange<TodoPriority> priority,
    TodoFieldChange<LocalDate> dueDate,
    TodoFieldChange<Integer> estimatedMinutes,
    TodoFieldChange<OffsetDateTime> reminderAt) {}
