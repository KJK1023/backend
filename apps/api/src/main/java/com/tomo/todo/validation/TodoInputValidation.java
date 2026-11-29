package com.tomo.todo.validation;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/** To-do의 문자 수와 DB 저장 가능 날짜 범위를 검증한다. */
public final class TodoInputValidation {
  private TodoInputValidation() {}

  /**
   * 공백이 아니며 최대 Unicode 코드 포인트 수 이내인지 확인한다.
   *
   * @param text 검증할 문자열
   * @param maximum 최대 문자 수
   * @return 유효하면 true
   */
  public static boolean isValidText(String text, int maximum) {
    return text != null && !text.isBlank() && text.codePointCount(0, text.length()) <= maximum;
  }

  /**
   * MySQL DATE의 보장 범위인 1000년부터 9999년인지 확인한다.
   *
   * @param date 검증할 날짜
   * @return 저장 가능하면 true
   */
  public static boolean isSupportedDate(LocalDate date) {
    return date != null && date.getYear() >= 1000 && date.getYear() <= 9999;
  }

  /**
   * 알림 미설정 또는 UTC 변환 후 MySQL DATETIME 범위인지 확인한다.
   *
   * @param reminderAt 검증할 알림 시각
   * @return 저장 가능하면 true
   */
  public static boolean isSupportedReminder(OffsetDateTime reminderAt) {
    if (reminderAt == null) {
      return true;
    }
    try {
      LocalDateTime utc = LocalDateTime.ofInstant(reminderAt.toInstant(), ZoneOffset.UTC);
      return isSupportedDate(utc.toLocalDate());
    } catch (DateTimeException exception) {
      return false;
    }
  }
}
