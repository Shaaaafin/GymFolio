package com.shafin.gymfolio.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/**
 * Centralized Material 3 motion tokens for GymFolio.
 * All transitions stay strictly on GPU-composited properties (alpha, scale, translation)
 * and automatically respect the Android system "Remove animations" setting.
 */
object GymFolioMotion {
    const val TAB_CROSSFADE_MS = 160
    const val FULLSCREEN_ENTER_MS = 220
    const val FULLSCREEN_EXIT_MS = 180
    const val MICRO_COLOR_MS = 140

    val SpringSnappyFloat = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    val SpringSnappyDp = spring<Dp>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    val SpringSnappyOffset = spring<IntOffset>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    val SpringSnappyIntSize = spring<IntSize>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    val FullscreenSlideDistance: Dp = 24.dp

    fun isReducedMotion(context: Context): Boolean = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }.getOrDefault(false)
}
