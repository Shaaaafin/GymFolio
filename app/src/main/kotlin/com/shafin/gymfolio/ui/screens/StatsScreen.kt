package com.shafin.gymfolio.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shafin.gymfolio.data.HistoryEntryWithExercises
import com.shafin.gymfolio.data.assets.BodyFigurePaths
import com.shafin.gymfolio.data.db.BodyMeasurementEntity
import com.shafin.gymfolio.data.db.ExerciseEntity
import com.shafin.gymfolio.data.prefs.AppPreferences
import com.shafin.gymfolio.data.prefs.BodyFigure
import com.shafin.gymfolio.data.prefs.HeightUnit
import com.shafin.gymfolio.domain.ActiveWorkoutLogic
import com.shafin.gymfolio.domain.BodyMetricsCalculator
import com.shafin.gymfolio.domain.CardioMetricsCalculator
import com.shafin.gymfolio.domain.ExerciseSemantics
import com.shafin.gymfolio.domain.HeightFormatter
import com.shafin.gymfolio.domain.HistoryWorkoutSnapshot
import com.shafin.gymfolio.domain.LoggedExerciseSnapshot
import com.shafin.gymfolio.domain.LoggedSetSnapshot
import com.shafin.gymfolio.domain.MuscleMapExerciseInput
import com.shafin.gymfolio.domain.MuscleMapMapping
import com.shafin.gymfolio.domain.MuscleSlugBreakdown
import com.shafin.gymfolio.domain.ProgressAggregator
import com.shafin.gymfolio.domain.ProgressPoint
import com.shafin.gymfolio.ui.components.ClearFocusOnImeHide
import com.shafin.gymfolio.ui.components.GymFolioIcons
import com.shafin.gymfolio.ui.components.MuscleMapView
import com.shafin.gymfolio.ui.theme.GymFolioMotion
import com.shafin.gymfolio.ui.theme.GymFolioThemeDefaults
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

private val STATS_PAGES = listOf("Progress", "Muscles", "Body", "History")

/**
 * Silent 4-page HorizontalPager Stats Screen (GM-501 – GM-504):
 * Progress · Muscles · Body · History (zero swipe helper text or pagination dots).
 */
@Composable
fun StatsScreen(
    prefs: AppPreferences,
    initialPage: Int,
    fullHistory: List<HistoryEntryWithExercises>,
    exercisesById: Map<String, ExerciseEntity>,
    bodyLogs: List<BodyMeasurementEntity>,
    bodyPaths: BodyFigurePaths?,
    isRedHeat: Boolean,
    parsedMusclesById: Map<String, Pair<List<String>, List<String>>> = emptyMap(),
    onTapMuscle: (String, Map<String, MuscleSlugBreakdown>) -> Unit,
    onExpandMap: (String, Map<String, MuscleSlugBreakdown>) -> Unit,
    onOpenBodyLog: () -> Unit,
    onOpenLogActivity: () -> Unit,
    onDeleteHistoryEntry: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = GymFolioThemeDefaults.palette
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = initialPage.coerceIn(0, 3), pageCount = { 4 })

    LaunchedEffect(initialPage) {
        val target = initialPage.coerceIn(0, 3)
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        // Minimal pill switcher synced with HorizontalPager
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surfaceHigh)
                .padding(4.dp),
        ) {
            STATS_PAGES.forEachIndexed { idx, label ->
                val selected = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) palette.cardSurface else Color.Transparent)
                        .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        color = if (selected) palette.label else palette.labelSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
        ) { page ->
            when (page) {
                0 -> StatsProgressPage(fullHistory, exercisesById, bodyLogs.lastOrNull()?.weightKg)
                1 -> StatsMusclesPage(fullHistory, exercisesById, parsedMusclesById, bodyPaths, isRedHeat, onTapMuscle, onExpandMap)
                2 -> StatsBodyPage(prefs, bodyLogs, bodyPaths, onOpenBodyLog)
                else -> StatsHistoryPage(fullHistory, exercisesById, onOpenLogActivity, onDeleteHistoryEntry)
            }
        }
    }
}

@Composable
private fun StatsProgressPage(
    fullHistory: List<HistoryEntryWithExercises>,
    exercisesById: Map<String, ExerciseEntity>,
    bodyWeightKg: Double?,
) {
    val palette = GymFolioThemeDefaults.palette
    val exerciseNames = remember(exercisesById) { exercisesById.mapValues { it.value.name } }
    val seriesMap by produceState(
        initialValue = emptyMap<String, List<ProgressPoint>>(),
        key1 = fullHistory,
        key2 = exerciseNames,
        key3 = bodyWeightKg,
    ) {
        value = withContext(Dispatchers.Default) {
            val snapshots = fullHistory.map { h ->
                HistoryWorkoutSnapshot(
                    dateIso = h.log.dateIso,
                    title = h.log.title,
                    kind = h.log.kind,
                    exercises = h.exercises.map { e ->
                        LoggedExerciseSnapshot(
                            exerciseId = e.entity.exerciseId,
                            sets = e.sets.map { s -> LoggedSetSnapshot(s.reps, s.weightKg) },
                        )
                    },
                )
            }
            ProgressAggregator.buildSeries(snapshots, exerciseNames, bodyWeightKg)
        }
    }
    var useOneRm by remember { mutableStateOf(false) }
    var expandedId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (seriesMap.isEmpty()) {
            item {
                StatsEmptyCard(
                    title = "No strength progress yet",
                    body = "Complete a workout with kg weights to unlock sparklines and Epley 1RM trends.",
                )
            }
            return@LazyColumn
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surfaceHigh)
                    .padding(3.dp),
            ) {
                listOf(false to "Max Weight (kg)", true to "Est. 1RM (Epley)").forEach { (is1Rm, lbl) ->
                    val on = useOneRm == is1Rm
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (on) palette.cardSurface else Color.Transparent)
                            .clickable { useOneRm = is1Rm }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(lbl, color = if (on) palette.label else palette.labelSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        items(seriesMap.entries.toList(), key = { it.key }) { (exId, pts) ->
            val name = exercisesById[exId]?.name ?: exId
            val values = pts.map { if (useOneRm) it.est1RmKg else it.maxWeightKg }
            val startVal = values.first()
            val curVal = values.last()
            val delta = ((curVal - startVal) * 10.0).roundToInt() / 10.0
            val expanded = expandedId == exId

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.cardSurface)
                    .animateContentSize(GymFolioMotion.SpringSnappyIntSize)
                    .clickable { expandedId = if (expanded) null else exId }
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val isAssisted = ExerciseSemantics.isAssisted(exId, name)
                        Text(
                            text = if (isAssisted && bodyWeightKg != null && bodyWeightKg > 0.0) {
                                "~${fmtNum(curVal)} kg lifted · ${if (delta >= 0) "+" else ""}${fmtNum(delta)} kg"
                            } else {
                                "${fmtNum(curVal)} kg · ${if (delta >= 0) "+" else ""}${fmtNum(delta)} kg"
                            },
                            color = palette.accentInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                    MiniSparkline(values, palette.accent, Modifier.width(84.dp).height(28.dp))
                }
                if (expanded) {
                    AreaChart(pts, useOneRm, palette.accent, Modifier.fillMaxWidth().height(120.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(pts.first().dateIso, color = palette.labelTertiary, fontSize = 10.sp)
                        Text("${pts.size} sessions", color = palette.labelTertiary, fontSize = 10.sp)
                        Text(pts.last().dateIso, color = palette.labelTertiary, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsMusclesPage(
    fullHistory: List<HistoryEntryWithExercises>,
    exercisesById: Map<String, ExerciseEntity>,
    parsedMusclesById: Map<String, Pair<List<String>, List<String>>>,
    bodyPaths: BodyFigurePaths?,
    isRedHeat: Boolean,
    onTapMuscle: (String, Map<String, MuscleSlugBreakdown>) -> Unit,
    onExpandMap: (String, Map<String, MuscleSlugBreakdown>) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    var timeframe by remember { mutableStateOf("30d") }

    val minDate = remember(timeframe) {
        when (timeframe) {
            "7d" -> LocalDate.now().minusDays(6).toString()
            "30d" -> LocalDate.now().minusDays(29).toString()
            else -> null
        }
    }

    val breakdown by produceState(
        initialValue = emptyMap<String, MuscleSlugBreakdown>(),
        key1 = fullHistory,
        key2 = parsedMusclesById,
        key3 = minDate,
    ) {
        value = withContext(Dispatchers.Default) {
            val inputs = fullHistory
                .filter { it.log.kind != "activity" && (minDate == null || it.log.dateIso >= minDate) }
                .flatMap { h ->
                    h.exercises.map { ex ->
                        val meta = exercisesById[ex.entity.exerciseId]
                        val muscles = parsedMusclesById[ex.entity.exerciseId]
                        MuscleMapExerciseInput(
                            meta?.name ?: ex.entity.exerciseId,
                            ex.sets.size,
                            muscles?.first.orEmpty(),
                            muscles?.second.orEmpty(),
                        )
                    }
                }
            MuscleMapMapping.computeBreakdown(inputs)
        }
    }

    val ranked = remember(breakdown) {
        breakdown.values.filter { it.effectiveSets > 0.0 }.sortedByDescending { it.effectiveSets }
    }
    val maxEff = ranked.firstOrNull()?.effectiveSets ?: 1.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surfaceHigh)
                    .padding(3.dp),
            ) {
                listOf("7d" to "7D", "30d" to "30D", "all" to "All Time").forEach { (tf, lbl) ->
                    val on = timeframe == tf
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (on) palette.cardSurface else Color.Transparent)
                            .clickable { timeframe = tf }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(lbl, color = if (on) palette.label else palette.labelSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(palette.cardSurface)
                    .padding(14.dp),
            ) {
                MuscleMapView(
                    bodyPaths = bodyPaths,
                    breakdown = breakdown,
                    isRedHeat = isRedHeat,
                    showExpandButton = true,
                    onTapMuscle = { slug -> onTapMuscle(slug, breakdown) },
                    onExpand = { onExpandMap("Muscle Map (${timeframe.uppercase()})", breakdown) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp),
                )
            }
        }

        if (ranked.isEmpty()) {
            item {
                StatsEmptyCard(
                    title = "No sets logged in this window",
                    body = "Finish a workout to see effective sets ranked across every muscle group.",
                )
            }
        } else {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.cardSurface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Effective sets (Primary 1.0 · Secondary 0.5)", color = palette.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    ranked.forEach { m ->
                        val frac = (m.effectiveSets / maxEff).toFloat().coerceIn(0.05f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(m.displayName, color = palette.label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                Text(fmtNum(m.effectiveSets), color = palette.accentInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, style = TextStyle(fontFeatureSettings = "tnum"))
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.surfaceHigh),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(frac)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (isRedHeat) Color(0xFFEF4444) else palette.accent),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class GuideLandmark(
    val part: String,
    val label: String,
    val isLeft: Boolean,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val curveDy: Float,
    val lx: Float,
    val ly: Float,
    val tip: String,
)

private val GUIDE_LANDMARKS = listOf(
    GuideLandmark("neck", "Neck", true, 324f, 278f, 402f, 278f, 14f, 118f, 255f, "Neck — Wrap tape around mid-neck just below the Adam’s apple, standing relaxed."),
    GuideLandmark("shoulders", "Shoulders", true, 192f, 346f, 526f, 346f, 22f, 118f, 340f, "Shoulders — Wrap all the way around both outer delts at the widest line, arms down."),
    GuideLandmark("chest", "Chest", true, 258f, 394f, 473f, 394f, 16f, 118f, 432f, "Chest — Keep tape level across the fullest part of your pecs after a normal exhale."),
    GuideLandmark("waist", "Waist", true, 266f, 574f, 462f, 574f, 14f, 118f, 565f, "Waist — Measure the narrowest torso point or straight across your navel consistently."),
    GuideLandmark("hips", "Hips", true, 254f, 668f, 474f, 668f, 16f, 118f, 688f, "Hips / Glutes — Wrap around the widest point of hips and glutes with feet together."),
    GuideLandmark("calves", "Calves", true, 248f, 1086f, 324f, 1086f, 10f, 118f, 1085f, "Calves — Wrap across the widest belly of the lower leg while standing evenly."),
    GuideLandmark("biceps", "Biceps", false, 482f, 454f, 548f, 444f, 10f, 608f, 428f, "Biceps — Measure around the peak of the upper arm (both L & R, flexed or relaxed)."),
    GuideLandmark("forearms", "Forearms", false, 518f, 566f, 582f, 550f, 8f, 608f, 560f, "Forearms — Wrap around the thickest upper portion just below the elbow."),
    GuideLandmark("wrists", "Wrists", false, 569f, 690f, 612f, 678f, 6f, 608f, 690f, "Wrists — Measure the narrowest band just above the wrist bone toward your hand."),
    GuideLandmark("thighs", "Thighs", false, 380f, 794f, 484f, 794f, 12f, 608f, 825f, "Thighs — Wrap around the widest upper leg, or a fixed 15 cm above the kneecap."),
    GuideLandmark("ankles", "Ankles", false, 416f, 1248f, 462f, 1248f, 6f, 608f, 1235f, "Ankles — Wrap around the narrowest point just above the ankle bone."),
)

/**
 * Always-visible Body Measurement Guide matching the original labeled anatomical diagram:
 * curved tape bands, perpendicular end ticks, leader lines, and tappable side pill labels.
 */
@Composable
private fun BodyMeasurementGuideCard(
    bodyPaths: BodyFigurePaths?,
    activePart: String,
    onSelectPart: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = GymFolioThemeDefaults.palette
    val textMeasurer = rememberTextMeasurer()
    val silColor = if (palette.isDark) Color.White.copy(alpha = 0.20f) else Color(0xFFD1D5DB)
    val strokeColor = if (palette.isDark) Color.Black.copy(alpha = 0.48f) else Color(0x33111827)
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) }
    val activeLandmark = remember(activePart) {
        GUIDE_LANDMARKS.firstOrNull { it.part == activePart } ?: GUIDE_LANDMARKS.first()
    }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    // Reference guide coordinate space matching demo/index.html renderMeasurementGuideSvg
    val vbMinX = -195f
    val vbMinY = 110f
    val vbW = 1117f
    val vbH = 1250f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.cardSurface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column {
            Text("Where to measure", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text("Tap any label to highlight the tape band", color = palette.labelSecondary, fontSize = 11.sp)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (bodyPaths == null) {
                Text("Loading body diagram…", color = palette.labelTertiary, fontSize = 12.sp)
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(canvasSize) {
                            detectTapGestures { tap ->
                                if (canvasSize.width == 0 || canvasSize.height == 0) return@detectTapGestures
                                val w = canvasSize.width.toFloat()
                                val h = canvasSize.height.toFloat()
                                val sc = minOf(w / vbW, h / vbH)
                                val ox = (w - vbW * sc) / 2f - vbMinX * sc
                                val oy = (h - vbH * sc) / 2f - vbMinY * sc
                                val vx = (tap.x - ox) / sc
                                val vy = (tap.y - oy) / sc
                                val hit = GUIDE_LANDMARKS.firstOrNull { lm ->
                                    val rectX = if (lm.isLeft) lm.lx - 210f else lm.lx
                                    val inPill = vx in (rectX - 24f)..(rectX + 234f) && vy in (lm.ly - 48f)..(lm.ly + 48f)
                                    val midX = (lm.x1 + lm.x2) / 2f
                                    val midY = (lm.y1 + lm.y2) / 2f + lm.curveDy
                                    val nearBand = hypot(vx - midX, vy - midY) <= 48f
                                    inPill || nearBand
                                }
                                if (hit != null) onSelectPart(hit.part)
                            }
                        }
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
                ) {
                    val sc = minOf(size.width / vbW, size.height / vbH)
                    val ox = (size.width - vbW * sc) / 2f - vbMinX * sc
                    val oy = (size.height - vbH * sc) / 2f - vbMinY * sc

                    // Map bodyPaths.front into the male-front reference box (0, 95, 727, 1280)
                    val side = bodyPaths.front
                    val bvb = side.viewBox
                    val bodySc = minOf(727f / bvb.width, 1280f / bvb.height)
                    val bodyOx = (727f - bvb.width * bodySc) / 2f - bvb.minX * bodySc
                    val bodyOy = 95f + (1280f - bvb.height * bodySc) / 2f - bvb.minY * bodySc

                    translate(ox, oy) {
                        scale(sc, sc, pivot = Offset.Zero) {
                            translate(bodyOx, bodyOy) {
                                scale(bodySc, bodySc, pivot = Offset.Zero) {
                                    for ((_, paths) in side.muscles) {
                                        for (p in paths) {
                                            drawPath(path = p, color = silColor)
                                            drawPath(path = p, color = strokeColor, style = Stroke(width = 1.2f / bodySc))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Draw inactive landmarks first, active landmark on top
                    val ordered = GUIDE_LANDMARKS.filter { it.part != activePart } +
                        GUIDE_LANDMARKS.filter { it.part == activePart }

                    val labelFontSizeSp = (36f * sc).toSp()

                    ordered.forEach { lm ->
                        val on = lm.part == activePart
                        val bandColor = if (on) palette.accent else palette.labelSecondary
                        val leaderColor = if (on) palette.accent else palette.labelTertiary
                        val pillBg = if (on) palette.accent else palette.surfaceHigh
                        val pillStroke = if (on) palette.accent else palette.hairline
                        val txtColor = if (on) palette.onAccent else palette.label

                        val midX = (lm.x1 + lm.x2) / 2f
                        val midY = (lm.y1 + lm.y2) / 2f + lm.curveDy
                        val ax = if (lm.isLeft) lm.x1 else lm.x2
                        val ay = if (lm.isLeft) lm.y1 else lm.y2
                        val lineEndX = if (lm.isLeft) lm.lx + 10f else lm.lx - 10f
                        val dx = lm.x2 - lm.x1
                        val dy = lm.y2 - lm.y1
                        val len = hypot(dx, dy).coerceAtLeast(1f)
                        val capLen = if (on) 13f else 8f
                        val nx = (-dy / len) * capLen
                        val ny = (dx / len) * capLen

                        translate(ox, oy) {
                            scale(sc, sc, pivot = Offset.Zero) {
                                val bandPath = Path().apply {
                                    moveTo(lm.x1, lm.y1)
                                    quadraticTo(midX, midY, lm.x2, lm.y2)
                                }
                                drawPath(
                                    path = bandPath,
                                    color = if (on) bandColor else bandColor.copy(alpha = 0.62f),
                                    style = Stroke(
                                        width = if (on) 11f else 4.5f,
                                        cap = StrokeCap.Round,
                                        pathEffect = if (on) null else dashEffect,
                                    ),
                                )
                                drawLine(
                                    color = if (on) bandColor else bandColor.copy(alpha = 0.7f),
                                    start = Offset(lm.x1 - nx, lm.y1 - ny),
                                    end = Offset(lm.x1 + nx, lm.y1 + ny),
                                    strokeWidth = if (on) 7f else 3.5f,
                                    cap = StrokeCap.Round,
                                )
                                drawLine(
                                    color = if (on) bandColor else bandColor.copy(alpha = 0.7f),
                                    start = Offset(lm.x2 - nx, lm.y2 - ny),
                                    end = Offset(lm.x2 + nx, lm.y2 + ny),
                                    strokeWidth = if (on) 7f else 3.5f,
                                    cap = StrokeCap.Round,
                                )
                                drawLine(
                                    color = if (on) leaderColor else leaderColor.copy(alpha = 0.6f),
                                    start = Offset(ax, ay),
                                    end = Offset(lineEndX, lm.ly),
                                    strokeWidth = if (on) 4.5f else 2.2f,
                                    cap = StrokeCap.Round,
                                )
                            }
                        }

                        // Pill + centered label in screen space for crisp borders and native text
                        val rectX = if (lm.isLeft) lm.lx - 210f else lm.lx
                        val rectY = lm.ly - 32f
                        val px = ox + rectX * sc
                        val py = oy + rectY * sc
                        val pw = 210f * sc
                        val ph = 62f * sc
                        val pr = 18f * sc

                        drawRoundRect(
                            color = pillBg,
                            topLeft = Offset(px, py),
                            size = Size(pw, ph),
                            cornerRadius = CornerRadius(pr, pr),
                        )
                        drawRoundRect(
                            color = pillStroke,
                            topLeft = Offset(px, py),
                            size = Size(pw, ph),
                            cornerRadius = CornerRadius(pr, pr),
                            style = Stroke(width = (if (on) 3f else 2f) * sc),
                        )

                        val measured = textMeasurer.measure(
                            text = lm.label,
                            style = TextStyle(
                                color = txtColor,
                                fontSize = labelFontSizeSp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            maxLines = 1,
                            softWrap = false,
                        )
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(
                                x = px + (pw - measured.size.width) / 2f,
                                y = py + (ph - measured.size.height) / 2f,
                            ),
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.accentSoft)
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            Text(activeLandmark.tip, color = palette.accentInk, fontSize = 12.sp)
        }
    }
}

@Composable
private fun StatsBodyPage(
    prefs: AppPreferences,
    bodyLogs: List<BodyMeasurementEntity>,
    bodyPaths: BodyFigurePaths?,
    onOpenBodyLog: () -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val latest = bodyLogs.lastOrNull()
    val first = bodyLogs.firstOrNull()
    var activeGuidePart by remember { mutableStateOf("waist") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (latest == null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(palette.cardSurface)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("No body measurements yet", color = palette.label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("Log weight, height, and all 14 body parts to unlock automatic US Navy BF%, BMI, FFMI, and WHtR.", color = palette.labelSecondary, fontSize = 12.sp, textAlign = TextAlign.Center)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.accent)
                            .clickable(onClick = onOpenBodyLog)
                            .padding(horizontal = 22.dp, vertical = 11.dp),
                    ) {
                        Text("+ Log first entry", color = palette.onAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            item {
                BodyMeasurementGuideCard(
                    bodyPaths = bodyPaths,
                    activePart = activeGuidePart,
                    onSelectPart = { activeGuidePart = it },
                )
            }
            return@LazyColumn
        }

        val comp = BodyMetricsCalculator.calculate(
            weightKg = latest.weightKg,
            heightCm = latest.heightCm,
            neckCm = latest.neckCm,
            waistCm = latest.waistCm,
            hipsCm = latest.hipsCm,
            isFemale = prefs.bodyFigure == BodyFigure.FEMALE,
        )

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Updated ${latest.dateIso}",
                    color = palette.labelSecondary,
                    fontSize = 12.sp,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accent)
                        .clickable(onClick = onOpenBodyLog)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text("+ Log all", color = palette.onAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Auto Body Composition card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.cardSurface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Body composition", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Estimated · US Navy", color = palette.labelTertiary, fontSize = 11.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompTile("BMI", comp.bmi?.let(::fmtNum) ?: "—", comp.bmiCategory.ifBlank { "Add weight & height" }, palette.accentInk, Modifier.weight(1f))
                    CompTile("Est. Body Fat", comp.estimatedBodyFatPct?.let { "~${fmtNum(it)}%" } ?: "—", "From neck & waist", palette.labelSecondary, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompTile("Lean Mass", comp.leanMassKg?.let { "${fmtNum(it)} kg" } ?: "—", comp.fatMassKg?.let { "Fat ${fmtNum(it)} kg" } ?: "—", palette.labelSecondary, Modifier.weight(1f))
                    CompTile("FFMI · WHtR", "${comp.ffmi?.let(::fmtNum) ?: "—"} · ${comp.waistToHeightRatio ?: "—"}", comp.whtrCategory.ifBlank { "—" }, palette.cyan, Modifier.weight(1f))
                }
            }
        }

        // Always-visible Where to measure Body Guide with tape placement diagram
        item {
            BodyMeasurementGuideCard(
                bodyPaths = bodyPaths,
                activePart = activeGuidePart,
                onSelectPart = { activeGuidePart = it },
            )
        }

        // General & Torso table
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.cardSurface)
                    .padding(vertical = 8.dp),
            ) {
                Text("General & Torso", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                MeasureRow("Body Weight", latest.weightKg, first?.weightKg, "kg")
                MeasureRowText("Height", HeightFormatter.formatHeight(latest.heightCm, prefs.heightUnit))
                MeasureRow("Neck", latest.neckCm, first?.neckCm, "cm")
                MeasureRow("Shoulders", latest.shouldersCm, first?.shouldersCm, "cm")
                MeasureRow("Chest", latest.chestCm, first?.chestCm, "cm")
                MeasureRow("Waist", latest.waistCm, first?.waistCm, "cm")
                MeasureRow("Hips / Glutes", latest.hipsCm, first?.hipsCm, "cm")
            }
        }

        // Bilateral Limbs (L / R)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.cardSurface)
                    .padding(vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Limbs — L & R (cm)", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Text("L", color = palette.labelTertiary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text("R", color = palette.labelTertiary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                LimbRow("Biceps", latest.bicepLCm, latest.bicepRCm)
                LimbRow("Forearms", latest.forearmLCm, latest.forearmRCm)
                LimbRow("Wrists", latest.wristLCm, latest.wristRCm)
                LimbRow("Thighs", latest.thighLCm, latest.thighRCm)
                LimbRow("Calves", latest.calfLCm, latest.calfRCm)
                LimbRow("Ankles", latest.ankleLCm, latest.ankleRCm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatsHistoryPage(
    fullHistory: List<HistoryEntryWithExercises>,
    exercisesById: Map<String, ExerciseEntity>,
    onOpenLogActivity: () -> Unit,
    onDeleteHistoryEntry: (String) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    var filter by remember { mutableStateOf("all") }
    var monthOpen by remember { mutableStateOf(false) }
    var activeMonth by remember { mutableStateOf(YearMonth.now()) }
    var detailEntry by remember { mutableStateOf<HistoryEntryWithExercises?>(null) }

    val filtered = remember(fullHistory, filter) {
        fullHistory.filter {
            when (filter) {
                "workout" -> it.log.kind != "activity"
                "activity" -> it.log.kind == "activity"
                else -> true
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("all" to "All", "workout" to "Workouts", "activity" to "Cardio").forEach { (id, lbl) ->
                        val on = filter == id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (on) palette.accent else palette.cardSurface)
                                .clickable { filter = id }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text(lbl, color = if (on) palette.onAccent else palette.labelSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surfaceHigh)
                        .clickable { monthOpen = !monthOpen }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                ) {
                    Text(if (monthOpen) "Hide Cal" else "Month", color = palette.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (monthOpen) {
            item {
                val historyDates = remember(fullHistory) {
                    fullHistory.associate { it.log.dateIso to (it.log.kind == "activity") }
                }
                SingleMonthCalendar(
                    yearMonth = activeMonth,
                    historyDates = historyDates,
                    onPrev = { activeMonth = activeMonth.minusMonths(1) },
                    onNext = { activeMonth = activeMonth.plusMonths(1) },
                )
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.accentSoft)
                    .border(1.dp, palette.accent, RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenLogActivity),
                contentAlignment = Alignment.Center,
            ) {
                Text("+ Add Activity / Cardio", color = palette.accentInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        if (filtered.isEmpty()) {
            item {
                StatsEmptyCard(
                    title = "No history entries yet",
                    body = "Complete a workout or log a treadmill/cardio activity to build your timeline.",
                )
            }
        } else {
            items(filtered, key = { it.log.id }) { entry ->
                val isAct = entry.log.kind == "activity"
                val dur = ActiveWorkoutLogic.formatElapsed(entry.log.durationSec)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.cardSurface)
                        .clickable { detailEntry = entry }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isAct) palette.cyan else palette.accent),
                            )
                            Text(entry.log.title, color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        val timeLabel = ActiveWorkoutLogic.formatTimeOfDay(entry.log.timestampMs)
                        val metaText = if (isAct) {
                            buildList {
                                add(entry.log.dateIso)
                                if (timeLabel.isNotEmpty()) add(timeLabel)
                                add(dur)
                                entry.log.distanceKm?.takeIf { it > 0.0 }?.let { add("${fmtNum(it)} km") }
                                entry.log.speedKmh?.takeIf { it > 0.0 }?.let { add("${fmtNum(it)} km/h") }
                                entry.log.inclinePct?.takeIf { it > 0.0 }?.let { add("${fmtNum(it)}% inc") }
                                entry.log.steps?.takeIf { it > 0 }?.let { add("$it steps") }
                                entry.log.caloriesKcal?.takeIf { it > 0 }?.let { add("~$it kcal") }
                            }.joinToString(" · ")
                        } else {
                            buildList {
                                add(entry.log.dateIso)
                                if (timeLabel.isNotEmpty()) add(timeLabel)
                                add(dur)
                                add("${entry.exercises.size} exercises")
                            }.joinToString(" · ")
                        }
                        Text(
                            text = metaText,
                            color = palette.labelSecondary,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                    Icon(GymFolioIcons.ChevronRight, contentDescription = null, tint = palette.labelTertiary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    val sel = detailEntry
    if (sel != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var confirmDel by remember(sel.log.id) { mutableStateOf(false) }
        ModalBottomSheet(
            onDismissRequest = { detailEntry = null },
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
                val selTime = ActiveWorkoutLogic.formatTimeOfDay(sel.log.timestampMs)
                Text(sel.log.title, color = palette.label, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = buildList {
                        add(sel.log.dateIso)
                        if (selTime.isNotEmpty()) add(selTime)
                        add(ActiveWorkoutLogic.formatElapsed(sel.log.durationSec))
                    }.joinToString(" · "),
                    color = palette.labelSecondary,
                    fontSize = 12.sp,
                )
                if (sel.log.kind == "activity") {
                    val chips = buildList {
                        sel.log.distanceKm?.takeIf { it > 0.0 }?.let { add("Distance" to "${fmtNum(it)} km") }
                        sel.log.speedKmh?.takeIf { it > 0.0 }?.let { add("Speed" to "${fmtNum(it)} km/h") }
                        sel.log.inclinePct?.takeIf { it > 0.0 }?.let { add("Incline" to "${fmtNum(it)}%") }
                        sel.log.steps?.takeIf { it > 0 }?.let { add("Steps" to it.toString()) }
                        sel.log.caloriesKcal?.takeIf { it > 0 }?.let { add("Burned" to "~$it kcal") }
                    }
                    if (chips.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            chips.forEach { (k, v) ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.surfaceHigh)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Text(k, color = palette.labelTertiary, fontSize = 10.sp)
                                    Text(v, color = palette.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, style = TextStyle(fontFeatureSettings = "tnum"))
                                }
                            }
                        }
                    }
                }
                if (sel.log.notes.isNotBlank()) {
                    Text(sel.log.notes, color = palette.labelSecondary, fontSize = 13.sp)
                }
                sel.exercises.forEach { ex ->
                    val name = exercisesById[ex.entity.exerciseId]?.name ?: ex.entity.exerciseId
                    val setStr = ex.sets.joinToString(" · ") { s ->
                        "${s.reps}×${s.weightKg?.let { "${fmtNum(it)}kg" } ?: "BW"}"
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surfaceHigh)
                            .padding(10.dp),
                    ) {
                        Text(name, color = palette.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(setStr, color = palette.labelSecondary, fontSize = 11.sp, style = TextStyle(fontFeatureSettings = "tnum"))
                    }
                }
                if (!confirmDel) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.endBg)
                            .clickable { confirmDel = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Delete Entry", color = palette.danger, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.surfaceHigh)
                                .clickable { confirmDel = false },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Cancel", color = palette.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.danger)
                                .clickable {
                                    onDeleteHistoryEntry(sel.log.id)
                                    detailEntry = null
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Confirm Delete", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen Body Measurement Logger (GM-503) supporting all 20 metrics + live US Navy preview
 * + always-visible body diagram + pre-filled latest inputs so you only edit what changed.
 */
@Composable
fun BodyLogScreen(
    prefs: AppPreferences,
    latest: BodyMeasurementEntity?,
    bodyPaths: BodyFigurePaths? = null,
    onBack: () -> Unit,
    onSave: (BodyMeasurementEntity) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val initFtIn = remember(latest?.heightCm) { latest?.heightCm?.let(HeightFormatter::cmToFtIn) }

    var activeGuidePart by remember { mutableStateOf("waist") }
    var weight by remember(latest) { mutableStateOf(latest?.weightKg?.let(::fmtNum).orEmpty()) }
    var heightCm by remember(latest, prefs.heightUnit) { mutableStateOf(latest?.heightCm?.let(::fmtNum).orEmpty()) }
    var heightFt by remember(latest, prefs.heightUnit) { mutableStateOf(initFtIn?.feet?.toString().orEmpty()) }
    var heightIn by remember(latest, prefs.heightUnit) { mutableStateOf(initFtIn?.inches?.toString().orEmpty()) }
    var neck by remember(latest) { mutableStateOf(latest?.neckCm?.let(::fmtNum).orEmpty()) }
    var shoulders by remember(latest) { mutableStateOf(latest?.shouldersCm?.let(::fmtNum).orEmpty()) }
    var chest by remember(latest) { mutableStateOf(latest?.chestCm?.let(::fmtNum).orEmpty()) }
    var waist by remember(latest) { mutableStateOf(latest?.waistCm?.let(::fmtNum).orEmpty()) }
    var hips by remember(latest) { mutableStateOf(latest?.hipsCm?.let(::fmtNum).orEmpty()) }
    var bL by remember(latest) { mutableStateOf(latest?.bicepLCm?.let(::fmtNum).orEmpty()) }
    var bR by remember(latest) { mutableStateOf(latest?.bicepRCm?.let(::fmtNum).orEmpty()) }
    var fL by remember(latest) { mutableStateOf(latest?.forearmLCm?.let(::fmtNum).orEmpty()) }
    var fR by remember(latest) { mutableStateOf(latest?.forearmRCm?.let(::fmtNum).orEmpty()) }
    var wL by remember(latest) { mutableStateOf(latest?.wristLCm?.let(::fmtNum).orEmpty()) }
    var wR by remember(latest) { mutableStateOf(latest?.wristRCm?.let(::fmtNum).orEmpty()) }
    var tL by remember(latest) { mutableStateOf(latest?.thighLCm?.let(::fmtNum).orEmpty()) }
    var tR by remember(latest) { mutableStateOf(latest?.thighRCm?.let(::fmtNum).orEmpty()) }
    var cL by remember(latest) { mutableStateOf(latest?.calfLCm?.let(::fmtNum).orEmpty()) }
    var cR by remember(latest) { mutableStateOf(latest?.calfRCm?.let(::fmtNum).orEmpty()) }
    var aL by remember(latest) { mutableStateOf(latest?.ankleLCm?.let(::fmtNum).orEmpty()) }
    var aR by remember(latest) { mutableStateOf(latest?.ankleRCm?.let(::fmtNum).orEmpty()) }

    fun resolvedHeightCm(): Double? {
        return if (prefs.heightUnit == HeightUnit.FT) {
            val ft = heightFt.trim().toIntOrNull()
            val inc = heightIn.trim().toDoubleOrNull()
            if (ft != null || inc != null) {
                HeightFormatter.ftInToCm(ft ?: 0, inc ?: 0.0)
            } else null
        } else {
            heightCm.trim().toDoubleOrNull()
        }
    }

    val preview = BodyMetricsCalculator.calculate(
        weightKg = weight.trim().toDoubleOrNull(),
        heightCm = resolvedHeightCm(),
        neckCm = neck.trim().toDoubleOrNull(),
        waistCm = waist.trim().toDoubleOrNull(),
        hipsCm = hips.trim().toDoubleOrNull(),
        isFemale = prefs.bodyFigure == BodyFigure.FEMALE,
    )

    ClearFocusOnImeHide()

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
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(GymFolioIcons.Back, contentDescription = "Back", tint = palette.label, modifier = Modifier.size(21.dp))
            }
            Column {
                Text("Log Measurements", color = palette.label, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = if (latest != null) "Pre-filled with latest values — edit what changed" else "Metric kg & cm",
                    color = palette.labelSecondary,
                    fontSize = 12.sp,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Live auto composition preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.cardSurface)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                PreviewStat("BMI", preview.bmi?.let(::fmtNum) ?: "—", palette.label)
                PreviewStat("Est. BF%", preview.estimatedBodyFatPct?.let { "~${fmtNum(it)}%" } ?: "—", palette.accentInk)
                PreviewStat("Lean", preview.leanMassKg?.let { "${fmtNum(it)} kg" } ?: "—", palette.label)
            }

            // Always-visible body diagram for reference while editing measurements
            BodyMeasurementGuideCard(
                bodyPaths = bodyPaths,
                activePart = activeGuidePart,
                onSelectPart = { activeGuidePart = it },
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BodyField("Weight (kg)", weight, null, Modifier.weight(1f)) { weight = it }
                if (prefs.heightUnit == HeightUnit.FT) {
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BodyField("Height ft", heightFt, null, Modifier.weight(1f)) { heightFt = it }
                        BodyField("in", heightIn, null, Modifier.weight(1f)) { heightIn = it }
                    }
                } else {
                    BodyField("Height (cm)", heightCm, null, Modifier.weight(1f)) { heightCm = it }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BodyField("Neck (cm)", neck, null, Modifier.weight(1f), onFocused = { activeGuidePart = "neck" }) { neck = it }
                BodyField("Shoulders (cm)", shoulders, null, Modifier.weight(1f), onFocused = { activeGuidePart = "shoulders" }) { shoulders = it }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BodyField("Chest (cm)", chest, null, Modifier.weight(1f), onFocused = { activeGuidePart = "chest" }) { chest = it }
                BodyField("Waist (cm)", waist, null, Modifier.weight(1f), onFocused = { activeGuidePart = "waist" }) { waist = it }
            }
            BodyField("Hips / Glutes (cm)", hips, null, Modifier.fillMaxWidth(), onFocused = { activeGuidePart = "hips" }) { hips = it }

            Text("Bilateral Limbs — Left / Right (cm)", color = palette.labelSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            PairField("Biceps", bL, bR, null, null, { bL = it }, { bR = it }, onFocused = { activeGuidePart = "biceps" })
            PairField("Forearms", fL, fR, null, null, { fL = it }, { fR = it }, onFocused = { activeGuidePart = "forearms" })
            PairField("Wrists", wL, wR, null, null, { wL = it }, { wR = it }, onFocused = { activeGuidePart = "wrists" })
            PairField("Thighs", tL, tR, null, null, { tL = it }, { tR = it }, onFocused = { activeGuidePart = "thighs" })
            PairField("Calves", cL, cR, null, null, { cL = it }, { cR = it }, onFocused = { activeGuidePart = "calves" })
            PairField("Ankles", aL, aR, null, null, { aL = it }, { aR = it }, onFocused = { activeGuidePart = "ankles" })

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.accent)
                    .clickable {
                        val today = LocalDate.now().toString()
                        onSave(
                            BodyMeasurementEntity(
                                dateIso = today,
                                weightKg = weight.trim().toDoubleOrNull(),
                                heightCm = resolvedHeightCm(),
                                neckCm = neck.trim().toDoubleOrNull(),
                                shouldersCm = shoulders.trim().toDoubleOrNull(),
                                chestCm = chest.trim().toDoubleOrNull(),
                                waistCm = waist.trim().toDoubleOrNull(),
                                hipsCm = hips.trim().toDoubleOrNull(),
                                bicepLCm = bL.trim().toDoubleOrNull(),
                                bicepRCm = bR.trim().toDoubleOrNull(),
                                forearmLCm = fL.trim().toDoubleOrNull(),
                                forearmRCm = fR.trim().toDoubleOrNull(),
                                wristLCm = wL.trim().toDoubleOrNull(),
                                wristRCm = wR.trim().toDoubleOrNull(),
                                thighLCm = tL.trim().toDoubleOrNull(),
                                thighRCm = tR.trim().toDoubleOrNull(),
                                calfLCm = cL.trim().toDoubleOrNull(),
                                calfRCm = cR.trim().toDoubleOrNull(),
                                ankleLCm = aL.trim().toDoubleOrNull(),
                                ankleRCm = aR.trim().toDoubleOrNull(),
                            ),
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("Save Entry", color = palette.onAccent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardioLogScreen(
    defaultBodyWeightKg: Double?,
    onBack: () -> Unit,
    onSave: (
        title: String,
        category: String,
        dateIso: String,
        durationMin: Int,
        distanceKm: Double?,
        inclinePct: Double?,
        speedKmh: Double?,
        steps: Int?,
        caloriesKcal: Int?,
        notes: String,
    ) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val focusManager = LocalFocusManager.current
    ClearFocusOnImeHide()

    var name by remember { mutableStateOf("Treadmill") }
    var category by remember { mutableStateOf("Cardio") }
    var duration by remember { mutableStateOf("30") }
    var speed by remember { mutableStateOf("4.8") }
    var distance by remember { mutableStateOf("2.4") }
    var incline by remember { mutableStateOf("12") }
    var steps by remember { mutableStateOf("") }
    var bodyWeight by remember(defaultBodyWeightKg) {
        mutableStateOf(defaultBodyWeightKg?.let(::fmtNum) ?: "70")
    }
    var notes by remember { mutableStateOf("") }

    val durVal = duration.toDoubleOrNull() ?: 0.0
    val spdVal = speed.toDoubleOrNull()?.takeIf { it > 0.0 }
    val distVal = distance.toDoubleOrNull()?.takeIf { it > 0.0 }
    val incVal = incline.toDoubleOrNull()?.coerceIn(0.0, 30.0)
    val stepsVal = steps.toIntOrNull()?.takeIf { it > 0 }
    val wtVal = bodyWeight.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 70.0

    val estimate = remember(name, durVal, spdVal, distVal, incVal, stepsVal, wtVal) {
        CardioMetricsCalculator.calculate(
            activityName = name,
            durationMin = durVal,
            speedKmh = spdVal,
            distanceKm = distVal,
            inclinePct = incVal,
            steps = stepsVal,
            bodyWeightKg = wtVal,
        )
    }

    val presets = remember {
        listOf("Treadmill", "Walk", "Run", "Cycling", "Stairmaster", "Sports", "Stretching")
    }

    fun applyPreset(preset: String) {
        focusManager.clearFocus()
        name = preset
        category = if (preset == "Stretching") "Mobility" else if (preset == "Sports") "Sports" else "Cardio"
        when (preset) {
            "Treadmill" -> {
                duration = "30"; speed = "4.8"; incline = "12"
                distance = fmtNum(CardioMetricsCalculator.distanceFromSpeed(4.8, 30.0))
            }
            "Walk" -> {
                duration = "35"; speed = "4.5"; incline = "2"
                distance = fmtNum(CardioMetricsCalculator.distanceFromSpeed(4.5, 35.0))
            }
            "Run" -> {
                duration = "25"; speed = "9.5"; incline = "1"
                distance = fmtNum(CardioMetricsCalculator.distanceFromSpeed(9.5, 25.0))
            }
            "Cycling" -> {
                duration = "30"; speed = "20"; incline = "0"
                distance = fmtNum(CardioMetricsCalculator.distanceFromSpeed(20.0, 30.0))
            }
            "Stairmaster" -> { duration = "20"; speed = ""; distance = ""; incline = "0" }
            "Sports" -> { duration = "45"; speed = ""; distance = ""; incline = "0" }
            "Stretching" -> { duration = "15"; speed = ""; distance = ""; incline = "0" }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        // Fixed top bar with Back button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.barBackground)
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable {
                            focusManager.clearFocus()
                            onBack()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(GymFolioIcons.Back, contentDescription = "Back", tint = palette.label, modifier = Modifier.size(21.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Cardio / Treadmill", color = palette.label, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    Text("Incline, speed, optional steps & kcal", color = palette.labelSecondary, fontSize = 12.sp)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surfaceHigh)
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "${fmtNum(wtVal)} kg",
                        color = palette.label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
        }

        // Scrollable form body + pinned bottom footer (footer stays tucked behind keyboard)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { preset ->
                        val selected = name.equals(preset, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) palette.accent else palette.surfaceHigh)
                                .clickable { applyPreset(preset) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = preset,
                                color = if (selected) palette.onAccent else palette.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                // Live ACSM / MET burn card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.accentSoft)
                        .border(1.dp, palette.accent.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("EST. BURNED", color = palette.accentInk, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                        Text(estimate.formulaLabel, color = palette.labelSecondary, fontSize = 11.sp, style = TextStyle(fontFeatureSettings = "tnum"))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PreviewStat("kcal", "~${estimate.caloriesKcal}", palette.accentInk)
                        Spacer(Modifier.weight(1f))
                        PreviewStat("Distance", distVal?.let { "${fmtNum(it)} km" } ?: "—", palette.label)
                        Spacer(Modifier.weight(1f))
                        PreviewStat("Pace", estimate.paceText, palette.label)
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text("Activity name") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.hairline,
                        focusedTextColor = palette.label,
                        unfocusedTextColor = palette.label,
                    ),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BodyField("Duration (min)", duration, "30", Modifier.weight(1f)) { nv ->
                        val cleaned = ExerciseSemantics.sanitizeDecimalInput(nv)
                        duration = cleaned
                        val d = cleaned.toDoubleOrNull() ?: 0.0
                        val s = speed.toDoubleOrNull() ?: 0.0
                        if (d > 0.0 && s > 0.0) {
                            distance = fmtNum(CardioMetricsCalculator.distanceFromSpeed(s, d))
                        }
                    }
                    BodyField("Speed (km/h)", speed, "4.8", Modifier.weight(1f)) { nv ->
                        val cleaned = ExerciseSemantics.sanitizeDecimalInput(nv)
                        speed = cleaned
                        val s = cleaned.toDoubleOrNull() ?: 0.0
                        val d = duration.toDoubleOrNull() ?: 0.0
                        if (d > 0.0 && s > 0.0) {
                            distance = fmtNum(CardioMetricsCalculator.distanceFromSpeed(s, d))
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BodyField("Distance (km)", distance, "auto", Modifier.weight(1f)) { nv ->
                        val cleaned = ExerciseSemantics.sanitizeDecimalInput(nv)
                        distance = cleaned
                        val dist = cleaned.toDoubleOrNull() ?: 0.0
                        val d = duration.toDoubleOrNull() ?: 0.0
                        if (d > 0.0 && dist > 0.0) {
                            speed = fmtNum(CardioMetricsCalculator.speedFromDistance(dist, d))
                        }
                    }
                    BodyField("Body weight (kg)", bodyWeight, "70", Modifier.weight(1f)) { nv ->
                        bodyWeight = ExerciseSemantics.sanitizeDecimalInput(nv)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BodyField("Incline / Elevation (%)", incline, "0", Modifier.fillMaxWidth()) { nv ->
                        incline = ExerciseSemantics.sanitizeDecimalInput(nv)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 3, 6, 10, 12, 15).forEach { pct ->
                            val selected = (incline.toDoubleOrNull()?.roundToInt() ?: -1) == pct
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) palette.accent else palette.surfaceHigh)
                                    .clickable {
                                        focusManager.clearFocus()
                                        incline = pct.toString()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = "$pct%",
                                    color = if (selected) palette.onAccent else palette.labelSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                        }
                    }
                }

                BodyField(
                    label = "Approx. Steps (optional)",
                    value = steps,
                    hint = estimate.estimatedSteps?.let { "Auto est. ~$it steps" } ?: "Optional watch count",
                    modifier = Modifier.fillMaxWidth(),
                ) { nv ->
                    steps = nv.filter(Char::isDigit).take(6)
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    singleLine = true,
                    label = { Text("Notes (optional)") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.hairline,
                        focusedTextColor = palette.label,
                        unfocusedTextColor = palette.label,
                    ),
                )
            }

            // Pinned bottom bar with Save Workout (no scrolling required!)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(palette.barBackground)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "~${estimate.caloriesKcal} kcal",
                        color = palette.accentInk,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    Text(
                        text = distVal?.let { "${fmtNum(it)} km" } ?: "${durVal.roundToInt()} min",
                        color = palette.labelSecondary,
                        fontSize = 11.5.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accent)
                        .clickable {
                            focusManager.clearFocus()
                            val cleanTitle = name.trim().ifBlank { "Cardio" }
                            val finalSteps = stepsVal ?: estimate.estimatedSteps
                            onSave(
                                cleanTitle,
                                category,
                                LocalDate.now().toString(),
                                durVal.roundToInt().coerceAtLeast(1),
                                distVal,
                                incVal?.takeIf { it > 0.0 },
                                spdVal,
                                finalSteps,
                                estimate.caloriesKcal,
                                notes.trim(),
                            )
                        }
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Save Workout", color = palette.onAccent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SingleMonthCalendar(
    yearMonth: YearMonth,
    historyDates: Map<String, Boolean>,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val title = yearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
    val firstDayOffset = yearMonth.atDay(1).dayOfWeek.value % 7 // Sunday = 0
    val daysInMonth = yearMonth.lengthOfMonth()
    val todayIso = LocalDate.now().toString()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.cardSurface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(34.dp).clip(CircleShape).background(palette.surfaceHigh).clickable(onClick = onPrev), contentAlignment = Alignment.Center) {
                Icon(GymFolioIcons.ChevronLeft, contentDescription = "Previous month", tint = palette.label, modifier = Modifier.size(18.dp))
            }
            Text(title, color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Box(modifier = Modifier.size(34.dp).clip(CircleShape).background(palette.surfaceHigh).clickable(onClick = onNext), contentAlignment = Alignment.Center) {
                Icon(GymFolioIcons.ChevronRight, contentDescription = "Next month", tint = palette.label, modifier = Modifier.size(18.dp))
            }
        }
        val rows = ((firstDayOffset + daysInMonth + 6) / 7)
        for (r in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val dayNum = r * 7 + c - firstDayOffset + 1
                    if (dayNum !in 1..daysInMonth) {
                        Spacer(modifier = Modifier.weight(1f).height(34.dp))
                    } else {
                        val iso = yearMonth.atDay(dayNum).toString()
                        val hasEntry = historyDates.containsKey(iso)
                        val isAct = historyDates[iso] == true
                        val isToday = iso == todayIso
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        hasEntry && !isAct -> palette.accentSoft
                                        hasEntry && isAct -> palette.surfaceHigh
                                        else -> Color.Transparent
                                    },
                                )
                                .then(if (isToday) Modifier.border(1.2.dp, palette.accent, CircleShape) else Modifier),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = dayNum.toString(),
                                color = when {
                                    hasEntry && !isAct -> palette.accentInk
                                    hasEntry && isAct -> palette.cyan
                                    else -> palette.label
                                },
                                fontSize = 12.sp,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniSparkline(values: List<Double>, color: Color, modifier: Modifier) {
    Canvas(modifier = modifier) {
        if (values.size < 2) {
            drawCircle(color = color, radius = 3.dp.toPx(), center = Offset(size.width / 2f, size.height / 2f))
            return@Canvas
        }
        val min = values.minOrNull() ?: 0.0
        val max = values.maxOrNull() ?: 1.0
        val span = (max - min).takeIf { it > 0.0 } ?: 1.0
        val path = Path()
        values.forEachIndexed { idx, v ->
            val x = size.width * (idx.toFloat() / (values.size - 1).coerceAtLeast(1))
            val y = size.height - ((v - min) / span).toFloat() * size.height * 0.8f - size.height * 0.1f
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = color, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun AreaChart(pts: List<ProgressPoint>, useOneRm: Boolean, color: Color, modifier: Modifier) {
    Canvas(modifier = modifier) {
        if (pts.isEmpty()) return@Canvas
        val vals = pts.map { if (useOneRm) it.est1RmKg else it.maxWeightKg }
        val min = vals.minOrNull() ?: 0.0
        val max = vals.maxOrNull() ?: 1.0
        val span = (max - min).takeIf { it > 0.0 } ?: 1.0
        val line = Path()
        val fill = Path()
        vals.forEachIndexed { idx, v ->
            val x = if (vals.size == 1) size.width / 2f else size.width * (idx.toFloat() / (vals.size - 1))
            val y = size.height - ((v - min) / span).toFloat() * size.height * 0.78f - size.height * 0.12f
            if (idx == 0) {
                line.moveTo(x, y)
                fill.moveTo(x, size.height)
                fill.lineTo(x, y)
            } else {
                line.lineTo(x, y)
                fill.lineTo(x, y)
            }
        }
        fill.lineTo(size.width, size.height)
        fill.close()
        drawPath(fill, brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.30f), Color.Transparent)))
        drawPath(line, color = color, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun CompTile(label: String, value: String, sub: String, subColor: Color, modifier: Modifier) {
    val palette = GymFolioThemeDefaults.palette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surfaceHigh)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, color = palette.labelSecondary, fontSize = 11.sp)
        Text(value, color = palette.label, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, style = TextStyle(fontFeatureSettings = "tnum"))
        Text(sub, color = subColor, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MeasureRow(label: String, cur: Double?, base: Double?, unit: String) {
    val palette = GymFolioThemeDefaults.palette
    val delta = if (cur != null && base != null) ((cur - base) * 10.0).roundToInt() / 10.0 else 0.0
    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = palette.label, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (delta != 0.0) {
                Text("${if (delta > 0) "+" else ""}${fmtNum(delta)}", color = palette.cyan, fontSize = 12.sp, style = TextStyle(fontFeatureSettings = "tnum"))
            }
            Text(cur?.let { "${fmtNum(it)} $unit" } ?: "—", color = palette.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, style = TextStyle(fontFeatureSettings = "tnum"))
        }
    }
}

@Composable
private fun MeasureRowText(label: String, value: String) {
    val palette = GymFolioThemeDefaults.palette
    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = palette.label, fontSize = 13.sp)
        Text(value, color = palette.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, style = TextStyle(fontFeatureSettings = "tnum"))
    }
}

@Composable
private fun LimbRow(label: String, l: Double?, r: Double?) {
    val palette = GymFolioThemeDefaults.palette
    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = palette.label, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Text(l?.let(::fmtNum) ?: "—", color = palette.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, style = TextStyle(fontFeatureSettings = "tnum"))
            Text(r?.let(::fmtNum) ?: "—", color = palette.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, style = TextStyle(fontFeatureSettings = "tnum"))
        }
    }
}

@Composable
private fun PreviewStat(label: String, value: String, valueColor: Color) {
    val palette = GymFolioThemeDefaults.palette
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = palette.labelSecondary, fontSize = 11.sp)
        Text(value, color = valueColor, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, style = TextStyle(fontFeatureSettings = "tnum"))
    }
}

@Composable
private fun BodyField(
    label: String,
    value: String,
    hint: String?,
    modifier: Modifier,
    onFocused: (() -> Unit)? = null,
    onChange: (String) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.take(8)) },
        singleLine = true,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        placeholder = if (!hint.isNullOrBlank()) ({ Text(hint) }) else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        modifier = modifier.then(
            if (onFocused != null) Modifier.onFocusChanged { if (it.isFocused) onFocused() }
            else Modifier,
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GymFolioThemeDefaults.palette.accent,
            unfocusedBorderColor = GymFolioThemeDefaults.palette.hairline,
            focusedTextColor = GymFolioThemeDefaults.palette.label,
            unfocusedTextColor = GymFolioThemeDefaults.palette.label,
        ),
    )
}

@Composable
private fun PairField(
    label: String,
    lVal: String,
    rVal: String,
    lHint: Double?,
    rHint: Double?,
    onL: (String) -> Unit,
    onR: (String) -> Unit,
    onFocused: (() -> Unit)? = null,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BodyField("$label L", lVal, lHint?.let(::fmtNum), Modifier.weight(1f), onFocused, onL)
        BodyField("$label R", rVal, rHint?.let(::fmtNum), Modifier.weight(1f), onFocused, onR)
    }
}

@Composable
private fun StatsEmptyCard(title: String, body: String) {
    val palette = GymFolioThemeDefaults.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.cardSurface)
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(title, color = palette.label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(body, color = palette.labelSecondary, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

private fun fmtNum(v: Double): String {
    val r = (v * 10.0).roundToInt() / 10.0
    return if (r % 1.0 == 0.0) r.toInt().toString() else r.toString()
}
