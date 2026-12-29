package com.shafin.gymfolio.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shafin.gymfolio.data.RoutineWithDays
import com.shafin.gymfolio.data.WorkoutDayWithExercises
import com.shafin.gymfolio.data.assets.AssetCatalogLoader
import com.shafin.gymfolio.data.assets.BodyFigurePaths
import com.shafin.gymfolio.data.db.ExerciseEntity
import com.shafin.gymfolio.data.prefs.SetBoxSize
import com.shafin.gymfolio.domain.ActiveExerciseState
import com.shafin.gymfolio.domain.ActiveSetState
import com.shafin.gymfolio.domain.ActiveWorkoutLogic
import com.shafin.gymfolio.domain.ActiveWorkoutPayload
import com.shafin.gymfolio.domain.ExerciseSearch
import com.shafin.gymfolio.domain.MuscleMapExerciseInput
import com.shafin.gymfolio.domain.MuscleMapMapping
import com.shafin.gymfolio.domain.MuscleSlugBreakdown
import com.shafin.gymfolio.domain.RotationQueue
import com.shafin.gymfolio.ui.components.ExerciseIllustration
import com.shafin.gymfolio.ui.components.GymFolioIcons
import com.shafin.gymfolio.ui.components.MuscleMapView
import com.shafin.gymfolio.ui.theme.GymFolioMotion
import com.shafin.gymfolio.ui.theme.GymFolioThemeDefaults
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private data class SetRowMetrics(
    val boxHeight: Dp,
    val boxRadius: Dp,
    val fontSize: TextUnit,
    val checkSize: Dp,
    val checkIcon: Dp,
    val cardGap: Dp,
    val stepperWidth: Dp,
)

private fun metricsFor(size: SetBoxSize): SetRowMetrics = when (size) {
    SetBoxSize.SLIM -> SetRowMetrics(34.dp, 9.dp, 13.sp, 32.dp, 14.dp, 6.dp, 24.dp)
    SetBoxSize.MEDIUM -> SetRowMetrics(38.dp, 10.dp, 13.5.sp, 36.dp, 15.dp, 8.dp, 26.dp)
    SetBoxSize.TALL -> SetRowMetrics(44.dp, 12.dp, 14.sp, 40.dp, 17.dp, 10.dp, 28.dp)
}

private data class PendingWeightCopy(val weightKg: Double?)

private sealed interface PickerMode {
    data object Add : PickerMode
    data class Swap(val exIndex: Int) : PickerMode
}

private val REST_PRESETS = listOf(
    45 to "45s",
    60 to "60s",
    90 to "90s",
    120 to "2m",
    180 to "3m",
)

private val PICKER_EQUIPMENT = listOf("All", "Barbell", "Dumbbell", "Cable", "Machine", "Bodyweight", "Cardio", "Custom")

/**
 * Full-screen sweat-proof Active Workout logger (v1.0.2):
 * - Top bar: minimize, live stopwatch, done/total sets, Rest pill (tap start/skip, long-press presets), ⋮ menu
 * - Consistently pinned top Rest countdown strip beneath the progress bar
 * - Collapsed Target muscles summary by default so Exercise #1 starts front-and-center
 * - Strict tap zones: thumbnail ONLY opens animated ExerciseDemo; completed cards fold automatically and tap name to expand
 * - User-configurable SetBoxSize (SLIM / MEDIUM / TALL), smooth decimal typing, tappable "Last:" hints, 1-tap "Apply down", and safe "− Remove set"
 * - Keyboard-safe Box body + anchored footer (tucks cleanly behind keyboard while typing)
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ActiveWorkoutScreen(
    payload: ActiveWorkoutPayload,
    startedAtMs: Long,
    restEndAtMs: Long?,
    exercises: List<ExerciseEntity>,
    exercisesById: Map<String, ExerciseEntity>,
    parsedMusclesById: Map<String, Pair<List<String>, List<String>>>,
    assetCatalog: AssetCatalogLoader,
    artIsDark: Boolean,
    setBoxSize: SetBoxSize,
    restDefaultSec: Int,
    lastHistoryByExercise: Map<String, Pair<Double, List<Pair<Int, Double?>>>> = emptyMap(),
    bodyPaths: BodyFigurePaths? = null,
    isRedHeat: Boolean = true,
    onTapMuscle: (String, Map<String, MuscleSlugBreakdown>) -> Unit = { _, _ -> },
    onExpandMap: (String, Map<String, MuscleSlugBreakdown>) -> Unit = { _, _ -> },
    onOpenExerciseDemo: (ExerciseEntity) -> Unit = {},
    onMinimize: () -> Unit,
    onUpdatePayload: (ActiveWorkoutPayload, Boolean) -> Unit,
    onStartManualRest: (Int) -> Unit,
    onAdjustRest: (Long) -> Unit,
    onSkipRest: () -> Unit,
    onRemoveSetWithUndo: (exIndex: Int, setIndex: Int) -> Unit,
    onCompleteConfirm: (updateTemplate: Boolean) -> Unit,
    onPromptEnd: () -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val haptics = LocalHapticFeedback.current
    val rowMetrics = remember(setBoxSize) { metricsFor(setBoxSize) }

    var nowMs by remember(startedAtMs) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAtMs, restEndAtMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val elapsedSec = ((nowMs - startedAtMs) / 1000L).coerceAtLeast(0L)
    val restRemainingSec = restEndAtMs?.let { ((it - nowMs) / 1000L).coerceAtLeast(0L) } ?: 0L

    var menuOpen by remember { mutableStateOf(false) }
    var restPresetMenuOpen by remember { mutableStateOf(false) }
    var summaryVisible by remember { mutableStateOf(false) }
    var focusedExIndex by remember { mutableStateOf<Int?>(null) }
    var showCompleteSheet by remember { mutableStateOf(false) }
    var pickerMode by remember { mutableStateOf<PickerMode?>(null) }
    val expandedCompletedKeys = remember { mutableStateMapOf<String, Boolean>() }
    val applyDownWeight = remember { mutableStateMapOf<Int, PendingWeightCopy>() }

    var prevRestSec by remember { mutableLongStateOf(restRemainingSec) }
    LaunchedEffect(restRemainingSec) {
        if (prevRestSec > 0L && restRemainingSec == 0L) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        prevRestSec = restRemainingSec
    }

    val doneCount = ActiveWorkoutLogic.completedSets(payload)
    val totalCount = ActiveWorkoutLogic.totalSets(payload)
    val allDone = totalCount > 0 && doneCount == totalCount
    val progress = if (totalCount > 0) doneCount.toFloat() / totalCount.toFloat() else 0f

    val muscleBreakdown = remember(payload, exercisesById, parsedMusclesById) {
        val inputs = payload.exercises.map { ex ->
            val muscles = parsedMusclesById[ex.exerciseId]
            MuscleMapExerciseInput(
                exerciseName = ex.displayName,
                setCount = ex.sets.size,
                primaryMuscles = muscles?.first.orEmpty(),
                secondaryMuscles = muscles?.second.orEmpty(),
            )
        }
        MuscleMapMapping.computeBreakdown(inputs)
    }
    val activeMuscleCount = remember(muscleBreakdown) { muscleBreakdown.count { it.value.level > 0 } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        // Pinned Top App Bar + Pinned Rest Countdown Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.barBackground)
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceHigh)
                            .clickable(onClick = onMinimize),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(GymFolioIcons.Back, contentDescription = "Minimize workout", tint = palette.label, modifier = Modifier.size(19.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = payload.dayName,
                            color = palette.label,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent),
                            )
                            Text(
                                text = ActiveWorkoutLogic.formatElapsed(elapsedSec),
                                color = palette.accentInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                            Text(
                                text = "· $doneCount/$totalCount sets",
                                color = palette.labelSecondary,
                                fontSize = 12.sp,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // Rest trigger pill: tap to start/skip, long-press to choose duration
                    Box {
                        val restRunning = restRemainingSec > 0L
                        Row(
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (restRunning) palette.accentSoft else palette.surfaceHigh)
                                .combinedClickable(
                                    onClick = {
                                        if (restRunning) onSkipRest()
                                        else onStartManualRest(restDefaultSec)
                                    },
                                    onLongClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        restPresetMenuOpen = true
                                    },
                                )
                                .padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = GymFolioIcons.Timer,
                                contentDescription = "Rest timer",
                                tint = if (restRunning) palette.accentInk else palette.label,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (restRunning) ActiveWorkoutLogic.formatElapsed(restRemainingSec) else "Rest",
                                color = if (restRunning) palette.accentInk else palette.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                        DropdownMenu(
                            expanded = restPresetMenuOpen,
                            onDismissRequest = { restPresetMenuOpen = false },
                            containerColor = palette.surfaceHigh,
                        ) {
                            REST_PRESETS.forEach { (sec, label) ->
                                val isDefault = sec == restDefaultSec
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (isDefault) palette.accentInk else palette.label,
                                                fontWeight = if (isDefault) FontWeight.SemiBold else FontWeight.Medium,
                                            )
                                            if (isDefault) {
                                                Spacer(Modifier.width(16.dp))
                                                Icon(
                                                    imageVector = GymFolioIcons.Check,
                                                    contentDescription = null,
                                                    tint = palette.accentInk,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        restPresetMenuOpen = false
                                        onStartManualRest(sec)
                                    },
                                )
                            }
                        }
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (menuOpen || allDone) palette.accentSoft else Color.Transparent)
                                .clickable { menuOpen = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = GymFolioIcons.MoreVert,
                                contentDescription = "More workout options",
                                tint = if (allDone) palette.accentInk else palette.label,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            containerColor = palette.surfaceHigh,
                        ) {
                            DropdownMenuItem(
                                text = { Text("+ Add exercise", color = palette.label) },
                                onClick = {
                                    menuOpen = false
                                    pickerMode = PickerMode.Add
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (allDone) "Clear all done marks" else "Mark all sets done", color = palette.label) },
                                onClick = {
                                    menuOpen = false
                                    val targetDone = !allDone
                                    if (targetDone) expandedCompletedKeys.clear()
                                    val updated = payload.copy(
                                        exercises = payload.exercises.map { ex ->
                                            ex.copy(sets = ex.sets.map { it.copy(done = targetDone) })
                                        },
                                    )
                                    onUpdatePayload(updated, false)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (summaryVisible) "Hide muscle summary" else "Show muscle summary", color = palette.label) },
                                onClick = {
                                    menuOpen = false
                                    summaryVisible = !summaryVisible
                                },
                            )
                            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                            DropdownMenuItem(
                                text = { Text("End workout", color = palette.danger, fontWeight = FontWeight.SemiBold) },
                                onClick = {
                                    menuOpen = false
                                    onPromptEnd()
                                },
                            )
                        }
                    }
                }
            }

            // Slim progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(palette.surfaceHigh),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(palette.accent),
                )
            }

            // Consistently pinned top Rest countdown strip (visible at any scroll position)
            AnimatedVisibility(
                visible = restRemainingSec > 0L,
                enter = expandVertically(tween(180)) + fadeIn(tween(140)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.accentSoft)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Rest timer", color = palette.labelSecondary, fontSize = 10.5.sp)
                            Text(
                                text = ActiveWorkoutLogic.formatElapsed(restRemainingSec),
                                color = palette.accentInk,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RestChip("−15s", palette.cardSurface, palette.label) { onAdjustRest(-15L) }
                            RestChip("+15s", palette.cardSurface, palette.label) { onAdjustRest(15L) }
                            RestChip("Skip", palette.accent, palette.onAccent, onSkipRest)
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                }
            }
        }

        // Keyboard-safe body + anchored footer (footer stays calmly tucked behind keyboard)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
                contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Collapsible muscle summary card (collapsed by default)
                item(key = "muscle_summary", contentType = "muscle_summary") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(palette.cardSurface)
                            .animateContentSize(GymFolioMotion.SpringSnappyIntSize)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { summaryVisible = !summaryVisible },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Target muscles", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (summaryVisible) "Primary 1.0 · Secondary 0.5 effective sets"
                                    else "$activeMuscleCount muscle group${if (activeMuscleCount == 1) "" else "s"} hit · tap to preview",
                                    color = palette.labelTertiary,
                                    fontSize = 11.sp,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.surfaceHigh)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = if (summaryVisible) "Hide" else "Show",
                                    color = palette.labelSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        if (summaryVisible) {
                            MuscleMapView(
                                bodyPaths = bodyPaths,
                                breakdown = muscleBreakdown,
                                isRedHeat = isRedHeat,
                                showExpandButton = true,
                                onTapMuscle = { slug -> onTapMuscle(slug, muscleBreakdown) },
                                onExpand = { onExpandMap(payload.dayName, muscleBreakdown) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp),
                            )
                        }
                    }
                }

                // Exercise focus pills
                if (payload.exercises.size > 1) {
                    item(key = "focus_strip", contentType = "focus_strip") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item(key = "focus_all") {
                                val selected = focusedExIndex == null
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (selected) palette.accent else palette.cardSurface)
                                        .clickable { focusedExIndex = null }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        text = "All (${payload.exercises.size})",
                                        color = if (selected) palette.onAccent else palette.labelSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            itemsIndexed(payload.exercises, key = { i, e -> "fp_${i}_${e.exerciseId}" }) { idx, ex ->
                                val selected = focusedExIndex == idx
                                val exDone = ActiveWorkoutLogic.isExerciseCompleted(ex)
                                val short = ex.displayName
                                    .replace(Regex("^(Barbell|Dumbbell|Cable|Machine|Lever)\\s+", RegexOption.IGNORE_CASE), "")
                                    .take(14)
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            when {
                                                selected -> palette.accent
                                                exDone -> palette.accentSoft
                                                else -> palette.cardSurface
                                            },
                                        )
                                        .clickable { focusedExIndex = if (selected) null else idx }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (exDone) {
                                        Icon(
                                            imageVector = GymFolioIcons.Check,
                                            contentDescription = null,
                                            tint = if (selected) palette.onAccent else palette.accentInk,
                                            modifier = Modifier.size(12.dp),
                                        )
                                    }
                                    Text(
                                        text = "${idx + 1}. $short",
                                        color = when {
                                            selected -> palette.onAccent
                                            exDone -> palette.accentInk
                                            else -> palette.label
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // Exercise Cards
                val displayedIndices = if (focusedExIndex != null && focusedExIndex!! in payload.exercises.indices) {
                    listOf(focusedExIndex!!)
                } else {
                    payload.exercises.indices.toList()
                }

                itemsIndexed(
                    items = displayedIndices,
                    key = { _, ei -> "ex_${ei}_${payload.exercises[ei].exerciseId}" },
                    contentType = { _, _ -> "active_exercise_card" },
                ) { _, ei ->
                    val ex = payload.exercises[ei]
                    val meta = exercisesById[ex.exerciseId]
                    val cardKey = "${ei}_${ex.exerciseId}"
                    val exDone = ActiveWorkoutLogic.isExerciseCompleted(ex)
                    // Pending (!exDone) cards NEVER collapse.
                    val isCollapsed = exDone && expandedCompletedKeys[cardKey] != true
                    val hasPr = ex.prevBestKg > 0.0 && ex.sets.any { it.done && (it.weightKg ?: 0.0) > ex.prevBestKg }
                    val doneSetsCount = ex.sets.count { it.done }
                    val cardAlpha by animateFloatAsState(
                        targetValue = if (exDone) 0.66f else 1f,
                        animationSpec = tween(GymFolioMotion.MICRO_COLOR_MS),
                        label = "exCardAlpha",
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = cardAlpha }
                            .clip(RoundedCornerShape(20.dp))
                            .background(palette.cardSurface)
                            .then(
                                if (!exDone) Modifier.border(1.5.dp, palette.accent, RoundedCornerShape(20.dp))
                                else Modifier,
                            )
                            .animateContentSize(GymFolioMotion.SpringSnappyIntSize)
                            .padding(horizontal = 12.dp, vertical = if (isCollapsed) 10.dp else 11.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isCollapsed) 0.dp else rowMetrics.cardGap),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            // ONLY this thumbnail opens ExerciseDemo (Animation -> Form cues -> Muscle map)
                            ExerciseIllustration(
                                artKey = meta?.artKey,
                                customMediaUri = meta?.customMediaUri,
                                assetCatalog = assetCatalog,
                                artIsDark = artIsDark,
                                animate = false,
                                modifier = Modifier
                                    .size(42.dp)
                                    .then(
                                        if (meta != null) Modifier.clickable { onOpenExerciseDemo(meta) }
                                        else Modifier,
                                    ),
                            )

                            // Name/subtitle expands/collapses ONLY when completed; pending has no tap action
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .then(
                                        if (exDone) {
                                            Modifier.clickable {
                                                expandedCompletedKeys[cardKey] = !(expandedCompletedKeys[cardKey] ?: false)
                                            }
                                        } else Modifier,
                                    ),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Text(
                                        text = ex.displayName,
                                        color = palette.label,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (hasPr) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(palette.goldInk.copy(alpha = 0.16f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                        ) {
                                            Text("PR", color = palette.goldInk, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (exDone) {
                                        Icon(
                                            imageVector = if (isCollapsed) GymFolioIcons.ChevronDown else GymFolioIcons.ChevronUp,
                                            contentDescription = if (isCollapsed) "Expand exercise" else "Collapse exercise",
                                            tint = palette.labelTertiary,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = if (isCollapsed) {
                                        "${ex.sets.size}/${ex.sets.size} sets complete · tap name to expand"
                                    } else {
                                        "$doneSetsCount/${ex.sets.size} done" + if (ex.prevBestKg > 0.0) " · Best ${fmtKg(ex.prevBestKg)}" else ""
                                    },
                                    color = palette.labelSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }

                            if (!isCollapsed) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(palette.surfaceHigh)
                                        .clickable { pickerMode = PickerMode.Swap(ei) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = GymFolioIcons.Swap,
                                        contentDescription = "Swap exercise",
                                        tint = palette.labelSecondary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (exDone) palette.accent else palette.surfaceHigh)
                                    .clickable {
                                        val targetDone = !exDone
                                        if (targetDone) expandedCompletedKeys.remove(cardKey)
                                        onUpdatePayload(
                                            payload.updateExercise(ei) { e ->
                                                e.copy(sets = e.sets.map { it.copy(done = targetDone) })
                                            },
                                            targetDone,
                                        )
                                    }
                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (exDone) {
                                    Icon(
                                        imageVector = GymFolioIcons.Check,
                                        contentDescription = null,
                                        tint = palette.onAccent,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                                Text(
                                    text = "Done",
                                    color = if (exDone) palette.onAccent else palette.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        if (!isCollapsed) {
                            // Column headers (strictly Reps left, optional Weight kg right)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text("Set", color = palette.labelTertiary, fontSize = 10.5.sp, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))
                                Text("Reps", color = palette.labelTertiary, fontSize = 10.5.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                                Text("Weight (kg, opt.)", color = palette.labelTertiary, fontSize = 10.5.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1.08f))
                                Spacer(Modifier.width(rowMetrics.checkSize))
                            }

                            ex.sets.forEachIndexed { si, s ->
                                val pendingCopy = if (si == 0) applyDownWeight[ei] else null
                                ActiveSetRow(
                                    rowKey = "${cardKey}_$si",
                                    setIndex = si,
                                    set = s,
                                    metrics = rowMetrics,
                                    pendingCopy = pendingCopy,
                                    onChangeReps = { newReps ->
                                        onUpdatePayload(
                                            payload.updateSet(ei, si) { it.copy(reps = newReps.coerceAtLeast(0)) },
                                            false,
                                        )
                                    },
                                    onChangeWeight = { newW ->
                                        val updatedPayload = payload.updateSet(ei, si) { it.copy(weightKg = newW?.coerceAtLeast(0.0)) }
                                        onUpdatePayload(updatedPayload, false)
                                        if (si == 0 && ex.sets.withIndex().any { (idx, item) -> idx > 0 && !item.done && item.weightKg != newW }) {
                                            applyDownWeight[ei] = PendingWeightCopy(newW)
                                        } else if (si == 0) {
                                            applyDownWeight.remove(ei)
                                        }
                                    },
                                    onFillPrev = {
                                        if (s.prevReps > 0) {
                                            onUpdatePayload(
                                                payload.updateSet(ei, si) {
                                                    it.copy(reps = s.prevReps, weightKg = s.prevWeightKg)
                                                },
                                                false,
                                            )
                                        }
                                    },
                                    onApplyDown = { targetW ->
                                        applyDownWeight.remove(ei)
                                        onUpdatePayload(
                                            payload.updateExercise(ei) { e ->
                                                e.copy(
                                                    sets = e.sets.mapIndexed { idx, item ->
                                                        if (idx > 0 && !item.done) item.copy(weightKg = targetW) else item
                                                    },
                                                )
                                            },
                                            false,
                                        )
                                    },
                                    onToggleDone = {
                                        val nextDone = !s.done
                                        val updated = payload.updateSet(ei, si) { it.copy(done = nextDone) }
                                        if (nextDone && ActiveWorkoutLogic.isExerciseCompleted(updated.exercises[ei])) {
                                            expandedCompletedKeys.remove(cardKey)
                                        }
                                        onUpdatePayload(updated, nextDone)
                                    },
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "+ Add set",
                                    color = palette.accentInk,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val last = ex.sets.lastOrNull() ?: ActiveSetState(reps = 10, weightKg = null)
                                            onUpdatePayload(
                                                payload.updateExercise(ei) { e ->
                                                    e.copy(sets = e.sets + last.copy(prevReps = 0, prevWeightKg = null, done = false))
                                                },
                                                false,
                                            )
                                        }
                                        .padding(horizontal = 4.dp, vertical = 5.dp),
                                )
                                if (ex.sets.size > 1) {
                                    Text(
                                        text = "− Remove set",
                                        color = palette.labelTertiary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onRemoveSetWithUndo(ei, ex.sets.lastIndex) }
                                            .padding(horizontal = 4.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom "+ Add Exercise" button
                item(key = "add_exercise_cta", contentType = "add_exercise_cta") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.accentSoft)
                            .border(1.dp, palette.accent.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                            .clickable { pickerMode = PickerMode.Add },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = GymFolioIcons.Plus,
                            contentDescription = null,
                            tint = palette.accentInk,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Add Exercise to ${payload.dayName}",
                            color = palette.accentInk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Anchored footer (uses navigationBars ONLY so it stays tucked behind the keyboard)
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
                Text(
                    text = "$doneCount/$totalCount done",
                    color = palette.label,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accent)
                        .clickable { showCompleteSheet = true }
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Complete Workout",
                        color = palette.onAccent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }

    // In-workout Add / Swap Exercise picker sheet with Smart Search & same-muscle matching
    val activePicker = pickerMode
    if (activePicker != null) {
        val swapIndex = (activePicker as? PickerMode.Swap)?.exIndex
        val title = if (swapIndex != null && swapIndex in payload.exercises.indices) {
            "Swap ${payload.exercises[swapIndex].displayName}"
        } else {
            "Add Exercise to ${payload.dayName}"
        }
        val targetPrimary = remember(swapIndex, payload.exercises, parsedMusclesById) {
            if (swapIndex != null && swapIndex in payload.exercises.indices) {
                parsedMusclesById[payload.exercises[swapIndex].exerciseId]?.first.orEmpty().toSet()
            } else emptySet()
        }
        InWorkoutExercisePickerSheet(
            title = title,
            isSwap = swapIndex != null,
            targetPrimary = targetPrimary,
            exercises = exercises,
            parsedMusclesById = parsedMusclesById,
            assetCatalog = assetCatalog,
            artIsDark = artIsDark,
            onDismiss = { pickerMode = null },
            onPreviewExercise = onOpenExerciseDemo,
            onPickExercise = { picked ->
                val hist = lastHistoryByExercise[picked.id]
                val bestKg = hist?.first ?: 0.0
                val prevSets = hist?.second.orEmpty()
                if (swapIndex != null && swapIndex in payload.exercises.indices) {
                    val old = payload.exercises[swapIndex]
                    val newEx = ActiveExerciseState(
                        exerciseId = picked.id,
                        displayName = picked.name,
                        note = "",
                        prevBestKg = bestKg,
                        sets = old.sets.mapIndexed { si, oldSet ->
                            val ps = prevSets.getOrNull(si) ?: prevSets.lastOrNull()
                            ActiveSetState(
                                reps = oldSet.reps,
                                weightKg = ps?.second ?: picked.defaultWeightKg,
                                prevReps = ps?.first ?: 0,
                                prevWeightKg = ps?.second,
                                done = false,
                            )
                        },
                    )
                    applyDownWeight.remove(swapIndex)
                    onUpdatePayload(payload.updateExercise(swapIndex) { newEx }, false)
                } else {
                    val defaultCount = if (prevSets.isNotEmpty()) prevSets.size.coerceIn(1, 6) else 3
                    val newEx = ActiveExerciseState(
                        exerciseId = picked.id,
                        displayName = picked.name,
                        note = "",
                        prevBestKg = bestKg,
                        sets = List(defaultCount) { si ->
                            val ps = prevSets.getOrNull(si) ?: prevSets.lastOrNull()
                            ActiveSetState(
                                reps = ps?.first ?: 10,
                                weightKg = ps?.second ?: picked.defaultWeightKg,
                                prevReps = ps?.first ?: 0,
                                prevWeightKg = ps?.second,
                                done = false,
                            )
                        },
                    )
                    onUpdatePayload(payload.copy(exercises = payload.exercises + newEx), false)
                }
                pickerMode = null
            },
        )
    }

    if (showCompleteSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val structChanged = remember(payload) { ActiveWorkoutLogic.hasStructureChanged(payload) }
        var updateTpl by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { showCompleteSheet = false },
            sheetState = sheetState,
            containerColor = palette.cardSurface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Complete ${payload.dayName}?", color = palette.label, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    Text("Log this session to History and advance your rotation.", color = palette.labelSecondary, fontSize = 12.sp)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryTile("Time", ActiveWorkoutLogic.formatElapsed(elapsedSec), Modifier.weight(1f))
                    SummaryTile("Exercises", payload.exercises.size.toString(), Modifier.weight(1f))
                    SummaryTile("Sets", totalCount.toString(), Modifier.weight(1f))
                }

                if (structChanged) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surfaceHigh)
                            .clickable { updateTpl = !updateTpl }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = updateTpl,
                            onCheckedChange = { updateTpl = it },
                            colors = CheckboxDefaults.colors(checkedColor = palette.accent, checkmarkColor = palette.onAccent),
                        )
                        Text(
                            text = "Also update ${payload.dayName} plan with today's changes",
                            color = palette.label,
                            fontSize = 12.sp,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.surfaceHigh)
                            .clickable { showCompleteSheet = false },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Not yet", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.accent)
                            .clickable {
                                showCompleteSheet = false
                                onCompleteConfirm(structChanged && updateTpl)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Yes, Complete", color = palette.onAccent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveSetRow(
    rowKey: String,
    setIndex: Int,
    set: ActiveSetState,
    metrics: SetRowMetrics,
    pendingCopy: PendingWeightCopy?,
    onChangeReps: (Int) -> Unit,
    onChangeWeight: (Double?) -> Unit,
    onFillPrev: () -> Unit,
    onApplyDown: (Double?) -> Unit,
    onToggleDone: () -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val doneBg by animateColorAsState(
        targetValue = if (set.done) palette.accent else palette.surfaceHigh,
        animationSpec = tween(GymFolioMotion.MICRO_COLOR_MS),
        label = "setDoneBg",
    )
    val doneTint by animateColorAsState(
        targetValue = if (set.done) palette.onAccent else palette.labelSecondary,
        animationSpec = tween(GymFolioMotion.MICRO_COLOR_MS),
        label = "setDoneTint",
    )

    // Buffered text state so decimal entries like "72." never get stripped mid-keystroke
    var repsText by remember(rowKey) { mutableStateOf(set.reps.toString()) }
    var weightText by remember(rowKey) { mutableStateOf(formatWeightInput(set.weightKg)) }

    LaunchedEffect(set.reps) {
        if (repsText.toIntOrNull() != set.reps && !(repsText.isEmpty() && set.reps == 0)) {
            repsText = set.reps.toString()
        }
    }
    LaunchedEffect(set.weightKg) {
        val currentParsed = weightText.trim().toDoubleOrNull()?.let(::round1)
        if (currentParsed != set.weightKg) {
            weightText = formatWeightInput(set.weightKg)
        }
    }

    val beatLast = set.done && set.prevReps > 0 && (
        (set.weightKg ?: 0.0) > (set.prevWeightKg ?: 0.0) ||
            ((set.weightKg ?: 0.0) == (set.prevWeightKg ?: 0.0) && set.reps > set.prevReps)
        )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Plain non-clickable set label (no accidental tap-to-delete)
            Text(
                text = "S${setIndex + 1}",
                color = palette.labelTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.width(24.dp),
            )

            // Reps box (left) with full-height − / + touch targets
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(metrics.boxHeight)
                    .clip(RoundedCornerShape(metrics.boxRadius))
                    .background(palette.surfaceHigh)
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(metrics.stepperWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(metrics.boxRadius - 2.dp))
                        .clickable {
                            val next = (set.reps - 1).coerceAtLeast(0)
                            repsText = next.toString()
                            onChangeReps(next)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("−", color = palette.labelSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                BasicTextField(
                    value = repsText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter(Char::isDigit).take(3)
                        repsText = cleaned
                        onChangeReps(cleaned.toIntOrNull() ?: 0)
                    },
                    singleLine = true,
                    cursorBrush = SolidColor(palette.accent),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = TextStyle(
                        color = palette.label,
                        fontSize = metrics.fontSize,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        fontFeatureSettings = "tnum",
                    ),
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .width(metrics.stepperWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(metrics.boxRadius - 2.dp))
                        .clickable {
                            val next = set.reps + 1
                            repsText = next.toString()
                            onChangeReps(next)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+", color = palette.labelSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Weight box (right, optional kg) with full-height −2.5 / +2.5 touch targets
            Row(
                modifier = Modifier
                    .weight(1.08f)
                    .height(metrics.boxHeight)
                    .clip(RoundedCornerShape(metrics.boxRadius))
                    .background(palette.surfaceHigh)
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(metrics.stepperWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(metrics.boxRadius - 2.dp))
                        .clickable {
                            val next = round1(((set.weightKg ?: 0.0) - 2.5).coerceAtLeast(0.0))
                            val target = if (next == 0.0) null else next
                            weightText = formatWeightInput(target)
                            onChangeWeight(target)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("−", color = palette.labelSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (weightText.isEmpty()) {
                        Text("Opt.", color = palette.labelTertiary, fontSize = 11.sp)
                    }
                    BasicTextField(
                        value = weightText,
                        onValueChange = { raw ->
                            val cleaned = sanitizeDecimalInput(raw)
                            weightText = cleaned
                            if (cleaned.isEmpty()) {
                                onChangeWeight(null)
                            } else {
                                cleaned.toDoubleOrNull()?.let { onChangeWeight(round1(it)) }
                            }
                        },
                        singleLine = true,
                        cursorBrush = SolidColor(palette.accent),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(
                            color = palette.label,
                            fontSize = metrics.fontSize,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            fontFeatureSettings = "tnum",
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Box(
                    modifier = Modifier
                        .width(metrics.stepperWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(metrics.boxRadius - 2.dp))
                        .clickable {
                            val next = round1((set.weightKg ?: 0.0) + 2.5)
                            weightText = formatWeightInput(next)
                            onChangeWeight(next)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+", color = palette.labelSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Done toggle button
            Box(
                modifier = Modifier
                    .size(metrics.checkSize)
                    .clip(CircleShape)
                    .background(doneBg)
                    .clickable(onClick = onToggleDone),
                contentAlignment = Alignment.Center,
            ) {
                Icon(GymFolioIcons.Check, contentDescription = "Toggle set done", tint = doneTint, modifier = Modifier.size(metrics.checkIcon))
            }
        }

        // Tappable "Last:" hint row + "↑ Beat last" badge
        if (set.prevReps > 0) {
            val prevLabel = "Last: ${set.prevReps} × ${set.prevWeightKg?.let { fmtKg(it) } ?: "BW"}"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 30.dp, end = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = prevLabel,
                    color = palette.labelTertiary,
                    fontSize = 10.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onFillPrev)
                        .padding(horizontal = 2.dp, vertical = 1.dp),
                )
                if (beatLast) {
                    Text(
                        text = "↑ Beat last",
                        color = palette.accentInk,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // 1-tap "Apply weight to remaining sets" banner on Set 1
        if (pendingCopy != null) {
            val wLabel = pendingCopy.weightKg?.let { fmtKg(it) } ?: "BW"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.accentSoft)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Apply $wLabel to remaining sets?",
                    color = palette.accentInk,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accent)
                        .clickable { onApplyDown(pendingCopy.weightKg) }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text("Apply", color = palette.onAccent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InWorkoutExercisePickerSheet(
    title: String,
    isSwap: Boolean,
    targetPrimary: Set<String>,
    exercises: List<ExerciseEntity>,
    parsedMusclesById: Map<String, Pair<List<String>, List<String>>>,
    assetCatalog: AssetCatalogLoader,
    artIsDark: Boolean,
    onDismiss: () -> Unit,
    onPreviewExercise: (ExerciseEntity) -> Unit,
    onPickExercise: (ExerciseEntity) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var eqFilter by remember { mutableStateOf("All") }
    var pageLimit by remember { mutableIntStateOf(40) }

    val filtered = remember(exercises, parsedMusclesById, query, eqFilter, isSwap, targetPrimary) {
        val matching = exercises.filter { ex ->
            val eqOk = eqFilter == "All" ||
                (eqFilter == "Custom" && ex.isCustom) ||
                ex.equipment.equals(eqFilter, ignoreCase = true)
            if (!eqOk) return@filter false
            if (query.isBlank()) return@filter true
            val muscles = parsedMusclesById[ex.id]
            ExerciseSearch.matches(
                query,
                ex.name,
                ex.equipment,
                ex.muscleGroup,
                muscles?.first.orEmpty(),
                muscles?.second.orEmpty(),
            )
        }
        if (isSwap && targetPrimary.isNotEmpty()) {
            matching.sortedByDescending { ex ->
                parsedMusclesById[ex.id]?.first.orEmpty().any { it in targetPrimary }
            }
        } else matching
    }
    val shown = filtered.take(pageLimit)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.cardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(540.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(title, color = palette.label, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Session only · tap image to preview animation", color = palette.labelSecondary, fontSize = 12.sp)
            }

            // Smart Search bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(palette.surfaceHigh)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(GymFolioIcons.Search, contentDescription = null, tint = palette.labelTertiary, modifier = Modifier.size(17.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text("Search ('db', 'tri', 'lat', 'row')…", color = palette.labelTertiary, fontSize = 13.sp)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it; pageLimit = 40 },
                        singleLine = true,
                        cursorBrush = SolidColor(palette.accent),
                        textStyle = TextStyle(color = palette.label, fontSize = 13.5.sp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .clickable { query = ""; pageLimit = 40 },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(GymFolioIcons.Close, contentDescription = "Clear", tint = palette.labelSecondary, modifier = Modifier.size(14.dp))
                    }
                }
            }

            // Equipment filter chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(PICKER_EQUIPMENT, key = { it }) { eq ->
                    val on = eqFilter == eq
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (on) palette.accent else palette.surfaceHigh)
                            .clickable { eqFilter = eq; pageLimit = 40 }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = eq,
                            color = if (on) palette.onAccent else palette.labelSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (shown.isEmpty()) {
                    item(key = "picker_empty") {
                        Text(
                            text = "No matching exercises found.",
                            color = palette.labelTertiary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                        )
                    }
                } else {
                    items(shown, key = { it.id }, contentType = { "in_workout_picker_row" }) { ex ->
                        val isMatch = isSwap && targetPrimary.isNotEmpty() &&
                            parsedMusclesById[ex.id]?.first.orEmpty().any { it in targetPrimary }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.surfaceHigh)
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ExerciseIllustration(
                                artKey = ex.artKey,
                                customMediaUri = ex.customMediaUri,
                                assetCatalog = assetCatalog,
                                artIsDark = artIsDark,
                                animate = false,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clickable { onPreviewExercise(ex) },
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(ex.name, color = palette.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Text("${ex.equipment} · ${ex.muscleGroup}", color = palette.labelSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                    if (isMatch) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(palette.accentSoft)
                                                .padding(horizontal = 6.dp, vertical = 1.dp),
                                        ) {
                                            Text("Match", color = palette.accentInk, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.accentSoft)
                                    .clickable { onPickExercise(ex) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = if (isSwap) "Swap" else "+ Add",
                                    color = palette.accentInk,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                    if (filtered.size > shown.size) {
                        item(key = "picker_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surfaceHigh)
                                    .clickable { pageLimit += 40 },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("Show more (${filtered.size - shown.size} left)", color = palette.accentInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmEndWorkoutSheet(
    dayName: String,
    elapsedSec: Long,
    onDismiss: () -> Unit,
    onDiscard: () -> Unit,
    onCompleteInstead: () -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("End $dayName?", color = palette.label, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Elapsed time: ${ActiveWorkoutLogic.formatElapsed(elapsedSec)}",
                    color = palette.labelSecondary,
                    fontSize = 12.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surfaceHigh)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Cancel", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.danger)
                        .clickable(onClick = onDiscard),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Yes, End", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.accentSoft)
                    .border(1.dp, palette.accent, RoundedCornerShape(999.dp))
                    .clickable(onClick = onCompleteInstead),
                contentAlignment = Alignment.Center,
            ) {
                Text("Save & Complete Workout Instead", color = palette.accentInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickStartPickerSheet(
    routines: List<RoutineWithDays>,
    onDismiss: () -> Unit,
    onPickDay: (RoutineWithDays, WorkoutDayWithExercises) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.cardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            contentPadding = PaddingValues(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Start Workout", color = palette.label, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    Text("Long-press Start anytime to pick a workout", color = palette.labelSecondary, fontSize = 12.sp)
                }
            }
            routines.forEach { routine ->
                val next = RotationQueue.computeNextDay(routine.days, routine.routine.lastCompletedDayId) { it.day.id }
                item(key = "hdr_${routine.routine.id}") {
                    Text(
                        text = routine.routine.name + if (routine.routine.isDefault) " ★ Default" else "",
                        color = palette.labelSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                itemsIndexed(routine.days, key = { _, d -> "qp_${d.day.id}" }) { idx, d ->
                    val isNext = routine.routine.isDefault && idx == next.index
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isNext) palette.accentSoft else palette.surfaceHigh)
                            .then(
                                if (isNext) Modifier.border(1.dp, palette.accent, RoundedCornerShape(16.dp))
                                else Modifier,
                            )
                            .clickable { onPickDay(routine, d) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(d.day.name, color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("${d.exercises.size} exercises · ${d.totalSets} sets", color = palette.labelSecondary, fontSize = 11.sp)
                        }
                        if (isNext) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Up next",
                                    color = palette.accentInk,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Icon(
                                    imageVector = GymFolioIcons.Play,
                                    contentDescription = null,
                                    tint = palette.accentInk,
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                        } else {
                            Text(
                                text = "Start",
                                color = palette.labelSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RestChip(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SummaryTile(label: String, value: String, modifier: Modifier) {
    val palette = GymFolioThemeDefaults.palette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceHigh)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, color = palette.labelSecondary, fontSize = 11.sp)
        Text(value, color = palette.label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, style = TextStyle(fontFeatureSettings = "tnum"))
    }
}

private fun ActiveWorkoutPayload.updateExercise(
    ei: Int,
    transform: (ActiveExerciseState) -> ActiveExerciseState,
): ActiveWorkoutPayload = copy(
    exercises = exercises.mapIndexed { idx, ex -> if (idx == ei) transform(ex) else ex },
)

private fun ActiveWorkoutPayload.updateSet(
    ei: Int,
    si: Int,
    transform: (ActiveSetState) -> ActiveSetState,
): ActiveWorkoutPayload = updateExercise(ei) { ex ->
    ex.copy(sets = ex.sets.mapIndexed { idx, s -> if (idx == si) transform(s) else s })
}

private fun sanitizeDecimalInput(raw: String): String {
    val sb = StringBuilder()
    var seenDot = false
    for (c in raw) {
        if (c.isDigit()) sb.append(c)
        else if (c == '.' && !seenDot) {
            seenDot = true
            sb.append(c)
        }
        if (sb.length >= 6) break
    }
    return sb.toString()
}

private fun formatWeightInput(v: Double?): String = when {
    v == null -> ""
    v % 1.0 == 0.0 -> v.toInt().toString()
    else -> round1(v).toString()
}

private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0
private fun fmtKg(v: Double): String = if (v % 1.0 == 0.0) "${v.toInt()} kg" else "${round1(v)} kg"
