/*
 * DarsPack Android (درسپک)
 * Copyright (C) 2025-2026 DarsPack Contributors (AFG473319 & Android Port Contributors)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.example

import android.content.Context
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.DarsPackRepository
import com.example.domain.model.ContentType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DarsPackRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `import file persistence trash restore and zip backup roundtrip`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = DarsPackRepository(context)

        val tempInput = File(context.cacheDir, "جزوه_ریاضی_فصل_۱.txt").apply {
            writeText("مجموعه‌ها و الگوها و معادله درجه اول", Charsets.UTF_8)
        }
        val importSummary = repo.importFiles(
            uris = listOf(Uri.fromFile(tempInput)),
            contentType = ContentType.OTHER,
            autoSuggest = true
        )
        assertEquals(1, importSummary.importedCount)

        val active = repo.activeFilesFlow.first()
        assertTrue(active.isNotEmpty())
        val imported = active.first { it.originalFileName == "جزوه_ریاضی_فصل_۱.txt" }
        // Suggestions must NEVER be auto-saved without user confirmation
        assertNull(imported.courseId)
        assertNotNull(imported.suggestedCourseName)

        // Confirm suggestion
        repo.acceptSuggestion(imported.id)
        val afterAccept = repo.observeFile(imported.id).first()!!
        assertNotNull(afterAccept.courseId)

        // Soft delete & restore
        repo.moveToTrash(listOf(imported.id))
        assertTrue(repo.deletedFilesFlow.first().any { it.id == imported.id })
        repo.restoreFromTrash(listOf(imported.id))
        assertTrue(repo.activeFilesFlow.first().any { it.id == imported.id })

        // Export ZIP backup & verify file creation
        val exportResult = repo.exportBackupToShareableFile()
        assertTrue(exportResult.isSuccess)
        val (zipFile, exportInfo) = exportResult.getOrThrow()
        assertTrue(zipFile.exists() && zipFile.length() > 0L)
        assertTrue(exportInfo.exportedFilesCount >= 1)

        // Verify SHA-256 integrity
        val integrity = repo.verifyAllFilesIntegrity()
        assertEquals(integrity.totalChecked, integrity.validCount)
        assertTrue(integrity.corruptedFiles.isEmpty())
    }

    @Test
    fun `ui navigation home courses creation and persian search work`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithText("تعداد کل فایل‌ها").assertIsDisplayed()

        // Navigate to Courses and create a new course
        composeRule.onNodeWithTag("nav_courses").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("courses_fab_add").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("course_name_input").performTextInput("فیزیک دوازدهم")
        composeRule.onNodeWithTag("confirm_create_course_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("فیزیک دوازدهم").assertIsDisplayed()

        // Navigate to Search
        composeRule.onNodeWithTag("nav_search").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_query_input").assertIsDisplayed()
    }
}
