package com.tomo.todo.controller.docs;

import com.tomo.common.openapi.OpenApiConfig;
import com.tomo.common.response.CommonResponse;
import com.tomo.common.response.ErrorResponse;
import com.tomo.todo.dto.request.TodoCreateRequest;
import com.tomo.todo.dto.request.TodoUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;

/** To-do 생성 및 수정 API 명세. */
@Tag(name = "Todo", description = "To-do 관리 기능")
public interface TodoApiDocs {
  /**
   * 인증된 사용자의 To-do를 생성한다.
   *
   * @param userId 인증된 사용자 식별자
   * @param requestBody 생성 요청 본문
   * @param request HTTP 요청
   * @return 데이터 없는 공통 성공 응답
   */
  @Operation(
      summary = "To-do 생성",
      description =
          """
          - 제목·카테고리·우선순위·마감일·예상 학습시간은 필수입니다.
          - 제목과 카테고리는 Unicode 코드 포인트로 길이를 계산합니다.
          - 마감일과 UTC 알림 시각은 1000년부터 9999년 범위만 허용합니다.
          - 알림 시각은 선택이며, ISO 8601 오프셋을 포함해 전달합니다.
          - 알림 시각은 UTC로 변환하여 저장합니다.
          - 사용자 식별자는 Access Token의 인증 정보에서 결정합니다.
          - 성공 응답에는 success와 meta가 포함되고 data는 생략됩니다.
          """,
      security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "To-do 생성 성공",
        useReturnTypeSchema = true,
        content =
            @Content(
                mediaType = MediaType.APPLICATION_JSON_VALUE,
                examples =
                    @ExampleObject(
                        value =
                            """
                            {"success":true,"meta":{"requestId":"req_01","timestamp":"2026-12-01T09:00:00Z"}}
                            """))),
    @ApiResponse(
        responseCode = "400",
        description = "INVALID_REQUEST: 필수값·길이·타입·범위 검증 실패",
        content =
            @Content(
                mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = ErrorResponse.class),
                examples =
                    @ExampleObject(
                        value =
                            """
                            {"success":false,"error":{"code":"INVALID_REQUEST","message":"요청 필드 또는 도메인 검증 조건이 올바르지 않습니다."},"meta":{"requestId":"req_example","timestamp":"2026-11-29T00:00:00Z"}}
                            """))),
    @ApiResponse(
        responseCode = "401",
        description = "INVALID_ACCESS_TOKEN: 인증 정보 없음 또는 토큰·세션 검증 실패",
        content =
            @Content(
                mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = ErrorResponse.class),
                examples =
                    @ExampleObject(
                        value =
                            """
                            {"success":false,"error":{"code":"INVALID_ACCESS_TOKEN","message":"accessToken이 없거나 형식이 올바르지 않거나 만료·폐기되었습니다."},"meta":{"requestId":"req_example","timestamp":"2026-11-29T00:00:00Z"}}
                            """))),
    @ApiResponse(
        responseCode = "500",
        description = "INTERNAL_SERVER_ERROR: 예상하지 못한 서버 오류",
        content =
            @Content(
                mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = ErrorResponse.class),
                examples =
                    @ExampleObject(
                        value =
                            """
                            {"success":false,"error":{"code":"INTERNAL_SERVER_ERROR","message":"서버 처리 중 오류가 발생했습니다."},"meta":{"requestId":"req_example","timestamp":"2026-11-29T00:00:00Z"}}
                            """)))
  })
  CommonResponse<Void> createTodo(
      @Parameter(hidden = true) String userId,
      TodoCreateRequest requestBody,
      @Parameter(hidden = true) HttpServletRequest request);

  /**
   * 인증 사용자의 To-do를 부분 수정한다.
   *
   * @param userId 인증된 사용자 식별자
   * @param todoId 수정 대상 식별자
   * @param requestBody 수정 요청 본문
   * @param request HTTP 요청
   * @return 데이터 없는 공통 성공 응답
   */
  @Operation(
      summary = "To-do 수정",
      description =
          """
          - 전달하지 않은 필드는 기존 값을 유지합니다.
          - 제목과 카테고리는 Unicode 코드 포인트로 길이를 계산합니다.
          - 마감일과 UTC 알림 시각은 1000년부터 9999년 범위만 허용합니다.
          - reminderAt을 null로 전달하면 알림을 해제합니다.
          - 나머지 필드의 null과 빈 수정 요청은 허용하지 않습니다.
          - 알림 시각은 UTC로 변환하여 저장합니다.
          - 본인 소유의 To-do만 수정할 수 있습니다.
          - 동시 수정으로 충돌하면 409 오류를 반환합니다.
          """,
      security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "수정 성공",
        useReturnTypeSchema = true,
        content =
            @Content(
                mediaType = MediaType.APPLICATION_JSON_VALUE,
                examples =
                    @ExampleObject(
                        value =
                            """
                            {"success":true,"meta":{"requestId":"req_example","timestamp":"2026-11-29T00:00:00Z"}}
                            """))),
    @ApiResponse(
        responseCode = "400",
        description = "INVALID_REQUEST 또는 INVALID_TODO_ID: 입력 검증 실패",
        content =
            @Content(
                mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = ErrorResponse.class),
                examples =
                    @ExampleObject(
                        value =
                            """
                            {"success":false,"error":{"code":"INVALID_REQUEST","message":"요청 필드 또는 도메인 검증 조건이 올바르지 않습니다."},"meta":{"requestId":"req_example","timestamp":"2026-11-29T00:00:00Z"}}
                            """))),
    @ApiResponse(
        responseCode = "401",
        description = "INVALID_ACCESS_TOKEN: 인증 실패",
        content =
            @Content(
                mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = ErrorResponse.class),
                examples =
                    @ExampleObject(
                        value =
                            """
                            {"success":false,"error":{"code":"INVALID_ACCESS_TOKEN","message":"accessToken이 없거나 형식이 올바르지 않거나 만료·폐기되었습니다."},"meta":{"requestId":"req_example","timestamp":"2026-11-29T00:00:00Z"}}
                            """))),
    @ApiResponse(
        responseCode = "403",
        description = "TODO_UPDATE_FORBIDDEN: 타인의 To-do",
        content =
            @Content(
                mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = ErrorResponse.class),
                examples =
                    @ExampleObject(
                        value =
                            """
                            {"success":false,"error":{"code":"TODO_UPDATE_FORBIDDEN","message":"다른 사용자가 등록한 To-do를 수정할 권한이 없습니다."},"meta":{"requestId":"req_example","timestamp":"2026-11-29T00:00:00Z"}}
                            """))),
    @ApiResponse(
        responseCode = "404",
        description = "TODO_NOT_FOUND: 없거나 삭제된 To-do",
        content =
            @Content(
                mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = ErrorResponse.class),
                examples =
                    @ExampleObject(
                        value =
                            """
                            {"success":false,"error":{"code":"TODO_NOT_FOUND","message":"요청한 To-do가 존재하지 않습니다."},"meta":{"requestId":"req_example","timestamp":"2026-11-29T00:00:00Z"}}
                            """))),
    @ApiResponse(
        responseCode = "409",
        description = "TODO_UPDATE_CONFLICT: 조회 이후 변경된 To-do",
        content =
            @Content(
                mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = ErrorResponse.class),
                examples =
                    @ExampleObject(
                        value =
                            """
                            {"success":false,"error":{"code":"TODO_UPDATE_CONFLICT","message":"동일한 To-do에 대한 동시 수정 요청으로 충돌이 발생했습니다."},"meta":{"requestId":"req_example","timestamp":"2026-11-29T00:00:00Z"}}
                            """))),
    @ApiResponse(
        responseCode = "500",
        description = "INTERNAL_SERVER_ERROR: 서버 오류",
        content =
            @Content(
                mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = ErrorResponse.class),
                examples =
                    @ExampleObject(
                        value =
                            """
                            {"success":false,"error":{"code":"INTERNAL_SERVER_ERROR","message":"서버 처리 중 오류가 발생했습니다."},"meta":{"requestId":"req_example","timestamp":"2026-11-29T00:00:00Z"}}
                            """)))
  })
  CommonResponse<Void> updateTodo(
      @Parameter(hidden = true) String userId,
      Long todoId,
      TodoUpdateRequest requestBody,
      @Parameter(hidden = true) HttpServletRequest request);
}
