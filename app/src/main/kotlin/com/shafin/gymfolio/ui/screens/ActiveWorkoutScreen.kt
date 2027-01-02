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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.shafin.gymfolio.domain.ExerciseSemantics
import com.shafin.gymfolio.domain.MuscleMapExerciseInput
import com.shafin.gymfolio.domain.MuscleMapMapping
import com.shafin.gymfolio.domain.MuscleSlugBreakdown
import com.shafin.gymfolio.domain.RotationQueue
import com.shafin.gymfolio.ui.components.ClearFocusOnImeHide
import com.shafin.gymfolio.ui.components.ClearFocusOnScroll
import com.shafin.gymfolio.ui.components.ExerciseIllustration
import com.shafin.gymfolio.ui.components.GymFolioIcons
import com.shafin.gymfolio.ui.components.MuscleMapView
import com.shafin.gymfolio.ui.theme.GymFolioMotion
import com.shafin.gymfolio.ui.theme.GymFolioThemeDefaults
import kotlinx.coroutines.delay
import java.util.UUID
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
    lastBestAssistByExercise: Map<String, Double> = emptyMap(),
    openPickerInitially: Boolean = false,
    bodyPaths: BodyFigurePaths? = null,
    isRedHeat: Boolean = true,
    onTapMuscle: (String, Map<String, MuscleSlugBreakdown>) -> Unit = { _, _ -> },
    onExpandMap: (String, Map<String, MuscleSlugBreakdown>) -> Unit = { _, _ -> },
    onOpenExerciseDemo: (ExerciseEntity) -> Unit = {},
    onMinimize: () -> Unit,
    onUpdatePayload: (ActiveWorkoutPayload, Boolean) -> Unit,
    onCommitImmediate: (ActiveWorkoutPayload) -> Unit = { onUpdatePayload(it, false) },
    onStartManualRest: (Int) -> Unit,
    onAdjustRest: (Long) -> Unit,
    onSkipRest: () -> Unit,
    onRemoveSetWithUndo: (exIndex: Int, setIndex: Int) -> Unit,
    onRemoveExerciseWithUndo: (exIndex: Int) -> Unit = {},
    onCompleteConfirm: (updateTemplate: Boolean, completedSetsOnly: Boolean) -> Unit,
    onPromptEnd: () -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val rowMetrics = remember(setBoxSize) { metricsFor(setBoxSize) }
    val listState = rememberLazyListState()

    ClearFocusOnImeHide()
    ClearFocusOnScroll(listState)

    LaunchedEffect(payload.dayId, artIsDark, payload.exercises.size) {
        val artKeys = payload.exercises.mapNotNull { exercisesById[it.exerciseId]?.artKey }
        if (artKeys.isNotEmpty()) {
            assetCatalog.prewarmThumbnails(artKeys, artIsDark)
        }
    }

    var nowMs by remember(startedAtMs) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAtMs, restEndAtMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val elapsedSec = ((nowMs - startedAtMs) / 1000L).coerceAtLeast(0L)
    val restRemainingSec = restEndAtMs?.let { ((it - nowMs) / 1000L).coerceAtLeast(0L) } ?: 0L

    val exerciseKeys = remember(payload.exercises) {
        ActiveWorkoutLogic.computeStableExerciseKeys(payload.exercises)
    }

    var menuOpen by remember { mutableStateOf(false) }
    var restPresetMenuOpen by remember { mutableStateOf(false) }
    var summaryVisible by remember { mutableStateOf(false) }
    var focusedExKey by remember { mutableStateOf<String?>(null) }
    var showCompleteSheet by remember { mutableStateOf(false) }
    var showReorderSheet by remember { mutableStateOf(false) }
    var pickerMode by remember { mutableStateOf<PickerMode?>(if (openPickerInitially && payload.exercises.isEmpty()) PickerMode.Add else null) }
    val expandedCompletedKeys = remember { mutableStateMapOf<String, Boolean>() }
    val applyDownWeight = remember { mutableStateMapOf<String, PendingWeightCopy>() }
    val focusedIdx = focusedExKey?.let { key -> exerciseKeys.indexOf(key).takeIf { it >= 0 } }

    LaunchedEffect(openPickerInitially) {
        if (openPickerInitially && payload.exercises.isEmpty()) {
            pickerMode = PickerMode.Add
        }
    }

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
                                        focusManager.clearFocus()
                                        if (restRunning) onSkipRest()
                                        else onStartManualRest(restDefaultSec)
                                    },
                                    onLongClick = {
                                        focusManager.clearFocus()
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
                            if (payload.exercises.size > 1) {
                                DropdownMenuItem(
                                    text = { Text("Reorder exercises", color = palette.label) },
                                    onClick = {
                                        menuOpen = false
                                        focusManager.clearFocus()
                                        showReorderSheet = true
                                    },
                                )
                            }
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
                                text = { Text("Finish / Discard", color = palette.danger, fontWeight = FontWeight.SemiBold) },
                                onClick = {
                                    menuOpen = false
                                    focusManager.clearFocus()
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
                state = listState,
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
                                val selected = focusedIdx == null
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (selected) palette.accent else palette.cardSurface)
                                        .clickable { focusedExKey = null }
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
                            itemsIndexed(payload.exercises, key = { i, _ -> "fp_${exerciseKeys[i]}" }) { idx, ex ->
                                val itemKey = exerciseKeys[idx]
                                val selected = focusedIdx == idx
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
                                        .clickable { focusedExKey = if (selected) null else itemKey }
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

                // Empty state when all exercises were removed mid-session
                if (payload.exercises.isEmpty()) {
                    item(key = "empty_session", contentType = "empty_session") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(palette.cardSurface)
                                .padding(horizontal = 20.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "No exercises in this session",
                                color = palette.label,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Tap Add Exercise below to add one.",
                                color = palette.labelSecondary,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }

                // Exercise Cards
                val displayedIndices = if (focusedIdx != null) {
                    listOf(focusedIdx)
                } else {
                    payload.exercises.indices.toList()
                }

                itemsIndexed(
                    items = displayedIndices,
                    key = { _, ei -> "ex_${exerciseKeys[ei]}" },
                    contentType = { _, _ -> "active_exercise_card" },
                ) { _, ei ->
                    val ex = payload.exercises[ei]
                    val meta = exercisesById[ex.exerciseId]
                    val cardKey = exerciseKeys[ei]
                    val exDone = ActiveWorkoutLogic.isExerciseCompleted(ex)
                    val isAssisted = ExerciseSemantics.isAssisted(ex.exerciseId, ex.displayName)
                    // Pending (!exDone) cards NEVER collapse.
                    val isCollapsed = exDone && expandedCompletedKeys[cardKey] != true
                    var exMenuOpen by remember(cardKey) { mutableStateOf(false) }
                    val hasPr = if (isAssisted) {
                        val prevAssist = ex.prevBestAssistKg
                        prevAssist != null && ex.sets.any { it.done && it.weightKg != null && it.weightKg >= 0.0 && it.weightKg < prevAssist }
                    } else {
                        ex.prevBestKg > 0.0 && ex.sets.any { it.done && (it.weightKg ?: 0.0) > ex.prevBestKg }
                    }
                    val doneSetsCount = ex.sets.count { it.done }
                    val cardAlpha by animateFloatAsState(
                        targetValue = if (exDone) 0.66f else 1f,
                        animationSpec = tween(GymFolioMotion.MICRO_COLOR_MS),
                        label = "exCardAlpha",
                    )

                    Column(
                        modifier = Modifier
                            .animateItem()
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
                                    text = when {
                                        isCollapsed -> "${ex.sets.size}/${ex.sets.size} sets complete · tap name to expand"
                                        isAssisted -> "$doneSetsCount/${ex.sets.size} done" +
                                            (ex.prevBestAssistKg?.let { " · Best ${fmtKg(it)} assist" } ?: "") +
                                            " · Lower = harder"
                                        else -> "$doneSetsCount/${ex.sets.size} done" + if (ex.prevBestKg > 0.0) " · Best ${fmtKg(ex.prevBestKg)}" else ""
                                    },
                                    color = palette.labelSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }

                            Box {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(if (exMenuOpen) palette.accentSoft else palette.surfaceHigh)
                                        .clickable {
                                            focusManager.clearFocus()
                                            exMenuOpen = true
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = GymFolioIcons.MoreVert,
                                        contentDescription = "Exercise options",
                                        tint = if (exMenuOpen) palette.accentInk else palette.labelSecondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                DropdownMenu(
                                    expanded = exMenuOpen,
                                    onDismissRequest = { exMenuOpen = false },
                                    containerColor = palette.surfaceHigh,
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Swap exercise", color = palette.label) },
                                        onClick = {
                                            exMenuOpen = false
                                            pickerMode = PickerMode.Swap(ei)
                                        },
                                    )
                                    if (ei > 0) {
                                        DropdownMenuItem(
                                            text = { Text("Move up", color = palette.label) },
                                            onClick = {
                                                exMenuOpen = false
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onCommitImmediate(ActiveWorkoutLogic.moveExercise(payload, ei, ei - 1))
                                            },
                                        )
                                    }
                                    if (ei < payload.exercises.lastIndex) {
                                        DropdownMenuItem(
                                            text = { Text("Move down", color = palette.label) },
                                            onClick = {
                                                exMenuOpen = false
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onCommitImmediate(ActiveWorkoutLogic.moveExercise(payload, ei, ei + 1))
                                            },
                                        )
                                    }
                                    if (payload.exercises.size > 1) {
                                        DropdownMenuItem(
                                            text = { Text("Reorder all…", color = palette.label) },
                                            onClick = {
                                                exMenuOpen = false
                                                showReorderSheet = true
                                            },
                                        )
                                    }
                                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                                    DropdownMenuItem(
                                        text = { Text("Remove from session", color = palette.danger, fontWeight = FontWeight.SemiBold) },
                                        onClick = {
                                            exMenuOpen = false
                                            expandedCompletedKeys.remove(cardKey)
                                            applyDownWeight.remove(cardKey)
                                            if (focusedExKey == cardKey) focusedExKey = null
                                            onRemoveExerciseWithUndo(ei)
                                        },
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (exDone) palette.accent else palette.surfaceHigh)
                                    .clickable {
                                        focusManager.clearFocus()
                                        val targetDone = !exDone
                                        if (targetDone) {
                                            expandedCompletedKeys.remove(cardKey)
                                            applyDownWeight.remove(cardKey)
                                        }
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
                            // Column headers (strictly Reps left, optional Weight / Assist kg right)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text("Set", color = palette.labelTertiary, fontSize = 10.5.sp, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))
                                Text("Reps", color = palette.labelTertiary, fontSize = 10.5.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                                Text(
                                    text = if (isAssisted) "Assist (kg)" else "Weight (kg, opt.)",
                                    color = if (isAssisted) palette.accentInk else palette.labelTertiary,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isAssisted) FontWeight.SemiBold else FontWeight.Normal,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1.08f),
                                )
                                Spacer(Modifier.width(rowMetrics.checkSize))
                            }

                            ex.sets.forEachIndexed { si, s ->
                                val pendingCopy = if (si == 0) applyDownWeight[cardKey] else null
                                ActiveSetRow(
                                    rowKey = "${cardKey}_$si",
                                    setIndex = si,
                                    set = s,
                                    metrics = rowMetrics,
                                    isAssisted = isAssisted,
                                    bodyWeightKg = payload.bodyWeightKg,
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
                                            applyDownWeight[cardKey] = PendingWeightCopy(newW)
                                        } else if (si == 0 || si > 0) {
                                            applyDownWeight.remove(cardKey)
                                        }
                                    },
                                    onFillPrev = {
                                        if (s.prevReps > 0) {
                                            focusManager.clearFocus()
                                            onUpdatePayload(
                                                payload.updateSet(ei, si) {
                                                    it.copy(reps = s.prevReps, weightKg = s.prevWeightKg)
                                                },
                                                false,
                                            )
                                        }
                                    },
                                    onApplyDown = { targetW ->
                                        focusManager.clearFocus()
                                        applyDownWeight.remove(cardKey)
                                        onCommitImmediate(
                                            payload.updateExercise(ei) { e ->
                                                e.copy(
                                                    sets = e.sets.mapIndexed { idx, item ->
                                                        if (idx > 0 && !item.done) item.copy(weightKg = targetW) else item
                                                    },
                                                )
                                            },
                                        )
                                    },
                                    onDismissApplyDown = {
                                        focusManager.clearFocus()
                                        applyDownWeight.remove(cardKey)
                                    },
                                    onToggleDone = {
                                        focusManager.clearFocus()
                                        val nextDone = !s.done
                                        val updated = payload.updateSet(ei, si) { it.copy(done = nextDone) }
                                        if (si == 0 && nextDone) applyDownWeight.remove(cardKey)
                                        if (nextDone && ActiveWorkoutLogic.isExerciseCompleted(updated.exercises[ei])) {
                                            expandedCompletedKeys.remove(cardKey)
                                        }
                                        if (nextDone) onUpdatePayload(updated, true)
                                        else onCommitImmediate(updated)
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
                                            onCommitImmediate(
                                                payload.updateExercise(ei) { e ->
                                                    e.copy(sets = e.sets + last.copy(prevReps = 0, prevWeightKg = null, done = false))
                                                },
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
                        .clickable {
                            focusManager.clearFocus()
                            showCompleteSheet = true
                        }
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
                val assisted = ExerciseSemantics.isAssisted(picked.id, picked.name)
                val bestKg = if (assisted) 0.0 else (hist?.first ?: 0.0)
                val bestAssistKg = if (assisted) lastBestAssistByExercise[picked.id] else null
                val prevSets = hist?.second.orEmpty()
                if (swapIndex != null && swapIndex in payload.exercises.indices) {
                    val old = payload.exercises[swapIndex]
                    val newEx = ActiveExerciseState(
                        exerciseId = picked.id,
                        displayName = picked.name,
                        note = "",
                        prevBestKg = bestKg,
                        prevBestAssistKg = bestAssistKg,
                        instanceId = UUID.randomUUID().toString(),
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
                    applyDownWeight.remove(exerciseKeys[swapIndex])
                    if (focusedExKey == exerciseKeys[swapIndex]) focusedExKey = newEx.instanceId
                    onCommitImmediate(payload.updateExercise(swapIndex) { newEx })
                } else {
                    val defaultCount = if (prevSets.isNotEmpty()) prevSets.size.coerceIn(1, 6) else 3
                    val newEx = ActiveExerciseState(
                        exerciseId = picked.id,
                        displayName = picked.name,
                        note = "",
                        prevBestKg = bestKg,
                        prevBestAssistKg = bestAssistKg,
                        instanceId = UUID.randomUUID().toString(),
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
                    onCommitImmediate(payload.copy(exercises = payload.exercises + newEx))
                }
                pickerMode = null
            },
        )
    }

    if (showReorderSheet) {
        ReorderExercisesSheet(
            exercises = payload.exercises,
            exerciseKeys = exerciseKeys,
            onDismiss = { showReorderSheet = false },
            onMove = { from, to ->
                onCommitImmediate(ActiveWorkoutLogic.moveExercise(payload, from, to))
            },
        )
    }

    if (showCompleteSheet) {
        FinishWorkoutSheet(
            payload = payload,
            elapsedSec = elapsedSec,
            onDismiss = { showCompleteSheet = false },
            onSave = { updateTpl, completedOnly ->
                showCompleteSheet = false
                onCompleteConfirm(updateTpl, completedOnly)
            },
            onDiscard = {
                showCompleteSheet = false
                onPromptEnd()
            },
            allowDiscard = !allDone,
        )
    }
}

@Composable
private fun ActiveSetRow(
    rowKey: String,
    setIndex: Int,
    set: ActiveSetState,
    metrics: SetRowMetrics,
    isAssisted: Boolean,
    bodyWeightKg: Double?,
    pendingCopy: PendingWeightCopy?,
    onChangeReps: (Int) -> Unit,
    onChangeWeight: (Double?) -> Unit,
    onFillPrev: () -> Unit,
    onApplyDown: (Double?) -> Unit,
    onDismissApplyDown: () -> Unit,
    onToggleDone: () -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val focusManager = LocalFocusManager.current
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

    val beatLast = set.done && set.prevReps > 0 && ExerciseSemantics.isBetterSet(
        isAssisted = isAssisted,
        weightKg = set.weightKg,
        reps = set.reps,
        prevWeightKg = set.prevWeightKg,
        prevReps = set.prevReps,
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
                            focusManager.clearFocus()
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
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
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
                            focusManager.clearFocus()
                            val next = set.reps + 1
                            repsText = next.toString()
                            onChangeReps(next)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+", color = palette.labelSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Weight / Assist box (right, optional kg) with full-height −2.5 / +2.5 touch targets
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
                            focusManager.clearFocus()
                            val next = round1(((set.weightKg ?: 0.0) - 2.5).coerceAtLeast(0.0))
                            val target = if (next == 0.0 && !isAssisted) null else next
                            weightText = formatWeightInput(target)
                            onChangeWeight(target)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("−", color = palette.labelSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (weightText.isEmpty()) {
                        Text(if (isAssisted) "0 = BW" else "Opt.", color = palette.labelTertiary, fontSize = 11.sp)
                    }
                    BasicTextField(
                        value = weightText,
                        onValueChange = { raw ->
                            val cleaned = ExerciseSemantics.sanitizeDecimalInput(raw)
                            weightText = cleaned
                            if (cleaned.isEmpty()) {
                                onChangeWeight(null)
                            } else {
                                cleaned.toDoubleOrNull()?.let { onChangeWeight(round1(it)) }
                            }
                        },
                        singleLine = true,
                        cursorBrush = SolidColor(palette.accent),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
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
                            focusManager.clearFocus()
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

        // Tappable "Last:" hint row + effective load (for assisted) + "↑ Beat last" badge
        if (set.prevReps > 0 || (isAssisted && set.weightKg != null && bodyWeightKg != null && bodyWeightKg > 0.0)) {
            val prevLabel = buildString {
                if (set.prevReps > 0) {
                    append("Last: ${set.prevReps} × ")
                    append(
                        when {
                            isAssisted && set.prevWeightKg != null -> "${fmtKg(set.prevWeightKg)} assist"
                            set.prevWeightKg != null -> fmtKg(set.prevWeightKg)
                            else -> "BW"
                        },
                    )
                }
                if (isAssisted && set.weightKg != null && bodyWeightKg != null && bodyWeightKg > 0.0) {
                    if (isNotEmpty()) append(" · ")
                    if (set.weightKg == 0.0) {
                        append("Full BW")
                    } else {
                        val eff = (bodyWeightKg - set.weightKg).coerceAtLeast(0.0)
                        append("~${fmtKg(eff)} lifted")
                    }
                }
            }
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
                        .clickable(enabled = set.prevReps > 0, onClick = onFillPrev)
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

        // Dismissible 1-tap "Apply weight to remaining sets" banner on Set 1
        if (pendingCopy != null) {
            val wLabel = pendingCopy.weightKg?.let { fmtKg(it) } ?: if (isAssisted) "0 kg" else "BW"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.accentSoft)
                    .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.accent)
                            .clickable { onApplyDown(pendingCopy.weightKg) }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text("Apply", color = palette.onAccent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceHigh)
                            .clickable(onClick = onDismissApplyDown),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = GymFolioIcons.Close,
                            contentDescription = "Dismiss",
                            tint = palette.labelSecondary,
                            modifier = Modifier.size(12.dp),
                        )
                    }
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
private fun ReorderExercisesSheet(
    exercises: List<ActiveExerciseState>,
    exerciseKeys: List<String>,
    onDismiss: () -> Unit,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val haptics = LocalHapticFeedback.current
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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Reorder exercises", color = palette.label, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Tap arrows to arrange · template stays unchanged unless saved at finish",
                    color = palette.labelSecondary,
                    fontSize = 12.sp,
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(
                    items = exercises,
                    key = { idx, _ -> exerciseKeys[idx] },
                    contentType = { _, _ -> "reorder_row" },
                ) { idx, ex ->
                    val doneSets = ex.sets.count { it.done }
                    val isDone = ActiveWorkoutLogic.isExerciseCompleted(ex)
                    Row(
                        modifier = Modifier
                            .animateItem()
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surfaceHigh)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "${idx + 1}",
                            color = palette.labelTertiary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            modifier = Modifier.width(20.dp),
                            textAlign = TextAlign.Center,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ex.displayName,
                                color = palette.label,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (isDone) "Done" else "$doneSets/${ex.sets.size} sets",
                                color = if (isDone) palette.accentInk else palette.labelSecondary,
                                fontSize = 11.sp,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val canUp = idx > 0
                            val canDown = idx < exercises.lastIndex
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (canUp) palette.cardSurface else palette.cardSurface.copy(alpha = 0.4f))
                                    .clickable(enabled = canUp) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMove(idx, idx - 1)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = GymFolioIcons.ChevronUp,
                                    contentDescription = "Move up",
                                    tint = if (canUp) palette.label else palette.labelTertiary.copy(alpha = 0.4f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (canDown) palette.cardSurface else palette.cardSurface.copy(alpha = 0.4f))
                                    .clickable(enabled = canDown) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMove(idx, idx + 1)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = GymFolioIcons.ChevronDown,
                                    contentDescription = "Move down",
                                    tint = if (canDown) palette.label else palette.labelTertiary.copy(alpha = 0.4f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.accent)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Text("Done", color = palette.onAccent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinishWorkoutSheet(
    payload: ActiveWorkoutPayload,
    elapsedSec: Long,
    onDismiss: () -> Unit,
    onSave: (updateTemplate: Boolean, completedSetsOnly: Boolean) -> Unit,
    onDiscard: () -> Unit,
    allowDiscard: Boolean = true,
) {
    val palette = GymFolioThemeDefaults.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val doneCount = ActiveWorkoutLogic.completedSets(payload)
    val totalCount = ActiveWorkoutLogic.totalSets(payload)
    val allDone = totalCount > 0 && doneCount == totalCount
    val hasPartial = doneCount > 0 && doneCount < totalCount
    val isPlanned = payload.routineId.isNotBlank()
    val structChanged = remember(payload) { isPlanned && ActiveWorkoutLogic.hasStructureChanged(payload) }

    var completedOnly by remember(hasPartial) { mutableStateOf(hasPartial) }
    var updateTpl by remember { mutableStateOf(false) }
    var discardArmed by remember { mutableStateOf(false) }

    val displayVolume = remember(payload, allDone, completedOnly, hasPartial) {
        ActiveWorkoutLogic.totalVolumeKg(payload, onlyCompleted = hasPartial && completedOnly)
    }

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
            if (allDone || !allowDiscard) {
                // Clean All-Done confirmation: NO Keep Training, NO Discard, NO scope toggle
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Complete ${payload.dayName}?", color = palette.label, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = if (isPlanned) "Log this session to History and advance your rotation."
                        else "Log this session to History.",
                        color = palette.labelSecondary,
                        fontSize = 12.sp,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryTile("Time", ActiveWorkoutLogic.formatElapsed(elapsedSec), Modifier.weight(1f))
                    SummaryTile("Sets", totalCount.toString(), Modifier.weight(1f))
                    SummaryTile("Volume", "${fmtVolCompact(displayVolume)} kg", Modifier.weight(1f))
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
                            .background(palette.accent)
                            .clickable { onSave(structChanged && updateTpl, false) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Yes, Complete", color = palette.onAccent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                // Early / incomplete finish: Save vs 2-tap Discard vs Keep Training
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Finish ${payload.dayName} early?", color = palette.label, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    Text("Save this partial workout or discard it cleanly.", color = palette.labelSecondary, fontSize = 12.sp)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryTile("Time", ActiveWorkoutLogic.formatElapsed(elapsedSec), Modifier.weight(1f))
                    SummaryTile("Sets", "$doneCount/$totalCount", Modifier.weight(1f))
                    SummaryTile("Volume", "${fmtVolCompact(displayVolume)} kg", Modifier.weight(1f))
                }

                if (hasPartial) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surfaceHigh)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(true to "Completed only ($doneCount)", false to "All sets ($totalCount)").forEach { (isOnly, label) ->
                            val selected = completedOnly == isOnly
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) palette.cardSurface else Color.Transparent)
                                    .clickable { completedOnly = isOnly }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) palette.accentInk else palette.labelSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                if (structChanged && (doneCount > 0 || totalCount > 0)) {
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

                if (totalCount > 0) {
                    val saveLabel = when {
                        hasPartial && completedOnly -> "Save Workout ($doneCount sets)"
                        hasPartial -> "Save Workout ($totalCount sets)"
                        doneCount == 0 -> "Save All ($totalCount sets)"
                        else -> "Save Workout"
                    }
                    val saveBg = if (doneCount > 0) palette.accent else palette.accentSoft
                    val saveFg = if (doneCount > 0) palette.onAccent else palette.accentInk
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(saveBg)
                            .clickable { onSave(structChanged && updateTpl, hasPartial && completedOnly) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(saveLabel, color = saveFg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (discardArmed) palette.danger else palette.endBg)
                        .clickable {
                            if (doneCount > 0 && !discardArmed) {
                                discardArmed = true
                            } else {
                                onDiscard()
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (discardArmed) {
                            "Confirm Discard ($doneCount logged set${if (doneCount == 1) "" else "s"})"
                        } else {
                            "Discard Without Saving"
                        },
                        color = if (discardArmed) Color.White else palette.danger,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surfaceHigh)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Keep Training", color = palette.labelSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickStartPickerSheet(
    routines: List<RoutineWithDays>,
    onDismiss: () -> Unit,
    onStartSingleWorkout: () -> Unit,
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
            item(key = "single_workout_freestyle") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.accentSoft)
                        .border(1.dp, palette.accent.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onStartSingleWorkout)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("+ Single Workout (Freestyle)", color = palette.accentInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Ad-hoc session · doesn't shift plan rotation", color = palette.labelSecondary, fontSize = 11.sp)
                    }
                    Icon(
                        imageVector = GymFolioIcons.ChevronRight,
                        contentDescription = null,
                        tint = palette.accentInk,
                        modifier = Modifier.size(18.dp),
                    )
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

private fun fmtVolCompact(v: Double): String =
    if (v % 1.0 == 0.0) v.toInt().toString() else round1(v).toString()

private fun formatWeightInput(v: Double?): String = when {
    v == null -> ""
    v % 1.0 == 0.0 -> v.toInt().toString()
    else -> round1(v).toString()
}

private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0
private fun fmtKg(v: Double): String = if (v % 1.0 == 0.0) "${v.toInt()} kg" else "${round1(v)} kg"
