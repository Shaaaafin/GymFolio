package com.shafin.gymfolio.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gymFolioDataStore by preferencesDataStore(name = "gymfolio_preferences")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AMOLED_DARK = booleanPreferencesKey("amoled_dark")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val ART_THEME = stringPreferencesKey("art_theme")
        val HEIGHT_UNIT = stringPreferencesKey("height_unit")
        val BODY_FIGURE = stringPreferencesKey("body_figure")
        val HEATMAP_PALETTE = stringPreferencesKey("heatmap_palette")
        val REST_TIMER_ENABLED = booleanPreferencesKey("rest_timer_enabled")
        val REST_DEFAULT_SEC = intPreferencesKey("rest_default_sec")
        val SET_BOX_SIZE = stringPreferencesKey("set_box_size")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_AGE = intPreferencesKey("user_age")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    }

    val preferences: Flow<AppPreferences> = context.gymFolioDataStore.data.map { p ->
        AppPreferences(
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: "") }.getOrDefault(ThemeMode.DARK),
            amoledDark = p[Keys.AMOLED_DARK] ?: true,
            dynamicColor = p[Keys.DYNAMIC_COLOR] ?: true,
            accentPreset = runCatching { AccentPreset.valueOf(p[Keys.ACCENT_PRESET] ?: "") }.getOrDefault(AccentPreset.LIME),
            artTheme = runCatching { ArtTheme.valueOf(p[Keys.ART_THEME] ?: "") }.getOrDefault(ArtTheme.AUTO),
            heightUnit = runCatching { HeightUnit.valueOf(p[Keys.HEIGHT_UNIT] ?: "") }.getOrDefault(HeightUnit.CM),
            bodyFigure = runCatching { BodyFigure.valueOf(p[Keys.BODY_FIGURE] ?: "") }.getOrDefault(BodyFigure.MALE),
            heatmapPalette = runCatching { HeatmapPalette.valueOf(p[Keys.HEATMAP_PALETTE] ?: "") }.getOrDefault(HeatmapPalette.RED_HEAT),
            restTimerEnabled = p[Keys.REST_TIMER_ENABLED] ?: false,
            restDefaultSec = p[Keys.REST_DEFAULT_SEC] ?: 90,
            setBoxSize = runCatching { SetBoxSize.valueOf(p[Keys.SET_BOX_SIZE] ?: "") }.getOrDefault(SetBoxSize.SLIM),
            userName = p[Keys.USER_NAME] ?: "",
            userAge = p[Keys.USER_AGE],
            onboardingDone = p[Keys.ONBOARDING_DONE] ?: false,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) = context.gymFolioDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setAmoledDark(enabled: Boolean) = context.gymFolioDataStore.edit { it[Keys.AMOLED_DARK] = enabled }
    suspend fun setDynamicColor(enabled: Boolean) = context.gymFolioDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    suspend fun setAccentPreset(preset: AccentPreset) = context.gymFolioDataStore.edit {
        it[Keys.DYNAMIC_COLOR] = false
        it[Keys.ACCENT_PRESET] = preset.name
    }
    suspend fun setArtTheme(theme: ArtTheme) = context.gymFolioDataStore.edit { it[Keys.ART_THEME] = theme.name }
    suspend fun setHeightUnit(unit: HeightUnit) = context.gymFolioDataStore.edit { it[Keys.HEIGHT_UNIT] = unit.name }
    suspend fun setBodyFigure(figure: BodyFigure) = context.gymFolioDataStore.edit { it[Keys.BODY_FIGURE] = figure.name }
    suspend fun setHeatmapPalette(palette: HeatmapPalette) = context.gymFolioDataStore.edit { it[Keys.HEATMAP_PALETTE] = palette.name }
    suspend fun setRestTimerEnabled(enabled: Boolean) = context.gymFolioDataStore.edit { it[Keys.REST_TIMER_ENABLED] = enabled }
    suspend fun setRestDefaultSec(seconds: Int) = context.gymFolioDataStore.edit { it[Keys.REST_DEFAULT_SEC] = seconds }
    suspend fun setSetBoxSize(size: SetBoxSize) = context.gymFolioDataStore.edit { it[Keys.SET_BOX_SIZE] = size.name }
    suspend fun setUserProfile(name: String, age: Int?, onboardingDone: Boolean = true) = context.gymFolioDataStore.edit {
        it[Keys.USER_NAME] = name.trim()
        if (age != null && age > 0) it[Keys.USER_AGE] = age else it.remove(Keys.USER_AGE)
        it[Keys.ONBOARDING_DONE] = onboardingDone
    }
}
