package com.shafin.gymfolio.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.shafin.gymfolio.domain.HeightFormatter
import com.shafin.gymfolio.domain.HistoryWorkoutSnapshot
import com.shafin.gymfolio.domain.LoggedExerciseSnapshot
import com.shafin.gymfolio.domain.LoggedSetSnapshot
import com.shafin.gymfolio.domain.MuscleMapExerciseInput
import com.shafin.gymfolio.domain.MuscleMapMapping
import com.shafin.gymfolio.domain.MuscleSlugBreakdown
import com.shafin.gymfolio.domain.ProgressAggregator
import com.shafin.gymfolio.domain.ProgressPoint
import com.shafin.gymfolio.ui.components.GymFolioIcons
import com.shafin.gymfolio.ui.components.MuscleMapView
import com.shafin.gymfolio.ui.theme.GymFolioMotion
import com.shafin.gymfolio.ui.theme.GymFolioThemeDefaults
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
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
                0 -> StatsProgressPage(fullHistory, exercisesById)
                1 -> StatsMusclesPage(fullHistory, exercisesById, bodyPaths, isRedHeat, onTapMuscle, onExpandMap)
                2 -> StatsBodyPage(prefs, bodyLogs, onOpenBodyLog)
                else -> StatsHistoryPage(fullHistory, exercisesById, onOpenLogActivity, onDeleteHistoryEntry)
            }
        }
    }
}

@Composable
private fun StatsProgressPage(
    fullHistory: List<HistoryEntryWithExercises>,
    exercisesById: Map<String, ExerciseEntity>,
) {
    val palette = GymFolioThemeDefaults.palette
    val snapshots = remember(fullHistory) {
        fullHistory.map { h ->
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
    }
    val seriesMap = remember(snapshots) { ProgressAggregator.buildSeries(snapshots) }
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
                        Text(
                            text = "${fmtNum(curVal)} kg · ${if (delta >= 0) "+" else ""}${fmtNum(delta)} kg",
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
    bodyPaths: BodyFigurePaths?,
    isRedHeat: Boolean,
    onTapMuscle: (String, Map<String, MuscleSlugBreakdown>) -> Unit,
    onExpandMap: (String, Map<String, MuscleSlugBreakdown>) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val json = remember { Json { ignoreUnknownKeys = true } }
    var timeframe by remember { mutableStateOf("30d") }

    val minDate = remember(timeframe) {
        when (timeframe) {
            "7d" -> LocalDate.now().minusDays(6).toString()
            "30d" -> LocalDate.now().minusDays(29).toString()
            else -> null
        }
    }

    val breakdown = remember(fullHistory, exercisesById, minDate) {
        val inputs = fullHistory
            .filter { it.log.kind != "activity" && (minDate == null || it.log.dateIso >= minDate) }
            .flatMap { h ->
                h.exercises.map { ex ->
                    val meta = exercisesById[ex.entity.exerciseId]
                    val pri = meta?.let { runCatching { json.decodeFromString<List<String>>(it.primaryMusclesJson) }.getOrDefault(emptyList()) }.orEmpty()
                    val sec = meta?.let { runCatching { json.decodeFromString<List<String>>(it.secondaryMusclesJson) }.getOrDefault(emptyList()) }.orEmpty()
                    MuscleMapExerciseInput(meta?.name ?: ex.entity.exerciseId, ex.sets.size, pri, sec)
                }
            }
        MuscleMapMapping.computeBreakdown(inputs)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatsBodyPage(
    prefs: AppPreferences,
    bodyLogs: List<BodyMeasurementEntity>,
    onOpenBodyLog: () -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val latest = bodyLogs.lastOrNull()
    val first = bodyLogs.firstOrNull()
    var guideExpanded by remember { mutableStateOf(false) }
    var activeGuidePart by remember { mutableStateOf("waist") }

    val guideTips = remember {
        mapOf(
            "neck" to "Just below the larynx (Adam's apple), tape level around the neck.",
            "shoulders" to "Widest point around both deltoids with arms relaxed at your sides.",
            "chest" to "Fullest part of chest / nipple line, breathing out naturally.",
            "waist" to "At the navel, relaxed exhale — key input for US Navy BF%.",
            "hips" to "Widest point across the glutes with feet together.",
            "biceps" to "Peak of upper arm (flexed or relaxed — stay consistent).",
            "forearms" to "Widest part of forearm below the elbow.",
            "wrists" to "Narrowest point just below the wrist bone.",
            "thighs" to "Mid-thigh / widest upper leg circumference.",
            "calves" to "Widest part of lower leg standing evenly.",
            "ankles" to "Narrowest point above the ankle bone.",
        )
    }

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

        // Collapsible Where to measure Body Guide
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.cardSurface)
                    .animateContentSize(GymFolioMotion.SpringSnappyIntSize)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { guideExpanded = !guideExpanded },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Where to measure", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Tap a landmark for tape placement", color = palette.labelSecondary, fontSize = 11.sp)
                    }
                    Text(
                        text = if (guideExpanded) "Hide" else "Show",
                        color = palette.labelSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.surfaceHigh)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
                if (guideExpanded) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        guideTips.keys.forEach { part ->
                            val on = activeGuidePart == part
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (on) palette.accent else palette.surfaceHigh)
                                    .clickable { activeGuidePart = part }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Text(part.replaceFirstChar { it.uppercase() }, color = if (on) palette.onAccent else palette.label, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.accentSoft)
                            .padding(10.dp),
                    ) {
                        Text(guideTips[activeGuidePart].orEmpty(), color = palette.accentInk, fontSize = 12.sp)
                    }
                }
            }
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
                SingleMonthCalendar(
                    yearMonth = activeMonth,
                    historyDates = fullHistory.map { it.log.dateIso to (it.log.kind == "activity") }.toMap(),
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
                        Text(
                            text = "${entry.log.dateIso} · $dur" +
                                if (isAct && entry.log.distanceKm != null) " · ${fmtNum(entry.log.distanceKm)} km"
                                else if (!isAct) " · ${entry.exercises.size} exercises"
                                else "",
                            color = palette.labelSecondary,
                            fontSize = 12.sp,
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
                Text(sel.log.title, color = palette.label, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Text("${sel.log.dateIso} · ${ActiveWorkoutLogic.formatElapsed(sel.log.durationSec)}", color = palette.labelSecondary, fontSize = 12.sp)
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
 * Full-screen Body Measurement Logger (GM-503) supporting all 20 metrics + live US Navy preview.
 */
@Composable
fun BodyLogScreen(
    prefs: AppPreferences,
    latest: BodyMeasurementEntity?,
    onBack: () -> Unit,
    onSave: (BodyMeasurementEntity) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette

    var weight by remember { mutableStateOf("") }
    var heightCm by remember { mutableStateOf("") }
    var heightFt by remember { mutableStateOf("") }
    var heightIn by remember { mutableStateOf("") }
    var neck by remember { mutableStateOf("") }
    var shoulders by remember { mutableStateOf("") }
    var chest by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf("") }
    var hips by remember { mutableStateOf("") }
    var bL by remember { mutableStateOf("") }; var bR by remember { mutableStateOf("") }
    var fL by remember { mutableStateOf("") }; var fR by remember { mutableStateOf("") }
    var wL by remember { mutableStateOf("") }; var wR by remember { mutableStateOf("") }
    var tL by remember { mutableStateOf("") }; var tR by remember { mutableStateOf("") }
    var cL by remember { mutableStateOf("") }; var cR by remember { mutableStateOf("") }
    var aL by remember { mutableStateOf("") }; var aR by remember { mutableStateOf("") }

    fun resolvedHeightCm(): Double? {
        return if (prefs.heightUnit == HeightUnit.FT) {
            val ft = heightFt.toIntOrNull()
            val inc = heightIn.toDoubleOrNull()
            if (ft != null || inc != null) {
                val base = latest?.heightCm?.let(HeightFormatter::cmToFtIn)
                HeightFormatter.ftInToCm(ft ?: base?.feet ?: 0, inc ?: base?.inches?.toDouble() ?: 0.0)
            } else latest?.heightCm
        } else {
            heightCm.toDoubleOrNull() ?: latest?.heightCm
        }
    }

    val preview = BodyMetricsCalculator.calculate(
        weightKg = weight.toDoubleOrNull() ?: latest?.weightKg,
        heightCm = resolvedHeightCm(),
        neckCm = neck.toDoubleOrNull() ?: latest?.neckCm,
        waistCm = waist.toDoubleOrNull() ?: latest?.waistCm,
        hipsCm = hips.toDoubleOrNull() ?: latest?.hipsCm,
        isFemale = prefs.bodyFigure == BodyFigure.FEMALE,
    )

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
                Text("Leave blank to keep previous values", color = palette.labelSecondary, fontSize = 12.sp)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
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

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BodyField("Weight (kg)", weight, latest?.weightKg?.let(::fmtNum), Modifier.weight(1f)) { weight = it }
                if (prefs.heightUnit == HeightUnit.FT) {
                    val curFi = latest?.heightCm?.let(HeightFormatter::cmToFtIn)
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BodyField("Height ft", heightFt, curFi?.feet?.toString(), Modifier.weight(1f)) { heightFt = it }
                        BodyField("in", heightIn, curFi?.inches?.toString(), Modifier.weight(1f)) { heightIn = it }
                    }
                } else {
                    BodyField("Height (cm)", heightCm, latest?.heightCm?.let(::fmtNum), Modifier.weight(1f)) { heightCm = it }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BodyField("Neck (cm)", neck, latest?.neckCm?.let(::fmtNum), Modifier.weight(1f)) { neck = it }
                BodyField("Shoulders (cm)", shoulders, latest?.shouldersCm?.let(::fmtNum), Modifier.weight(1f)) { shoulders = it }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BodyField("Chest (cm)", chest, latest?.chestCm?.let(::fmtNum), Modifier.weight(1f)) { chest = it }
                BodyField("Waist (cm)", waist, latest?.waistCm?.let(::fmtNum), Modifier.weight(1f)) { waist = it }
            }
            BodyField("Hips / Glutes (cm)", hips, latest?.hipsCm?.let(::fmtNum), Modifier.fillMaxWidth()) { hips = it }

            Text("Bilateral Limbs — Left / Right (cm)", color = palette.labelSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            PairField("Biceps", bL, bR, latest?.bicepLCm, latest?.bicepRCm, { bL = it }, { bR = it })
            PairField("Forearms", fL, fR, latest?.forearmLCm, latest?.forearmRCm, { fL = it }, { fR = it })
            PairField("Wrists", wL, wR, latest?.wristLCm, latest?.wristRCm, { wL = it }, { wR = it })
            PairField("Thighs", tL, tR, latest?.thighLCm, latest?.thighRCm, { tL = it }, { tR = it })
            PairField("Calves", cL, cR, latest?.calfLCm, latest?.calfRCm, { cL = it }, { cR = it })
            PairField("Ankles", aL, aR, latest?.ankleLCm, latest?.ankleRCm, { aL = it }, { aR = it })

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
                                weightKg = weight.toDoubleOrNull() ?: latest?.weightKg,
                                heightCm = resolvedHeightCm(),
                                neckCm = neck.toDoubleOrNull() ?: latest?.neckCm,
                                shouldersCm = shoulders.toDoubleOrNull() ?: latest?.shouldersCm,
                                chestCm = chest.toDoubleOrNull() ?: latest?.chestCm,
                                waistCm = waist.toDoubleOrNull() ?: latest?.waistCm,
                                hipsCm = hips.toDoubleOrNull() ?: latest?.hipsCm,
                                bicepLCm = bL.toDoubleOrNull() ?: latest?.bicepLCm,
                                bicepRCm = bR.toDoubleOrNull() ?: latest?.bicepRCm,
                                forearmLCm = fL.toDoubleOrNull() ?: latest?.forearmLCm,
                                forearmRCm = fR.toDoubleOrNull() ?: latest?.forearmRCm,
                                wristLCm = wL.toDoubleOrNull() ?: latest?.wristLCm,
                                wristRCm = wR.toDoubleOrNull() ?: latest?.wristRCm,
                                thighLCm = tL.toDoubleOrNull() ?: latest?.thighLCm,
                                thighRCm = tR.toDoubleOrNull() ?: latest?.thighRCm,
                                calfLCm = cL.toDoubleOrNull() ?: latest?.calfLCm,
                                calfRCm = cR.toDoubleOrNull() ?: latest?.calfRCm,
                                ankleLCm = aL.toDoubleOrNull() ?: latest?.ankleLCm,
                                ankleRCm = aR.toDoubleOrNull() ?: latest?.ankleRCm,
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogActivitySheet(
    onDismiss: () -> Unit,
    onSave: (title: String, category: String, dateIso: String, durationMin: Int, distanceKm: Double?, notes: String) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Cardio") }
    var duration by remember { mutableStateOf("30") }
    var distance by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.cardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Add Activity / Cardio", color = palette.label, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Treadmill Walk", "Run", "Cycling", "Sports", "Stretching").forEach { preset ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.surfaceHigh)
                            .clickable { name = preset }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                    ) {
                        Text(preset, color = palette.label, fontSize = 12.sp)
                    }
                }
            }
            OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Activity name") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = duration, onValueChange = { duration = it.filter(Char::isDigit) }, singleLine = true, label = { Text("Duration (min)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                OutlinedTextField(value = distance, onValueChange = { distance = it }, singleLine = true, label = { Text("Distance (km)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = notes, onValueChange = { notes = it }, singleLine = true, label = { Text("Notes (optional)") }, modifier = Modifier.fillMaxWidth())
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.accent)
                    .clickable {
                        if (name.isNotBlank()) {
                            onSave(
                                name.trim(),
                                category,
                                LocalDate.now().toString(),
                                duration.toIntOrNull() ?: 30,
                                distance.toDoubleOrNull(),
                                notes.trim(),
                            )
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("Add to History", color = palette.onAccent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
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
private fun BodyField(label: String, value: String, hint: String?, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.take(6)) },
        singleLine = true,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        placeholder = if (!hint.isNullOrBlank()) ({ Text(hint) }) else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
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
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BodyField("$label L", lVal, lHint?.let(::fmtNum), Modifier.weight(1f), onL)
        BodyField("$label R", rVal, rHint?.let(::fmtNum), Modifier.weight(1f), onR)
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
