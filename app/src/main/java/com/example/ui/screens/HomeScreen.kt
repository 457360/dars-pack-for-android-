/*
 * DarsPack Android (درسپک)
 * Copyright (C) 2025-2026 DarsPack Contributors (AFG473319 & Android Port Contributors)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ChapterEntity
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.StudyFileEntity
import com.example.domain.model.ContentType
import com.example.domain.util.PersianTextUtils
import com.example.ui.components.StudyFileCard
import com.example.ui.viewmodel.LibraryUiState
import java.io.File

@Composable
fun HomeScreen(
    state: LibraryUiState,
    resolveFile: (String) -> File,
    onOpenSearch: () -> Unit,
    onOpenAddFiles: () -> Unit,
    onOpenCourseFilter: (Long) -> Unit,
    onOpenContentTypeFilter: (ContentType) -> Unit,
    onOpenFile: (StudyFileEntity) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onEditFile: (StudyFileEntity) -> Unit,
    onDeleteFile: (Long) -> Unit,
    onAcceptSuggestion: (Long) -> Unit,
    onRejectSuggestion: (Long) -> Unit,
    onNavigateRecent: () -> Unit,
    onNavigateTrash: () -> Unit,
    onNavigateStats: () -> Unit,
    onNavigateSettings: () -> Unit
) {
    val courseMap = state.courses.associateBy { it.id }
    val chapterMap = state.chapters.associateBy { it.id }
    val duplicateCount = state.duplicateReport.exactDuplicates.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1) Hero Navy Header + Prominent Quick Search Bar
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF0D294E),
                                Color(0xFF1E56A0),
                                Color(0xFF0284C7)
                            )
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "درسپک",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "کتابخانه آفلاین فایل‌ها و جزوه‌های درسی",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Button(
                            onClick = onOpenAddFiles,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF0D294E)
                            ),
                            modifier = Modifier.testTag("home_add_files_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("افزودن فایل")
                        }
                    }

                    // Prominent Quick Search Trigger
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenSearch)
                            .testTag("home_quick_search"),
                        color = Color.White.copy(alpha = 0.95f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "جست‌وجوی سریع",
                                tint = Color(0xFF1E56A0)
                            )
                            Text(
                                text = "جست‌وجوی سریع در نام، یادداشت، برچسب و متن فایل‌ها...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF475569),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 2) Core Counters: Total Files & Total Courses
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryStatCard(
                    title = "تعداد کل فایل‌ها",
                    value = PersianTextUtils.toPersianDigits(state.activeFiles.size),
                    subtitle = PersianTextUtils.formatFileSizePersian(state.totalSizeBytes),
                    icon = Icons.Filled.FolderOpen,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatCard(
                    title = "تعداد درس‌ها",
                    value = PersianTextUtils.toPersianDigits(state.courses.size),
                    subtitle = "${PersianTextUtils.toPersianDigits(state.chapters.size)} فصل ثبت‌شده",
                    icon = Icons.Filled.Book,
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Duplicate / Pending Suggestion Alert Cards
        if (duplicateCount > 0 || state.pendingSuggestions.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.pendingSuggestions.isNotEmpty()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Text(
                                    text = "${PersianTextUtils.toPersianDigits(state.pendingSuggestions.size)} پیشنهاد دسته‌بندی منتظر تأیید شماست.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    if (duplicateCount > 0) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable(onClick = onNavigateStats),
                            color = Color(0xFFFEF3C7)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = Color(0xFFB45309))
                                Text(
                                    text = "${PersianTextUtils.toPersianDigits(duplicateCount)} گروه فایل تکراری (SHA-256) برای بررسی گزارش شده است.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF78350F),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3) Quick Category Access
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("دسترسی سریع به دسته‌بندی‌ها", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ContentType.entries.forEach { type ->
                        val count = state.activeFiles.count { it.contentType == type }
                        AssistChip(
                            onClick = { onOpenContentTypeFilter(type) },
                            label = {
                                Text("${type.labelFa} (${PersianTextUtils.toPersianDigits(count)})")
                            }
                        )
                    }
                }
            }
        }

        // 4) Quick Navigation Tools (Recent, Trash, Stats, Settings)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickSectionTile(
                    label = "موارد اخیر",
                    icon = Icons.Filled.History,
                    badgeCount = 0,
                    onClick = onNavigateRecent,
                    modifier = Modifier.weight(1f)
                )
                QuickSectionTile(
                    label = "سطل زباله",
                    icon = Icons.Filled.DeleteSweep,
                    badgeCount = state.deletedFiles.size,
                    onClick = onNavigateTrash,
                    modifier = Modifier.weight(1f)
                )
                QuickSectionTile(
                    label = "آمار",
                    icon = Icons.Filled.Analytics,
                    badgeCount = 0,
                    onClick = onNavigateStats,
                    modifier = Modifier.weight(1f)
                )
                QuickSectionTile(
                    label = "تنظیمات",
                    icon = Icons.Filled.Settings,
                    badgeCount = 0,
                    onClick = onNavigateSettings,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 5) Popular Courses
        if (state.popularCourses.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("درس‌های پرکاربرد", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.popularCourses, key = { it.id }) { course ->
                            val fileCount = state.activeFiles.count { it.courseId == course.id }
                            PopularCourseCard(
                                course = course,
                                fileCount = fileCount,
                                onClick = { onOpenCourseFilter(course.id) }
                            )
                        }
                    }
                }
            }
        }

        // 6) Recently Added Files
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("فایل‌های اخیراً اضافه‌شده", style = MaterialTheme.typography.titleMedium)
                if (state.recentFiles.isNotEmpty()) {
                    TextButton(onClick = onNavigateRecent) { Text("مشاهده همه") }
                }
            }
        }

        if (state.recentFiles.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text("کتابخانه شما هنوز خالی است", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "فایل‌های PDF، تصاویر، Word یا متنی خود را اضافه کنید تا دسته‌بندی و جست‌وجوی فارسی فعال شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(state.recentFiles.take(6), key = { it.id }) { file ->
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
                    onDelete = { onDeleteFile(file.id) },
                    onAcceptSuggestion = { onAcceptSuggestion(file.id) },
                    onRejectSuggestion = { onRejectSuggestion(file.id) }
                )
            }
        }
    }
}

@Composable
private fun SummaryStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun QuickSectionTile(
    label: String,
    icon: ImageVector,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box {
                Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
                if (badgeCount > 0) {
                    Badge(modifier = Modifier.align(Alignment.TopEnd)) {
                        Text(PersianTextUtils.toPersianDigits(badgeCount))
                    }
                }
            }
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PopularCourseCard(
    course: CourseEntity,
    fileCount: Int,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(156.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(course.colorHex))
            )
            Text(course.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = "${PersianTextUtils.toPersianDigits(fileCount)} فایل • ${course.gradeLevel.ifBlank { "عمومی" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
