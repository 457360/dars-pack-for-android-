/*
 * DarsPack Android (درسپک)
 * Copyright (C) 2025-2026 DarsPack Contributors (AFG473319 & Android Port Contributors)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.ContentType
import com.example.domain.model.FileFormatCategory
import java.util.UUID

@Entity(
    tableName = "courses",
    indices = [Index(value = ["normalizedName"])]
)
data class CourseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val normalizedName: String,
    val gradeLevel: String = "",
    val academicYear: String = "",
    val colorHex: Long = 0xFF1E56A0L,
    val usageCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chapters",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["courseId"]), Index(value = ["normalizedTitle"])]
)
data class ChapterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val title: String,
    val normalizedTitle: String,
    val orderIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "study_files",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = ChapterEntity::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["courseId"]),
        Index(value = ["chapterId"]),
        Index(value = ["sha256"]),
        Index(value = ["isDeleted"]),
        Index(value = ["uuid"], unique = true)
    ]
)
data class StudyFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val displayName: String,
    val originalFileName: String,
    val normalizedTitle: String,
    val storedRelativePath: String,
    val mimeType: String,
    val fileExtension: String,
    val fileCategory: FileFormatCategory,
    val sizeBytes: Long,
    val sha256: String,
    val courseId: Long? = null,
    val chapterId: Long? = null,
    val contentType: ContentType = ContentType.OTHER,
    val gradeLevel: String = "",
    val academicYear: String = "",
    val notes: String = "",
    val tags: String = "",
    val extractedText: String = "",
    val normalizedSearchBlob: String = "",
    val suggestedCourseName: String? = null,
    val suggestedChapterTitle: String? = null,
    val suggestedContentType: ContentType? = null,
    val suggestionConfidence: Float = 0f,
    val suggestionDismissed: Boolean = false,
    val isFavorite: Boolean = false,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val addedAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long? = null,
    val openCount: Int = 0
)
