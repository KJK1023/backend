package com.tomo.todo.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.tomo.todo.entity.Todo;
import com.tomo.todo.entity.TodoPriority;
import com.tomo.todo.service.TodoCommandService;
import com.tomo.todo.service.command.CreateTodoCommand;
import com.tomo.user.entity.User;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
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
class TodoCreationPersistenceTest {
  @Autowired private EntityManager entityManager;
  @Autowired private TodoCommandService service;

  @Test
  @DisplayName("생성 서비스의 UTC 시간과 입력값이 Flyway MySQL 스키마에 저장된다")
  void persistsCreatedTodo() {
    // given
    User user = User.createPending();
    entityManager.persist(user);
    entityManager.flush();
    // when
    service.createTodo(
        new CreateTodoCommand(
            user.getId(),
            "자료구조",
            "전공",
            TodoPriority.HIGH,
            LocalDate.of(2026, 12, 1),
            60,
            OffsetDateTime.parse("2026-12-01T18:00:00+09:00")));
    entityManager.flush();
    entityManager.clear();
    // then
    Todo saved =
        entityManager
            .createQuery("select t from Todo t where t.userId = :userId", Todo.class)
            .setParameter("userId", user.getId())
            .getSingleResult();
    assertThat(saved.getTitle()).isEqualTo("자료구조");
    assertThat(saved.getCategoryName()).isEqualTo("전공");
    assertThat(saved.getPriority()).isEqualTo(TodoPriority.HIGH);
    assertThat(saved.getDueDate()).isEqualTo(LocalDate.of(2026, 12, 1));
    assertThat(saved.getEstimatedMinutes()).isEqualTo(60);
    assertThat(saved.getReminderAt()).isEqualTo(LocalDateTime.parse("2026-12-01T09:00:00"));
    assertThat(saved.getCreatedAt()).isEqualTo(LocalDateTime.parse("2026-12-01T00:00:00"));
    assertThat(saved.getUpdatedAt()).isEqualTo(saved.getCreatedAt());
    assertThat(saved.getCompletedAt()).isNull();
    assertThat(saved.getDeletedAt()).isNull();
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class ClockTestConfig {
    @Bean
    Clock clock() {
      return Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC);
    }
  }
}
