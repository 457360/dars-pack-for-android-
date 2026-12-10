/*
 * DarsPack Android (درسپک)
 * Copyright (C) 2025-2026 DarsPack Contributors (AFG473319 & Android Port Contributors)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.backup.BackupExportResult
import com.example.data.backup.BackupImportResult
import com.example.data.backup.DarsPackBackupManager
import com.example.data.local.DarsPackDatabase
import com.example.data.local.entity.ChapterEntity
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.StudyFileEntity
import com.example.data.preferences.SettingsPreferences
import com.example.data.preferences.UserSettings
import com.example.data.storage.FileStorageManager
import com.example.data.storage.IntegrityReport
import com.example.domain.classifier.ContentExtractorAndClassifier
import com.example.domain.model.ContentType
import com.example.domain.model.ThemeMode
import com.example.domain.util.JalaliCalendarUtil
import com.example.domain.util.PersianTextUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.io.File

data class DuplicateGroup(
    val sha256: String,
    val files: List<StudyFileEntity>
)

data class NameCollisionGroup(
    val normalizedName: String,
    val files: List<StudyFileEntity>
)

data class DuplicateAnalysisReport(
    val exactDuplicates: List<DuplicateGroup>,
    val sameNameDifferentContent: List<NameCollisionGroup>
)

data class ImportBatchSummary(
    val importedCount: Int,
    val exactDuplicateMatches: List<String>,
    val nameCollisionMatches: List<String>,
    val failedCount: Int
)

class DarsPackRepository(context: Context) {

    private val db = DarsPackDatabase.getInstance(context)
    private val courseDao = db.courseDao()
    private val chapterDao = db.chapterDao()
    private val studyFileDao = db.studyFileDao()
    val storageManager = FileStorageManager(context)
    private val settingsPrefs = SettingsPreferences(context)
    private val backupManager = DarsPackBackupManager(
        context = context,
        courseDao = courseDao,
        chapterDao = chapterDao,
        studyFileDao = studyFileDao,
        storageManager = storageManager
    )

    val coursesFlow: Flow<List<CourseEntity>> = courseDao.observeAllCourses()
    val chaptersFlow: Flow<List<ChapterEntity>> = chapterDao.observeAllChapters()
    val activeFilesFlow: Flow<List<StudyFileEntity>> = studyFileDao.observeActiveFiles()
    val deletedFilesFlow: Flow<List<StudyFileEntity>> = studyFileDao.observeDeletedFiles()
    val settingsFlow: Flow<UserSettings> = settingsPrefs.settingsFlow

    val duplicateReportFlow: Flow<DuplicateAnalysisReport> = activeFilesFlow.combine(coursesFlow) { files, _ ->
        analyzeDuplicates(files)
    }

    fun observeFile(id: Long): Flow<StudyFileEntity?> = studyFileDao.observeFileById(id)

    suspend fun importFiles(
        uris: List<Uri>,
        courseId: Long? = null,
        chapterId: Long? = null,
        contentType: ContentType = ContentType.OTHER,
        gradeLevel: String = "",
        academicYear: String = JalaliCalendarUtil.currentAcademicYear(),
        autoSuggest: Boolean = true
    ): ImportBatchSummary {
        val existingActive = studyFileDao.getActiveFilesOnce()
        val existingCourses = courseDao.getAllCoursesOnce()
        val course = courseId?.let { courseDao.getById(it) }
        val chapter = chapterId?.let { id -> chapterDao.getAllChaptersOnce().firstOrNull { it.id == id } }

        var importedCount = 0
        var failedCount = 0
        val exactMatches = mutableListOf<String>()
        val nameCollisions = mutableListOf<String>()

        for (uri in uris) {
            val storedResult = storageManager.importFromUri(uri)
            if (storedResult.isFailure) {
                failedCount++
                continue
            }
            val info = storedResult.getOrThrow()

            // Duplicate & collision check (REPORT ONLY, never auto-delete!)
            val sameSha = existingActive.filter { it.sha256 == info.sha256 }
            if (sameSha.isNotEmpty()) {
                exactMatches += info.originalFileName
            } else {
                val normOrig = PersianTextUtils.normalize(info.originalFileName)
                val sameNameDiffContent = existingActive.filter {
                    PersianTextUtils.normalize(it.originalFileName) == normOrig && it.sha256 != info.sha256
                }
                if (sameNameDiffContent.isNotEmpty()) {
                    nameCollisions += info.originalFileName
                }
            }

            val analysis = if (autoSuggest) {
                ContentExtractorAndClassifier.extractAndSuggest(
                    file = info.absoluteFile,
                    originalFileName = info.originalFileName,
                    category = info.fileCategory,
                    existingCourses = existingCourses
                )
            } else null

            val extractedText = analysis?.extractedText ?: ""
            val blob = DarsPackBackupManager.buildSearchBlob(
                displayName = info.displayName,
                originalFileName = info.originalFileName,
                courseName = course?.name ?: "",
                chapterTitle = chapter?.title ?: "",
                contentType = contentType,
                gradeLevel = gradeLevel,
                academicYear = academicYear,
                notes = "",
                tags = "",
                extractedText = extractedText
            )

            studyFileDao.insert(
                StudyFileEntity(
                    uuid = info.uuid,
                    displayName = info.displayName,
                    originalFileName = info.originalFileName,
                    normalizedTitle = PersianTextUtils.normalize(info.displayName),
                    storedRelativePath = info.storedRelativePath,
                    mimeType = info.mimeType,
                    fileExtension = info.fileExtension,
                    fileCategory = info.fileCategory,
                    sizeBytes = info.sizeBytes,
                    sha256 = info.sha256,
                    courseId = courseId,
                    chapterId = chapterId,
                    contentType = contentType,
                    gradeLevel = gradeLevel,
                    academicYear = academicYear,
                    extractedText = extractedText,
                    normalizedSearchBlob = blob,
                    suggestedCourseName = if (courseId == null) analysis?.suggestedCourseName else null,
                    suggestedChapterTitle = if (chapterId == null) analysis?.suggestedChapterTitle else null,
                    suggestedContentType = if (contentType == ContentType.OTHER) analysis?.suggestedContentType else null,
                    suggestionConfidence = analysis?.confidence ?: 0f,
                    suggestionDismissed = false
                )
            )
            if (courseId != null) {
                courseDao.incrementUsage(courseId)
            }
            importedCount++
        }

        return ImportBatchSummary(
            importedCount = importedCount,
            exactDuplicateMatches = exactMatches,
            nameCollisionMatches = nameCollisions,
            failedCount = failedCount
        )
    }

    suspend fun updateFileMetadata(
        fileId: Long,
        displayName: String,
        courseId: Long?,
        chapterId: Long?,
        contentType: ContentType,
        gradeLevel: String,
        academicYear: String,
        notes: String,
        tags: String
    ) {
        val current = studyFileDao.getById(fileId) ?: return
        val course = courseId?.let { courseDao.getById(it) }
        val chapter = chapterId?.let { id -> chapterDao.getAllChaptersOnce().firstOrNull { it.id == id } }
        val cleanDisplay = displayName.trim().ifBlank { current.displayName }

        val updatedBlob = DarsPackBackupManager.buildSearchBlob(
            displayName = cleanDisplay,
            originalFileName = current.originalFileName,
            courseName = course?.name ?: "",
            chapterTitle = chapter?.title ?: "",
            contentType = contentType,
            gradeLevel = gradeLevel,
            academicYear = academicYear,
            notes = notes,
            tags = tags,
            extractedText = current.extractedText
        )

        studyFileDao.update(
            current.copy(
                displayName = cleanDisplay,
                normalizedTitle = PersianTextUtils.normalize(cleanDisplay),
                courseId = courseId,
                chapterId = chapterId,
                contentType = contentType,
                gradeLevel = gradeLevel,
                academicYear = academicYear,
                notes = notes,
                tags = tags,
                normalizedSearchBlob = updatedBlob
            )
        )
        if (courseId != null && courseId != current.courseId) {
            courseDao.incrementUsage(courseId)
        }
    }

    suspend fun batchEditFiles(
        fileIds: List<Long>,
        courseId: Long?,
        chapterId: Long?,
        contentType: ContentType?,
        gradeLevel: String?,
        academicYear: String?,
        appendTag: String?
    ) {
        val courses = courseDao.getAllCoursesOnce().associateBy { it.id }
        val chapters = chapterDao.getAllChaptersOnce().associateBy { it.id }

        for (id in fileIds) {
            val current = studyFileDao.getById(id) ?: continue
            val newCourseId = courseId ?: current.courseId
            val newChapterId = if (courseId != null) chapterId else (chapterId ?: current.chapterId)
            val newType = contentType ?: current.contentType
            val newGrade = gradeLevel?.takeIf { it.isNotBlank() } ?: current.gradeLevel
            val newYear = academicYear?.takeIf { it.isNotBlank() } ?: current.academicYear
            val newTags = if (!appendTag.isNullOrBlank()) {
                val existing = current.tags.split(',').map { it.trim() }.filter { it.isNotBlank() }
                (existing + appendTag.trim()).distinct().joinToString(", ")
            } else current.tags

            val blob = DarsPackBackupManager.buildSearchBlob(
                displayName = current.displayName,
                originalFileName = current.originalFileName,
                courseName = newCourseId?.let { courses[it]?.name } ?: "",
                chapterTitle = newChapterId?.let { chapters[it]?.title } ?: "",
                contentType = newType,
                gradeLevel = newGrade,
                academicYear = newYear,
                notes = current.notes,
                tags = newTags,
                extractedText = current.extractedText
            )

            studyFileDao.update(
                current.copy(
                    courseId = newCourseId,
                    chapterId = newChapterId,
                    contentType = newType,
                    gradeLevel = newGrade,
                    academicYear = newYear,
                    tags = newTags,
                    normalizedSearchBlob = blob
                )
            )
        }
    }

    suspend fun acceptSuggestion(fileId: Long) {
        val current = studyFileDao.getById(fileId) ?: return
        var targetCourseId = current.courseId
        if (targetCourseId == null && !current.suggestedCourseName.isNullOrBlank()) {
            targetCourseId = createOrGetCourse(
                name = current.suggestedCourseName,
                gradeLevel = current.gradeLevel,
                academicYear = current.academicYear
            ).id
        }

        var targetChapterId = current.chapterId
        if (targetChapterId == null && targetCourseId != null && !current.suggestedChapterTitle.isNullOrBlank()) {
            targetChapterId = createOrGetChapter(targetCourseId, current.suggestedChapterTitle).id
        }

        val targetType = if (current.contentType == ContentType.OTHER && current.suggestedContentType != null) {
            current.suggestedContentType
        } else {
            current.contentType
        }

        val courseName = targetCourseId?.let { courseDao.getById(it)?.name } ?: ""
        val chapterTitle = targetChapterId?.let { id -> chapterDao.getAllChaptersOnce().firstOrNull { it.id == id }?.title } ?: ""

        val blob = DarsPackBackupManager.buildSearchBlob(
            displayName = current.displayName,
            originalFileName = current.originalFileName,
            courseName = courseName,
            chapterTitle = chapterTitle,
            contentType = targetType,
            gradeLevel = current.gradeLevel,
            academicYear = current.academicYear,
            notes = current.notes,
            tags = current.tags,
            extractedText = current.extractedText
        )

        studyFileDao.update(
            current.copy(
                courseId = targetCourseId,
                chapterId = targetChapterId,
                contentType = targetType,
                suggestedCourseName = null,
                suggestedChapterTitle = null,
                suggestedContentType = null,
                suggestionConfidence = 0f,
                suggestionDismissed = true,
                normalizedSearchBlob = blob
            )
        )
        if (targetCourseId != null) {
            courseDao.incrementUsage(targetCourseId)
        }
    }

    suspend fun rejectSuggestion(fileId: Long) {
        val current = studyFileDao.getById(fileId) ?: return
        studyFileDao.update(
            current.copy(
                suggestedCourseName = null,
                suggestedChapterTitle = null,
                suggestedContentType = null,
                suggestionConfidence = 0f,
                suggestionDismissed = true
            )
        )
    }

    suspend fun recordFileOpened(fileId: Long) {
        val file = studyFileDao.getById(fileId) ?: return
        studyFileDao.recordOpen(fileId, System.currentTimeMillis())
        file.courseId?.let { courseDao.incrementUsage(it) }
    }

    suspend fun toggleFavorite(fileId: Long) {
        studyFileDao.toggleFavorite(fileId)
    }

    suspend fun moveToTrash(fileIds: List<Long>) {
        if (fileIds.isEmpty()) return
        studyFileDao.softDeleteByIds(fileIds, System.currentTimeMillis())
    }

    suspend fun restoreFromTrash(fileIds: List<Long>) {
        if (fileIds.isEmpty()) return
        studyFileDao.restoreByIds(fileIds)
    }

    suspend fun permanentlyDelete(fileIds: List<Long>) {
        if (fileIds.isEmpty()) return
        for (id in fileIds) {
            studyFileDao.getById(id)?.let { file ->
                storageManager.deletePhysicalFile(file.storedRelativePath)
            }
        }
        studyFileDao.hardDeleteByIds(fileIds)
    }

    suspend fun emptyTrash() {
        val deleted = studyFileDao.getAllFilesOnce().filter { it.isDeleted }
        for (file in deleted) {
            storageManager.deletePhysicalFile(file.storedRelativePath)
        }
        studyFileDao.emptyTrash()
    }

    suspend fun createOrGetCourse(
        name: String,
        gradeLevel: String,
        academicYear: String,
        colorHex: Long = 0xFF1E56A0L
    ): CourseEntity {
        val clean = name.trim()
        val norm = PersianTextUtils.normalize(clean)
        courseDao.findByNormalizedName(norm)?.let { return it }
        val id = courseDao.insert(
            CourseEntity(
                name = clean,
                normalizedName = norm,
                gradeLevel = gradeLevel.trim(),
                academicYear = academicYear.trim().ifBlank { JalaliCalendarUtil.currentAcademicYear() },
                colorHex = colorHex
            )
        )
        return courseDao.getById(id)!!
    }

    suspend fun deleteCourse(course: CourseEntity) {
        courseDao.delete(course)
    }

    suspend fun createOrGetChapter(courseId: Long, title: String): ChapterEntity {
        val clean = title.trim()
        val norm = PersianTextUtils.normalize(clean)
        chapterDao.findByCourseAndTitle(courseId, norm)?.let { return it }
        val existingCount = chapterDao.getAllChaptersOnce().count { it.courseId == courseId }
        val id = chapterDao.insert(
            ChapterEntity(
                courseId = courseId,
                title = clean,
                normalizedTitle = norm,
                orderIndex = existingCount
            )
        )
        return ChapterEntity(
            id = id,
            courseId = courseId,
            title = clean,
            normalizedTitle = norm,
            orderIndex = existingCount
        )
    }

    suspend fun deleteChapter(chapter: ChapterEntity) {
        chapterDao.delete(chapter)
    }

    suspend fun verifyAllFilesIntegrity(): IntegrityReport {
        val active = studyFileDao.getActiveFilesOnce()
        return storageManager.verifyIntegrity(active)
    }

    suspend fun exportBackupToUri(uri: Uri): Result<BackupExportResult> = backupManager.exportToUri(uri)

    suspend fun exportBackupToShareableFile(): Result<Pair<File, BackupExportResult>> = backupManager.exportToTempFile()

    suspend fun importBackupFromUri(uri: Uri): Result<BackupImportResult> = backupManager.importFromUri(uri)

    suspend fun setThemeMode(mode: ThemeMode) = settingsPrefs.setThemeMode(mode)

    suspend fun setDefaultAcademicYear(year: String) = settingsPrefs.setDefaultAcademicYear(year)

    suspend fun setAutoSuggestEnabled(enabled: Boolean) = settingsPrefs.setAutoSuggestEnabled(enabled)

    companion object {
        fun analyzeDuplicates(files: List<StudyFileEntity>): DuplicateAnalysisReport {
            val exact = files
                .groupBy { it.sha256 }
                .filter { (_, group) -> group.size > 1 }
                .map { (sha, group) -> DuplicateGroup(sha256 = sha, files = group) }

            val collisions = files
                .groupBy { PersianTextUtils.normalize(it.originalFileName) }
                .filter { (_, group) ->
                    group.size > 1 && group.map { it.sha256 }.distinct().size > 1
                }
                .map { (name, group) -> NameCollisionGroup(normalizedName = name, files = group) }

            return DuplicateAnalysisReport(
                exactDuplicates = exact,
                sameNameDifferentContent = collisions
            )
        }
    }
}
