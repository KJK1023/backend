package com.tomo.todo.repository;

import com.tomo.todo.entity.Todo;
import com.tomo.todo.entity.TodoPriority;
import com.tomo.todo.service.model.TodoUpdateSnapshot;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** To-do 저장과 조회를 제공한다. */
public interface TodoRepository extends JpaRepository<Todo, Long> {
  /**
   * 삭제되지 않은 To-do를 조회한다. 소유권은 호출 측에서 별도로 검증한다.
   *
   * @param id To-do 식별자
   * @return 삭제되지 않은 To-do
   */
  Optional<Todo> findByIdAndDeletedAtIsNull(Long id);

  /**
   * 사용자 소유의 삭제되지 않은 To-do를 조회한다.
   *
   * @param id To-do 식별자
   * @param userId 소유자 식별자
   * @return 조건에 맞는 To-do
   */
  Optional<Todo> findByIdAndUserIdAndDeletedAtIsNull(Long id, String userId);

  /**
   * 삭제되지 않은 수정 대상의 현재 값을 조회한다.
   *
   * @param id To-do 식별자
   * @return 현재 값과 수정 시각
   */
  @Query(
      """
      select new com.tomo.todo.service.model.TodoUpdateSnapshot(
        t.userId, t.title, t.categoryName, t.priority, t.dueDate,
        t.estimatedMinutes, t.reminderAt, t.updatedAt)
      from Todo t where t.id = :id and t.deletedAt is null
      """)
  Optional<TodoUpdateSnapshot> findUpdateSnapshot(@Param("id") Long id);

  /**
   * 조회 당시 수정 시각이 유지된 소유자의 To-do만 수정한다.
   *
   * @param id To-do 식별자
   * @param userId 소유자 식별자
   * @param previousUpdatedAt 조회 당시 수정 시각
   * @param title 제목
   * @param categoryName 카테고리명
   * @param priority 우선순위
   * @param dueDate 마감일
   * @param estimatedMinutes 예상 학습시간
   * @param reminderAt 알림 시각
   * @param updatedAt 새 수정 시각
   * @return 수정한 행 수
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      """
      update Todo t set t.title = :title, t.categoryName = :categoryName,
        t.priority = :priority, t.dueDate = :dueDate,
        t.estimatedMinutes = :estimatedMinutes, t.reminderAt = :reminderAt,
        t.updatedAt = :updatedAt
      where t.id = :id and t.userId = :userId and t.deletedAt is null
        and t.updatedAt = :previousUpdatedAt
      """)
  int updateIfUnchanged(
      @Param("id") Long id,
      @Param("userId") String userId,
      @Param("previousUpdatedAt") LocalDateTime previousUpdatedAt,
      @Param("title") String title,
      @Param("categoryName") String categoryName,
      @Param("priority") TodoPriority priority,
      @Param("dueDate") LocalDate dueDate,
      @Param("estimatedMinutes") int estimatedMinutes,
      @Param("reminderAt") LocalDateTime reminderAt,
      @Param("updatedAt") LocalDateTime updatedAt);
}
