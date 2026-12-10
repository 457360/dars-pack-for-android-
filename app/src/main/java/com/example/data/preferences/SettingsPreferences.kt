/*
 * DarsPack Android (درسپک)
 * Copyright (C) 2025-2026 DarsPack Contributors (AFG473319 & Android Port Contributors)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ThemeMode
import com.example.domain.util.JalaliCalendarUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.darsDataStore by preferencesDataStore(name = "darspack_settings")

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultAcademicYear: String = JalaliCalendarUtil.currentAcademicYear(),
    val autoSuggestEnabled: Boolean = true
)

class SettingsPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_ACADEMIC_YEAR = stringPreferencesKey("default_academic_year")
        val AUTO_SUGGEST_ENABLED = booleanPreferencesKey("auto_suggest_enabled")
    }

    val settingsFlow: Flow<UserSettings> = context.darsDataStore.data.map { prefs ->
        val theme = runCatching {
            ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)
        UserSettings(
            themeMode = theme,
            defaultAcademicYear = prefs[Keys.DEFAULT_ACADEMIC_YEAR] ?: JalaliCalendarUtil.currentAcademicYear(),
            autoSuggestEnabled = prefs[Keys.AUTO_SUGGEST_ENABLED] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.darsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultAcademicYear(year: String) {
        context.darsDataStore.edit { it[Keys.DEFAULT_ACADEMIC_YEAR] = year }
    }

    suspend fun setAutoSuggestEnabled(enabled: Boolean) {
        context.darsDataStore.edit { it[Keys.AUTO_SUGGEST_ENABLED] = enabled }
    }
}
