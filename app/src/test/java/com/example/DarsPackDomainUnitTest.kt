/*
 * DarsPack Android (درسپک)
 * Copyright (C) 2025-2026 DarsPack Contributors (AFG473319 & Android Port Contributors)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.example

import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.StudyFileEntity
import com.example.data.repository.DarsPackRepository
import com.example.domain.classifier.ContentExtractorAndClassifier
import com.example.domain.model.ContentType
import com.example.domain.model.FileFormatCategory
import com.example.domain.util.JalaliCalendarUtil
import com.example.domain.util.PersianTextUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DarsPackDomainUnitTest {

    @Test
    fun `persian normalization unifies ye kaf digits and zwnj`() {
        val blob = PersianTextUtils.normalize("جزوه فيزيك فصل ۱ - نمونه‌سؤال كلاس")
        assertTrue(PersianTextUtils.matchesQuery(blob, "فیزیک"))
        assertTrue(PersianTextUtils.matchesQuery(blob, "فصل 1"))
        assertTrue(PersianTextUtils.matchesQuery(blob, "نمونه سوال"))
        assertTrue(PersianTextUtils.matchesQuery(blob, "نمونه‌سؤال"))
        assertTrue(PersianTextUtils.matchesQuery(blob, "کلاس"))
        assertFalse(PersianTextUtils.matchesQuery(blob, "شیمی"))
    }

    @Test
    fun `jalali conversion maps 2026-03-21 to 1405-01-01`() {
        val (jy, jm, jd) = JalaliCalendarUtil.gregorianToJalali(2026, 3, 21)
        assertEquals(1405, jy)
        assertEquals(1, jm)
        assertEquals(1, jd)
    }

    @Test
    fun `duplicate analyzer reports exact sha256 duplicates and name collisions without deleting`() {
        val f1 = StudyFileEntity(
            id = 1,
            displayName = "جزوه ۱",
            originalFileName = "note.pdf",
            normalizedTitle = "جزوه 1",
            storedRelativePath = "a.pdf",
            mimeType = "application/pdf",
            fileExtension = "pdf",
            fileCategory = FileFormatCategory.PDF,
            sizeBytes = 100,
            sha256 = "abc123"
        )
        val f2 = f1.copy(id = 2, displayName = "کپی جزوه ۱", originalFileName = "copy.pdf")
        val f3 = f1.copy(id = 3, displayName = "نسخه جدید", originalFileName = "note.pdf", sha256 = "def456")

        val report = DarsPackRepository.analyzeDuplicates(listOf(f1, f2, f3))
        assertEquals(1, report.exactDuplicates.size)
        assertEquals(2, report.exactDuplicates.first().files.size)
        assertEquals(1, report.sameNameDifferentContent.size)
        assertEquals(2, report.sameNameDifferentContent.first().files.size)
    }

    @Test
    fun `classifier suggests course chapter and content type with confidence`() {
        val courses = listOf(
            CourseEntity(id = 1, name = "ریاضی", normalizedName = "ریاضی")
        )
        val result = ContentExtractorAndClassifier.suggestFromText(
            originalFileName = "نمونه_سوال_ریاضی_فصل_۲.pdf",
            extractedText = "معادله درجه دوم و تابع و مشتق",
            existingCourses = courses
        )
        assertEquals("ریاضی", result.suggestedCourseName)
        assertEquals(ContentType.SAMPLE_QUESTION, result.suggestedContentType)
        assertEquals("فصل ۲", result.suggestedChapterTitle)
        assertTrue(result.confidence > 0.6f)
    }
}
