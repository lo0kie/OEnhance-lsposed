package com.lookie.oenhance.contract

import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

fun isValidNotificationCenterDateFormat(pattern: String): Boolean {
    if (
        pattern.isEmpty() ||
            pattern.length > NOTIFICATION_CENTER_DATE_FORMAT_MAX_LENGTH ||
            pattern.any(Char::isISOControl)
    ) {
        return false
    }
    return runCatching {
            val formatter = DateTimeFormatter.ofPattern(pattern, Locale.getDefault())
            formatter.format(SAMPLE_DATE_TIME).isNotBlank()
        }
        .getOrDefault(false)
}

fun normalizeNotificationCenterDateFormat(value: String): String {
    val trimmed = value.trim()
    return if (isValidNotificationCenterDateFormat(trimmed)) {
        trimmed
    } else {
        DEFAULT_NOTIFICATION_CENTER_DATE_FORMAT
    }
}

fun formatNotificationCenterDate(
    pattern: String,
    dateTime: ZonedDateTime = ZonedDateTime.now(),
    locale: Locale = Locale.getDefault(),
): String? {
    if (!isValidNotificationCenterDateFormat(pattern)) return null
    return runCatching {
            DateTimeFormatter.ofPattern(pattern, locale).format(dateTime)
        }
        .getOrNull()
        ?.takeIf(String::isNotBlank)
}

private const val SAMPLE_YEAR = 2027
private const val SAMPLE_MONTH = 1
private const val SAMPLE_DAY = 1
private const val SAMPLE_HOUR = 12

private val SAMPLE_DATE_TIME: ZonedDateTime =
    ZonedDateTime.of(
        SAMPLE_YEAR,
        SAMPLE_MONTH,
        SAMPLE_DAY,
        SAMPLE_HOUR,
        0,
        0,
        0,
        ZoneId.systemDefault(),
    )
