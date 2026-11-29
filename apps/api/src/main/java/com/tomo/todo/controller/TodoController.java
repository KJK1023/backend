package com.tomo.todo.controller;

import com.tomo.common.response.CommonResponse;
import com.tomo.todo.controller.docs.TodoApiDocs;
import com.tomo.todo.dto.request.TodoCreateRequest;
import com.tomo.todo.service.TodoCommandService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** To-do 생성 HTTP 요청을 처리한다. */
@RestController
@RequestMapping("/api/v1/todos")
public class TodoController implements TodoApiDocs {
  private final TodoCommandService todoCommandService;

  /**
   * To-do 생성 서비스를 주입받는다.
   *
   * @param todoCommandService To-do 생성 서비스
   */
  public TodoController(TodoCommandService todoCommandService) {
    this.todoCommandService = todoCommandService;
  }

  /**
   * 인증 사용자의 To-do를 생성하고 데이터 없는 공통 성공 응답을 반환한다.
   *
   * @param userId 인증된 사용자 식별자
   * @param requestBody 생성 요청 본문
   * @param request HTTP 요청
   * @return 데이터 없는 성공 응답
   */
  @Override
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public CommonResponse<Void> createTodo(
      @AuthenticationPrincipal String userId,
      @Valid @RequestBody TodoCreateRequest requestBody,
      HttpServletRequest request) {
    todoCommandService.createTodo(requestBody.toCommand(userId));
    return CommonResponse.successWithoutData(request.getRequestId());
  }
}
