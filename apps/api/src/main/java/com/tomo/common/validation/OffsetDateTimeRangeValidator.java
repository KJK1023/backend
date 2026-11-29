package com.tomo.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.DateTimeException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/** 날짜 범위 제약을 Bean Validation에서 검사한다. */
public class OffsetDateTimeRangeValidator
    implements ConstraintValidator<DateRange, OffsetDateTime> {
  private int minimum;
  private int maximum;

  /**
   * 적용할 연도 범위를 보관한다.
   *
   * @param constraint 필드에 선언된 제약
   */
  @Override
  public void initialize(DateRange constraint) {
    minimum = constraint.minYear();
    maximum = constraint.maxYear();
  }

  /**
   * null을 제외한 값의 연도가 범위 내인지 검사한다. 필수값은 NotNull이 검사한다.
   *
   * @param value 검증할 날짜
   * @param context 검증 문맥
   * @return 유효하면 true
   */
  @Override
  public boolean isValid(OffsetDateTime value, ConstraintValidatorContext context) {
    if (value == null) {
      return true;
    }
    try {
      int year = value.withOffsetSameInstant(ZoneOffset.UTC).getYear();
      return year >= minimum && year <= maximum;
    } catch (DateTimeException exception) {
      return false;
    }
  }
}
