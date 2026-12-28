package com.shafin.gymfolio.ui.components

import android.graphics.RectF
import android.graphics.Region
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shafin.gymfolio.data.assets.BodyFigurePaths
import com.shafin.gymfolio.data.assets.BodySidePaths
import com.shafin.gymfolio.domain.MuscleMapMapping
import com.shafin.gymfolio.domain.MuscleSlugBreakdown
import com.shafin.gymfolio.ui.theme.GymFolioThemeDefaults
import kotlin.math.roundToInt

enum class BodyMapViewMode { BOTH, FRONT, BACK }

private val RED_HEAT = listOf(
    Color(0xFFFCA5A5),
    Color(0xFFF87171),
    Color(0xFFEF4444),
    Color(0xFFDC2626),
    Color(0xFF991B1B),
)

/**
 * Interactive MIT MuscleMap Canvas component (GM-401).
 * Supports Front/Back side-by-side or single-side zoom view, Red Heat or Accent palette,
 * exact path hit-testing, and an optional Expand button.
 */
@Composable
fun MuscleMapView(
    bodyPaths: BodyFigurePaths?,
    breakdown: Map<String, MuscleSlugBreakdown>,
    isRedHeat: Boolean,
    selectedSlug: String? = null,
    viewMode: BodyMapViewMode = BodyMapViewMode.BOTH,
    mini: Boolean = false,
    showExpandButton: Boolean = false,
    onTapMuscle: ((String) -> Unit)? = null,
    onExpand: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = GymFolioThemeDefaults.palette
    if (bodyPaths == null) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            if (!mini) {
                Text("Loading muscle map…", color = palette.labelTertiary, fontSize = 12.sp)
            }
        }
        return
    }

    val silColor = if (palette.isDark) Color.White.copy(alpha = if (mini) 0.22f else 0.14f) else Color(0xFFD1D5DB)
    val baseMuscleColor = if (palette.isDark) Color.White.copy(alpha = if (mini) 0.16f else 0.20f) else Color(0xFFE5E7EB)
    val strokeColor = if (palette.isDark) Color.Black.copy(alpha = 0.68f) else Color(0x47111827)

    fun heatColor(level: Int): Color {
        if (level <= 0) return baseMuscleColor
        val idx = (level - 1).coerceIn(0, 3)
        return if (isRedHeat) {
            RED_HEAT[level.coerceIn(0, 4)]
        } else {
            val alphas = listOf(0.32f, 0.54f, 0.78f, 1.0f)
            palette.accent.copy(alpha = alphas[idx])
        }
    }

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .onSizeChanged { canvasSize = it }
                .then(
                    if (onTapMuscle != null) {
                        Modifier.pointerInput(bodyPaths, viewMode, canvasSize) {
                            detectTapGestures { tap ->
                                val hit = hitTestMuscle(tap, canvasSize, bodyPaths, viewMode)
                                if (hit != null) onTapMuscle(hit)
                            }
                        }
                    } else Modifier,
                ),
        ) {
            val sides = when (viewMode) {
                BodyMapViewMode.BOTH -> listOf(bodyPaths.front, bodyPaths.back)
                BodyMapViewMode.FRONT -> listOf(bodyPaths.front)
                BodyMapViewMode.BACK -> listOf(bodyPaths.back)
            }
            val gap = if (sides.size == 2) (if (mini) 4.dp.toPx() else 12.dp.toPx()) else 0f
            val slotW = (size.width - gap) / sides.size
            val slotH = size.height

            sides.forEachIndexed { idx, side ->
                val vb = side.viewBox
                val sc = minOf(slotW / vb.width, slotH / vb.height)
                val ox = idx * (slotW + gap) + (slotW - vb.width * sc) / 2f - vb.minX * sc
                val oy = (slotH - vb.height * sc) / 2f - vb.minY * sc

                translate(ox, oy) {
                    scale(sc, sc, pivot = Offset.Zero) {
                        for ((slug, paths) in side.muscles) {
                            val isSil = slug in MuscleMapMapping.SILHOUETTE_ONLY_SLUGS
                            val level = breakdown[slug]?.level ?: 0
                            val fill = if (isSil) silColor else heatColor(level)
                            val isSelected = selectedSlug == slug
                            val sw = when {
                                isSelected -> 6f
                                mini -> 2.2f
                                else -> 1.8f
                            }
                            val scColor = if (isSelected) palette.label else strokeColor
                            for (p in paths) {
                                drawPath(path = p, color = fill)
                                if (!mini || level > 0 || isSelected) {
                                    drawPath(path = p, color = scColor, style = Stroke(width = sw))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showExpandButton && onExpand != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceHigh)
                    .clickable(onClick = onExpand),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = GymFolioIcons.Expand,
                    contentDescription = "Expand muscle map",
                    tint = palette.label,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

private fun hitTestMuscle(
    tap: Offset,
    canvasSize: IntSize,
    bodyPaths: BodyFigurePaths,
    viewMode: BodyMapViewMode,
): String? {
    if (canvasSize.width == 0 || canvasSize.height == 0) return null
    val sides: List<BodySidePaths> = when (viewMode) {
        BodyMapViewMode.BOTH -> listOf(bodyPaths.front, bodyPaths.back)
        BodyMapViewMode.FRONT -> listOf(bodyPaths.front)
        BodyMapViewMode.BACK -> listOf(bodyPaths.back)
    }
    val gap = if (sides.size == 2) 32f else 0f
    val slotW = (canvasSize.width.toFloat() - gap) / sides.size
    val slotH = canvasSize.height.toFloat()
    val sideIdx = if (sides.size == 2 && tap.x > slotW + gap / 2f) 1 else 0
    val side = sides[sideIdx]
    val vb = side.viewBox
    val sc = minOf(slotW / vb.width, slotH / vb.height)
    val ox = sideIdx * (slotW + gap) + (slotW - vb.width * sc) / 2f - vb.minX * sc
    val oy = (slotH - vb.height * sc) / 2f - vb.minY * sc

    val vx = ((tap.x - ox) / sc).roundToInt()
    val vy = ((tap.y - oy) / sc).roundToInt()
    val bounds = RectF()
    val region = Region()
    val clip = Region(vx - 10, vy - 10, vx + 10, vy + 10)

    for ((slug, paths) in side.muscles) {
        if (slug in MuscleMapMapping.SILHOUETTE_ONLY_SLUGS) continue
        for (p in paths) {
            val androidPath: android.graphics.Path = p.asAndroidPath()
            androidPath.computeBounds(bounds, true)
            if (vx in (bounds.left.toInt() - 10)..(bounds.right.toInt() + 10) &&
                vy in (bounds.top.toInt() - 10)..(bounds.bottom.toInt() + 10)
            ) {
                region.setPath(androidPath, clip)
                if (region.contains(vx, vy)) return slug
            }
        }
    }
    return null
}

/**
 * Full-screen interactive zoom/pan Body Map overlay (GM-402):
 * Both | Front | Back toggle, - / 1.0x / + zoom (1.0f..3.5f), pinch/drag pan.
 */
@Composable
fun FullscreenMuscleMapOverlay(
    title: String,
    bodyPaths: BodyFigurePaths?,
    breakdown: Map<String, MuscleSlugBreakdown>,
    isRedHeat: Boolean,
    selectedSlug: String?,
    onTapMuscle: (String) -> Unit,
    onClose: () -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    var mode by remember { mutableStateOf(BodyMapViewMode.BOTH) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    fun resetZoom() {
        zoom = 1f
        panX = 0f
        panY = 0f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.barBackground)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(GymFolioIcons.Back, contentDescription = "Close", tint = palette.label, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text(title, color = palette.label, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("Pinch or use − / + to zoom · tap a muscle", color = palette.labelSecondary, fontSize = 11.sp)
                }
            }
        }

        // View mode switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surfaceHigh)
                .padding(4.dp),
        ) {
            listOf(
                BodyMapViewMode.BOTH to "Both",
                BodyMapViewMode.FRONT to "Front",
                BodyMapViewMode.BACK to "Back",
            ).forEach { (m, label) ->
                val active = mode == m
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (active) palette.cardSurface else Color.Transparent)
                        .clickable { mode = m; resetZoom() }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        color = if (active) palette.label else palette.labelSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Zoomable interactive canvas stage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        val nextZoom = (zoom * gestureZoom).coerceIn(1f, 3.5f)
                        zoom = nextZoom
                        if (nextZoom <= 1.01f) {
                            panX = 0f
                            panY = 0f
                        } else {
                            panX += pan.x
                            panY += pan.y
                        }
                    }
                }
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            MuscleMapView(
                bodyPaths = bodyPaths,
                breakdown = breakdown,
                isRedHeat = isRedHeat,
                selectedSlug = selectedSlug,
                viewMode = mode,
                onTapMuscle = onTapMuscle,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        translationX = panX
                        translationY = panY
                    },
            )
        }

        // Zoom control footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.barBackground)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ZoomPill("−") {
                val nz = (zoom - 0.5f).coerceAtLeast(1f)
                zoom = nz
                if (nz <= 1f) { panX = 0f; panY = 0f }
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.surfaceHigh)
                    .clickable { resetZoom() }
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Text(
                    text = "${((zoom * 10).roundToInt() / 10f)}×",
                    color = palette.label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
            Spacer(Modifier.width(12.dp))
            ZoomPill("+") {
                zoom = (zoom + 0.5f).coerceAtMost(3.5f)
            }
        }
    }
}

@Composable
private fun ZoomPill(label: String, onClick: () -> Unit) {
    val palette = GymFolioThemeDefaults.palette
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(palette.cardSurface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = palette.label, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuscleBreakdownSheet(
    slug: String,
    breakdown: MuscleSlugBreakdown?,
    onDismiss: () -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.cardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = breakdown?.displayName ?: MuscleMapMapping.displayNameFor(slug),
                color = palette.label,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
            )
            val eff = breakdown?.effectiveSets ?: 0.0
            val effStr = if (eff % 1.0 == 0.0) eff.toInt().toString() else eff.toString()
            Text(
                text = "$effStr effective sets · ${breakdown?.primarySets ?: 0} primary (1.0) + ${breakdown?.secondarySets ?: 0} secondary (0.5)",
                color = palette.labelSecondary,
                fontSize = 12.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
            if (breakdown == null || breakdown.contributors.isEmpty()) {
                Text(
                    text = "Not hit in this view.",
                    color = palette.labelTertiary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 14.dp),
                )
            } else {
                breakdown.contributors.forEach { c ->
                    val ptsStr = if (c.effectivePoints % 1.0 == 0.0) c.effectivePoints.toInt().toString() else c.effectivePoints.toString()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surfaceHigh)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.exerciseName, color = palette.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("${c.role} · ${c.sets} set${if (c.sets == 1) "" else "s"}", color = palette.labelSecondary, fontSize = 11.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.accentSoft)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text("+$ptsStr", color = palette.accentInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, style = TextStyle(fontFeatureSettings = "tnum"))
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
