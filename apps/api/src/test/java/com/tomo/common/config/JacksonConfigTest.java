package com.tomo.common.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

class JacksonConfigTest {
  private final ObjectMapper mapper = mapper();

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{\"count\":1.9}",
        "{\"count\":\"1\"}",
        "{\"count\":true}",
        "{\"count\":\"\"}",
        "{\"name\":1}",
        "{\"name\":false}",
        "{\"level\":0}",
        "{\"level\":\"0\"}",
        "{\"level\":\"\"}"
      })
  @DisplayName("공통 Jackson 설정은 문자열·정수·Enum 타입 강제 변환을 거부한다")
  void rejectsCoercion(String json) {
    assertThatThrownBy(() -> mapper.readValue(json, Input.class))
        .isInstanceOf(JsonProcessingException.class);
  }

  @Test
  @DisplayName("명세에 맞는 문자열·정수·Enum 및 선택 필드 null을 허용한다")
  void acceptsDeclaredTypes() throws Exception {
    Input input =
        mapper.readValue("{\"name\":\"study\",\"count\":1,\"level\":\"HIGH\"}", Input.class);
    assertThat(input).isEqualTo(new Input("study", 1, Level.HIGH));
    assertThat(mapper.readValue("{\"count\":null}", Input.class).count()).isNull();
  }

  private static ObjectMapper mapper() {
    Jackson2ObjectMapperBuilder builder = new Jackson2ObjectMapperBuilder();
    new JacksonConfig().strictRequestTypes().customize(builder);
    return builder.build();
  }

  private record Input(String name, Integer count, Level level) {}

  private enum Level {
    HIGH,
    LOW
  }
}
