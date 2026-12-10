/*
 * DarsPack Android (درسپک)
 * Copyright (C) 2025-2026 DarsPack Contributors (AFG473319 & Android Port Contributors)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.entity.ChapterEntity
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.StudyFileEntity
import com.example.domain.model.ContentType
import com.example.domain.model.FileFormatCategory
import com.example.domain.util.JalaliCalendarUtil
import com.example.domain.util.PersianTextUtils
import com.example.ui.theme.CourseColors
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StudyFileCard(
    file: StudyFileEntity,
    courseName: String?,
    chapterTitle: String?,
    thumbnailFile: File?,
    selectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAcceptSuggestion: (() -> Unit)? = null,
    onRejectSuggestion: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.medium
            ),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (selectionMode) {
                    Icon(
                        imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = if (isSelected) "انتخاب شده" else "انتخاب نشده",
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }

                FileFormatThumbnail(file = file, thumbnailFile = thumbnailFile)

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = file.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = buildString {
                            append(file.fileCategory.labelFa)
                            append(" • ")
                            append(PersianTextUtils.formatFileSizePersian(file.sizeBytes))
                            append(" • ")
                            append(JalaliCalendarUtil.formatShortPersian(file.addedAt))
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MetadataPill(
                            text = file.contentType.labelFa,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        if (!courseName.isNullOrBlank()) {
                            MetadataPill(
                                text = courseName,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        if (!chapterTitle.isNullOrBlank()) {
                            MetadataPill(
                                text = chapterTitle,
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        if (file.gradeLevel.isNotBlank()) {
                            MetadataPill(
                                text = file.gradeLevel,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (file.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = "علاقه‌مندی",
                            tint = if (file.isFavorite) Color(0xFFEAB308) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "ویرایش اطلاعات",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "انتقال به سطل زباله",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Suggestion confirmation card (NEVER auto-saved without user confirmation!)
            val hasSuggestion = !file.suggestionDismissed &&
                file.suggestionConfidence > 0f &&
                (file.suggestedCourseName != null || file.suggestedChapterTitle != null || file.suggestedContentType != null)

            AnimatedVisibility(visible = hasSuggestion && onAcceptSuggestion != null && onRejectSuggestion != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            val confidencePct = PersianTextUtils.toPersianDigits((file.suggestionConfidence * 100).toInt())
                            Text(
                                text = "پیشنهاد هوشمند (اطمینان $confidencePct٪)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val suggestionSummary = listOfNotNull(
                            file.suggestedCourseName?.let { "درس: $it" },
                            file.suggestedChapterTitle?.let { "فصل: $it" },
                            file.suggestedContentType?.let { "نوع: ${it.labelFa}" }
                        ).joinToString(" • ")
                        Text(
                            text = suggestionSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onAcceptSuggestion?.invoke() },
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تأیید و ذخیره", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { onRejectSuggestion?.invoke() },
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("رد", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FileFormatThumbnail(file: StudyFileEntity, thumbnailFile: File?) {
    if (file.fileCategory == FileFormatCategory.IMAGE && thumbnailFile != null && thumbnailFile.exists()) {
        AsyncImage(
            model = thumbnailFile,
            contentDescription = file.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(52.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
    } else {
        val (icon, bg, fg) = when (file.fileCategory) {
            FileFormatCategory.PDF -> Triple(Icons.Filled.PictureAsPdf, Color(0xFFFEE2E2), Color(0xFFB91C1C))
            FileFormatCategory.IMAGE -> Triple(Icons.Filled.Image, Color(0xFFE0F2FE), Color(0xFF0369A1))
            FileFormatCategory.WORD -> Triple(Icons.Filled.Description, Color(0xFFDBEAFE), Color(0xFF1D4ED8))
            FileFormatCategory.TEXT -> Triple(Icons.Filled.Description, Color(0xFFDCFCE7), Color(0xFF15803D))
            FileFormatCategory.OTHER -> Triple(Icons.Filled.FolderCopy, Color(0xFFF1F5F9), Color(0xFF475569))
        }
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(MaterialTheme.shapes.small)
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = file.fileCategory.labelFa, tint = fg, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
fun MetadataPill(text: String, containerColor: Color, contentColor: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ImportFilesBottomSheet(
    courses: List<CourseEntity>,
    chapters: List<ChapterEntity>,
    defaultAcademicYear: String,
    onDismiss: () -> Unit,
    onPickDocuments: (courseId: Long?, chapterId: Long?, contentType: ContentType, gradeLevel: String, academicYear: String) -> Unit,
    onPickImages: (courseId: Long?, chapterId: Long?, contentType: ContentType, gradeLevel: String, academicYear: String) -> Unit
) {
    var selectedCourseId by remember { mutableStateOf<Long?>(null) }
    var selectedChapterId by remember { mutableStateOf<Long?>(null) }
    var selectedType by remember { mutableStateOf(ContentType.OTHER) }
    var gradeLevel by remember { mutableStateOf("") }
    var academicYear by remember { mutableStateOf(defaultAcademicYear) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("افزودن فایل به کتابخانه", style = MaterialTheme.typography.headlineSmall)
            Text(
                "دسته‌بندی پیش‌فرض اختیاری است؛ در صورت انتخاب نکردن، دستیار هوشمند درصدی درس و نوع فایل را پیشنهاد می‌دهد.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            CourseAndChapterDropdowns(
                courses = courses,
                chapters = chapters,
                selectedCourseId = selectedCourseId,
                selectedChapterId = selectedChapterId,
                onCourseSelected = {
                    selectedCourseId = it
                    selectedChapterId = null
                },
                onChapterSelected = { selectedChapterId = it }
            )

            Text("نوع محتوا", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ContentType.entries.forEach { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = { Text(type.labelFa) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = gradeLevel,
                    onValueChange = { gradeLevel = it },
                    label = { Text("پایه تحصیلی") },
                    placeholder = { Text("مثلاً دهم") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = academicYear,
                    onValueChange = { academicYear = it },
                    label = { Text("سال تحصیلی") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    onPickDocuments(selectedCourseId, selectedChapterId, selectedType, gradeLevel, academicYear)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("pick_documents_button")
            ) {
                Text("انتخاب فایل (PDF، Word، متنی و ... - چندتایی)")
            }

            OutlinedButton(
                onClick = {
                    onPickImages(selectedCourseId, selectedChapterId, selectedType, gradeLevel, academicYear)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("pick_images_button")
            ) {
                Text("انتخاب تصاویر از گالری (چندتایی)")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseAndChapterDropdowns(
    courses: List<CourseEntity>,
    chapters: List<ChapterEntity>,
    selectedCourseId: Long?,
    selectedChapterId: Long?,
    onCourseSelected: (Long?) -> Unit,
    onChapterSelected: (Long?) -> Unit
) {
    var courseExpanded by remember { mutableStateOf(false) }
    var chapterExpanded by remember { mutableStateOf(false) }
    val selectedCourse = courses.firstOrNull { it.id == selectedCourseId }
    val courseChapters = remember(chapters, selectedCourseId) {
        if (selectedCourseId == null) emptyList() else chapters.filter { it.courseId == selectedCourseId }
    }
    val selectedChapter = courseChapters.firstOrNull { it.id == selectedChapterId }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ExposedDropdownMenuBox(
            expanded = courseExpanded,
            onExpandedChange = { courseExpanded = !courseExpanded },
            modifier = Modifier.weight(1f)
        ) {
            OutlinedTextField(
                value = selectedCourse?.name ?: "بدون درس",
                onValueChange = {},
                readOnly = true,
                label = { Text("درس") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseExpanded) },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = courseExpanded,
                onDismissRequest = { courseExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("بدون درس") },
                    onClick = {
                        onCourseSelected(null)
                        courseExpanded = false
                    }
                )
                courses.forEach { course ->
                    DropdownMenuItem(
                        text = { Text(course.name) },
                        onClick = {
                            onCourseSelected(course.id)
                            courseExpanded = false
                        }
                    )
                }
            }
        }

        ExposedDropdownMenuBox(
            expanded = chapterExpanded,
            onExpandedChange = { if (selectedCourseId != null) chapterExpanded = !chapterExpanded },
            modifier = Modifier.weight(1f)
        ) {
            OutlinedTextField(
                value = selectedChapter?.title ?: "بدون فصل",
                onValueChange = {},
                readOnly = true,
                enabled = selectedCourseId != null,
                label = { Text("فصل") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = chapterExpanded) },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = chapterExpanded,
                onDismissRequest = { chapterExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("بدون فصل") },
                    onClick = {
                        onChapterSelected(null)
                        chapterExpanded = false
                    }
                )
                courseChapters.forEach { ch ->
                    DropdownMenuItem(
                        text = { Text(ch.title) },
                        onClick = {
                            onChapterSelected(ch.id)
                            chapterExpanded = false
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FileEditDialog(
    file: StudyFileEntity,
    courses: List<CourseEntity>,
    chapters: List<ChapterEntity>,
    onDismiss: () -> Unit,
    onSave: (
        displayName: String,
        courseId: Long?,
        chapterId: Long?,
        contentType: ContentType,
        gradeLevel: String,
        academicYear: String,
        notes: String,
        tags: String
    ) -> Unit
) {
    var displayName by remember { mutableStateOf(file.displayName) }
    var courseId by remember { mutableStateOf(file.courseId) }
    var chapterId by remember { mutableStateOf(file.chapterId) }
    var contentType by remember { mutableStateOf(file.contentType) }
    var gradeLevel by remember { mutableStateOf(file.gradeLevel) }
    var academicYear by remember { mutableStateOf(file.academicYear) }
    var notes by remember { mutableStateOf(file.notes) }
    var tags by remember { mutableStateOf(file.tags) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ویرایش اطلاعات فایل") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("عنوان فایل") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                CourseAndChapterDropdowns(
                    courses = courses,
                    chapters = chapters,
                    selectedCourseId = courseId,
                    selectedChapterId = chapterId,
                    onCourseSelected = {
                        courseId = it
                        chapterId = null
                    },
                    onChapterSelected = { chapterId = it }
                )

                Text("نوع محتوا", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ContentType.entries.forEach { type ->
                        FilterChip(
                            selected = contentType == type,
                            onClick = { contentType = type },
                            label = { Text(type.labelFa) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gradeLevel,
                        onValueChange = { gradeLevel = it },
                        label = { Text("پایه") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = academicYear,
                        onValueChange = { academicYear = it },
                        label = { Text("سال تحصیلی") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("برچسب‌ها (با ویرگول جدا کنید)") },
                    placeholder = { Text("کنکور، نوبت اول، خلاصه") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("یادداشت") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(displayName, courseId, chapterId, contentType, gradeLevel, academicYear, notes, tags)
                    onDismiss()
                },
                modifier = Modifier.testTag("save_file_edit_button")
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatchEditDialog(
    selectedCount: Int,
    courses: List<CourseEntity>,
    chapters: List<ChapterEntity>,
    onDismiss: () -> Unit,
    onApply: (
        courseId: Long?,
        chapterId: Long?,
        contentType: ContentType?,
        gradeLevel: String?,
        academicYear: String?,
        appendTag: String?
    ) -> Unit
) {
    var courseId by remember { mutableStateOf<Long?>(null) }
    var chapterId by remember { mutableStateOf<Long?>(null) }
    var contentType by remember { mutableStateOf<ContentType?>(null) }
    var gradeLevel by remember { mutableStateOf("") }
    var academicYear by remember { mutableStateOf("") }
    var appendTag by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ویرایش گروهی (${PersianTextUtils.toPersianDigits(selectedCount)} فایل)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "فقط فیلدهایی که تغییر دهید روی فایل‌های انتخاب‌شده اعمال می‌شوند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                CourseAndChapterDropdowns(
                    courses = courses,
                    chapters = chapters,
                    selectedCourseId = courseId,
                    selectedChapterId = chapterId,
                    onCourseSelected = {
                        courseId = it
                        chapterId = null
                    },
                    onChapterSelected = { chapterId = it }
                )

                Text("نوع محتوا (اختیاری)", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ContentType.entries.forEach { type ->
                        FilterChip(
                            selected = contentType == type,
                            onClick = { contentType = if (contentType == type) null else type },
                            label = { Text(type.labelFa) }
                        )
                    }
                }

                OutlinedTextField(
                    value = gradeLevel,
                    onValueChange = { gradeLevel = it },
                    label = { Text("پایه تحصیلی جدید (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = academicYear,
                    onValueChange = { academicYear = it },
                    label = { Text("سال تحصیلی جدید (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = appendTag,
                    onValueChange = { appendTag = it },
                    label = { Text("افزودن برچسب جدید (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply(
                        courseId,
                        chapterId,
                        contentType,
                        gradeLevel.takeIf { it.isNotBlank() },
                        academicYear.takeIf { it.isNotBlank() },
                        appendTag.takeIf { it.isNotBlank() }
                    )
                    onDismiss()
                }
            ) {
                Text("اعمال روی همه")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateCourseDialog(
    defaultAcademicYear: String,
    onDismiss: () -> Unit,
    onCreate: (name: String, gradeLevel: String, academicYear: String, colorHex: Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var gradeLevel by remember { mutableStateOf("") }
    var academicYear by remember { mutableStateOf(defaultAcademicYear) }
    var selectedColor by remember { mutableLongStateOf(CourseColors[1]) }

    val presets = listOf("ریاضی", "فیزیک", "شیمی", "زیست‌شناسی", "ادبیات فارسی", "عربی", "زبان انگلیسی", "کامپیوتر")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ایجاد درس جدید") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام درس") },
                    placeholder = { Text("مثلاً ریاضی ۱") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("course_name_input")
                )

                Text("پیشنهادهای سریع", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = name == preset,
                            onClick = { name = preset },
                            label = { Text(preset) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gradeLevel,
                        onValueChange = { gradeLevel = it },
                        label = { Text("پایه تحصیلی") },
                        placeholder = { Text("مثلاً دهم") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = academicYear,
                        onValueChange = { academicYear = it },
                        label = { Text("سال تحصیلی") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("رنگ برچسب درس", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CourseColors.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selectedColor == hex) 3.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onCreate(name, gradeLevel, academicYear, selectedColor)
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_create_course_button")
            ) {
                Text("ایجاد درس")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@Composable
fun CreateChapterDialog(
    courseName: String,
    onDismiss: () -> Unit,
    onCreate: (title: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("افزودن فصل به «$courseName»") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("عنوان فصل") },
                placeholder = { Text("مثلاً فصل ۱: تابع") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chapter_title_input")
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onCreate(title)
                        onDismiss()
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("confirm_create_chapter_button")
            ) {
                Text("افزودن")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
