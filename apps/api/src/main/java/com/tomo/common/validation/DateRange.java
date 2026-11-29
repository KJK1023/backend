package com.tomo.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** LocalDate 또는 UTC로 환산한 OffsetDateTime의 저장 가능 연도를 검증한다. */
@Documented
@Constraint(validatedBy = {LocalDateRangeValidator.class, OffsetDateTimeRangeValidator.class})
@Target({
  ElementType.FIELD,
  ElementType.PARAMETER,
  ElementType.RECORD_COMPONENT,
  ElementType.ANNOTATION_TYPE
})
@Retention(RetentionPolicy.RUNTIME)
public @interface DateRange {
  /**
   * @return 최소 연도
   */
  int minYear() default 1000;

  /**
   * @return 최대 연도
   */
  int maxYear() default 9999;

  /**
   * @return 오류 메시지
   */
  String message() default "저장 가능한 날짜 범위가 아닙니다.";

  /**
   * @return 검증 그룹
   */
  Class<?>[] groups() default {};

  /**
   * @return 추가 검증 정보
   */
  Class<? extends Payload>[] payload() default {};
}
