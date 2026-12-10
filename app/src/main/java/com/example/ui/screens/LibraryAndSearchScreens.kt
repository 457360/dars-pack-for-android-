/*
 * DarsPack Android (درسپک)
 * Copyright (C) 2025-2026 DarsPack Contributors (AFG473319 & Android Port Contributors)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ChapterEntity
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.StudyFileEntity
import com.example.domain.model.ContentType
import com.example.domain.model.FileFormatCategory
import com.example.domain.util.PersianTextUtils
import com.example.ui.components.StudyFileCard
import com.example.ui.viewmodel.SearchFilterState
import java.io.File

@Composable
fun LibraryScreen(
    files: List<StudyFileEntity>,
    courses: List<CourseEntity>,
    chapters: List<ChapterEntity>,
    filter: SearchFilterState,
    selectedIds: Set<Long>,
    resolveFile: (String) -> File,
    onOpenAddFiles: () -> Unit,
    onFilterFormat: (FileFormatCategory?) -> Unit,
    onToggleFavoritesFilter: () -> Unit,
    onClearFilters: () -> Unit,
    onToggleSelect: (Long) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onBatchEdit: () -> Unit,
    onBatchDelete: () -> Unit,
    onOpenFile: (StudyFileEntity) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onEditFile: (StudyFileEntity) -> Unit,
    onDeleteFile: (Long) -> Unit,
    onAcceptSuggestion: (Long) -> Unit,
    onRejectSuggestion: (Long) -> Unit
) {
    val courseMap = courses.associateBy { it.id }
    val chapterMap = chapters.associateBy { it.id }
    val selectionMode = selectedIds.isNotEmpty()

    Scaffold(
        floatingActionButton = {
            if (!selectionMode) {
                FloatingActionButton(
                    onClick = onOpenAddFiles,
                    modifier = Modifier.testTag("library_fab_add")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "افزودن فایل")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("library_screen")
        ) {
            if (selectionMode) {
                Surface(
                    tonalElevation = 4.dp,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${PersianTextUtils.toPersianDigits(selectedIds.size)} فایل انتخاب شد",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row {
                            IconButton(onClick = onSelectAll) {
                                Icon(Icons.Filled.SelectAll, contentDescription = "انتخاب همه")
                            }
                            IconButton(onClick = onBatchEdit) {
                                Icon(Icons.Filled.Edit, contentDescription = "ویرایش گروهی")
                            }
                            IconButton(onClick = onBatchDelete) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف گروهی", tint = MaterialTheme.colorScheme.error)
                            }
                            IconButton(onClick = onClearSelection) {
                                Icon(Icons.Filled.Clear, contentDescription = "لغو انتخاب")
                            }
                        }
                    }
                }
            }

            // Filter Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (files.isNotEmpty() && !selectionMode) {
                    FilterChip(
                        selected = false,
                        onClick = { onToggleSelect(files.first().id) },
                        leadingIcon = { Icon(Icons.Filled.Checklist, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("انتخاب چندتایی") }
                    )
                }
                FilterChip(
                    selected = filter.onlyFavorites,
                    onClick = onToggleFavoritesFilter,
                    leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("علاقه‌مندی‌ها") }
                )
                FileFormatCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = filter.fileCategory == cat,
                        onClick = { onFilterFormat(if (filter.fileCategory == cat) null else cat) },
                        label = { Text(cat.labelFa) }
                    )
                }
                if (filter.courseId != null || filter.chapterId != null || filter.contentType != null || filter.fileCategory != null || filter.onlyFavorites || filter.query.isNotBlank()) {
                    TextButton(onClick = onClearFilters) { Text("پاک کردن فیلترها") }
                }
            }

            if (files.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("فایلی مطابق فیلتر فعلی یافت نشد.", style = MaterialTheme.typography.titleMedium)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(files, key = { it.id }) { file ->
                        StudyFileCard(
                            file = file,
                            courseName = file.courseId?.let { courseMap[it]?.name },
                            chapterTitle = file.chapterId?.let { chapterMap[it]?.title },
                            thumbnailFile = resolveFile(file.storedRelativePath),
                            selectionMode = selectionMode,
                            isSelected = file.id in selectedIds,
                            onClick = {
                                if (selectionMode) onToggleSelect(file.id) else onOpenFile(file)
                            },
                            onLongClick = { onToggleSelect(file.id) },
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
    }
}

@Composable
fun SearchScreen(
    files: List<StudyFileEntity>,
    courses: List<CourseEntity>,
    chapters: List<ChapterEntity>,
    filter: SearchFilterState,
    resolveFile: (String) -> File,
    onQueryChange: (String) -> Unit,
    onFilterCourse: (Long?) -> Unit,
    onFilterChapter: (Long?) -> Unit,
    onFilterContentType: (ContentType?) -> Unit,
    onFilterFormat: (FileFormatCategory?) -> Unit,
    onClearFilters: () -> Unit,
    onOpenFile: (StudyFileEntity) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onEditFile: (StudyFileEntity) -> Unit,
    onDeleteFile: (Long) -> Unit
) {
    val courseMap = courses.associateBy { it.id }
    val chapterMap = chapters.associateBy { it.id }
    val availableChapters = if (filter.courseId != null) {
        chapters.filter { it.courseId == filter.courseId }
    } else emptyList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("search_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = filter.query,
            onValueChange = onQueryChange,
            label = { Text("جست‌وجوی پیشرفته فارسی") },
            placeholder = { Text("نام فایل، یادداشت، برچسب یا متن جزوه...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (filter.query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "پاک کردن")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_query_input")
        )

        Text(
            text = "سازگار با ی/ي، ک/ك، اعداد فارسی/انگلیسی و نیم‌فاصله",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Filter by Course
        if (courses.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = filter.courseId == null,
                    onClick = { onFilterCourse(null) },
                    label = { Text("همه درس‌ها") }
                )
                courses.forEach { course ->
                    FilterChip(
                        selected = filter.courseId == course.id,
                        onClick = { onFilterCourse(if (filter.courseId == course.id) null else course.id) },
                        label = { Text(course.name) }
                    )
                }
            }
        }

        // Filter by Chapter (when a course is selected)
        if (availableChapters.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = filter.chapterId == null,
                    onClick = { onFilterChapter(null) },
                    label = { Text("همه فصل‌ها") }
                )
                availableChapters.forEach { ch ->
                    FilterChip(
                        selected = filter.chapterId == ch.id,
                        onClick = { onFilterChapter(if (filter.chapterId == ch.id) null else ch.id) },
                        label = { Text(ch.title) }
                    )
                }
            }
        }

        // Filter by ContentType & FileFormat
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ContentType.entries.forEach { type ->
                FilterChip(
                    selected = filter.contentType == type,
                    onClick = { onFilterContentType(if (filter.contentType == type) null else type) },
                    label = { Text(type.labelFa) }
                )
            }
            FileFormatCategory.entries.forEach { fmt ->
                FilterChip(
                    selected = filter.fileCategory == fmt,
                    onClick = { onFilterFormat(if (filter.fileCategory == fmt) null else fmt) },
                    label = { Text(fmt.labelFa) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${PersianTextUtils.toPersianDigits(files.size)} نتیجه",
                style = MaterialTheme.typography.titleSmall
            )
            if (filter != SearchFilterState()) {
                TextButton(onClick = onClearFilters) { Text("بازنشانی فیلترها") }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(files, key = { it.id }) { file ->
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
