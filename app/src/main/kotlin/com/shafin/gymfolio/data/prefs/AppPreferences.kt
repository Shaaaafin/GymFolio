package com.shafin.gymfolio.data.prefs

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class AccentPreset(val label: String, val darkHex: Long, val lightHex: Long) {
    LIME("Lime", 0xFFA3E635, 0xFF65A30D),
    GREEN("Green", 0xFF30D158, 0xFF26A847),
    BLUE("Blue", 0xFF0A84FF, 0xFF0066CC),
    ORANGE("Orange", 0xFFFF9F0A, 0xFFD97706),
    PURPLE("Purple", 0xFFBF5AF2, 0xFF7E22CE),
}
enum class ArtTheme { AUTO, DARK, LIGHT }
enum class HeightUnit { CM, FT }
enum class BodyFigure { MALE, FEMALE }
enum class HeatmapPalette { RED_HEAT, ACCENT }
enum class SetBoxSize { SLIM, MEDIUM, TALL }

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val amoledDark: Boolean = true,
    val dynamicColor: Boolean = true,
    val accentPreset: AccentPreset = AccentPreset.LIME,
    val artTheme: ArtTheme = ArtTheme.AUTO,
    val heightUnit: HeightUnit = HeightUnit.CM,
    val bodyFigure: BodyFigure = BodyFigure.MALE,
    val heatmapPalette: HeatmapPalette = HeatmapPalette.RED_HEAT,
    val restTimerEnabled: Boolean = false,
    val restDefaultSec: Int = 90,
    val setBoxSize: SetBoxSize = SetBoxSize.SLIM,
    val userName: String = "",
    val userAge: Int? = null,
    val onboardingDone: Boolean = false,
)
