/*
 * DarsPack Android (درسپک)
 * Copyright (C) 2025-2026 DarsPack Contributors (AFG473319 & Android Port Contributors)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.example.data.storage

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.example.data.local.entity.StudyFileEntity
import com.example.domain.model.FileFormatCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.UUID

data class StoredFileInfo(
    val uuid: String,
    val originalFileName: String,
    val displayName: String,
    val storedRelativePath: String,
    val mimeType: String,
    val fileExtension: String,
    val fileCategory: FileFormatCategory,
    val sizeBytes: Long,
    val sha256: String,
    val absoluteFile: File
)

data class IntegrityReport(
    val totalChecked: Int,
    val validCount: Int,
    val corruptedFiles: List<StudyFileEntity>,
    val missingFiles: List<StudyFileEntity>
)

class FileStorageManager(private val context: Context) {

    private val libraryDir: File
        get() = File(context.filesDir, "darspack_library").apply { if (!exists()) mkdirs() }

    private val exportsDir: File
        get() = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }

    fun resolveStoredFile(relativePath: String): File {
        return File(libraryDir, relativePath)
    }

    fun getShareUri(relativePath: String): Uri? {
        val file = resolveStoredFile(relativePath)
        if (!file.exists()) return null
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun getExportShareUri(file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun createTempExportFile(fileName: String): File {
        return File(exportsDir, fileName)
    }

    suspend fun importFromUri(uri: Uri): Result<StoredFileInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val originalName = queryDisplayName(uri)
                ?: "file_${System.currentTimeMillis()}"
            val mimeType = resolver.getType(uri) ?: guessMimeFromName(originalName)
            val extension = extractExtension(originalName, mimeType)
            val finalFileName = if (originalName.contains('.')) {
                originalName
            } else if (extension.isNotBlank()) {
                "$originalName.$extension"
            } else {
                originalName
            }
            val uuid = UUID.randomUUID().toString()
            val safeName = sanitizeFileName(finalFileName)
            val relativePath = "${uuid}_$safeName"
            val destination = File(libraryDir, relativePath)

            val digest = MessageDigest.getInstance("SHA-256")
            var totalBytes = 0L

            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destination).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        digest.update(buffer, 0, read)
                        output.write(buffer, 0, read)
                        totalBytes += read
                    }
                    output.flush()
                }
            } ?: error("دسترسی به فایل انتخاب‌شده امکان‌پذیر نیست.")

            val sha256 = digest.digest().joinToString("") { "%02x".format(it) }
            val displayName = finalFileName.substringBeforeLast('.', finalFileName).ifBlank { finalFileName }
            val category = FileFormatCategory.fromExtensionAndMime(extension, mimeType)

            StoredFileInfo(
                uuid = uuid,
                originalFileName = finalFileName,
                displayName = displayName,
                storedRelativePath = relativePath,
                mimeType = mimeType,
                fileExtension = extension,
                fileCategory = category,
                sizeBytes = totalBytes,
                sha256 = sha256,
                absoluteFile = destination
            )
        }
    }

    suspend fun saveStreamToLibrary(
        uuid: String,
        originalFileName: String,
        inputStream: InputStream
    ): Pair<String, Pair<Long, String>> = withContext(Dispatchers.IO) {
        val safeName = sanitizeFileName(originalFileName)
        val relativePath = "${uuid}_$safeName"
        val destination = File(libraryDir, relativePath)
        val digest = MessageDigest.getInstance("SHA-256")
        var totalBytes = 0L

        FileOutputStream(destination).use { output ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = inputStream.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
                output.write(buffer, 0, read)
                totalBytes += read
            }
            output.flush()
        }
        val sha256 = digest.digest().joinToString("") { "%02x".format(it) }
        relativePath to (totalBytes to sha256)
    }

    suspend fun deletePhysicalFile(relativePath: String): Boolean = withContext(Dispatchers.IO) {
        val file = resolveStoredFile(relativePath)
        if (file.exists()) file.delete() else true
    }

    suspend fun computeSha256(file: File): String = withContext(Dispatchers.IO) {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }

    suspend fun verifyIntegrity(files: List<StudyFileEntity>): IntegrityReport = withContext(Dispatchers.IO) {
        var valid = 0
        val corrupted = mutableListOf<StudyFileEntity>()
        val missing = mutableListOf<StudyFileEntity>()
        for (item in files) {
            val physical = resolveStoredFile(item.storedRelativePath)
            if (!physical.exists()) {
                missing += item
            } else {
                val actualHash = runCatching { computeSha256(physical) }.getOrNull()
                if (actualHash == item.sha256) {
                    valid++
                } else {
                    corrupted += item
                }
            }
        }
        IntegrityReport(
            totalChecked = files.size,
            validCount = valid,
            corruptedFiles = corrupted,
            missingFiles = missing
        )
    }

    private fun queryDisplayName(uri: Uri): String? {
        val fromCursor = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
        return fromCursor?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
    }

    fun guessMimeFromName(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: when (ext) {
            "pdf" -> "application/pdf"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "doc" -> "application/msword"
            "md" -> "text/markdown"
            "txt" -> "text/plain"
            else -> "application/octet-stream"
        }
    }

    private fun extractExtension(fileName: String, mimeType: String): String {
        val fromName = fileName.substringAfterLast('.', "").lowercase()
        if (fromName.isNotBlank() && fromName != fileName.lowercase()) return fromName
        return MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)?.lowercase() ?: ""
    }

    private fun sanitizeFileName(name: String): String {
        return name.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(120).ifBlank { "document" }
    }
}
