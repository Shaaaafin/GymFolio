package com.shafin.gymfolio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.shafin.gymfolio.data.RoutineWithDays
import com.shafin.gymfolio.data.WorkoutDayWithExercises
import com.shafin.gymfolio.data.assets.AssetCatalogLoader
import com.shafin.gymfolio.data.db.ExerciseEntity
import com.shafin.gymfolio.domain.ActiveExerciseState
import com.shafin.gymfolio.domain.ActiveSetState
import com.shafin.gymfolio.domain.ActiveWorkoutLogic
import com.shafin.gymfolio.domain.ActiveWorkoutPayload
import com.shafin.gymfolio.domain.ExerciseSearch
import com.shafin.gymfolio.domain.ExerciseSemantics
import com.shafin.gymfolio.domain.RotationQueue
import com.shafin.gymfolio.ui.components.ClearFocusOnImeHide
import com.shafin.gymfolio.ui.components.ClearFocusOnScroll
import com.shafin.gymfolio.ui.components.ExerciseIllustration
import com.shafin.gymfolio.ui.components.GymFolioIcons
import com.shafin.gymfolio.ui.theme.GymFolioThemeDefaults
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

private data class PlanDayChoice(
    val routine: RoutineWithDays,
    val day: WorkoutDayWithExercises,
)

private data class PastSetDraft(
    val rowId: String = UUID.randomUUID().toString(),
    val reps: String,
    val weightKg: String,
    val prevReps: Int = 0,
    val prevWeightKg: Double? = null,
)

private data class PastExerciseDraft(
    val instanceId: String = UUID.randomUUID().toString(),
    val exerciseId: String,
    val displayName: String,
    val note: String,
    val prevBestKg: Double,
    val prevBestAssistKg: Double?,
    val sets: List<PastSetDraft>,
)

/**
 * Full-screen logger for an already-completed workout with custom date,
 * start time, duration, optional template pre-fill, and smart rotation option.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogPastWorkoutScreen(
    routines: List<RoutineWithDays>,
    latestWorkoutDateIso: String?,
    exercises: List<ExerciseEntity>,
    exercisesById: Map<String, ExerciseEntity>,
    parsedMusclesById: Map<String, Pair<List<String>, List<String>>>,
    lastHistoryByExercise: Map<String, Pair<Double, List<Pair<Int, Double?>>>>,
    lastBestAssistByExercise: Map<String, Double>,
    bodyWeightKg: Double?,
    assetCatalog: AssetCatalogLoader,
    artIsDark: Boolean,
    onOpenExerciseDemo: (ExerciseEntity) -> Unit,
    onBack: () -> Unit,
    onSave: (
        dateIso: String,
        timestampMs: Long,
        durationSec: Long,
        title: String,
        routineId: String,
        routineName: String,
        dayId: String?,
        exercises: List<ActiveExerciseState>,
        advanceRotation: Boolean,
        notes: String,
    ) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()

    ClearFocusOnImeHide()
    ClearFocusOnScroll(listState)

    val today = remember { LocalDate.now() }
    val todayUtcMillis = remember(today) { ActiveWorkoutLogic.dateToUtcPickerMillis(today) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH) }

    val choices = remember(routines) {
        val defaultRoutine = routines.firstOrNull { it.routine.isDefault }
        val orderedRoutines = buildList {
            if (defaultRoutine != null) add(defaultRoutine)
            routines.filter { it.routine.id != defaultRoutine?.routine?.id }.forEach(::add)
        }
        orderedRoutines.flatMap { r -> r.days.map { d -> PlanDayChoice(r, d) } }
    }

    val initialChoice = remember(choices) {
        val def = routines.firstOrNull { it.routine.isDefault }
        if (def != null && def.days.isNotEmpty()) {
            val next = RotationQueue.computeNextDay(def.days, def.routine.lastCompletedDayId) { it.day.id }.day
            if (next != null) PlanDayChoice(def, next) else choices.firstOrNull()
        } else {
            choices.firstOrNull()
        }
    }

    var selectedDate by remember { mutableStateOf(today) }
    var selectedTime by remember {
        val now = LocalTime.now()
        mutableStateOf(LocalTime.of(now.hour, (now.minute / 5) * 5))
    }
    var durationText by remember { mutableStateOf("45") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showExercisePicker by remember { mutableStateOf(false) }

    var selectedDayId by remember { mutableStateOf(initialChoice?.day?.day?.id) }
    var selectedRoutineId by remember { mutableStateOf(initialChoice?.routine?.routine?.id.orEmpty()) }
    var selectedRoutineName by remember { mutableStateOf(initialChoice?.routine?.routine?.name ?: "Single Workout") }
    var title by remember { mutableStateOf(initialChoice?.day?.day?.name ?: "Single Workout") }
    var notes by remember { mutableStateOf("") }

    var rotationManuallyToggled by remember { mutableStateOf(false) }
    var advanceRotation by remember {
        mutableStateOf(initialChoice != null && selectedDate.toString() >= (latestWorkoutDateIso ?: ""))
    }

    val exerciseDrafts = remember {
        mutableStateListOf<PastExerciseDraft>().apply {
            if (initialChoice != null) {
                addAll(
                    buildDraftsFromDay(
                        day = initialChoice.day,
                        exercisesById = exercisesById,
                        lastHistoryByExercise = lastHistoryByExercise,
                        lastBestAssistByExercise = lastBestAssistByExercise,
                    ),
                )
            }
        }
    }

    LaunchedEffect(selectedDate, selectedDayId, latestWorkoutDateIso) {
        if (!rotationManuallyToggled) {
            advanceRotation = selectedDayId != null && selectedDate.toString() >= (latestWorkoutDateIso ?: "")
        }
    }

    fun applyChoice(choice: PlanDayChoice?) {
        focusManager.clearFocus()
        rotationManuallyToggled = false
        if (choice == null) {
            selectedDayId = null
            selectedRoutineId = ""
            selectedRoutineName = "Single Workout"
            title = "Single Workout"
            exerciseDrafts.clear()
            advanceRotation = false
        } else {
            selectedDayId = choice.day.day.id
            selectedRoutineId = choice.routine.routine.id
            selectedRoutineName = choice.routine.routine.name
            title = choice.day.day.name
            exerciseDrafts.clear()
            exerciseDrafts.addAll(
                buildDraftsFromDay(
                    day = choice.day,
                    exercisesById = exercisesById,
                    lastHistoryByExercise = lastHistoryByExercise,
                    lastBestAssistByExercise = lastBestAssistByExercise,
                ),
            )
            advanceRotation = selectedDate.toString() >= (latestWorkoutDateIso ?: "")
        }
    }

    val totalSets = exerciseDrafts.sumOf { it.sets.size }
    val estVolumeKg = remember(exerciseDrafts.toList(), bodyWeightKg) {
        val tempPayload = ActiveWorkoutPayload(
            routineId = selectedRoutineId,
            routineName = selectedRoutineName,
            dayId = selectedDayId ?: "past",
            dayName = title,
            originalSetCounts = emptyList(),
            bodyWeightKg = bodyWeightKg,
            exercises = exerciseDrafts.map { it.toActiveExerciseState() },
        )
        ActiveWorkoutLogic.totalVolumeKg(tempPayload)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        // Pinned top bar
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
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(GymFolioIcons.Back, contentDescription = "Back", tint = palette.label, modifier = Modifier.size(21.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Log Completed Workout", color = palette.label, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    Text("Backdate a finished session", color = palette.labelSecondary, fontSize = 12.sp)
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
        }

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
                contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Date, Time & Duration card
                item(key = "when_card") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(palette.cardSurface)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("WHEN", color = palette.accentInk, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                            Text(
                                text = selectedDate.format(dateFormatter),
                                color = palette.label,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val quickDates = listOf(
                                today to "Today",
                                today.minusDays(1) to "Yesterday",
                                today.minusDays(2) to "2 days ago",
                            )
                            items(quickDates, key = { it.second }) { (d, label) ->
                                val selected = selectedDate == d
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (selected) palette.accent else palette.surfaceHigh)
                                        .clickable {
                                            focusManager.clearFocus()
                                            selectedDate = d
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) palette.onAccent else palette.label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            item(key = "pick_date") {
                                val customSelected = selectedDate != today &&
                                    selectedDate != today.minusDays(1) &&
                                    selectedDate != today.minusDays(2)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (customSelected) palette.accentSoft else palette.surfaceHigh)
                                        .border(
                                            1.dp,
                                            if (customSelected) palette.accent else palette.hairline,
                                            RoundedCornerShape(999.dp),
                                        )
                                        .clickable {
                                            focusManager.clearFocus()
                                            showDatePicker = true
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        text = "Pick date",
                                        color = if (customSelected) palette.accentInk else palette.labelSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Start Time picker button
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text("Start time", color = palette.labelTertiary, fontSize = 11.sp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.surfaceHigh)
                                        .clickable {
                                            focusManager.clearFocus()
                                            showTimePicker = true
                                        }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = ActiveWorkoutLogic.formatTimeOfDay(selectedTime),
                                        color = palette.label,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                    )
                                    Icon(
                                        imageVector = GymFolioIcons.Timer,
                                        contentDescription = "Choose start time",
                                        tint = palette.labelSecondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }

                            // Duration (min) stepper box
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text("Duration (min)", color = palette.labelTertiary, fontSize = 11.sp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.surfaceHigh)
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(34.dp)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(9.dp))
                                            .clickable {
                                                focusManager.clearFocus()
                                                val cur = durationText.toIntOrNull() ?: 45
                                                durationText = (cur - 5).coerceAtLeast(1).toString()
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("−", color = palette.labelSecondary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    BasicTextField(
                                        value = durationText,
                                        onValueChange = { raw ->
                                            durationText = raw.filter(Char::isDigit).take(3)
                                        },
                                        singleLine = true,
                                        cursorBrush = SolidColor(palette.accent),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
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
                                            .width(34.dp)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(9.dp))
                                            .clickable {
                                                focusManager.clearFocus()
                                                val cur = durationText.toIntOrNull() ?: 45
                                                durationText = (cur + 5).coerceAtMost(600).toString()
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("+", color = palette.labelSecondary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Workout template selector + title + rotation toggle
                item(key = "template_card") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(palette.cardSurface)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("WORKOUT", color = palette.accentInk, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)

                        if (choices.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(choices, key = { "ch_${it.day.day.id}" }) { ch ->
                                    val selected = selectedDayId == ch.day.day.id
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (selected) palette.accent else palette.surfaceHigh)
                                            .clickable { applyChoice(ch) }
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                    ) {
                                        Text(
                                            text = ch.day.day.name,
                                            color = if (selected) palette.onAccent else palette.label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                item(key = "ch_freestyle") {
                                    val selected = selectedDayId == null
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (selected) palette.accent else palette.surfaceHigh)
                                            .clickable { applyChoice(null) }
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                    ) {
                                        Text(
                                            text = "Freestyle",
                                            color = if (selected) palette.onAccent else palette.labelSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            singleLine = true,
                            label = { Text("Workout title") },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.hairline,
                                focusedTextColor = palette.label,
                                unfocusedTextColor = palette.label,
                                focusedLabelColor = palette.accentInk,
                                unfocusedLabelColor = palette.labelSecondary,
                            ),
                        )

                        if (selectedDayId != null && selectedRoutineId.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surfaceHigh)
                                    .clickable {
                                        rotationManuallyToggled = true
                                        advanceRotation = !advanceRotation
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = advanceRotation,
                                    onCheckedChange = {
                                        rotationManuallyToggled = true
                                        advanceRotation = it
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = palette.accent,
                                        checkmarkColor = palette.onAccent,
                                    ),
                                )
                                Column {
                                    Text(
                                        text = "Advance $selectedRoutineName rotation",
                                        color = palette.label,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = if (advanceRotation) "Sets Up Next to the workout after this"
                                        else "Keeps your current Up Next unchanged",
                                        color = palette.labelTertiary,
                                        fontSize = 10.5.sp,
                                    )
                                }
                            }
                        }
                    }
                }

                // Exercise & set editor cards
                itemsIndexed(exerciseDrafts, key = { _, it -> it.instanceId }) { ei, exDraft ->
                    val meta = exercisesById[exDraft.exerciseId]
                    val assisted = ExerciseSemantics.isAssisted(exDraft.exerciseId, exDraft.displayName)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(palette.cardSurface)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            ExerciseIllustration(
                                artKey = meta?.artKey,
                                customMediaUri = meta?.customMediaUri,
                                assetCatalog = assetCatalog,
                                artIsDark = artIsDark,
                                animate = false,
                                modifier = Modifier
                                    .size(40.dp)
                                    .then(if (meta != null) Modifier.clickable { onOpenExerciseDemo(meta) } else Modifier),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = exDraft.displayName,
                                    color = palette.label,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${exDraft.sets.size} set${if (exDraft.sets.size == 1) "" else "s"}" +
                                        if (assisted) " · Lower assist = harder" else "",
                                    color = palette.labelTertiary,
                                    fontSize = 11.sp,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(palette.surfaceHigh)
                                    .clickable {
                                        focusManager.clearFocus()
                                        exerciseDrafts.removeAt(ei)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(GymFolioIcons.Close, contentDescription = "Remove exercise", tint = palette.labelSecondary, modifier = Modifier.size(15.dp))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("Set", color = palette.labelTertiary, fontSize = 10.5.sp, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))
                            Text("Reps", color = palette.labelTertiary, fontSize = 10.5.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                            Text(
                                text = if (assisted) "Assist (kg)" else "Weight (kg, opt.)",
                                color = if (assisted) palette.accentInk else palette.labelTertiary,
                                fontSize = 10.5.sp,
                                fontWeight = if (assisted) FontWeight.SemiBold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1.1f),
                            )
                            Spacer(Modifier.width(28.dp))
                        }

                        exDraft.sets.forEachIndexed { si, s ->
                            PastSetRowItem(
                                rowKey = s.rowId,
                                setIndex = si,
                                set = s,
                                isAssisted = assisted,
                                canRemove = exDraft.sets.size > 1,
                                onChangeReps = { cleaned ->
                                    val updated = exDraft.sets.toMutableList()
                                    updated[si] = s.copy(reps = cleaned)
                                    exerciseDrafts[ei] = exDraft.copy(sets = updated)
                                },
                                onChangeWeight = { cleaned ->
                                    val updated = exDraft.sets.toMutableList()
                                    updated[si] = s.copy(weightKg = cleaned)
                                    exerciseDrafts[ei] = exDraft.copy(sets = updated)
                                },
                                onRemove = {
                                    focusManager.clearFocus()
                                    val updated = exDraft.sets.toMutableList()
                                    updated.removeAt(si)
                                    exerciseDrafts[ei] = exDraft.copy(sets = updated)
                                },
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
                                    focusManager.clearFocus()
                                    val last = exDraft.sets.lastOrNull() ?: PastSetDraft(reps = "10", weightKg = "")
                                    exerciseDrafts[ei] = exDraft.copy(
                                        sets = exDraft.sets + last.copy(rowId = UUID.randomUUID().toString()),
                                    )
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                        )
                    }
                }

                // Add Exercise CTA
                item(key = "add_exercise") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.accentSoft)
                            .border(1.dp, palette.accent.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                            .clickable {
                                focusManager.clearFocus()
                                showExercisePicker = true
                            },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(GymFolioIcons.Plus, contentDescription = null, tint = palette.accentInk, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Exercise", color = palette.accentInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Optional notes
                item(key = "notes") {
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
            }

            // Pinned bottom footer (tucks cleanly behind keyboard)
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
                        text = "$totalSets set${if (totalSets == 1) "" else "s"}",
                        color = palette.label,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    Text(
                        text = "${fmtCompactVol(estVolumeKg)} kg est. volume",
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
                            val cleanTitle = title.trim()
                            if (cleanTitle.isEmpty()) {
                                onShowMessage("Enter a workout title")
                                return@clickable
                            }
                            if (exerciseDrafts.isEmpty()) {
                                onShowMessage("Add at least one exercise")
                                return@clickable
                            }
                            val durMin = (durationText.toIntOrNull() ?: 45).coerceAtLeast(1)
                            val timestampMs = ActiveWorkoutLogic.toEpochMillis(selectedDate, selectedTime)
                            onSave(
                                selectedDate.toString(),
                                timestampMs,
                                durMin * 60L,
                                cleanTitle,
                                selectedRoutineId,
                                selectedRoutineName,
                                selectedDayId,
                                exerciseDrafts.map { it.toActiveExerciseState() },
                                advanceRotation && selectedDayId != null,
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

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = ActiveWorkoutLogic.dateToUtcPickerMillis(selectedDate),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayUtcMillis
                override fun isSelectableYear(year: Int): Boolean = year <= today.year
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { ms ->
                            selectedDate = ActiveWorkoutLogic.utcPickerMillisToDate(ms)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("OK", color = palette.accentInk, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = palette.labelSecondary)
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = selectedTime.hour,
            initialMinute = selectedTime.minute,
            is24Hour = false,
        )
        Dialog(onDismissRequest = { showTimePicker = false }) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(palette.cardSurface)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Start Time", color = palette.label, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                TimePicker(state = timePickerState)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = { showTimePicker = false }) {
                        Text("Cancel", color = palette.labelSecondary)
                    }
                    TextButton(
                        onClick = {
                            selectedTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                            showTimePicker = false
                        },
                    ) {
                        Text("OK", color = palette.accentInk, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showExercisePicker) {
        PastWorkoutExercisePickerSheet(
            exercises = exercises,
            parsedMusclesById = parsedMusclesById,
            assetCatalog = assetCatalog,
            artIsDark = artIsDark,
            onDismiss = { showExercisePicker = false },
            onPreviewExercise = onOpenExerciseDemo,
            onPickExercise = { picked ->
                val hist = lastHistoryByExercise[picked.id]
                val assisted = ExerciseSemantics.isAssisted(picked.id, picked.name)
                val prevSets = hist?.second.orEmpty()
                val setCount = if (prevSets.isNotEmpty()) prevSets.size.coerceIn(1, 6) else 3
                exerciseDrafts.add(
                    PastExerciseDraft(
                        exerciseId = picked.id,
                        displayName = picked.name,
                        note = "",
                        prevBestKg = if (assisted) 0.0 else (hist?.first ?: 0.0),
                        prevBestAssistKg = if (assisted) lastBestAssistByExercise[picked.id] else null,
                        sets = List(setCount) { si ->
                            val ps = prevSets.getOrNull(si) ?: prevSets.lastOrNull()
                            PastSetDraft(
                                reps = (ps?.first ?: 10).toString(),
                                weightKg = formatDraftWeight(ps?.second ?: picked.defaultWeightKg),
                                prevReps = ps?.first ?: 0,
                                prevWeightKg = ps?.second,
                            )
                        },
                    ),
                )
                showExercisePicker = false
            },
        )
    }
}

@Composable
private fun PastSetRowItem(
    rowKey: String,
    setIndex: Int,
    set: PastSetDraft,
    isAssisted: Boolean,
    canRemove: Boolean,
    onChangeReps: (String) -> Unit,
    onChangeWeight: (String) -> Unit,
    onRemove: () -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val focusManager = LocalFocusManager.current
    var repsText by remember(rowKey) { mutableStateOf(set.reps) }
    var weightText by remember(rowKey) { mutableStateOf(set.weightKg) }

    LaunchedEffect(set.reps) {
        if (repsText != set.reps) repsText = set.reps
    }
    LaunchedEffect(set.weightKg) {
        val cur = weightText.toDoubleOrNull()
        val ext = set.weightKg.toDoubleOrNull()
        if (weightText != set.weightKg && !(cur != null && cur == ext && weightText.endsWith('.'))) {
            weightText = set.weightKg
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "S${setIndex + 1}",
            color = palette.labelTertiary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            style = TextStyle(fontFeatureSettings = "tnum"),
            modifier = Modifier.width(24.dp),
        )
        // Reps box
        Row(
            modifier = Modifier
                .weight(1f)
                .height(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.surfaceHigh)
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        focusManager.clearFocus()
                        val next = ((repsText.toIntOrNull() ?: 1) - 1).coerceAtLeast(1).toString()
                        repsText = next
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
                    onChangeReps(cleaned)
                },
                singleLine = true,
                cursorBrush = SolidColor(palette.accent),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                textStyle = TextStyle(
                    color = palette.label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    fontFeatureSettings = "tnum",
                ),
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        focusManager.clearFocus()
                        val next = ((repsText.toIntOrNull() ?: 0) + 1).coerceAtMost(999).toString()
                        repsText = next
                        onChangeReps(next)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("+", color = palette.labelSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        // Weight / Assist box
        Row(
            modifier = Modifier
                .weight(1.1f)
                .height(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.surfaceHigh)
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        focusManager.clearFocus()
                        val cur = weightText.toDoubleOrNull() ?: 0.0
                        val nextVal = ((cur - 2.5).coerceAtLeast(0.0) * 10.0).roundToInt() / 10.0
                        val nextStr = when {
                            nextVal == 0.0 && !isAssisted -> ""
                            nextVal % 1.0 == 0.0 -> nextVal.toInt().toString()
                            else -> nextVal.toString()
                        }
                        weightText = nextStr
                        onChangeWeight(nextStr)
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
                        onChangeWeight(cleaned)
                    },
                    singleLine = true,
                    cursorBrush = SolidColor(palette.accent),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    textStyle = TextStyle(
                        color = palette.label,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        fontFeatureSettings = "tnum",
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        focusManager.clearFocus()
                        val cur = weightText.toDoubleOrNull() ?: 0.0
                        val nextVal = ((cur + 2.5) * 10.0).roundToInt() / 10.0
                        val nextStr = if (nextVal % 1.0 == 0.0) nextVal.toInt().toString() else nextVal.toString()
                        weightText = nextStr
                        onChangeWeight(nextStr)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("+", color = palette.labelSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable(enabled = canRemove, onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = GymFolioIcons.Minus,
                contentDescription = "Remove set",
                tint = if (canRemove) palette.labelSecondary else palette.labelTertiary.copy(alpha = 0.35f),
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PastWorkoutExercisePickerSheet(
    exercises: List<ExerciseEntity>,
    parsedMusclesById: Map<String, Pair<List<String>, List<String>>>,
    assetCatalog: AssetCatalogLoader,
    artIsDark: Boolean,
    onDismiss: () -> Unit,
    onPreviewExercise: (ExerciseEntity) -> Unit,
    onPickExercise: (ExerciseEntity) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val focusManager = LocalFocusManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var pageLimit by remember { mutableIntStateOf(40) }

    val filtered = remember(exercises, parsedMusclesById, query) {
        if (query.isBlank()) exercises
        else exercises.filter { ex ->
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
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Add Exercise", color = palette.label, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surfaceHigh)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(GymFolioIcons.Search, contentDescription = null, tint = palette.labelTertiary, modifier = Modifier.size(16.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text("Search exercises…", color = palette.labelTertiary, fontSize = 13.sp)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it; pageLimit = 40 },
                        singleLine = true,
                        cursorBrush = SolidColor(palette.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        textStyle = TextStyle(color = palette.label, fontSize = 13.sp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        imageVector = GymFolioIcons.Close,
                        contentDescription = "Clear search",
                        tint = palette.labelSecondary,
                        modifier = Modifier.size(16.dp).clickable { query = "" },
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(shown, key = { it.id }) { ex ->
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
                                .size(44.dp)
                                .clickable { onPreviewExercise(ex) },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ex.name, color = palette.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${ex.equipment} · ${ex.muscleGroup}", color = palette.labelSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.accentSoft)
                                .clickable { onPickExercise(ex) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text("+ Add", color = palette.accentInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (filtered.size > shown.size) {
                    item(key = "more") {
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

private fun buildDraftsFromDay(
    day: WorkoutDayWithExercises,
    exercisesById: Map<String, ExerciseEntity>,
    lastHistoryByExercise: Map<String, Pair<Double, List<Pair<Int, Double?>>>>,
    lastBestAssistByExercise: Map<String, Double>,
): List<PastExerciseDraft> = day.exercises.map { te ->
    val meta = exercisesById[te.entity.exerciseId]
    val displayName = meta?.name ?: te.entity.exerciseId
    val assisted = ExerciseSemantics.isAssisted(te.entity.exerciseId, displayName)
    val hist = lastHistoryByExercise[te.entity.exerciseId]
    val prevSets = hist?.second.orEmpty()
    PastExerciseDraft(
        exerciseId = te.entity.exerciseId,
        displayName = displayName,
        note = te.entity.note,
        prevBestKg = if (assisted) 0.0 else (hist?.first ?: 0.0),
        prevBestAssistKg = if (assisted) lastBestAssistByExercise[te.entity.exerciseId] else null,
        sets = te.sets.mapIndexed { si, s ->
            val prev = prevSets.getOrNull(si) ?: prevSets.lastOrNull()
            val w = s.weightKg ?: prev?.second
            PastSetDraft(
                reps = s.reps.toString(),
                weightKg = formatDraftWeight(w),
                prevReps = prev?.first ?: 0,
                prevWeightKg = prev?.second,
            )
        },
    )
}

private fun PastExerciseDraft.toActiveExerciseState(): ActiveExerciseState = ActiveExerciseState(
    exerciseId = exerciseId,
    displayName = displayName,
    note = note,
    prevBestKg = prevBestKg,
    prevBestAssistKg = prevBestAssistKg,
    instanceId = instanceId,
    sets = sets.map { s ->
        val cleanW = ExerciseSemantics.sanitizeDecimalInput(s.weightKg)
        ActiveSetState(
            reps = (s.reps.toIntOrNull() ?: 1).coerceAtLeast(1),
            weightKg = cleanW.toDoubleOrNull()?.takeIf { it >= 0.0 },
            prevReps = s.prevReps,
            prevWeightKg = s.prevWeightKg,
            done = true,
        )
    },
)

private fun formatDraftWeight(v: Double?): String = when {
    v == null -> ""
    v % 1.0 == 0.0 -> v.toInt().toString()
    else -> ((v * 10.0).roundToInt() / 10.0).toString()
}

private fun fmtCompactVol(v: Double): String =
    if (v % 1.0 == 0.0) v.toInt().toString() else ((v * 10.0).roundToInt() / 10.0).toString()