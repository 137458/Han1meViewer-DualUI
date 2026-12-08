// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.util.time

import android.content.Context
import android.text.format.DateUtils
import java.time.LocalDate
import java.time.ZoneId

/**
 * 按系统 / 应用语言本地化输出月日（可选星期），替代硬编码的 "MM月dd日" 模式。
 */
fun formatLocalizedMonthDay(
    context: Context,
    date: LocalDate,
    includeWeekday: Boolean = false,
): String = formatLocalizedDate(context, date, showYear = false, includeWeekday = includeWeekday)

/**
 * 按系统 / 应用语言本地化输出完整日期（含年份）。
 */
fun formatLocalizedFullDate(
    context: Context,
    date: LocalDate,
    includeWeekday: Boolean = false,
): String = formatLocalizedDate(context, date, showYear = true, includeWeekday = includeWeekday)

private fun formatLocalizedDate(
    context: Context,
    date: LocalDate,
    showYear: Boolean,
    includeWeekday: Boolean,
): String {
    val millis = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    var flags = DateUtils.FORMAT_SHOW_DATE
    flags = if (showYear) flags or DateUtils.FORMAT_SHOW_YEAR else flags or DateUtils.FORMAT_NO_YEAR
    if (includeWeekday) flags = flags or DateUtils.FORMAT_SHOW_WEEKDAY
    return DateUtils.formatDateTime(context, millis, flags)
}
