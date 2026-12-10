/*
 * DarsPack Android (درسپک)
 * Copyright (C) 2025-2026 DarsPack Contributors (AFG473319 & Android Port Contributors)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.ChapterEntity
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.StudyFileEntity
import com.example.data.preferences.UserSettings
import com.example.data.repository.DarsPackRepository
import com.example.data.repository.DuplicateAnalysisReport
import com.example.data.storage.IntegrityReport
import com.example.domain.model.ContentType
import com.example.domain.model.FileFormatCategory
import com.example.domain.model.ThemeMode
import com.example.domain.util.JalaliCalendarUtil
import com.example.domain.util.PersianTextUtils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class SearchFilterState(
    val query: String = "",
    val courseId: Long? = null,
    val chapterId: Long? = null,
    val contentType: ContentType? = null,
    val fileCategory: FileFormatCategory? = null,
    val onlyFavorites: Boolean = false
)

data class LibraryUiState(
    val courses: List<CourseEntity> = emptyList(),
    val chapters: List<ChapterEntity> = emptyList(),
    val activeFiles: List<StudyFileEntity> = emptyList(),
    val deletedFiles: List<StudyFileEntity> = emptyList(),
    val recentFiles: List<StudyFileEntity> = emptyList(),
    val popularCourses: List<CourseEntity> = emptyList(),
    val pendingSuggestions: List<StudyFileEntity> = emptyList(),
    val duplicateReport: DuplicateAnalysisReport = DuplicateAnalysisReport(emptyList(), emptyList()),
    val settings: UserSettings = UserSettings(),
    val totalSizeBytes: Long = 0L
)

class DarsPackViewModel(application: Application) : AndroidViewModel(application) {

    val repository = DarsPackRepository(application.applicationContext)

    val uiState: StateFlow<LibraryUiState> = combine(
        repository.coursesFlow,
        repository.chaptersFlow,
        repository.activeFilesFlow,
        repository.deletedFilesFlow,
        repository.duplicateReportFlow,
        repository.settingsFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val courses = values[0] as List<CourseEntity>
        @Suppress("UNCHECKED_CAST")
        val chapters = values[1] as List<ChapterEntity>
        @Suppress("UNCHECKED_CAST")
        val activeFiles = values[2] as List<StudyFileEntity>
        @Suppress("UNCHECKED_CAST")
        val deletedFiles = values[3] as List<StudyFileEntity>
        val duplicateReport = values[4] as DuplicateAnalysisReport
        val settings = values[5] as UserSettings

        val recent = activeFiles
            .sortedByDescending { maxOf(it.addedAt, it.lastOpenedAt ?: 0L) }
            .take(15)

        val fileCountByCourse = activeFiles.groupingBy { it.courseId }.eachCount()
        val popular = courses
            .sortedByDescending { (fileCountByCourse[it.id] ?: 0) * 3 + it.usageCount }
            .take(6)

        val pending = activeFiles.filter {
            !it.suggestionDismissed &&
                it.suggestionConfidence > 0f &&
                (it.suggestedCourseName != null || it.suggestedChapterTitle != null || it.suggestedContentType != null)
        }

        LibraryUiState(
            courses = courses,
            chapters = chapters,
            activeFiles = activeFiles,
            deletedFiles = deletedFiles,
            recentFiles = recent,
            popularCourses = popular,
            pendingSuggestions = pending,
            duplicateReport = duplicateReport,
            settings = settings,
            totalSizeBytes = activeFiles.sumOf { it.sizeBytes }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryUiState()
    )

    private val _searchFilter = MutableStateFlow(SearchFilterState())
    val searchFilter: StateFlow<SearchFilterState> = _searchFilter.asStateFlow()

    val filteredFiles: StateFlow<List<StudyFileEntity>> = combine(
        uiState,
        _searchFilter
    ) { state, filter ->
        state.activeFiles.filter { file ->
            val matchesQuery = PersianTextUtils.matchesQuery(file.normalizedSearchBlob, filter.query)
            val matchesCourse = filter.courseId == null || file.courseId == filter.courseId
            val matchesChapter = filter.chapterId == null || file.chapterId == filter.chapterId
            val matchesType = filter.contentType == null || file.contentType == filter.contentType
            val matchesFormat = filter.fileCategory == null || file.fileCategory == filter.fileCategory
            val matchesFav = !filter.onlyFavorites || file.isFavorite
            matchesQuery && matchesCourse && matchesChapter && matchesType && matchesFormat && matchesFav
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _selectedFileIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedFileIds: StateFlow<Set<Long>> = _selectedFileIds.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _integrityReport = MutableStateFlow<IntegrityReport?>(null)
    val integrityReport: StateFlow<IntegrityReport?> = _integrityReport.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage = _snackbarMessage.asSharedFlow()

    fun updateSearchQuery(query: String) {
        _searchFilter.value = _searchFilter.value.copy(query = query)
    }

    fun updateFilterCourse(courseId: Long?) {
        _searchFilter.value = _searchFilter.value.copy(courseId = courseId, chapterId = null)
    }

    fun updateFilterChapter(chapterId: Long?) {
        _searchFilter.value = _searchFilter.value.copy(chapterId = chapterId)
    }

    fun updateFilterContentType(type: ContentType?) {
        _searchFilter.value = _searchFilter.value.copy(contentType = type)
    }

    fun updateFilterCategory(category: FileFormatCategory?) {
        _searchFilter.value = _searchFilter.value.copy(fileCategory = category)
    }

    fun toggleFavoritesFilter() {
        _searchFilter.value = _searchFilter.value.copy(onlyFavorites = !_searchFilter.value.onlyFavorites)
    }

    fun clearFilters() {
        _searchFilter.value = SearchFilterState()
    }

    fun toggleFileSelection(fileId: Long) {
        val current = _selectedFileIds.value
        _selectedFileIds.value = if (fileId in current) current - fileId else current + fileId
    }

    fun selectAllFiltered(files: List<StudyFileEntity>) {
        _selectedFileIds.value = files.map { it.id }.toSet()
    }

    fun clearSelection() {
        _selectedFileIds.value = emptySet()
    }

    fun importFiles(
        uris: List<Uri>,
        courseId: Long? = null,
        chapterId: Long? = null,
        contentType: ContentType = ContentType.OTHER,
        gradeLevel: String = "",
        academicYear: String = uiState.value.settings.defaultAcademicYear
    ) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            val summary = repository.importFiles(
                uris = uris,
                courseId = courseId,
                chapterId = chapterId,
                contentType = contentType,
                gradeLevel = gradeLevel,
                academicYear = academicYear,
                autoSuggest = uiState.value.settings.autoSuggestEnabled
            )
            _isBusy.value = false

            val msg = buildString {
                append("${PersianTextUtils.toPersianDigits(summary.importedCount)} فایل با موفقیت افزوده شد.")
                if (summary.exactDuplicateMatches.isNotEmpty()) {
                    append(" • هشدار: ${PersianTextUtils.toPersianDigits(summary.exactDuplicateMatches.size)} فایل با محتوای تکراری شناسایی شد (حذف خودکار انجام نشد).")
                }
                if (summary.nameCollisionMatches.isNotEmpty()) {
                    append(" • ${PersianTextUtils.toPersianDigits(summary.nameCollisionMatches.size)} فایل هم‌نام با محتوای متفاوت.")
                }
                if (summary.failedCount > 0) {
                    append(" • ${PersianTextUtils.toPersianDigits(summary.failedCount)} فایل خطا داشت.")
                }
            }
            _snackbarMessage.tryEmit(msg)
        }
    }

    fun createCourse(name: String, gradeLevel: String, academicYear: String, colorHex: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createOrGetCourse(name, gradeLevel, academicYear, colorHex)
            _snackbarMessage.tryEmit("درس «$name» ذخیره شد.")
        }
    }

    fun deleteCourse(course: CourseEntity) {
        viewModelScope.launch {
            repository.deleteCourse(course)
            if (_searchFilter.value.courseId == course.id) {
                _searchFilter.value = _searchFilter.value.copy(courseId = null, chapterId = null)
            }
            _snackbarMessage.tryEmit("درس «${course.name}» حذف شد.")
        }
    }

    fun createChapter(courseId: Long, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.createOrGetChapter(courseId, title)
            _snackbarMessage.tryEmit("فصل «$title» اضافه شد.")
        }
    }

    fun deleteChapter(chapter: ChapterEntity) {
        viewModelScope.launch {
            repository.deleteChapter(chapter)
            _snackbarMessage.tryEmit("فصل «${chapter.title}» حذف شد.")
        }
    }

    fun updateFileMetadata(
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
        viewModelScope.launch {
            repository.updateFileMetadata(
                fileId = fileId,
                displayName = displayName,
                courseId = courseId,
                chapterId = chapterId,
                contentType = contentType,
                gradeLevel = gradeLevel,
                academicYear = academicYear,
                notes = notes,
                tags = tags
            )
            _snackbarMessage.tryEmit("اطلاعات فایل ذخیره شد.")
        }
    }

    fun batchEditSelected(
        courseId: Long?,
        chapterId: Long?,
        contentType: ContentType?,
        gradeLevel: String?,
        academicYear: String?,
        appendTag: String?
    ) {
        val ids = _selectedFileIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.batchEditFiles(ids, courseId, chapterId, contentType, gradeLevel, academicYear, appendTag)
            _isBusy.value = false
            clearSelection()
            _snackbarMessage.tryEmit("ویرایش گروهی برای ${PersianTextUtils.toPersianDigits(ids.size)} فایل اعمال شد.")
        }
    }

    fun acceptSuggestion(fileId: Long) {
        viewModelScope.launch {
            repository.acceptSuggestion(fileId)
            _snackbarMessage.tryEmit("پیشنهاد دسته‌بندی تأیید و اعمال شد.")
        }
    }

    fun rejectSuggestion(fileId: Long) {
        viewModelScope.launch {
            repository.rejectSuggestion(fileId)
            _snackbarMessage.tryEmit("پیشنهاد رد شد.")
        }
    }

    fun toggleFavorite(fileId: Long) {
        viewModelScope.launch { repository.toggleFavorite(fileId) }
    }

    fun moveToTrash(ids: List<Long>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.moveToTrash(ids)
            clearSelection()
            _snackbarMessage.tryEmit("${PersianTextUtils.toPersianDigits(ids.size)} فایل به سطل زباله منتقل شد.")
        }
    }

    fun restoreFromTrash(ids: List<Long>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.restoreFromTrash(ids)
            _snackbarMessage.tryEmit("${PersianTextUtils.toPersianDigits(ids.size)} فایل بازیابی شد.")
        }
    }

    fun permanentlyDelete(ids: List<Long>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.permanentlyDelete(ids)
            _snackbarMessage.tryEmit("${PersianTextUtils.toPersianDigits(ids.size)} فایل برای همیشه حذف شد.")
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrash()
            _snackbarMessage.tryEmit("سطل زباله خالی شد.")
        }
    }

    fun recordFileOpened(fileId: Long) {
        viewModelScope.launch { repository.recordFileOpened(fileId) }
    }

    fun resolveStoredFile(relativePath: String): File =
        repository.storageManager.resolveStoredFile(relativePath)

    fun createShareIntent(file: StudyFileEntity): Intent? {
        val uri = repository.storageManager.getShareUri(file.storedRelativePath) ?: return null
        return Intent(Intent.ACTION_SEND).apply {
            type = file.mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.displayName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun verifyLibraryIntegrity() {
        viewModelScope.launch {
            _isBusy.value = true
            val report = repository.verifyAllFilesIntegrity()
            _integrityReport.value = report
            _isBusy.value = false
            _snackbarMessage.tryEmit(
                "بررسی سلامت کامل شد: ${PersianTextUtils.toPersianDigits(report.validCount)} از ${PersianTextUtils.toPersianDigits(report.totalChecked)} فایل سالم است."
            )
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.exportBackupToUri(uri)
            _isBusy.value = false
            result.onSuccess {
                _snackbarMessage.tryEmit(
                    "نسخه پشتیبان ZIP با ${PersianTextUtils.toPersianDigits(it.exportedFilesCount)} فایل ذخیره شد."
                )
            }.onFailure {
                _snackbarMessage.tryEmit("خطا در تهیه پشتیبان: ${it.localizedMessage}")
            }
        }
    }

    fun shareBackupZip(onReady: (Intent) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.exportBackupToShareableFile()
            _isBusy.value = false
            result.onSuccess { (zipFile, exportInfo) ->
                val uri = repository.storageManager.getExportShareUri(zipFile)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "DarsPack Library Backup")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                _snackbarMessage.tryEmit(
                    "بسته انتقال (${PersianTextUtils.toPersianDigits(exportInfo.exportedFilesCount)} فایل) آماده ارسال است."
                )
                onReady(intent)
            }.onFailure {
                _snackbarMessage.tryEmit("خطا در آماده‌سازی فایل انتقال: ${it.localizedMessage}")
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.importBackupFromUri(uri)
            _isBusy.value = false
            result.onSuccess {
                val sourceLabel = if (it.usedManifest) "با Manifest سازگار دسکتاپ" else "از ساختار پوشه‌ای"
                _snackbarMessage.tryEmit(
                    "بازیابی ($sourceLabel): ${PersianTextUtils.toPersianDigits(it.importedFilesCount)} فایل و ${PersianTextUtils.toPersianDigits(it.coursesCreatedCount)} درس وارد شد."
                )
            }.onFailure {
                _snackbarMessage.tryEmit("خطا در بازیابی ZIP: ${it.localizedMessage}")
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setDefaultAcademicYear(year: String) {
        viewModelScope.launch {
            repository.setDefaultAcademicYear(year.ifBlank { JalaliCalendarUtil.currentAcademicYear() })
        }
    }

    fun setAutoSuggestEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoSuggestEnabled(enabled) }
    }
}
