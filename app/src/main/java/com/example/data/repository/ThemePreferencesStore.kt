package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppFontStyle
import com.example.data.model.AppThemeMode
import com.example.data.model.ReaderThemeMode
import com.example.data.model.ReaderViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themeDataStore by preferencesDataStore(name = "bookshelf_theme_prefs")

class ThemePreferencesStore(private val context: Context) {

    private val appThemeKey = stringPreferencesKey("app_theme")
    private val readerThemeKey = stringPreferencesKey("reader_theme")
    private val languageTagKey = stringPreferencesKey("preferred_language_tag")
    private val readerViewModeKey = stringPreferencesKey("reader_view_mode")
    private val fontScaleKey = floatPreferencesKey("font_scale")
    private val appFontStyleKey = stringPreferencesKey("app_font_style")

    val appThemeFlow: Flow<AppThemeMode> = context.themeDataStore.data.map { prefs ->
        AppThemeMode.fromRaw(prefs[appThemeKey])
    }

    val readerThemeFlow: Flow<ReaderThemeMode> = context.themeDataStore.data.map { prefs ->
        ReaderThemeMode.fromRaw(prefs[readerThemeKey])
    }

    val languageTagFlow: Flow<String> = context.themeDataStore.data.map { prefs ->
        prefs[languageTagKey] ?: "en"
    }

    val readerViewModeFlow: Flow<ReaderViewMode> = context.themeDataStore.data.map { prefs ->
        ReaderViewMode.fromRaw(prefs[readerViewModeKey])
    }

    val fontScaleFlow: Flow<Float> = context.themeDataStore.data.map { prefs ->
        (prefs[fontScaleKey] ?: 1.0f).coerceIn(0.85f, 1.35f)
    }

    val appFontStyleFlow: Flow<AppFontStyle> = context.themeDataStore.data.map { prefs ->
        AppFontStyle.fromRaw(prefs[appFontStyleKey])
    }

    suspend fun setAppTheme(mode: AppThemeMode) {
        context.themeDataStore.edit { prefs ->
            prefs[appThemeKey] = mode.name
        }
    }

    suspend fun setReaderTheme(mode: ReaderThemeMode) {
        context.themeDataStore.edit { prefs ->
            prefs[readerThemeKey] = mode.name
        }
    }

    suspend fun setPreferredLanguageTag(tag: String) {
        context.themeDataStore.edit { prefs ->
            prefs[languageTagKey] = tag.ifBlank { "en" }
        }
    }

    suspend fun setReaderViewMode(mode: ReaderViewMode) {
        context.themeDataStore.edit { prefs ->
            prefs[readerViewModeKey] = mode.name
        }
    }

    suspend fun setFontScale(scale: Float) {
        context.themeDataStore.edit { prefs ->
            prefs[fontScaleKey] = scale.coerceIn(0.85f, 1.35f)
        }
    }

    suspend fun setAppFontStyle(style: AppFontStyle) {
        context.themeDataStore.edit { prefs ->
            prefs[appFontStyleKey] = style.name
        }
    }
}
