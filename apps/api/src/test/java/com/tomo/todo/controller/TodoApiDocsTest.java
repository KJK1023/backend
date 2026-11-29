package com.tomo.todo.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tomo.common.auth.exception.AuthErrorCode;
import com.tomo.common.exception.CommonErrorCode;
import com.tomo.common.exception.ErrorCode;
import com.tomo.todo.controller.docs.TodoApiDocs;
import com.tomo.todo.exception.TodoErrorCode;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TodoApiDocsTest {
  @Test
  @DisplayName("생성·수정 Docs의 모든 응답 예시는 공통 형식과 실제 오류 코드를 따른다")
  void examplesMatchResponseContract() throws Exception {
    ObjectMapper mapper = new ObjectMapper();
    List<ErrorCode> codes =
        Stream.of(CommonErrorCode.values(), AuthErrorCode.values(), TodoErrorCode.values())
            .flatMap(Arrays::stream)
            .map(code -> (ErrorCode) code)
            .toList();
    for (java.lang.reflect.Method method : TodoApiDocs.class.getDeclaredMethods()) {
      ApiResponses responses = method.getAnnotation(ApiResponses.class);
      assertThat(responses).isNotNull();
      for (ApiResponse response : responses.value()) {
        assertThat(response.content()).isNotEmpty();
        assertThat(response.content()[0].examples()).isNotEmpty();
        JsonNode body = mapper.readTree(response.content()[0].examples()[0].value());
        assertThat(body.path("meta").path("requestId").asText()).isNotBlank();
        assertThat(body.path("meta").path("timestamp").asText()).isNotBlank();
        boolean success = Integer.parseInt(response.responseCode()) < 400;
        assertThat(body.path("success").asBoolean()).isEqualTo(success);
        if (!success) {
          ErrorCode code =
              codes.stream()
                  .filter(value -> value.code().equals(body.path("error").path("code").asText()))
                  .findFirst()
                  .orElseThrow();
          assertThat(code.httpStatus()).isEqualTo(Integer.parseInt(response.responseCode()));
          assertThat(body.path("error").path("message").asText()).isEqualTo(code.message());
        }
      }
    }
  }
}
