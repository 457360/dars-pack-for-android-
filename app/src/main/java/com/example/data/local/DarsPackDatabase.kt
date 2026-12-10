/*
 * DarsPack Android (درسپک)
 * Copyright (C) 2025-2026 DarsPack Contributors (AFG473319 & Android Port Contributors)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.data.local.dao.ChapterDao
import com.example.data.local.dao.CourseDao
import com.example.data.local.dao.StudyFileDao
import com.example.data.local.entity.ChapterEntity
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.StudyFileEntity
import com.example.domain.model.ContentType
import com.example.domain.model.FileFormatCategory

class DarsTypeConverters {
    @TypeConverter
    fun fromContentType(value: ContentType): String = value.name

    @TypeConverter
    fun toContentType(value: String): ContentType =
        runCatching { ContentType.valueOf(value) }.getOrDefault(ContentType.OTHER)

    @TypeConverter
    fun fromFileCategory(value: FileFormatCategory): String = value.name

    @TypeConverter
    fun toFileCategory(value: String): FileFormatCategory =
        runCatching { FileFormatCategory.valueOf(value) }.getOrDefault(FileFormatCategory.OTHER)
}

@Database(
    entities = [CourseEntity::class, ChapterEntity::class, StudyFileEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(DarsTypeConverters::class)
abstract class DarsPackDatabase : RoomDatabase() {
    abstract fun courseDao(): CourseDao
    abstract fun chapterDao(): ChapterDao
    abstract fun studyFileDao(): StudyFileDao

    companion object {
        @Volatile
        private var INSTANCE: DarsPackDatabase? = null

        fun getInstance(context: Context): DarsPackDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DarsPackDatabase::class.java,
                    "darspack_library.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
