/*
 * DarsPack Android (درسپک)
 * Copyright (C) 2025-2026 DarsPack Contributors (AFG473319 & Android Port Contributors)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.local.dao.ChapterDao
import com.example.data.local.dao.CourseDao
import com.example.data.local.dao.StudyFileDao
import com.example.data.local.entity.ChapterEntity
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.StudyFileEntity
import com.example.data.storage.FileStorageManager
import com.example.domain.classifier.ContentExtractorAndClassifier
import com.example.domain.model.ContentType
import com.example.domain.model.FileFormatCategory
import com.example.domain.util.JalaliCalendarUtil
import com.example.domain.util.PersianTextUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupExportResult(
    val exportedFilesCount: Int,
    val missingFilesCount: Int,
    val coursesCount: Int
)

data class BackupImportResult(
    val importedFilesCount: Int,
    val skippedExistingCount: Int,
    val integrityWarningCount: Int,
    val coursesCreatedCount: Int,
    val usedManifest: Boolean
)

class DarsPackBackupManager(
    private val context: Context,
    private val courseDao: CourseDao,
    private val chapterDao: ChapterDao,
    private val studyFileDao: StudyFileDao,
    private val storageManager: FileStorageManager
) {

    suspend fun exportToUri(targetUri: Uri): Result<BackupExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(targetUri)
                ?: error("امکان ایجاد فایل پشتیبان وجود ندارد.")
            out.use { exportToStream(it) }
        }
    }

    suspend fun exportToTempFile(): Result<Pair<File, BackupExportResult>> = withContext(Dispatchers.IO) {
        runCatching {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val outFile = storageManager.createTempExportFile("DarsPack_Backup_$stamp.zip")
            val result = FileOutputStream(outFile).use { exportToStream(it) }
            outFile to result
        }
    }

    private suspend fun exportToStream(outputStream: OutputStream): BackupExportResult {
        val courses = courseDao.getAllCoursesOnce()
        val chapters = chapterDao.getAllChaptersOnce()
        val files = studyFileDao.getAllFilesOnce()

        val courseMap = courses.associateBy { it.id }
        val chapterMap = chapters.associateBy { it.id }

        val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        val manifest = JSONObject().apply {
            put("format", "darspack-archive")
            put("schemaVersion", 1)
            put("app", "DarsPack")
            put("exportedFrom", "android")
            put("exportedAt", isoFormatter.format(Date()))

            put("courses", JSONArray().apply {
                courses.forEach { course ->
                    put(JSONObject().apply {
                        put("id", course.id)
                        put("name", course.name)
                        put("gradeLevel", course.gradeLevel)
                        put("academicYear", course.academicYear)
                        put("colorHex", course.colorHex)
                        put("usageCount", course.usageCount)
                        put("createdAt", course.createdAt)
                    })
                }
            })

            put("chapters", JSONArray().apply {
                chapters.forEach { ch ->
                    put(JSONObject().apply {
                        put("id", ch.id)
                        put("courseId", ch.courseId)
                        put("courseName", courseMap[ch.courseId]?.name ?: "")
                        put("title", ch.title)
                        put("orderIndex", ch.orderIndex)
                        put("createdAt", ch.createdAt)
                    })
                }
            })
        }

        var exportedCount = 0
        var missingCount = 0
        val fileEntriesJson = JSONArray()

        ZipOutputStream(BufferedOutputStream(outputStream)).use { zip ->
            val buffer = ByteArray(64 * 1024)
            for (item in files) {
                val physical = storageManager.resolveStoredFile(item.storedRelativePath)
                val zipPath = "files/${item.uuid}_${item.originalFileName}"
                if (physical.exists()) {
                    zip.putNextEntry(ZipEntry(zipPath))
                    FileInputStream(physical).use { input ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            zip.write(buffer, 0, read)
                        }
                    }
                    zip.closeEntry()
                    exportedCount++
                } else {
                    missingCount++
                }

                fileEntriesJson.put(JSONObject().apply {
                    put("uuid", item.uuid)
                    put("displayName", item.displayName)
                    put("originalFileName", item.originalFileName)
                    put("zipPath", zipPath)
                    put("mimeType", item.mimeType)
                    put("fileExtension", item.fileExtension)
                    put("sizeBytes", item.sizeBytes)
                    put("sha256", item.sha256)
                    put("courseName", item.courseId?.let { courseMap[it]?.name } ?: "")
                    put("chapterTitle", item.chapterId?.let { chapterMap[it]?.title } ?: "")
                    put("contentType", item.contentType.desktopKey)
                    put("contentTypeFa", item.contentType.labelFa)
                    put("gradeLevel", item.gradeLevel)
                    put("academicYear", item.academicYear)
                    put("notes", item.notes)
                    put("tags", JSONArray(item.tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }))
                    put("extractedText", item.extractedText.take(10_000))
                    put("isFavorite", item.isFavorite)
                    put("isDeleted", item.isDeleted)
                    put("deletedAt", item.deletedAt ?: JSONObject.NULL)
                    put("addedAt", item.addedAt)
                    put("lastOpenedAt", item.lastOpenedAt ?: JSONObject.NULL)
                    put("openCount", item.openCount)
                })
            }

            manifest.put("files", fileEntriesJson)
            val manifestBytes = manifest.toString(2).toByteArray(Charsets.UTF_8)
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(manifestBytes)
            zip.closeEntry()
        }

        return BackupExportResult(
            exportedFilesCount = exportedCount,
            missingFilesCount = missingCount,
            coursesCount = courses.size
        )
    }

    suspend fun importFromUri(sourceUri: Uri): Result<BackupImportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val tempDir = File(context.cacheDir, "import_unpack_${System.currentTimeMillis()}").apply { mkdirs() }
            try {
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    ZipInputStream(BufferedInputStream(input)).use { zip ->
                        val canonicalRoot = tempDir.canonicalPath + File.separator
                        var entry = zip.nextEntry
                        val buffer = ByteArray(64 * 1024)
                        while (entry != null) {
                            if (!entry.isDirectory) {
                                val outFile = File(tempDir, entry.name)
                                // Zip Slip prevention
                                if (!outFile.canonicalPath.startsWith(canonicalRoot)) {
                                    error("مسیر نامعتبر در فایل ZIP شناسایی شد.")
                                }
                                outFile.parentFile?.mkdirs()
                                FileOutputStream(outFile).use { fos ->
                                    while (true) {
                                        val read = zip.read(buffer)
                                        if (read <= 0) break
                                        fos.write(buffer, 0, read)
                                    }
                                }
                            }
                            zip.closeEntry()
                            entry = zip.nextEntry
                        }
                    }
                } ?: error("باز کردن فایل پشتیبان امکان‌پذیر نیست.")

                val manifestFile = listOf(
                    "manifest.json",
                    "darspack_manifest.json",
                    "library.json",
                    "metadata.json"
                ).map { File(tempDir, it) }.firstOrNull { it.exists() }

                if (manifestFile != null) {
                    importUsingManifest(tempDir, manifestFile)
                } else {
                    importFromFolderStructure(tempDir)
                }
            } finally {
                tempDir.deleteRecursively()
            }
        }
    }

    private suspend fun importUsingManifest(rootDir: File, manifestFile: File): BackupImportResult {
        val json = JSONObject(manifestFile.readText(Charsets.UTF_8))
        var coursesCreated = 0
        var importedFiles = 0
        var skippedExisting = 0
        var integrityWarnings = 0

        val coursesJson = json.optJSONArray("courses")
        if (coursesJson != null) {
            for (i in 0 until coursesJson.length()) {
                val obj = coursesJson.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                if (name.isEmpty()) continue
                val norm = PersianTextUtils.normalize(name)
                if (courseDao.findByNormalizedName(norm) == null) {
                    courseDao.insert(
                        CourseEntity(
                            name = name,
                            normalizedName = norm,
                            gradeLevel = obj.optString("gradeLevel", obj.optString("grade_level", "")),
                            academicYear = obj.optString("academicYear", obj.optString("academic_year", JalaliCalendarUtil.currentAcademicYear())),
                            colorHex = obj.optLong("colorHex", 0xFF1E56A0L),
                            usageCount = obj.optInt("usageCount", 0)
                        )
                    )
                    coursesCreated++
                }
            }
        }

        val chaptersJson = json.optJSONArray("chapters")
        if (chaptersJson != null) {
            for (i in 0 until chaptersJson.length()) {
                val obj = chaptersJson.optJSONObject(i) ?: continue
                val courseName = obj.optString("courseName", obj.optString("course_name", "")).trim()
                val title = obj.optString("title").trim()
                if (courseName.isEmpty() || title.isEmpty()) continue
                val course = ensureCourse(courseName, "", "")
                ensureChapter(course.id, title, obj.optInt("orderIndex", i))
            }
        }

        val filesJson = json.optJSONArray("files") ?: JSONArray()
        for (i in 0 until filesJson.length()) {
            val obj = filesJson.optJSONObject(i) ?: continue
            val uuid = obj.optString("uuid").ifBlank { UUID.randomUUID().toString() }
            if (studyFileDao.findByUuid(uuid) != null) {
                skippedExisting++
                continue
            }

            val zipPath = obj.optString("zipPath", obj.optString("path", obj.optString("relative_path", ""))).trimStart('/')
            val sourceFile = File(rootDir, zipPath)
            if (!sourceFile.exists() || !sourceFile.isFile) {
                integrityWarnings++
                continue
            }

            val originalName = obj.optString("originalFileName", obj.optString("original_file_name", sourceFile.name))
            val displayName = obj.optString("displayName", obj.optString("title", originalName.substringBeforeLast('.')))
            val expectedSha = obj.optString("sha256", obj.optString("hash", "")).lowercase()

            val (relativePath, sizeAndHash) = FileInputStream(sourceFile).use { input ->
                storageManager.saveStreamToLibrary(uuid, originalName, input)
            }
            val (sizeBytes, actualSha) = sizeAndHash
            if (expectedSha.isNotBlank() && expectedSha != actualSha) {
                integrityWarnings++
            }

            val courseName = obj.optString("courseName", obj.optString("course_name", "")).trim()
            val chapterTitle = obj.optString("chapterTitle", obj.optString("chapter_title", "")).trim()
            val gradeLevel = obj.optString("gradeLevel", obj.optString("grade_level", ""))
            val academicYear = obj.optString("academicYear", obj.optString("academic_year", JalaliCalendarUtil.currentAcademicYear()))

            val course = if (courseName.isNotEmpty()) {
                val existed = courseDao.findByNormalizedName(PersianTextUtils.normalize(courseName)) != null
                ensureCourse(courseName, gradeLevel, academicYear).also {
                    if (!existed) coursesCreated++
                }
            } else null

            val chapter = if (course != null && chapterTitle.isNotEmpty()) {
                ensureChapter(course.id, chapterTitle, 0)
            } else null

            val ext = obj.optString("fileExtension", originalName.substringAfterLast('.', "")).lowercase()
            val mime = obj.optString("mimeType", storageManager.guessMimeFromName(originalName))
            val category = FileFormatCategory.fromExtensionAndMime(ext, mime)
            val contentType = ContentType.fromAny(
                obj.optString("contentType", obj.optString("content_type", obj.optString("contentTypeFa", "")))
            )
            val notes = obj.optString("notes", "")
            val tagsArray = obj.optJSONArray("tags")
            val tags = if (tagsArray != null) {
                (0 until tagsArray.length()).mapNotNull { tagsArray.optString(it).takeIf { s -> s.isNotBlank() } }.joinToString(", ")
            } else {
                obj.optString("tags", "")
            }
            val extractedText = obj.optString("extractedText", "")
            val searchBlob = buildSearchBlob(
                displayName = displayName,
                originalFileName = originalName,
                courseName = course?.name ?: "",
                chapterTitle = chapter?.title ?: "",
                contentType = contentType,
                gradeLevel = gradeLevel,
                academicYear = academicYear,
                notes = notes,
                tags = tags,
                extractedText = extractedText
            )

            studyFileDao.insert(
                StudyFileEntity(
                    uuid = uuid,
                    displayName = displayName,
                    originalFileName = originalName,
                    normalizedTitle = PersianTextUtils.normalize(displayName),
                    storedRelativePath = relativePath,
                    mimeType = mime,
                    fileExtension = ext,
                    fileCategory = category,
                    sizeBytes = sizeBytes,
                    sha256 = actualSha,
                    courseId = course?.id,
                    chapterId = chapter?.id,
                    contentType = contentType,
                    gradeLevel = gradeLevel,
                    academicYear = academicYear,
                    notes = notes,
                    tags = tags,
                    extractedText = extractedText,
                    normalizedSearchBlob = searchBlob,
                    isFavorite = obj.optBoolean("isFavorite", false),
                    isDeleted = obj.optBoolean("isDeleted", false),
                    deletedAt = if (obj.isNull("deletedAt")) null else obj.optLong("deletedAt"),
                    addedAt = obj.optLong("addedAt", System.currentTimeMillis()),
                    lastOpenedAt = if (obj.isNull("lastOpenedAt")) null else obj.optLong("lastOpenedAt"),
                    openCount = obj.optInt("openCount", 0)
                )
            )
            importedFiles++
        }

        return BackupImportResult(
            importedFilesCount = importedFiles,
            skippedExistingCount = skippedExisting,
            integrityWarningCount = integrityWarnings,
            coursesCreatedCount = coursesCreated,
            usedManifest = true
        )
    }

    private suspend fun importFromFolderStructure(rootDir: File): BackupImportResult {
        var importedFiles = 0
        var coursesCreated = 0
        val allCourses = courseDao.getAllCoursesOnce()

        rootDir.walkTopDown().filter { it.isFile && !it.name.startsWith(".") }.forEach { file ->
            val relSegments = file.relativeTo(rootDir).path.split(File.separatorChar).filter { it.isNotBlank() }
            val courseName = relSegments.getOrNull(0)?.takeIf { relSegments.size >= 2 }
            val chapterTitle = relSegments.getOrNull(1)?.takeIf { relSegments.size >= 3 }

            val course = if (!courseName.isNullOrBlank()) {
                val existed = courseDao.findByNormalizedName(PersianTextUtils.normalize(courseName)) != null
                ensureCourse(courseName, "", JalaliCalendarUtil.currentAcademicYear()).also {
                    if (!existed) coursesCreated++
                }
            } else null
            val chapter = if (course != null && !chapterTitle.isNullOrBlank()) {
                ensureChapter(course.id, chapterTitle, 0)
            } else null

            val uuid = UUID.randomUUID().toString()
            val (relativePath, sizeAndHash) = FileInputStream(file).use { input ->
                storageManager.saveStreamToLibrary(uuid, file.name, input)
            }
            val (sizeBytes, sha256) = sizeAndHash
            val ext = file.extension.lowercase()
            val mime = storageManager.guessMimeFromName(file.name)
            val category = FileFormatCategory.fromExtensionAndMime(ext, mime)
            val analysis = ContentExtractorAndClassifier.extractAndSuggest(
                file = storageManager.resolveStoredFile(relativePath),
                originalFileName = file.name,
                category = category,
                existingCourses = allCourses
            )
            val displayName = file.nameWithoutExtension.ifBlank { file.name }
            val searchBlob = buildSearchBlob(
                displayName = displayName,
                originalFileName = file.name,
                courseName = course?.name ?: "",
                chapterTitle = chapter?.title ?: "",
                contentType = ContentType.OTHER,
                gradeLevel = "",
                academicYear = JalaliCalendarUtil.currentAcademicYear(),
                notes = "",
                tags = "",
                extractedText = analysis.extractedText
            )

            studyFileDao.insert(
                StudyFileEntity(
                    uuid = uuid,
                    displayName = displayName,
                    originalFileName = file.name,
                    normalizedTitle = PersianTextUtils.normalize(displayName),
                    storedRelativePath = relativePath,
                    mimeType = mime,
                    fileExtension = ext,
                    fileCategory = category,
                    sizeBytes = sizeBytes,
                    sha256 = sha256,
                    courseId = course?.id,
                    chapterId = chapter?.id,
                    academicYear = JalaliCalendarUtil.currentAcademicYear(),
                    extractedText = analysis.extractedText,
                    normalizedSearchBlob = searchBlob,
                    suggestedCourseName = if (course == null) analysis.suggestedCourseName else null,
                    suggestedChapterTitle = if (chapter == null) analysis.suggestedChapterTitle else null,
                    suggestedContentType = analysis.suggestedContentType,
                    suggestionConfidence = analysis.confidence
                )
            )
            importedFiles++
        }

        return BackupImportResult(
            importedFilesCount = importedFiles,
            skippedExistingCount = 0,
            integrityWarningCount = 0,
            coursesCreatedCount = coursesCreated,
            usedManifest = false
        )
    }

    private suspend fun ensureCourse(name: String, grade: String, year: String): CourseEntity {
        val norm = PersianTextUtils.normalize(name)
        return courseDao.findByNormalizedName(norm) ?: run {
            val id = courseDao.insert(
                CourseEntity(
                    name = name,
                    normalizedName = norm,
                    gradeLevel = grade,
                    academicYear = year.ifBlank { JalaliCalendarUtil.currentAcademicYear() }
                )
            )
            courseDao.getById(id)!!
        }
    }

    private suspend fun ensureChapter(courseId: Long, title: String, order: Int): ChapterEntity {
        val norm = PersianTextUtils.normalize(title)
        return chapterDao.findByCourseAndTitle(courseId, norm) ?: run {
            val id = chapterDao.insert(
                ChapterEntity(
                    courseId = courseId,
                    title = title,
                    normalizedTitle = norm,
                    orderIndex = order
                )
            )
            ChapterEntity(id = id, courseId = courseId, title = title, normalizedTitle = norm, orderIndex = order)
        }
    }

    companion object {
        fun buildSearchBlob(
            displayName: String,
            originalFileName: String,
            courseName: String,
            chapterTitle: String,
            contentType: ContentType,
            gradeLevel: String,
            academicYear: String,
            notes: String,
            tags: String,
            extractedText: String
        ): String {
            return PersianTextUtils.normalize(
                listOf(
                    displayName,
                    originalFileName,
                    courseName,
                    chapterTitle,
                    contentType.labelFa,
                    gradeLevel,
                    academicYear,
                    notes,
                    tags,
                    extractedText.take(6_000)
                ).joinToString(" ")
            )
        }
    }
}
