package com.shafin.gymfolio.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.shafin.gymfolio.data.prefs.AccentPreset
import com.shafin.gymfolio.data.prefs.AppPreferences
import com.shafin.gymfolio.data.prefs.ThemeMode

@Immutable
data class GymFolioPalette(
    val isDark: Boolean,
    val background: Color,
    val barBackground: Color,
    val cardSurface: Color,
    val surfaceHigh: Color,
    val surfaceHighest: Color,
    val label: Color,
    val labelSecondary: Color,
    val labelTertiary: Color,
    val hairline: Color,
    val accent: Color,
    val onAccent: Color,
    val accentInk: Color,
    val accentSoft: Color,
    val danger: Color,
    val endBg: Color,
    val goldInk: Color,
    val cyan: Color,
)

val LocalGymFolioPalette = staticCompositionLocalOf {
    GymFolioPalette(
        isDark = true,
        background = Color(0xFF000000),
        barBackground = Color(0xFF0C0D10),
        cardSurface = Color(0xFF16171B),
        surfaceHigh = Color(0xFF22242A),
        surfaceHighest = Color(0xFF2E3139),
        label = Color.White,
        labelSecondary = Color(0xADEBEBF5),
        labelTertiary = Color(0x75EBEBF5),
        hairline = Color(0x2994A3B8),
        accent = Color(0xFFA3E635),
        onAccent = Color(0xFF0C0E12),
        accentInk = Color(0xFFA3E635),
        accentSoft = Color(0x29A3E635),
        danger = Color(0xFFFF453A),
        endBg = Color(0xFF3B1719),
        goldInk = Color(0xFFFFD60A),
        cyan = Color(0xFF40C8E0),
    )
}

object GymFolioThemeDefaults {
    val palette: GymFolioPalette
        @Composable get() = LocalGymFolioPalette.current
}

private fun presetDarkColors(preset: AccentPreset): Triple<Color, Color, Color> = when (preset) {
    AccentPreset.LIME -> Triple(Color(0xFFA3E635), Color(0xFF0C0E12), Color(0xFFA3E635))
    AccentPreset.GREEN -> Triple(Color(0xFF30D158), Color(0xFF000000), Color(0xFF30D158))
    AccentPreset.BLUE -> Triple(Color(0xFF0A84FF), Color(0xFFFFFFFF), Color(0xFF4DA3FF))
    AccentPreset.ORANGE -> Triple(Color(0xFFFF9F0A), Color(0xFF000000), Color(0xFFFF9F0A))
    AccentPreset.PURPLE -> Triple(Color(0xFFBF5AF2), Color(0xFFFFFFFF), Color(0xFFD28AFF))
}

private fun presetLightColors(preset: AccentPreset): Triple<Color, Color, Color> = when (preset) {
    AccentPreset.LIME -> Triple(Color(0xFF65A30D), Color(0xFFFFFFFF), Color(0xFF3F6212))
    AccentPreset.GREEN -> Triple(Color(0xFF26A847), Color(0xFFFFFFFF), Color(0xFF007A2C))
    AccentPreset.BLUE -> Triple(Color(0xFF0A84FF), Color(0xFFFFFFFF), Color(0xFF005ECB))
    AccentPreset.ORANGE -> Triple(Color(0xFFE07A00), Color(0xFFFFFFFF), Color(0xFFB24B00))
    AccentPreset.PURPLE -> Triple(Color(0xFF9333EA), Color(0xFFFFFFFF), Color(0xFF7E22CE))
}

@Composable
fun GymFolioTheme(
    prefs: AppPreferences,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (prefs.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val useDynamic = prefs.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dynamicScheme: ColorScheme? = if (useDynamic) {
        if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null

    val (acc, onAcc, accInk) = if (dynamicScheme != null) {
        Triple(dynamicScheme.primary, dynamicScheme.onPrimary, dynamicScheme.primary)
    } else if (useDark) {
        presetDarkColors(prefs.accentPreset)
    } else {
        presetLightColors(prefs.accentPreset)
    }

    val bg = when {
        useDark && prefs.amoledDark -> Color(0xFF000000)
        useDark -> Color(0xFF111318)
        else -> Color(0xFFF1F3F8)
    }
    val barBg = when {
        useDark && prefs.amoledDark -> Color(0xFF0C0D10)
        useDark -> Color(0xFF171A21)
        else -> Color(0xFFF8F9FC)
    }
    val cardBg = when {
        useDark && prefs.amoledDark -> Color(0xFF16171B)
        useDark -> Color(0xFF1D212A)
        else -> Color(0xFFFFFFFF)
    }
    val highBg = when {
        useDark && prefs.amoledDark -> Color(0xFF22242A)
        useDark -> Color(0xFF272C37)
        else -> Color(0xFFE9ECF3)
    }
    val highestBg = when {
        useDark && prefs.amoledDark -> Color(0xFF2E3139)
        useDark -> Color(0xFF333947)
        else -> Color(0xFFDCE0EA)
    }

    val palette = GymFolioPalette(
        isDark = useDark,
        background = bg,
        barBackground = barBg,
        cardSurface = cardBg,
        surfaceHigh = highBg,
        surfaceHighest = highestBg,
        label = if (useDark) Color.White else Color(0xFF111318),
        labelSecondary = if (useDark) Color(0xADEBEBF5) else Color(0xB81C202A),
        labelTertiary = if (useDark) Color(0x75EBEBF5) else Color(0x801C202A),
        hairline = if (useDark) Color(0x2B94A3B8) else Color(0x1F1C202A),
        accent = acc,
        onAccent = onAcc,
        accentInk = accInk,
        accentSoft = acc.copy(alpha = if (useDark) 0.16f else 0.14f),
        danger = if (useDark) Color(0xFFFF453A) else Color(0xFFD70015),
        endBg = if (useDark) Color(0xFF3B1719) else Color(0xFFFEE2E2),
        goldInk = if (useDark) Color(0xFFFFD60A) else Color(0xFF8A5A00),
        cyan = if (useDark) Color(0xFF40C8E0) else Color(0xFF008198),
    )

    val colorScheme = if (useDark) {
        (dynamicScheme ?: darkColorScheme()).copy(
            primary = acc,
            onPrimary = onAcc,
            background = bg,
            surface = cardBg,
            surfaceVariant = highBg,
            onBackground = palette.label,
            onSurface = palette.label,
            onSurfaceVariant = palette.labelSecondary,
            error = palette.danger,
        )
    } else {
        (dynamicScheme ?: lightColorScheme()).copy(
            primary = acc,
            onPrimary = onAcc,
            background = bg,
            surface = cardBg,
            surfaceVariant = highBg,
            onBackground = palette.label,
            onSurface = palette.label,
            onSurfaceVariant = palette.labelSecondary,
            error = palette.danger,
        )
    }

    CompositionLocalProvider(LocalGymFolioPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
