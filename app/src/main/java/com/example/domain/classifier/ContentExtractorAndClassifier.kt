/*
 * DarsPack Android (درسپک)
 * Copyright (C) 2025-2026 DarsPack Contributors (AFG473319 & Android Port Contributors)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.example.domain.classifier

import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Xml
import com.example.data.local.entity.CourseEntity
import com.example.domain.model.ContentType
import com.example.domain.model.FileFormatCategory
import com.example.domain.util.PersianTextUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.nio.charset.Charset
import java.util.zip.Inflater
import java.util.zip.ZipInputStream

data class ContentAnalysisResult(
    val extractedText: String,
    val suggestedCourseName: String?,
    val suggestedChapterTitle: String?,
    val suggestedContentType: ContentType?,
    val confidence: Float
)

object ContentExtractorAndClassifier {

    private data class SubjectRule(
        val courseName: String,
        val keywords: List<String>
    )

    private val SUBJECT_RULES = listOf(
        SubjectRule("ریاضی", listOf("ریاضی", "معادله", "انتگرال", "مشتق", "تابع", "ماتریس", "جبر", "هندسه", "حسابان", "مثلثات", "math", "calculus", "algebra")),
        SubjectRule("فیزیک", listOf("فیزیک", "نیرو", "شتاب", "الکتریسیته", "مغناطیس", "نور", "گرما", "سینماتیک", "دینامیک", "ترمودینامیک", "physics")),
        SubjectRule("شیمی", listOf("شیمی", "مولکول", "اتم", "واکنش", "اسید", "باز", "جدول تناوبی", "محلول", "استوکیومتری", "chemistry")),
        SubjectRule("زیست‌شناسی", listOf("زیست", "سلول", "ژنتیک", "آنزیم", "فتوسنتز", "تنفس", "گیاه", "جانور", "تنظیم", "biology")),
        SubjectRule("ادبیات فارسی", listOf("ادبیات", "فارسی", "آرایه", "قافیه", "غزل", "شعر", "نگارش", "دستور زبان", "املا", "انشا")),
        SubjectRule("عربی", listOf("عربی", "ترجمه", "فعل", "فاعل", "مفعول", "مبتدا", "خبر", "اعراب", "صرف", "نحو")),
        SubjectRule("زبان انگلیسی", listOf("english", "grammar", "vocabulary", "reading", "انگلیسی", "زبان", "گرامر", "لغت")),
        SubjectRule("دین و زندگی", listOf("دینی", "دین و زندگی", "قرآن", "پیام", "احکام", "توحید", "معاد", "نبوت")),
        SubjectRule("علوم تجربی", listOf("علوم", "علوم تجربی", "زمین‌شناسی", "زمین شناسی", "نجوم")),
        SubjectRule("تاریخ و جغرافیا", listOf("تاریخ", "جغرافیا", "تمدن", "سلسله", "اقلیم", "نقشه", "مطالعات اجتماعی")),
        SubjectRule("کامپیوتر", listOf("برنامه‌نویسی", "الگوریتم", "پایگاه داده", "شبکه", "کامپیوتر", "پایتون", "جاوا", "کاتلین", "python", "kotlin", "sql"))
    )

    private val CONTENT_TYPE_RULES: List<Pair<ContentType, List<String>>> = listOf(
        ContentType.ANSWER_KEY to listOf("پاسخ‌نامه", "پاسخنامه", "پاسخ", "کلید", "حل تمرین", "حل المسائل", "گام به گام", "answer", "solution", "key"),
        ContentType.SAMPLE_QUESTION to listOf("نمونه سؤال", "نمونه سوال", "سوالات", "سؤالات", "پرسش", "نوبت اول", "نوبت دوم", "دی ماه", "خرداد", "questions"),
        ContentType.EXAM to listOf("آزمون", "امتحان", "تست", "کنکور", "شبیه‌ساز", "کوییز", "exam", "quiz", "test"),
        ContentType.WORKSHEET to listOf("کاربرگ", "تمرین", "تکلیف", "فعالیت", "پروژه", "worksheet", "homework", "exercise"),
        ContentType.BOOK to listOf("کتاب", "کتاب درسی", "فصلنامه", "مرجع", "textbook", "book"),
        ContentType.HANDOUT to listOf("جزوه", "خلاصه", "نکات", "درسنامه", "یادداشت", "اسلاید", "note", "handout", "summary", "lecture")
    )

    private val CHAPTER_REGEX = Regex("(?:فصل|درس|بخش|chapter|unit)[\\s_-]*([0-9۰-۹]+|اول|دوم|سوم|چهارم|پنجم|ششم|هفتم|هشتم|نهم|دهم)", RegexOption.IGNORE_CASE)

    suspend fun extractAndSuggest(
        file: File,
        originalFileName: String,
        category: FileFormatCategory,
        existingCourses: List<CourseEntity>
    ): ContentAnalysisResult = withContext(Dispatchers.IO) {
        val extracted = when (category) {
            FileFormatCategory.TEXT -> readPlainText(file, maxChars = 40_000)
            FileFormatCategory.WORD -> extractDocxText(file, maxChars = 40_000)
            FileFormatCategory.PDF -> extractPdfTextAndMetadata(file)
            FileFormatCategory.IMAGE -> extractImageOcrMetadata(file, originalFileName)
            FileFormatCategory.OTHER -> ""
        }
        suggestFromText(originalFileName, extracted, existingCourses)
    }

    fun suggestFromText(
        originalFileName: String,
        extractedText: String,
        existingCourses: List<CourseEntity>
    ): ContentAnalysisResult {
        val cleanFileName = originalFileName.replace('_', ' ').replace('-', ' ')
        val normName = PersianTextUtils.normalize(cleanFileName)
        val normBody = PersianTextUtils.normalize(extractedText.take(8_000))
        val combined = "$normName $normBody".trim()

        var bestCourse: String? = null
        var courseScore = 0f

        // 1) Check user's existing courses first
        for (course in existingCourses) {
            val cNorm = PersianTextUtils.normalize(course.name)
            if (cNorm.length >= 2) {
                val inName = normName.contains(cNorm)
                val inBody = normBody.contains(cNorm)
                val score = when {
                    inName && inBody -> 0.94f
                    inName -> 0.85f
                    inBody -> 0.72f
                    else -> 0f
                }
                if (score > courseScore) {
                    courseScore = score
                    bestCourse = course.name
                }
            }
        }

        // 2) Fallback / reinforce with built-in Iranian curriculum rules
        if (courseScore < 0.85f) {
            for (rule in SUBJECT_RULES) {
                var hits = 0
                var nameHit = false
                for (kw in rule.keywords) {
                    val nkw = PersianTextUtils.normalize(kw)
                    if (normName.contains(nkw)) {
                        nameHit = true
                        hits += 2
                    } else if (normBody.contains(nkw)) {
                        hits++
                    }
                }
                if (hits > 0) {
                    val ruleScore = (0.48f + (hits * 0.11f) + if (nameHit) 0.16f else 0f).coerceAtMost(0.95f)
                    if (ruleScore > courseScore) {
                        courseScore = ruleScore
                        bestCourse = rule.courseName
                    }
                }
            }
        }

        // 3) Detect ContentType
        var bestType: ContentType? = null
        var typeScore = 0f
        for ((type, keywords) in CONTENT_TYPE_RULES) {
            var hits = 0
            var nameHit = false
            for (kw in keywords) {
                val nkw = PersianTextUtils.normalize(kw)
                if (normName.contains(nkw)) {
                    nameHit = true
                    hits += 2
                } else if (normBody.contains(nkw)) {
                    hits++
                }
            }
            if (hits > 0) {
                val score = (0.50f + (hits * 0.12f) + if (nameHit) 0.15f else 0f).coerceAtMost(0.95f)
                if (score > typeScore) {
                    typeScore = score
                    bestType = type
                }
            }
        }

        // 4) Detect Chapter title
        val chapterMatch = CHAPTER_REGEX.find(originalFileName) ?: CHAPTER_REGEX.find(extractedText.take(3000))
        val suggestedChapter = chapterMatch?.value?.trim()?.let { raw ->
            PersianTextUtils.toPersianDigits(raw.replace(Regex("[\\s_-]+"), " "))
        }

        val overallConfidence = listOfNotNull(
            courseScore.takeIf { it > 0f },
            typeScore.takeIf { it > 0f },
            if (suggestedChapter != null) 0.78f else null
        ).let { scores ->
            if (scores.isEmpty()) 0f else scores.average().toFloat().coerceIn(0f, 0.96f)
        }

        return ContentAnalysisResult(
            extractedText = extractedText,
            suggestedCourseName = bestCourse,
            suggestedChapterTitle = suggestedChapter,
            suggestedContentType = bestType,
            confidence = overallConfidence
        )
    }

    fun readPlainText(file: File, maxChars: Int = 120_000): String {
        if (!file.exists()) return ""
        return runCatching {
            val bytes = FileInputStream(file).use { input ->
                val buf = ByteArray(minOf(file.length(), (maxChars * 4L)).toInt().coerceAtLeast(1))
                val read = input.read(buf)
                if (read > 0) buf.copyOf(read) else ByteArray(0)
            }
            val utf8 = String(bytes, Charsets.UTF_8)
            val result = if (utf8.contains('\uFFFD')) {
                // Fallback to Windows-1256 for legacy Persian text files
                runCatching { String(bytes, Charset.forName("windows-1256")) }.getOrDefault(utf8)
            } else {
                utf8
            }
            result.take(maxChars)
        }.getOrDefault("")
    }

    fun extractDocxText(file: File, maxChars: Int = 80_000): String {
        if (!file.exists()) return ""
        return runCatching {
            val sb = StringBuilder()
            ZipInputStream(FileInputStream(file)).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml") {
                        val parser = Xml.newPullParser()
                        parser.setInput(zip, "UTF-8")
                        var eventType = parser.eventType
                        while (eventType != XmlPullParser.END_DOCUMENT && sb.length < maxChars) {
                            when (eventType) {
                                XmlPullParser.START_TAG -> {
                                    if (parser.name == "t") {
                                        sb.append(parser.nextText())
                                    } else if (parser.name == "tab") {
                                        sb.append(' ')
                                    }
                                }
                                XmlPullParser.END_TAG -> {
                                    if (parser.name == "p" && sb.isNotEmpty() && sb.last() != '\n') {
                                        sb.append('\n')
                                    }
                                }
                            }
                            eventType = parser.next()
                        }
                        break
                    }
                    entry = zip.nextEntry
                }
            }
            sb.toString().trim().take(maxChars)
        }.getOrDefault("")
    }

    fun extractPdfTextAndMetadata(file: File): String {
        if (!file.exists()) return ""
        return runCatching {
            val pageCount = runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { it.pageCount }
                }
            }.getOrDefault(0)

            val rawBytes = FileInputStream(file).use { input ->
                val limit = minOf(file.length(), 2L * 1024 * 1024).toInt().coerceAtLeast(1)
                val buf = ByteArray(limit)
                val read = input.read(buf)
                if (read > 0) buf.copyOf(read) else ByteArray(0)
            }
            val latin = String(rawBytes, Charsets.ISO_8859_1)
            val collected = StringBuilder()

            // Extract PDF /Title /Subject /Keywords metadata strings
            val metaRegex = Regex("/(Title|Subject|Keywords|Author)\\s*\\(([^)]{1,300})\\)")
            metaRegex.findAll(latin).forEach { match ->
                val decoded = decodePdfString(match.groupValues[2])
                if (decoded.isNotBlank()) {
                    collected.append(decoded).append('\n')
                }
            }

            // Decompress FlateDecode streams and extract ASCII/UTF-16BE text operators (Tj / TJ)
            var searchIdx = 0
            var streamsProcessed = 0
            while (streamsProcessed < 24 && collected.length < 30_000) {
                val streamStart = latin.indexOf("stream", searchIdx)
                if (streamStart < 0) break
                val dataStart = when {
                    latin.startsWith("stream\r\n", streamStart) -> streamStart + 8
                    latin.startsWith("stream\n", streamStart) -> streamStart + 7
                    else -> {
                        searchIdx = streamStart + 6
                        continue
                    }
                }
                val streamEnd = latin.indexOf("endstream", dataStart)
                if (streamEnd < 0) break
                val chunk = rawBytes.copyOfRange(dataStart, streamEnd)
                val content = tryInflate(chunk) ?: String(chunk, Charsets.ISO_8859_1)
                extractTextOperators(content, collected)
                searchIdx = streamEnd + 9
                streamsProcessed++
            }

            val text = collected.toString().trim()
            if (text.isBlank() && pageCount > 0) {
                "فایل PDF با ${PersianTextUtils.toPersianDigits(pageCount)} صفحه (بدون لایه متن قابل استخراج)"
            } else {
                text.take(40_000)
            }
        }.getOrDefault("")
    }

    private fun extractImageOcrMetadata(file: File, originalFileName: String): String {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        val dims = if (opts.outWidth > 0 && opts.outHeight > 0) {
            "تصویر ${PersianTextUtils.toPersianDigits(opts.outWidth)}×${PersianTextUtils.toPersianDigits(opts.outHeight)}"
        } else {
            "تصویر"
        }
        return "$dims • $originalFileName"
    }

    private fun tryInflate(data: ByteArray): String? {
        return runCatching {
            val inflater = Inflater()
            inflater.setInput(data)
            val out = ByteArrayOutputStream()
            val buf = ByteArray(4096)
            var loops = 0
            while (!inflater.finished() && loops < 128) {
                val count = inflater.inflate(buf)
                if (count <= 0) break
                out.write(buf, 0, count)
                loops++
            }
            inflater.end()
            out.toString("ISO-8859-1")
        }.getOrNull()
    }

    private fun extractTextOperators(streamText: String, out: StringBuilder) {
        val tjRegex = Regex("\\(([^()\\\\]{1,200})\\)\\s*Tj")
        tjRegex.findAll(streamText).forEach { m ->
            val decoded = decodePdfString(m.groupValues[1])
            if (decoded.any { it.isLetterOrDigit() }) {
                out.append(decoded).append(' ')
            }
        }
    }

    private fun decodePdfString(raw: String): String {
        if (raw.startsWith("\u00FE\u00FF")) {
            val bytes = raw.drop(2).toByteArray(Charsets.ISO_8859_1)
            return runCatching { String(bytes, Charsets.UTF_16BE) }.getOrDefault(raw)
        }
        return raw.replace("\\n", " ").replace("\\r", " ").trim()
    }
}
