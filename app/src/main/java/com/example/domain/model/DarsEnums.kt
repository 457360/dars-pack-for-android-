/*
 * DarsPack Android (درسپک)
 * Copyright (C) 2025-2026 DarsPack Contributors (AFG473319 & Android Port Contributors)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.example.domain.model

enum class ContentType(val labelFa: String, val desktopKey: String) {
    HANDOUT("جزوه", "handout"),
    SAMPLE_QUESTION("نمونه سؤال", "sample_question"),
    WORKSHEET("کاربرگ", "worksheet"),
    BOOK("کتاب", "book"),
    EXAM("آزمون", "exam"),
    ANSWER_KEY("پاسخ‌نامه", "answer_key"),
    OTHER("سایر", "other");

    companion object {
        fun fromAny(value: String?): ContentType {
            if (value.isNullOrBlank()) return OTHER
            val clean = value.trim().lowercase()
            return entries.firstOrNull {
                it.name.lowercase() == clean ||
                    it.desktopKey == clean ||
                    it.labelFa == value.trim()
            } ?: when {
                "جزوه" in clean || "note" in clean -> HANDOUT
                "نمونه" in clean || "سوال" in clean || "سؤال" in clean -> SAMPLE_QUESTION
                "کاربرگ" in clean || "worksheet" in clean -> WORKSHEET
                "کتاب" in clean || "book" in clean -> BOOK
                "آزمون" in clean || "امتحان" in clean || "exam" in clean -> EXAM
                "پاسخ" in clean || "کلید" in clean || "answer" in clean -> ANSWER_KEY
                else -> OTHER
            }
        }
    }
}

enum class FileFormatCategory(val labelFa: String) {
    PDF("PDF"),
    IMAGE("تصویر"),
    WORD("Word"),
    TEXT("متنی"),
    OTHER("سایر");

    companion object {
        fun fromExtensionAndMime(extension: String, mimeType: String): FileFormatCategory {
            val ext = extension.lowercase().trimStart('.')
            val mime = mimeType.lowercase()
            return when {
                ext == "pdf" || mime == "application/pdf" -> PDF
                ext in setOf("jpg", "jpeg", "png", "webp", "bmp", "gif", "heic") || mime.startsWith("image/") -> IMAGE
                ext in setOf("doc", "docx", "rtf", "odt") ||
                    mime.contains("wordprocessingml") ||
                    mime == "application/msword" -> WORD
                ext in setOf("txt", "md", "csv", "json", "log") || mime.startsWith("text/") -> TEXT
                else -> OTHER
            }
        }
    }
}

enum class ThemeMode(val labelFa: String) {
    SYSTEM("مطابق سیستم"),
    LIGHT("روشن"),
    DARK("تاریک")
}
