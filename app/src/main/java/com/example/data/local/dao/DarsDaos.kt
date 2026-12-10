/*
 * DarsPack Android (درسپک)
 * Copyright (C) 2025-2026 DarsPack Contributors (AFG473319 & Android Port Contributors)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.ChapterEntity
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.StudyFileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CourseDao {
    @Query("SELECT * FROM courses ORDER BY usageCount DESC, createdAt DESC")
    fun observeAllCourses(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses ORDER BY usageCount DESC, createdAt DESC")
    suspend fun getAllCoursesOnce(): List<CourseEntity>

    @Query("SELECT * FROM courses WHERE normalizedName = :normalizedName LIMIT 1")
    suspend fun findByNormalizedName(normalizedName: String): CourseEntity?

    @Query("SELECT * FROM courses WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CourseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(course: CourseEntity): Long

    @Update
    suspend fun update(course: CourseEntity)

    @Delete
    suspend fun delete(course: CourseEntity)

    @Query("UPDATE courses SET usageCount = usageCount + 1 WHERE id = :courseId")
    suspend fun incrementUsage(courseId: Long)
}

@Dao
interface ChapterDao {
    @Query("SELECT * FROM chapters ORDER BY orderIndex ASC, createdAt ASC")
    fun observeAllChapters(): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters WHERE courseId = :courseId ORDER BY orderIndex ASC, createdAt ASC")
    fun observeChaptersForCourse(courseId: Long): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters ORDER BY orderIndex ASC, createdAt ASC")
    suspend fun getAllChaptersOnce(): List<ChapterEntity>

    @Query("SELECT * FROM chapters WHERE courseId = :courseId AND normalizedTitle = :normalizedTitle LIMIT 1")
    suspend fun findByCourseAndTitle(courseId: Long, normalizedTitle: String): ChapterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(chapter: ChapterEntity): Long

    @Update
    suspend fun update(chapter: ChapterEntity)

    @Delete
    suspend fun delete(chapter: ChapterEntity)
}

@Dao
interface StudyFileDao {
    @Query("SELECT * FROM study_files WHERE isDeleted = 0 ORDER BY addedAt DESC")
    fun observeActiveFiles(): Flow<List<StudyFileEntity>>

    @Query("SELECT * FROM study_files WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    fun observeDeletedFiles(): Flow<List<StudyFileEntity>>

    @Query("SELECT * FROM study_files ORDER BY addedAt DESC")
    suspend fun getAllFilesOnce(): List<StudyFileEntity>

    @Query("SELECT * FROM study_files WHERE isDeleted = 0 ORDER BY addedAt DESC")
    suspend fun getActiveFilesOnce(): List<StudyFileEntity>

    @Query("SELECT * FROM study_files WHERE id = :id LIMIT 1")
    fun observeFileById(id: Long): Flow<StudyFileEntity?>

    @Query("SELECT * FROM study_files WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): StudyFileEntity?

    @Query("SELECT * FROM study_files WHERE uuid = :uuid LIMIT 1")
    suspend fun findByUuid(uuid: String): StudyFileEntity?

    @Query("SELECT * FROM study_files WHERE sha256 = :sha256 AND isDeleted = 0")
    suspend fun findActiveBySha256(sha256: String): List<StudyFileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(file: StudyFileEntity): Long

    @Update
    suspend fun update(file: StudyFileEntity)

    @Query("UPDATE study_files SET isDeleted = 1, deletedAt = :deletedAt WHERE id IN (:ids)")
    suspend fun softDeleteByIds(ids: List<Long>, deletedAt: Long)

    @Query("UPDATE study_files SET isDeleted = 0, deletedAt = NULL WHERE id IN (:ids)")
    suspend fun restoreByIds(ids: List<Long>)

    @Query("DELETE FROM study_files WHERE id IN (:ids)")
    suspend fun hardDeleteByIds(ids: List<Long>)

    @Query("DELETE FROM study_files WHERE isDeleted = 1")
    suspend fun emptyTrash()

    @Query("UPDATE study_files SET lastOpenedAt = :openedAt, openCount = openCount + 1 WHERE id = :id")
    suspend fun recordOpen(id: Long, openedAt: Long)

    @Query("UPDATE study_files SET isFavorite = NOT isFavorite WHERE id = :id")
    suspend fun toggleFavorite(id: Long)
}
