package com.tomo.todo.service.command;

/**
 * 수정할 필드의 전달 여부와 값을 구분한다.
 *
 * @param <T> 필드 값의 타입
 * @param present 요청에 전달되었는지 여부
 * @param value 전달된 값
 */
public record TodoFieldChange<T>(boolean present, T value) {}
