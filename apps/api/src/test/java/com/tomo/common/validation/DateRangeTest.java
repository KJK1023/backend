package com.tomo.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DateRangeTest {
  @ParameterizedTest
  @CsvSource({"0999-12-31,false", "1000-01-01,true", "9999-12-31,true", "+10000-01-01,false"})
  @DisplayName("날짜 범위 어노테이션이 양 끝 경계를 포함하고 범위 밖 날짜를 거부한다")
  void checksDateRange(String date, boolean valid) {
    try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
      assertThat(factory.getValidator().validate(new DateInput(LocalDate.parse(date))).isEmpty())
          .isEqualTo(valid);
    }
  }

  @ParameterizedTest
  @CsvSource({
    "1000-01-01T00:00:00Z,true",
    "1000-01-01T00:00:00+01:00,false",
    "9999-12-31T23:59:59Z,true",
    "9999-12-31T23:59:59-01:00,false"
  })
  @DisplayName("알림 범위는 요청 오프셋이 아닌 UTC 변환 결과를 기준으로 검사한다")
  void checksUtcRange(String value, boolean valid) {
    try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
      assertThat(
              factory
                  .getValidator()
                  .validate(new ReminderInput(OffsetDateTime.parse(value)))
                  .isEmpty())
          .isEqualTo(valid);
    }
  }

  @Test
  @DisplayName("선택 날짜의 null은 허용하고 UTC 변환 자체가 넘치는 날짜는 거부한다")
  void handlesNullAndOverflow() {
    try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
      assertThat(factory.getValidator().validate(new DateInput(null))).isEmpty();
      assertThat(factory.getValidator().validate(new ReminderInput(null))).isEmpty();
      OffsetDateTime maximum = OffsetDateTime.of(LocalDateTime.MAX, ZoneOffset.ofHours(-18));
      assertThat(factory.getValidator().validate(new ReminderInput(maximum))).isNotEmpty();
    }
  }

  private record DateInput(@DateRange LocalDate value) {}

  private record ReminderInput(@DateRange OffsetDateTime value) {}
}
