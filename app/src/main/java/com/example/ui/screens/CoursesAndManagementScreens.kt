/*
 * DarsPack Android (درسپک)
 * Copyright (C) 2025-2026 DarsPack Contributors (AFG473319 & Android Port Contributors)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.ChapterEntity
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.StudyFileEntity
import com.example.data.storage.IntegrityReport
import com.example.domain.model.ContentType
import com.example.domain.model.FileFormatCategory
import com.example.domain.model.ThemeMode
import com.example.domain.util.JalaliCalendarUtil
import com.example.domain.util.PersianTextUtils
import com.example.ui.components.CreateChapterDialog
import com.example.ui.components.CreateCourseDialog
import com.example.ui.components.StudyFileCard
import com.example.ui.viewmodel.LibraryUiState
import java.io.File

@Composable
fun CoursesScreen(
    state: LibraryUiState,
    onCreateCourse: (name: String, grade: String, year: String, colorHex: Long) -> Unit,
    onDeleteCourse: (CourseEntity) -> Unit,
    onCreateChapter: (courseId: Long, title: String) -> Unit,
    onDeleteChapter: (ChapterEntity) -> Unit,
    onOpenCourseFiles: (Long) -> Unit,
    onOpenChapterFiles: (Long, Long) -> Unit
) {
    var showCreateCourse by remember { mutableStateOf(false) }
    var chapterTargetCourse by remember { mutableStateOf<CourseEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateCourse = true },
                modifier = Modifier.testTag("courses_fab_add")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "ایجاد درس جدید")
            }
        }
    ) { innerPadding ->
        if (state.courses.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.Book, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("هنوز درسی ایجاد نشده است", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = { showCreateCourse = true }) {
                        Text("ایجاد اولین درس")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("courses_screen"),
                contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 90.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.courses, key = { it.id }) { course ->
                    val courseFiles = state.activeFiles.filter { it.courseId == course.id }
                    val courseChapters = state.chapters.filter { it.courseId == course.id }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(8.dp)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(course.colorHex))
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onOpenCourseFiles(course.id) }
                                ) {
                                    Text(course.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = listOfNotNull(
                                            course.gradeLevel.takeIf { it.isNotBlank() },
                                            course.academicYear.takeIf { it.isNotBlank() },
                                            "${PersianTextUtils.toPersianDigits(courseFiles.size)} فایل"
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { chapterTargetCourse = course }) {
                                    Text("+ فصل")
                                }
                                IconButton(onClick = { onDeleteCourse(course) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف درس", tint = MaterialTheme.colorScheme.error)
                                }
                            }

                            if (courseChapters.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    courseChapters.forEach { chapter ->
                                        val chCount = courseFiles.count { it.chapterId == chapter.id }
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(MaterialTheme.shapes.small)
                                                .clickable { onOpenChapterFiles(course.id, chapter.id) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "${chapter.title} (${PersianTextUtils.toPersianDigits(chCount)})",
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                                IconButton(
                                                    onClick = { onDeleteChapter(chapter) },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Filled.DeleteOutline,
                                                        contentDescription = "حذف فصل",
                                                        modifier = Modifier.size(16.dp),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateCourse) {
        CreateCourseDialog(
            defaultAcademicYear = state.settings.defaultAcademicYear,
            onDismiss = { showCreateCourse = false },
            onCreate = onCreateCourse
        )
    }
    chapterTargetCourse?.let { target ->
        CreateChapterDialog(
            courseName = target.name,
            onDismiss = { chapterTargetCourse = null },
            onCreate = { title -> onCreateChapter(target.id, title) }
        )
    }
}

@Composable
fun RecentScreen(
    state: LibraryUiState,
    resolveFile: (String) -> File,
    onOpenFile: (StudyFileEntity) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onEditFile: (StudyFileEntity) -> Unit,
    onDeleteFile: (Long) -> Unit
) {
    val courseMap = state.courses.associateBy { it.id }
    val chapterMap = state.chapters.associateBy { it.id }

    if (state.recentFiles.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("هنوز فایلی اضافه یا باز نشده است.", style = MaterialTheme.typography.titleMedium)
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("recent_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.recentFiles, key = { it.id }) { file ->
                StudyFileCard(
                    file = file,
                    courseName = file.courseId?.let { courseMap[it]?.name },
                    chapterTitle = file.chapterId?.let { chapterMap[it]?.title },
                    thumbnailFile = resolveFile(file.storedRelativePath),
                    selectionMode = false,
                    isSelected = false,
                    onClick = { onOpenFile(file) },
                    onLongClick = {},
                    onToggleFavorite = { onToggleFavorite(file.id) },
                    onEdit = { onEditFile(file) },
                    onDelete = { onDeleteFile(file.id) }
                )
            }
        }
    }
}

@Composable
fun TrashScreen(
    deletedFiles: List<StudyFileEntity>,
    onRestore: (List<Long>) -> Unit,
    onPermanentDelete: (List<Long>) -> Unit,
    onEmptyTrash: () -> Unit
) {
    var confirmEmpty by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("trash_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (deletedFiles.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${PersianTextUtils.toPersianDigits(deletedFiles.size)} فایل در سطل زباله",
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedButton(
                    onClick = { confirmEmpty = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("خالی کردن سطل زباله")
                }
            }
        }

        if (deletedFiles.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("سطل زباله خالی است", style = MaterialTheme.typography.titleMedium)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(deletedFiles, key = { it.id }) { file ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(file.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "حذف شده در ${file.deletedAt?.let { JalaliCalendarUtil.formatShortPersian(it) } ?: "—"} • ${PersianTextUtils.formatFileSizePersian(file.sizeBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onRestore(listOf(file.id)) }) {
                                Icon(Icons.Filled.RestoreFromTrash, contentDescription = "بازیابی", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { onPermanentDelete(listOf(file.id)) }) {
                                Icon(Icons.Filled.DeleteForever, contentDescription = "حذف دائمی", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            title = { Text("خالی کردن سطل زباله") },
            text = { Text("تمام فایل‌های داخل سطل زباله برای همیشه حذف می‌شوند و قابل بازیابی نخواهند بود.") },
            confirmButton = {
                Button(
                    onClick = {
                        onEmptyTrash()
                        confirmEmpty = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف دائمی همه")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmEmpty = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
fun StatsScreen(
    state: LibraryUiState,
    integrityReport: IntegrityReport?,
    onRunIntegrityCheck: () -> Unit,
    onOpenFile: (StudyFileEntity) -> Unit,
    onMoveToTrash: (Long) -> Unit
) {
    val total = state.activeFiles.size.coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("stats_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Overview Card
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("آمار کلی کتابخانه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("کل فایل‌های فعال: ${PersianTextUtils.toPersianDigits(state.activeFiles.size)}")
                Text("تعداد درس‌ها: ${PersianTextUtils.toPersianDigits(state.courses.size)} • فصل‌ها: ${PersianTextUtils.toPersianDigits(state.chapters.size)}")
                Text("فضای اشغال‌شده: ${PersianTextUtils.formatFileSizePersian(state.totalSizeBytes)}")
            }
        }

        // Breakdown by ContentType
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("تفکیک بر اساس نوع محتوا", style = MaterialTheme.typography.titleMedium)
                ContentType.entries.forEach { type ->
                    val count = state.activeFiles.count { it.contentType == type }
                    val ratio = count.toFloat() / total.toFloat()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(type.labelFa, style = MaterialTheme.typography.bodyMedium)
                            Text(PersianTextUtils.toPersianDigits(count), style = MaterialTheme.typography.labelMedium)
                        }
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }

        // Breakdown by Format
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("تفکیک بر اساس فرمت فایل", style = MaterialTheme.typography.titleMedium)
                FileFormatCategory.entries.forEach { fmt ->
                    val count = state.activeFiles.count { it.fileCategory == fmt }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(fmt.labelFa, style = MaterialTheme.typography.bodyMedium)
                        Text("${PersianTextUtils.toPersianDigits(count)} فایل", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Integrity Check via SHA-256
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("بررسی سلامت فایل‌ها با SHA-256", style = MaterialTheme.typography.titleMedium)
                }
                Button(onClick = onRunIntegrityCheck, modifier = Modifier.fillMaxWidth()) {
                    Text("شروع بررسی سلامت کتابخانه")
                }
                integrityReport?.let { report ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = if (report.corruptedFiles.isEmpty() && report.missingFiles.isEmpty()) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                            contentDescription = null,
                            tint = if (report.corruptedFiles.isEmpty() && report.missingFiles.isEmpty()) Color(0xFF15803D) else MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "سالم: ${PersianTextUtils.toPersianDigits(report.validCount)} • آسیب‌دیده: ${PersianTextUtils.toPersianDigits(report.corruptedFiles.size)} • مفقود: ${PersianTextUtils.toPersianDigits(report.missingFiles.size)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        // Duplicate & Collision Report (Report-Only, never auto-deleted)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("مدیریت فایل‌های تکراری (SHA-256)", style = MaterialTheme.typography.titleMedium)
                Text(
                    "فایل‌های تکراری فقط گزارش می‌شوند و هرگز بدون اجازه شما حذف نمی‌شوند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (state.duplicateReport.exactDuplicates.isEmpty() && state.duplicateReport.sameNameDifferentContent.isEmpty()) {
                    Text("هیچ فایل تکراری یا هم‌نامی یافت نشد.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    state.duplicateReport.exactDuplicates.forEach { group ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "محتوای یکسان (${PersianTextUtils.toPersianDigits(group.files.size)} نسخه)",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                group.files.forEach { f ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = f.displayName,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f).clickable { onOpenFile(f) }
                                        )
                                        TextButton(onClick = { onMoveToTrash(f.id) }) { Text("حذف به زباله") }
                                    }
                                }
                            }
                        }
                    }

                    state.duplicateReport.sameNameDifferentContent.forEach { group ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "هم‌نام با محتوای متفاوت (${PersianTextUtils.toPersianDigits(group.files.size)} فایل)",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                group.files.forEach { f ->
                                    Text(
                                        text = "${f.originalFileName} • SHA: ${f.sha256.take(10)}...",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.clickable { onOpenFile(f) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    state: LibraryUiState,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAcademicYearSave: (String) -> Unit,
    onAutoSuggestToggle: (Boolean) -> Unit,
    onExportZip: () -> Unit,
    onImportZip: () -> Unit,
    onShareTransferZip: () -> Unit
) {
    var yearInput by remember(state.settings.defaultAcademicYear) {
        mutableStateOf(state.settings.defaultAcademicYear)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("settings_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Appearance
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ظاهر و تم برنامه", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.settings.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(mode.labelFa) }
                        )
                    }
                }
            }
        }

        // Academic Year & Smart Suggestion
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("تنظیمات درسی و هوشمند", style = MaterialTheme.typography.titleMedium)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = yearInput,
                        onValueChange = { yearInput = it },
                        label = { Text("سال تحصیلی پیش‌فرض (شمسی)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { onAcademicYearSave(yearInput) }) {
                        Text("ثبت")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("پیشنهاد خودکار درس و فصل", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "هیچ دسته‌بندی خودکاری بدون تأیید شما ذخیره نمی‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.settings.autoSuggestEnabled,
                        onCheckedChange = onAutoSuggestToggle
                    )
                }
            }
        }

        // Backup, Restore & Desktop Compatibility
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("پشتیبان‌گیری و سازگاری با DarsPack دسکتاپ", style = MaterialTheme.typography.titleMedium)
                Text(
                    "فایل ZIP شامل Manifest استاندارد و فایل‌های اصلی برای انتقال بین ویندوز و اندروید است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = onExportZip,
                    modifier = Modifier.fillMaxWidth().testTag("export_zip_button")
                ) {
                    Icon(Icons.Filled.Backup, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تهیه نسخه پشتیبان / خروجی ZIP")
                }

                OutlinedButton(
                    onClick = onImportZip,
                    modifier = Modifier.fillMaxWidth().testTag("import_zip_button")
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("بازیابی یا Import کتابخانه ZIP (دسکتاپ / اندروید)")
                }

                OutlinedButton(
                    onClick = onShareTransferZip,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ارسال و انتقال کتابخانه به گوشی دیگر")
                }
            }
        }

        // License & Attribution
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("درسپک اندروید (DarsPack Android)", style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.license_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
