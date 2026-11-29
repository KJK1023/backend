package com.tomo.todo.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.tomo.todo.dto.request.TodoUpdateRequest;
import com.tomo.todo.entity.Todo;
import com.tomo.todo.entity.TodoPriority;
import com.tomo.todo.service.TodoCommandService;
import com.tomo.todo.service.model.TodoUpdateSnapshot;
import com.tomo.user.entity.User;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({
  com.tomo.todo.service.TodoAccessService.class,
  TodoCommandService.class,
  TodoCreationPersistenceTest.ClockTestConfig.class
})
class TodoUpdatePersistenceTest {
  private static final LocalDateTime NOW = LocalDateTime.parse("2026-12-01T00:00:00");
  @Autowired private EntityManager entityManager;
  @Autowired private TodoRepository repository;
  @Autowired private TodoCommandService service;

  private Todo saved() {
    User user = User.createPending();
    entityManager.persist(user);
    entityManager.flush();
    Todo todo =
        Todo.create(
            user.getId(),
            "original",
            "study",
            TodoPriority.HIGH,
            LocalDate.of(2026, 12, 1),
            60,
            NOW.plusHours(3),
            NOW);
    return repository.saveAndFlush(todo);
  }

  @Test
  @DisplayName("완료된 To-do의 제목만 수정하면 완료 시각과 누락 필드를 유지한다")
  void updatesCompletedTodo() {
    // given
    Todo todo = saved();
    Long id = todo.getId();
    String userId = todo.getUserId();
    entityManager
        .createNativeQuery("update todos set completed_at = :time where todo_id = :id")
        .setParameter("time", NOW.plusHours(1))
        .setParameter("id", id)
        .executeUpdate();
    entityManager.clear();
    TodoUpdateRequest request = new TodoUpdateRequest();
    request.setTitle("changed");
    // when
    service.updateTodo(request.toCommand(userId, id));
    // then
    Todo updated = repository.findById(id).orElseThrow();
    assertThat(updated.getTitle()).isEqualTo("changed");
    assertThat(updated.getCategoryName()).isEqualTo("study");
    assertThat(updated.getPriority()).isEqualTo(TodoPriority.HIGH);
    assertThat(updated.getDueDate()).isEqualTo(LocalDate.of(2026, 12, 1));
    assertThat(updated.getEstimatedMinutes()).isEqualTo(60);
    assertThat(updated.getReminderAt()).isEqualTo(NOW.plusHours(3));
    assertThat(updated.getCompletedAt()).isEqualTo(NOW.plusHours(1));
    assertThat(updated.getCreatedAt()).isEqualTo(NOW);
    assertThat(updated.getUpdatedAt()).isEqualTo(NOW.plusNanos(1000));
  }

  @Test
  @DisplayName("동일한 조회 시각을 사용한 두 번째 조건부 수정은 적용되지 않는다")
  void rejectsStaleSnapshot() {
    // given
    Todo todo = saved();
    Long id = todo.getId();
    String userId = todo.getUserId();
    entityManager.clear();
    TodoUpdateSnapshot current = repository.findUpdateSnapshot(id).orElseThrow();
    // when
    int first =
        repository.updateIfUnchanged(
            id,
            userId,
            current.updatedAt(),
            "first",
            "study",
            TodoPriority.HIGH,
            current.dueDate(),
            60,
            null,
            NOW.plusNanos(1000));
    int second =
        repository.updateIfUnchanged(
            id,
            userId,
            current.updatedAt(),
            "second",
            "study",
            TodoPriority.HIGH,
            current.dueDate(),
            60,
            null,
            NOW.plusNanos(2000));
    // then
    assertThat(first).isEqualTo(1);
    assertThat(second).isZero();
    assertThat(repository.findById(id).orElseThrow().getTitle()).isEqualTo("first");
  }

  @Test
  @DisplayName("삭제된 To-do는 수정 조회와 조건부 수정에서 제외된다")
  void excludesDeletedTodo() {
    Todo todo = saved();
    Long id = todo.getId();
    String userId = todo.getUserId();
    entityManager
        .createNativeQuery("update todos set deleted_at = :time where todo_id = :id")
        .setParameter("time", NOW)
        .setParameter("id", id)
        .executeUpdate();
    entityManager.clear();
    assertThat(repository.findUpdateSnapshot(id)).isEmpty();
    assertThat(
            repository.updateIfUnchanged(
                id,
                userId,
                NOW,
                "changed",
                "study",
                TodoPriority.HIGH,
                LocalDate.of(2026, 12, 1),
                60,
                null,
                NOW.plusNanos(1000)))
        .isZero();
  }

  @Test
  @DisplayName("명시적 null로 알림을 해제한 결과가 DB에 저장된다")
  void clearsReminder() {
    Todo todo = saved();
    Long id = todo.getId();
    String userId = todo.getUserId();
    TodoUpdateRequest request = new TodoUpdateRequest();
    request.setReminderAt(null);
    service.updateTodo(request.toCommand(userId, id));
    assertThat(repository.findById(id).orElseThrow().getReminderAt()).isNull();
  }
}
