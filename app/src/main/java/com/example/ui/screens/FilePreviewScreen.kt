/*
 * DarsPack Android (درسپک)
 * Copyright (C) 2025-2026 DarsPack Contributors (AFG473319 & Android Port Contributors)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.entity.ChapterEntity
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.StudyFileEntity
import com.example.domain.classifier.ContentExtractorAndClassifier
import com.example.domain.model.FileFormatCategory
import com.example.domain.util.JalaliCalendarUtil
import com.example.domain.util.PersianTextUtils
import com.example.ui.components.FileEditDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilePreviewScreen(
    file: StudyFileEntity?,
    physicalFile: File?,
    courses: List<CourseEntity>,
    chapters: List<ChapterEntity>,
    onBack: () -> Unit,
    onShare: (StudyFileEntity) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onAcceptSuggestion: (Long) -> Unit,
    onRejectSuggestion: (Long) -> Unit,
    onSaveMetadata: (
        fileId: Long,
        displayName: String,
        courseId: Long?,
        chapterId: Long?,
        contentType: com.example.domain.model.ContentType,
        gradeLevel: String,
        academicYear: String,
        notes: String,
        tags: String
    ) -> Unit
) {
    if (file == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("فایل یافت نشد.")
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }

    val courseName = courses.firstOrNull { it.id == file.courseId }?.name
    val chapterTitle = chapters.firstOrNull { it.id == file.chapterId }?.title

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(file.displayName, maxLines = 1)
                        Text(
                            text = listOfNotNull(courseName, chapterTitle, file.contentType.labelFa).joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                    }
                },
                actions = {
                    IconButton(onClick = { onToggleFavorite(file.id) }) {
                        Icon(
                            imageVector = if (file.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = "علاقه‌مندی",
                            tint = if (file.isFavorite) Color(0xFFEAB308) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { showEditDialog = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = "ویرایش اطلاعات")
                    }
                    IconButton(onClick = { onShare(file) }) {
                        Icon(Icons.Filled.Share, contentDescription = "اشتراک‌گذاری")
                    }
                    IconButton(onClick = {
                        onDelete(file.id)
                        onBack()
                    }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("پیش‌نمایش فایل") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("جزئیات و یادداشت") }
                )
            }

            if (selectedTab == 0) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (physicalFile == null || !physicalFile.exists()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("فایل فیزیکی روی حافظه یافت نشد.")
                        }
                    } else {
                        when (file.fileCategory) {
                            FileFormatCategory.PDF -> PdfViewerPane(physicalFile)
                            FileFormatCategory.IMAGE -> ImageViewerPane(physicalFile, file.displayName)
                            FileFormatCategory.TEXT -> TextViewerPane(physicalFile, isDocx = false)
                            FileFormatCategory.WORD -> TextViewerPane(physicalFile, isDocx = true)
                            FileFormatCategory.OTHER -> UnsupportedPreviewPane(file, onShare = { onShare(file) })
                        }
                    }
                }
            } else {
                FileDetailsPane(
                    file = file,
                    courseName = courseName,
                    chapterTitle = chapterTitle,
                    onAcceptSuggestion = { onAcceptSuggestion(file.id) },
                    onRejectSuggestion = { onRejectSuggestion(file.id) },
                    onEdit = { showEditDialog = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showEditDialog) {
        FileEditDialog(
            file = file,
            courses = courses,
            chapters = chapters,
            onDismiss = { showEditDialog = false },
            onSave = { name, cid, chId, type, grade, year, notes, tags ->
                onSaveMetadata(file.id, name, cid, chId, type, grade, year, notes, tags)
            }
        )
    }
}

@Composable
private fun PdfViewerPane(file: File) {
    var pageCount by remember { mutableIntStateOf(0) }
    var currentPage by remember { mutableIntStateOf(0) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(file.absolutePath, currentPage, zoom) {
        loading = true
        withContext(Dispatchers.IO) {
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        pageCount = renderer.pageCount
                        if (pageCount > 0) {
                            val safeIndex = currentPage.coerceIn(0, pageCount - 1)
                            currentPage = safeIndex
                            renderer.openPage(safeIndex).use { page ->
                                val targetWidth = (page.width * 2 * zoom).toInt().coerceIn(400, 2400)
                                val targetHeight = (page.height * 2 * zoom).toInt().coerceIn(400, 3400)
                                val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(android.graphics.Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bitmap = bmp
                            }
                        }
                    }
                }
            }.onFailure {
                errorText = "خطا در رندر PDF: ${it.localizedMessage}"
            }
        }
        loading = false
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (currentPage > 0) currentPage-- }, enabled = currentPage > 0) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "صفحه قبل")
                    }
                    Text(
                        text = if (pageCount > 0) {
                            "صفحه ${PersianTextUtils.toPersianDigits(currentPage + 1)} از ${PersianTextUtils.toPersianDigits(pageCount)}"
                        } else "در حال بارگذاری...",
                        style = MaterialTheme.typography.labelLarge
                    )
                    IconButton(onClick = { if (currentPage < pageCount - 1) currentPage++ }, enabled = currentPage < pageCount - 1) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "صفحه بعد")
                    }
                }
                Row {
                    IconButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(0.75f) }) {
                        Icon(Icons.Filled.ZoomOut, contentDescription = "کوچک‌نمایی")
                    }
                    IconButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(2.25f) }) {
                        Icon(Icons.Filled.ZoomIn, contentDescription = "بزرگ‌نمایی")
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center
        ) {
            when {
                errorText != null -> Text(errorText!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
                loading && bitmap == null -> CircularProgressIndicator()
                bitmap != null -> Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = "صفحه PDF",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun ImageViewerPane(file: File, title: String) {
    var scale by remember { mutableFloatStateOf(1f) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.9f))
            .pointerInput(Unit) {
                detectTransformGestures { _, _, zoomChange, _ ->
                    scale = (scale * zoomChange).coerceIn(1f, 4f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = file,
            contentDescription = title,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(scaleX = scale, scaleY = scale)
        )
    }
}

@Composable
private fun TextViewerPane(file: File, isDocx: Boolean) {
    var content by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(file.absolutePath, isDocx) {
        content = withContext(Dispatchers.IO) {
            if (isDocx) ContentExtractorAndClassifier.extractDocxText(file)
            else ContentExtractorAndClassifier.readPlainText(file)
        }
    }

    if (content == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        SelectionContainer {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                if (content!!.isBlank()) {
                    Text(
                        "متن قابل نمایش در این فایل یافت نشد (فایل‌های .doc قدیمی ممکن است نیاز به باز کردن با برنامه خارجی داشته باشند).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(text = content!!, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun UnsupportedPreviewPane(file: StudyFileEntity, onShare: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(12.dp))
        Text("پیش‌نمایش مستقیم برای فرمت ${file.fileExtension.uppercase()} در دسترس نیست.", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(12.dp))
        Button(onClick = onShare) {
            Icon(Icons.Filled.Share, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("ارسال یا باز کردن با برنامه دیگر")
        }
    }
}

@Composable
private fun FileDetailsPane(
    file: StudyFileEntity,
    courseName: String?,
    chapterTitle: String?,
    onAcceptSuggestion: () -> Unit,
    onRejectSuggestion: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val hasSuggestion = !file.suggestionDismissed &&
            file.suggestionConfidence > 0f &&
            (file.suggestedCourseName != null || file.suggestedChapterTitle != null || file.suggestedContentType != null)

        if (hasSuggestion) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Text(
                            "پیشنهاد دسته‌بندی هوشمند (${PersianTextUtils.toPersianDigits((file.suggestionConfidence * 100).toInt())}٪ اطمینان)",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    file.suggestedCourseName?.let { Text("درس پیشنهادی: $it", style = MaterialTheme.typography.bodyMedium) }
                    file.suggestedChapterTitle?.let { Text("فصل پیشنهادی: $it", style = MaterialTheme.typography.bodyMedium) }
                    file.suggestedContentType?.let { Text("نوع محتوای پیشنهادی: ${it.labelFa}", style = MaterialTheme.typography.bodyMedium) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onAcceptSuggestion) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تأیید پیشنهاد")
                        }
                        OutlinedButton(onClick = onRejectSuggestion) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("رد پیشنهاد")
                        }
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailRow("نام فایل اصلی", file.originalFileName)
                DetailRow("درس", courseName ?: "تعیین نشده")
                DetailRow("فصل", chapterTitle ?: "تعیین نشده")
                DetailRow("نوع محتوا", file.contentType.labelFa)
                DetailRow("پایه تحصیلی", file.gradeLevel.ifBlank { "تعیین نشده" })
                DetailRow("سال تحصیلی", file.academicYear.ifBlank { "تعیین نشده" })
                DetailRow("حجم", PersianTextUtils.formatFileSizePersian(file.sizeBytes))
                DetailRow("تاریخ افزودن", JalaliCalendarUtil.formatFullPersian(file.addedAt))
                file.lastOpenedAt?.let { DetailRow("آخرین بازدید", JalaliCalendarUtil.formatFullPersian(it)) }
                DetailRow("تعداد بازدید", PersianTextUtils.toPersianDigits(file.openCount))
                DetailRow("برچسب‌ها", file.tags.ifBlank { "—" })
                DetailRow("یادداشت", file.notes.ifBlank { "بدون یادداشت" })
                DetailRow("SHA-256", file.sha256)
            }
        }

        if (file.extractedText.isNotBlank()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("متن استخراج‌شده برای جست‌وجو", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = file.extractedText.take(1200),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Edit, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("ویرایش مشخصات و یادداشت")
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SelectionContainer {
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
