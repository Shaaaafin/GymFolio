package com.shafin.gymfolio.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shafin.gymfolio.data.RoutineWithDays
import com.shafin.gymfolio.data.WorkoutDayWithExercises
import com.shafin.gymfolio.data.assets.BodyFigurePaths
import com.shafin.gymfolio.data.db.ExerciseEntity
import com.shafin.gymfolio.domain.ActiveExerciseState
import com.shafin.gymfolio.domain.ActiveSetState
import com.shafin.gymfolio.domain.ActiveWorkoutLogic
import com.shafin.gymfolio.domain.ActiveWorkoutPayload
import com.shafin.gymfolio.domain.MuscleMapExerciseInput
import com.shafin.gymfolio.domain.MuscleMapMapping
import com.shafin.gymfolio.domain.MuscleSlugBreakdown
import com.shafin.gymfolio.domain.RotationQueue
import com.shafin.gymfolio.ui.components.GymFolioIcons
import com.shafin.gymfolio.ui.components.MuscleMapView
import com.shafin.gymfolio.ui.theme.GymFolioMotion
import com.shafin.gymfolio.ui.theme.GymFolioThemeDefaults
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

/**
 * Full-screen sweat-proof Active Workout logger (GM-301, GM-302, GM-304):
 * - Top bar: minimize arrow, live stopwatch, done/total sets, and quiet overflow menu
 * - Collapsible Muscle Summary card carrying its own Hide pill
 * - Reps-first inputs (Reps left, optional Weight kg right) with 48dp touch targets
 * - 1.5dp accent border on pending cards; GPU-dimmed ✓ Done completed cards
 * - Footer: "${done}/${total} done" (no kg readout) + "Complete Workout" CTA
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ActiveWorkoutScreen(
    payload: ActiveWorkoutPayload,
    startedAtMs: Long,
    restEndAtMs: Long?,
    exercisesById: Map<String, ExerciseEntity>,
    bodyPaths: BodyFigurePaths? = null,
    isRedHeat: Boolean = true,
    onTapMuscle: (String, Map<String, MuscleSlugBreakdown>) -> Unit = { _, _ -> },
    onExpandMap: (String, Map<String, MuscleSlugBreakdown>) -> Unit = { _, _ -> },
    onMinimize: () -> Unit,
    onUpdatePayload: (ActiveWorkoutPayload, Boolean) -> Unit,
    onAdjustRest: (Long) -> Unit,
    onSkipRest: () -> Unit,
    onRemoveSetWithUndo: (exIndex: Int, setIndex: Int) -> Unit,
    onCompleteConfirm: (updateTemplate: Boolean) -> Unit,
    onPromptEnd: () -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val haptics = LocalHapticFeedback.current
    val json = remember { Json { ignoreUnknownKeys = true } }

    var nowMs by remember(startedAtMs) { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAtMs, restEndAtMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000L)
        }
    }
    val elapsedSec = ((nowMs - startedAtMs) / 1000L).coerceAtLeast(0L)
    val restRemainingSec = restEndAtMs?.let { ((it - nowMs) / 1000L).coerceAtLeast(0L) } ?: 0L

    var menuOpen by remember { mutableStateOf(false) }
    var summaryVisible by remember { mutableStateOf(true) }
    var focusedExIndex by remember { mutableStateOf<Int?>(null) }
    var showCompleteSheet by remember { mutableStateOf(false) }

    var prevRestSec by remember { mutableStateOf(restRemainingSec) }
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

    val muscleBreakdown = remember(payload, exercisesById) {
        val inputs = payload.exercises.map { ex ->
            val meta = exercisesById[ex.exerciseId]
            val primary = meta?.let {
                runCatching { json.decodeFromString<List<String>>(it.primaryMusclesJson) }.getOrDefault(emptyList())
            }.orEmpty()
            val secondary = meta?.let {
                runCatching { json.decodeFromString<List<String>>(it.secondaryMusclesJson) }.getOrDefault(emptyList())
            }.orEmpty()
            MuscleMapExerciseInput(
                exerciseName = ex.displayName,
                setCount = ex.sets.size,
                primaryMuscles = primary,
                secondaryMuscles = secondary,
            )
        }
        MuscleMapMapping.computeBreakdown(inputs)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        // Top App Bar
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

                Box {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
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
                            text = { Text(if (allDone) "Clear all done marks" else "Mark all sets done", color = palette.label) },
                            onClick = {
                                menuOpen = false
                                val targetDone = !allDone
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
        }

        // Scrollable workout body
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Optional rest timer countdown strip
            if (restRemainingSec > 0L) {
                item(key = "rest_bar") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.accentSoft)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Rest timer", color = palette.labelSecondary, fontSize = 11.sp)
                            Text(
                                text = ActiveWorkoutLogic.formatElapsed(restRemainingSec),
                                color = palette.accentInk,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RestChip("−15s", palette.cardSurface, palette.label) { onAdjustRest(-15L) }
                            RestChip("+15s", palette.cardSurface, palette.label) { onAdjustRest(15L) }
                            RestChip("Skip", palette.accent, palette.onAccent, onSkipRest)
                        }
                    }
                }
            }

            // Collapsible muscle summary card (carries its own Hide pill!)
            item(key = "muscle_summary") {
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
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Target muscles", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("Primary 1.0 · Secondary 0.5 effective sets", color = palette.labelTertiary, fontSize = 11.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.surfaceHigh)
                                .clickable { summaryVisible = !summaryVisible }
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
                                .height(200.dp),
                        )
                    }
                }
            }

            // Exercise focus pills
            if (payload.exercises.size > 1) {
                item(key = "focus_strip") {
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
                            Box(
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
                            ) {
                                Text(
                                    text = "${if (exDone) "✓ " else ""}${idx + 1}. $short",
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

            // Exercise Cards (pending = 1.5dp accent outline, done = dimmed + ✓ Done badge)
            val displayedIndices = if (focusedExIndex != null && focusedExIndex!! in payload.exercises.indices) {
                listOf(focusedExIndex!!)
            } else {
                payload.exercises.indices.toList()
            }

            itemsIndexed(displayedIndices, key = { _, ei -> "ex_${ei}_${payload.exercises[ei].exerciseId}" }) { _, ei ->
                val ex = payload.exercises[ei]
                val exDone = ActiveWorkoutLogic.isExerciseCompleted(ex)
                val hasPr = ex.prevBestKg > 0.0 && ex.sets.any { it.done && (it.weightKg ?: 0.0) > ex.prevBestKg }
                val cardAlpha by animateFloatAsState(
                    targetValue = if (exDone) 0.62f else 1f,
                    animationSpec = tween(GymFolioMotion.MICRO_COLOR_MS),
                    label = "exCardAlpha",
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = cardAlpha }
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.cardSurface)
                        .then(
                            if (!exDone) Modifier.border(1.5.dp, palette.accent, RoundedCornerShape(22.dp))
                            else Modifier,
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = ex.displayName,
                                    color = palette.label,
                                    fontSize = 15.sp,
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
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                    ) {
                                        Text("★ PR", color = palette.goldInk, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Text(
                                text = "${ex.sets.count { it.done }}/${ex.sets.size} done" + if (ex.prevBestKg > 0.0) " · Best ${fmtKg(ex.prevBestKg)}" else "",
                                color = palette.labelSecondary,
                                fontSize = 11.sp,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (exDone) palette.accent else palette.surfaceHigh)
                                .clickable {
                                    val targetDone = !exDone
                                    onUpdatePayload(
                                        payload.updateExercise(ei) { e ->
                                            e.copy(sets = e.sets.map { it.copy(done = targetDone) })
                                        },
                                        targetDone,
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = if (exDone) "✓ Done" else "Done",
                                color = if (exDone) palette.onAccent else palette.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    // Column headers (strictly Reps left, Weight kg right)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("Set", color = palette.labelTertiary, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.width(26.dp))
                        Text("Reps", color = palette.labelTertiary, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                        Text("Weight (kg, opt.)", color = palette.labelTertiary, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1.1f))
                        Spacer(Modifier.width(40.dp))
                    }

                    ex.sets.forEachIndexed { si, s ->
                        ActiveSetRow(
                            setIndex = si,
                            set = s,
                            canRemove = ex.sets.size > 1,
                            onChangeReps = { newReps ->
                                onUpdatePayload(
                                    payload.updateSet(ei, si) { it.copy(reps = newReps.coerceAtLeast(0)) },
                                    false,
                                )
                            },
                            onChangeWeight = { newW ->
                                onUpdatePayload(
                                    payload.updateSet(ei, si) { it.copy(weightKg = newW?.coerceAtLeast(0.0)) },
                                    false,
                                )
                            },
                            onToggleDone = {
                                val nextDone = !s.done
                                onUpdatePayload(
                                    payload.updateSet(ei, si) { it.copy(done = nextDone) },
                                    nextDone,
                                )
                            },
                            onRemove = { onRemoveSetWithUndo(ei, si) },
                        )
                    }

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
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // Pinned footer: "${done}/${total} done" (no kg readout) + Complete Workout CTA
        Row(
            modifier = Modifier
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

    if (showCompleteSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val structChanged = remember(payload) { ActiveWorkoutLogic.hasStructureChanged(payload) }
        var updateTpl by remember { mutableStateOf(true) }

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
                            text = "Also update ${payload.dayName} plan with your added/removed sets",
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
    setIndex: Int,
    set: ActiveSetState,
    canRemove: Boolean,
    onChangeReps: (Int) -> Unit,
    onChangeWeight: (Double?) -> Unit,
    onToggleDone: () -> Unit,
    onRemove: () -> Unit,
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .width(26.dp)
                .clip(RoundedCornerShape(6.dp))
                .clickable(enabled = canRemove, onClick = onRemove)
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "S${setIndex + 1}",
                color = if (canRemove) palette.labelSecondary else palette.labelTertiary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
        }

        // Reps box (left) with quick − / + steppers
        Row(
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surfaceHigh)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { onChangeReps((set.reps - 1).coerceAtLeast(0)) },
                contentAlignment = Alignment.Center,
            ) {
                Text("−", color = palette.labelSecondary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            BasicTextField(
                value = set.reps.toString(),
                onValueChange = { txt -> txt.filter(Char::isDigit).toIntOrNull()?.let(onChangeReps) },
                singleLine = true,
                cursorBrush = SolidColor(palette.accent),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = TextStyle(
                    color = palette.label,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    fontFeatureSettings = "tnum",
                ),
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { onChangeReps(set.reps + 1) },
                contentAlignment = Alignment.Center,
            ) {
                Text("+", color = palette.labelSecondary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Weight box (right, optional kg) with quick −2.5 / +2.5 steppers
        Row(
            modifier = Modifier
                .weight(1.1f)
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surfaceHigh)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable {
                        val next = ((set.weightKg ?: 0.0) - 2.5).coerceAtLeast(0.0)
                        onChangeWeight(round1(next))
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("−", color = palette.labelSecondary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                val wText = set.weightKg?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }.orEmpty()
                if (wText.isEmpty()) {
                    Text("Opt.", color = palette.labelTertiary, fontSize = 12.sp)
                }
                BasicTextField(
                    value = wText,
                    onValueChange = { txt ->
                        val clean = txt.trim()
                        if (clean.isEmpty()) onChangeWeight(null)
                        else clean.toDoubleOrNull()?.let { onChangeWeight(round1(it)) }
                    },
                    singleLine = true,
                    cursorBrush = SolidColor(palette.accent),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TextStyle(
                        color = palette.label,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        fontFeatureSettings = "tnum",
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable {
                        val next = (set.weightKg ?: 0.0) + 2.5
                        onChangeWeight(round1(next))
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("+", color = palette.labelSecondary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Done toggle button
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(doneBg)
                .clickable(onClick = onToggleDone),
            contentAlignment = Alignment.Center,
        ) {
            Icon(GymFolioIcons.Check, contentDescription = "Toggle set done", tint = doneTint, modifier = Modifier.size(18.dp))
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

private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0
private fun fmtKg(v: Double): String = if (v % 1.0 == 0.0) "${v.toInt()} kg" else "${round1(v)} kg"
