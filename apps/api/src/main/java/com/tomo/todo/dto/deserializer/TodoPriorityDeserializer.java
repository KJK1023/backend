package com.tomo.todo.dto.deserializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.tomo.todo.entity.TodoPriority;
import java.io.IOException;

/** To-do 요청 필드의 JSON 타입 강제 변환을 허용하지 않는다. */
public class TodoPriorityDeserializer extends JsonDeserializer<TodoPriority> {
  /**
   * 명세에 맞는 JSON 토큰만 역직렬화한다.
   *
   * @param parser JSON 파서
   * @param context 역직렬화 문맥
   * @return 필드 값
   * @throws IOException JSON 타입이나 값이 유효하지 않은 경우
   */
  @Override
  public TodoPriority deserialize(JsonParser parser, DeserializationContext context)
      throws IOException {
    if (!parser.hasToken(JsonToken.VALUE_STRING)) {
      return (TodoPriority) context.handleUnexpectedToken(TodoPriority.class, parser);
    }
    String value = parser.getText();
    try {
      return TodoPriority.valueOf(value);
    } catch (IllegalArgumentException exception) {
      return (TodoPriority)
          context.handleWeirdStringValue(TodoPriority.class, value, "지원하지 않는 우선순위입니다.");
    }
  }
}
