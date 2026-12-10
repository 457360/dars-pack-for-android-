/*
 * DarsPack Android (درسپک)
 * Copyright (C) 2025-2026 DarsPack Contributors (AFG473319 & Android Port Contributors)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.example.domain.util

import java.util.Calendar
import java.util.Locale

object PersianTextUtils {

    private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    private val ARABIC_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    private val DIACRITICS_REGEX = Regex("[\u064B-\u065F\u0670\u06D6-\u06ED\u0640]")
    private val MULTI_SPACE_REGEX = Regex("\\s+")

    /**
     * Normalizes Persian/Arabic text for robust offline search:
     * - ي / ى -> ی
     * - ك -> ک
     * - Persian & Arabic-Indic digits -> ASCII 0-9
     * - ZWNJ (نیم‌فاصله \u200C) -> space (plus compact form via [compactNormalize])
     * - Strips Arabic diacritics & tatweel
     */
    fun normalize(input: String?): String {
        if (input.isNullOrBlank()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '\u064A', '\u0649', '\u06D2', '\u06CC' -> sb.append('\u06CC') // ی
                '\u0643', '\u06A9' -> sb.append('\u06A9') // ک
                '\u0623', '\u0625', '\u0622' -> sb.append('\u0627') // ا
                '\u0629' -> sb.append('\u0647') // ة -> ه
                '\u0624' -> sb.append('\u0648') // ؤ -> و
                '\u0626' -> sb.append('\u06CC') // ئ -> ی
                '\u200C', '\u200B', '\u200D', '\u00A0' -> sb.append(' ') // ZWNJ / ZWSP / NBSP
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                else -> sb.append(ch.lowercaseChar())
            }
        }
        val withoutDiacritics = DIACRITICS_REGEX.replace(sb.toString(), "")
        return MULTI_SPACE_REGEX.replace(withoutDiacritics, " ").trim()
    }

    /**
     * Compact normalization removing spaces and ZWNJ completely so queries like
     * "نيمفاصله", "نیم‌فاصله", and "نیم فاصله" all match interchangeably.
     */
    fun compactNormalize(input: String?): String {
        return normalize(input).replace(" ", "")
    }

    fun matchesQuery(searchBlobNormalized: String, query: String): Boolean {
        if (query.isBlank()) return true
        val normQuery = normalize(query)
        val tokens = normQuery.split(' ').filter { it.isNotBlank() }
        if (tokens.isEmpty()) return true
        val compactBlob = searchBlobNormalized.replace(" ", "")
        val compactQuery = normQuery.replace(" ", "")
        if (compactQuery.isNotEmpty() && compactBlob.contains(compactQuery)) {
            return true
        }
        return tokens.all { token ->
            searchBlobNormalized.contains(token) || compactBlob.contains(token)
        }
    }

    fun toPersianDigits(value: Int): String = toPersianDigits(value.toString())

    fun toPersianDigits(value: Long): String = toPersianDigits(value.toString())

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '0'..'9' -> sb.append(PERSIAN_DIGITS[ch - '0'])
                in '٠'..'٩' -> sb.append(PERSIAN_DIGITS[ch - '٠'])
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatFileSizePersian(bytes: Long): String {
        if (bytes < 1024) return "${toPersianDigits(bytes)} بایت"
        val kb = bytes / 1024.0
        if (kb < 1024) {
            return "${toPersianDigits(String.format(Locale.US, "%.1f", kb))} کیلوبایت"
        }
        val mb = kb / 1024.0
        if (mb < 1024) {
            return "${toPersianDigits(String.format(Locale.US, "%.1f", mb))} مگابایت"
        }
        val gb = mb / 1024.0
        return "${toPersianDigits(String.format(Locale.US, "%.2f", gb))} گیگابایت"
    }
}

object JalaliCalendarUtil {

    data class JalaliDate(val year: Int, val month: Int, val day: Int, val hour: Int, val minute: Int)

    private val PERSIAN_MONTHS = arrayOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )

    fun fromTimestamp(timestampMillis: Long): JalaliDate {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val gy = cal.get(Calendar.YEAR)
        val gm = cal.get(Calendar.MONTH) + 1
        val gd = cal.get(Calendar.DAY_OF_MONTH)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val (jy, jm, jd) = gregorianToJalali(gy, gm, gd)
        return JalaliDate(jy, jm, jd, hour, minute)
    }

    fun formatFullPersian(timestampMillis: Long): String {
        val j = fromTimestamp(timestampMillis)
        val monthName = PERSIAN_MONTHS.getOrElse(j.month - 1) { "" }
        val datePart = "${PersianTextUtils.toPersianDigits(j.day)} $monthName ${PersianTextUtils.toPersianDigits(j.year)}"
        val hh = j.hour.toString().padStart(2, '0')
        val mm = j.minute.toString().padStart(2, '0')
        return "$datePart • ${PersianTextUtils.toPersianDigits("$hh:$mm")}"
    }

    fun formatShortPersian(timestampMillis: Long): String {
        val j = fromTimestamp(timestampMillis)
        val mm = j.month.toString().padStart(2, '0')
        val dd = j.day.toString().padStart(2, '0')
        return PersianTextUtils.toPersianDigits("${j.year}/$mm/$dd")
    }

    fun currentAcademicYear(): String {
        val now = fromTimestamp(System.currentTimeMillis())
        val startYear = if (now.month >= 7) now.year else now.year - 1
        val endYear = startYear + 1
        return PersianTextUtils.toPersianDigits("$startYear-$endYear")
    }

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return Triple(jy, jm, jd)
    }
}
