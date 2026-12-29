package com.shafin.gymfolio.ui.screens

import androidx.compose.animation.animateContentSize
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
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shafin.gymfolio.data.WorkoutDayWithExercises
import com.shafin.gymfolio.data.assets.AssetCatalogLoader
import com.shafin.gymfolio.data.db.ExerciseEntity
import com.shafin.gymfolio.domain.CatalogLookup
import com.shafin.gymfolio.domain.ExerciseSearch
import com.shafin.gymfolio.domain.ExerciseSemantics
import com.shafin.gymfolio.domain.ParsedExercise
import com.shafin.gymfolio.domain.ParsedSet
import com.shafin.gymfolio.domain.WorkoutImporters
import com.shafin.gymfolio.ui.components.ClearFocusOnImeHide
import com.shafin.gymfolio.ui.components.ClearFocusOnScroll
import com.shafin.gymfolio.ui.components.ExerciseIllustration
import com.shafin.gymfolio.ui.components.GymFolioIcons
import com.shafin.gymfolio.ui.theme.GymFolioMotion
import com.shafin.gymfolio.ui.theme.GymFolioThemeDefaults
import java.util.UUID
import kotlin.math.roundToInt

private data class BuilderSetRow(
    val reps: String,
    val weightKg: String,
    val rowId: String = UUID.randomUUID().toString(),
)

private data class BuilderExerciseRow(
    val exerciseId: String,
    val displayName: String,
    val equipment: String,
    val note: String,
    val isNewCustom: Boolean,
    val sets: List<BuilderSetRow>,
)

/**
 * Full-screen Workout Builder (GM-203):
 * - Reps-first inputs (Reps left, optional Weight kg right)
 * - Smart Search with gym abbreviation expansion
 * - Exercise thumbnails (tap to preview animated Exercise Demo)
 * - Recently used strip
 * - Collapsible AI Markdown (.md) importer
 */
@Composable
fun WorkoutBuilderScreen(
    routineName: String,
    editingDay: WorkoutDayWithExercises?,
    exercises: List<ExerciseEntity>,
    recentExerciseIds: List<String>,
    assetCatalog: AssetCatalogLoader,
    artIsDark: Boolean,
    parsedMusclesById: Map<String, Pair<List<String>, List<String>>> = emptyMap(),
    onOpenExerciseDemo: (ExerciseEntity) -> Unit,
    onBack: () -> Unit,
    onSave: (dayName: String, exercises: List<ParsedExercise>) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val applyAllWeight = remember { mutableStateMapOf<Int, String>() }

    ClearFocusOnImeHide()
    ClearFocusOnScroll(listState)

    val exerciseMap = remember(exercises) { exercises.associateBy { it.id } }
    val catalogLookup = remember(exercises) { exercises.map { CatalogLookup(it.id, it.name) } }

    var dayName by remember(editingDay?.day?.id) { mutableStateOf(editingDay?.day?.name.orEmpty()) }
    var importExpanded by remember { mutableStateOf(false) }
    var aiText by remember { mutableStateOf("") }
    var pickerExpanded by remember { mutableStateOf(editingDay == null) }
    var searchQuery by remember { mutableStateOf("") }
    var defaultWeightInput by remember { mutableStateOf("") }
    var visibleCount by remember { mutableIntStateOf(40) }

    val items = remember(editingDay?.day?.id) {
        mutableStateListOf<BuilderExerciseRow>().apply {
            editingDay?.exercises?.forEach { te ->
                val ex = exerciseMap[te.entity.exerciseId]
                add(
                    BuilderExerciseRow(
                        exerciseId = te.entity.exerciseId,
                        displayName = ex?.name ?: te.entity.exerciseId,
                        equipment = ex?.equipment ?: "Custom",
                        note = te.entity.note,
                        isNewCustom = ex == null,
                        sets = te.sets.map { s ->
                            BuilderSetRow(
                                reps = s.reps.toString(),
                                weightKg = s.weightKg?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }.orEmpty(),
                            )
                        },
                    ),
                )
            }
        }
    }

    val filteredExercises = remember(exercises, parsedMusclesById, searchQuery) {
        if (searchQuery.isBlank()) exercises else exercises.filter { ex ->
            val muscles = parsedMusclesById[ex.id]
            ExerciseSearch.matches(
                searchQuery,
                ex.name,
                ex.equipment,
                ex.muscleGroup,
                muscles?.first.orEmpty(),
                muscles?.second.orEmpty(),
            )
        }
    }
    val shownExercises = filteredExercises.take(visibleCount)
    val recentExercises = remember(recentExerciseIds, exerciseMap) {
        recentExerciseIds.mapNotNull { exerciseMap[it] }
    }

    fun addExercise(ex: ExerciseEntity) {
        val wStr = defaultWeightInput.trim().ifBlank {
            ex.defaultWeightKg?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }.orEmpty()
        }
        items.add(
            BuilderExerciseRow(
                exerciseId = ex.id,
                displayName = ex.name,
                equipment = ex.equipment,
                note = "",
                isNewCustom = false,
                sets = List(3) { BuilderSetRow(reps = "10", weightKg = wStr) },
            ),
        )
        onShowMessage("Added ${ex.name}")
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
                Text(
                    text = if (editingDay != null) "Edit Workout" else "Add Workout",
                    color = palette.label,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(routineName, color = palette.labelSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "name") {
                OutlinedTextField(
                    value = dayName,
                    onValueChange = { dayName = it },
                    singleLine = true,
                    label = { Text("Workout name") },
                    placeholder = { Text("e.g. Upper A") },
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
            }

            // Collapsible AI Markdown (.md) importer
            item(key = "importer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.cardSurface)
                        .animateContentSize(GymFolioMotion.SpringSnappyIntSize)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { importExpanded = !importExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Import from AI (.md)",
                            color = palette.accentInk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(if (importExpanded) "Hide" else "Show", color = palette.labelSecondary, fontSize = 12.sp)
                    }
                    if (importExpanded) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("AI Markdown format", color = palette.labelSecondary, fontSize = 12.sp)
                            Text(
                                text = "Copy prompt",
                                color = palette.accentInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.accentSoft)
                                    .clickable {
                                        clipboard.setText(AnnotatedString(WorkoutImporters.AI_WORKOUT_PROMPT))
                                        onShowMessage("Workout AI prompt copied")
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Text(
                            text = WorkoutImporters.AI_WORKOUT_PROMPT,
                            color = palette.labelTertiary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 15.sp,
                        )
                        OutlinedTextField(
                            value = aiText,
                            onValueChange = { aiText = it },
                            placeholder = { Text("# Workout: Upper A\n- Barbell Bench Press | 4 x 7") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.hairline,
                                focusedTextColor = palette.label,
                                unfocusedTextColor = palette.label,
                            ),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.accentSoft)
                                .border(1.dp, palette.accent, RoundedCornerShape(999.dp))
                                .clickable {
                                    val parsed = WorkoutImporters.parseAiWorkoutMarkdown(aiText, catalogLookup)
                                    if (parsed == null) {
                                        onShowMessage("Could not parse Markdown workout")
                                    } else {
                                        if (dayName.isBlank()) dayName = parsed.name
                                        items.clear()
                                        parsed.exercises.forEach { pe ->
                                            val ex = exerciseMap[pe.exerciseId]
                                            items.add(
                                                BuilderExerciseRow(
                                                    exerciseId = pe.exerciseId,
                                                    displayName = pe.displayName,
                                                    equipment = ex?.equipment ?: "Custom",
                                                    note = pe.note,
                                                    isNewCustom = pe.isNewCustom,
                                                    sets = pe.sets.map { s ->
                                                        BuilderSetRow(
                                                            reps = s.reps.toString(),
                                                            weightKg = s.weightKg?.toString().orEmpty(),
                                                        )
                                                    },
                                                ),
                                            )
                                        }
                                        importExpanded = false
                                        onShowMessage("Loaded ${parsed.exercises.size} exercises")
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Parse & Load", color = palette.accentInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Added exercises list (strictly Reps left, optional Weight kg right)
            itemsIndexed(items, key = { idx, it -> "${it.exerciseId}_$idx" }) { ei, row ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.cardSurface)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val meta = exerciseMap[row.exerciseId]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ExerciseIllustration(
                            artKey = meta?.artKey,
                            customMediaUri = meta?.customMediaUri,
                            assetCatalog = assetCatalog,
                            artIsDark = artIsDark,
                            animate = false,
                            modifier = Modifier
                                .size(42.dp)
                                .then(if (meta != null) Modifier.clickable { onOpenExerciseDemo(meta) } else Modifier),
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .then(if (meta != null) Modifier.clickable { onOpenExerciseDemo(meta) } else Modifier),
                        ) {
                            Text(row.displayName, color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${row.sets.size} sets · ${row.equipment}", color = palette.labelTertiary, fontSize = 11.sp)
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceHigh)
                                .clickable { items.removeAt(ei) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(GymFolioIcons.Close, contentDescription = "Remove exercise", tint = palette.labelSecondary, modifier = Modifier.size(15.dp))
                        }
                    }

                    val assisted = ExerciseSemantics.isAssisted(row.exerciseId, row.displayName)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Set", color = palette.labelTertiary, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.width(26.dp))
                        Text("Reps", color = palette.labelTertiary, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                        Text(
                            text = if (assisted) "Assist (kg)" else "Weight (kg, opt.)",
                            color = if (assisted) palette.accentInk else palette.labelTertiary,
                            fontSize = 11.sp,
                            fontWeight = if (assisted) FontWeight.SemiBold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1.12f),
                        )
                        Spacer(Modifier.width(28.dp))
                    }

                    row.sets.forEachIndexed { si, s ->
                        val pendingCopy = if (si == 0) applyAllWeight[ei] else null
                        BuilderSetRowItem(
                            rowKey = s.rowId,
                            setIndex = si,
                            set = s,
                            isAssisted = assisted,
                            pendingApplyWeight = pendingCopy,
                            canRemove = row.sets.size > 1,
                            onChangeReps = { cleaned ->
                                val updated = row.sets.toMutableList()
                                updated[si] = s.copy(reps = cleaned)
                                items[ei] = row.copy(sets = updated)
                            },
                            onChangeWeight = { cleaned ->
                                val updated = row.sets.toMutableList()
                                updated[si] = s.copy(weightKg = cleaned)
                                items[ei] = row.copy(sets = updated)
                                if (si == 0 && row.sets.withIndex().any { (idx, item) -> idx > 0 && item.weightKg != cleaned }) {
                                    applyAllWeight[ei] = cleaned
                                } else if (si > 0) {
                                    applyAllWeight.remove(ei)
                                }
                            },
                            onApplyAll = { targetW ->
                                applyAllWeight.remove(ei)
                                items[ei] = row.copy(sets = row.sets.map { it.copy(weightKg = targetW) })
                            },
                            onDismissApply = {
                                applyAllWeight.remove(ei)
                            },
                            onRemove = {
                                focusManager.clearFocus()
                                val updated = row.sets.toMutableList()
                                updated.removeAt(si)
                                items[ei] = row.copy(sets = updated)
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
                                val last = row.sets.lastOrNull() ?: BuilderSetRow("10", "")
                                items[ei] = row.copy(sets = row.sets + last)
                            }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                    )
                }
            }

            // Exercise Picker (Smart Search + Recently used + truly lazy rows)
            item(key = "picker_header", contentType = "picker_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.cardSurface)
                        .border(1.dp, palette.hairline, RoundedCornerShape(20.dp))
                        .animateContentSize(GymFolioMotion.SpringSnappyIntSize)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { pickerExpanded = !pickerExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "+ Add Exercise (${filteredExercises.size})",
                            color = palette.accentInk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(if (pickerExpanded) "Hide" else "Show", color = palette.labelSecondary, fontSize = 12.sp)
                    }

                    if (pickerExpanded) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surfaceHigh)
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(GymFolioIcons.Search, contentDescription = null, tint = palette.labelTertiary, modifier = Modifier.size(16.dp))
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (searchQuery.isEmpty()) {
                                            Text("Search ('db', 'tri', 'rdl')...", color = palette.labelTertiary, fontSize = 12.sp)
                                        }
                                        BasicTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it; visibleCount = 40 },
                                            singleLine = true,
                                            cursorBrush = SolidColor(palette.accent),
                                            textStyle = TextStyle(color = palette.label, fontSize = 13.sp),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                            CompactNumberBox(
                                value = defaultWeightInput,
                                placeholder = "kg opt.",
                                modifier = Modifier
                                    .width(84.dp)
                                    .height(44.dp),
                                onValueChange = { defaultWeightInput = ExerciseSemantics.sanitizeDecimalInput(it) },
                            )
                        }

                        if (searchQuery.isBlank() && recentExercises.isNotEmpty()) {
                            Text("Recently used", color = palette.labelTertiary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(recentExercises, key = { "rec_${it.id}" }) { rx ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(palette.surfaceHigh)
                                            .clickable { addExercise(rx) }
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                    ) {
                                        Text("+ ${rx.name}", color = palette.label, fontSize = 12.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (pickerExpanded) {
                items(
                    items = shownExercises,
                    key = { "pick_${it.id}" },
                    contentType = { "picker_row" },
                ) { ex ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.cardSurface)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenExerciseDemo(ex) }
                                .padding(end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ExerciseIllustration(
                                artKey = ex.artKey,
                                customMediaUri = ex.customMediaUri,
                                assetCatalog = assetCatalog,
                                artIsDark = artIsDark,
                                animate = false,
                                modifier = Modifier.size(48.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ex.name, color = palette.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${ex.equipment} · ${ex.muscleGroup}", color = palette.labelTertiary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Text(
                            text = "+ Add",
                            color = palette.accentInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.accentSoft)
                                .clickable { addExercise(ex) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                if (filteredExercises.size > shownExercises.size) {
                    item(key = "picker_more", contentType = "picker_more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.surfaceHigh)
                                .clickable { visibleCount += 40 },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Show more (${filteredExercises.size - shownExercises.size} left)",
                                color = palette.accentInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            // Save button
            item(key = "save_btn") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accent)
                        .clickable {
                            focusManager.clearFocus()
                            val trimmed = dayName.trim()
                            if (trimmed.isEmpty()) {
                                onShowMessage("Enter a workout name")
                                return@clickable
                            }
                            val parsedList = items.map { row ->
                                ParsedExercise(
                                    exerciseId = row.exerciseId,
                                    displayName = row.displayName,
                                    note = row.note,
                                    isNewCustom = row.isNewCustom,
                                    sets = row.sets.map { s ->
                                        val cleanW = ExerciseSemantics.sanitizeDecimalInput(s.weightKg)
                                        ParsedSet(
                                            reps = (s.reps.toIntOrNull() ?: 10).coerceAtLeast(1),
                                            weightKg = cleanW.toDoubleOrNull()?.takeIf { it >= 0.0 },
                                        )
                                    },
                                )
                            }
                            onSave(trimmed, parsedList)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Save Workout", color = palette.onAccent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun BuilderSetRowItem(
    rowKey: String,
    setIndex: Int,
    set: BuilderSetRow,
    isAssisted: Boolean,
    pendingApplyWeight: String?,
    canRemove: Boolean,
    onChangeReps: (String) -> Unit,
    onChangeWeight: (String) -> Unit,
    onApplyAll: (String) -> Unit,
    onDismissApply: () -> Unit,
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

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "S${setIndex + 1}",
                color = palette.labelSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.width(26.dp),
            )
            // Reps stepper box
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
            // Weight / Assist stepper box
            Row(
                modifier = Modifier
                    .weight(1.12f)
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
                        Text(if (isAssisted) "0 = BW" else "Opt.", color = palette.labelTertiary, fontSize = 11.sp, textAlign = TextAlign.Center)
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

        if (pendingApplyWeight != null) {
            val wLabel = when {
                pendingApplyWeight.isBlank() -> if (isAssisted) "0 kg" else "BW"
                else -> "$pendingApplyWeight kg"
            }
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
                    text = "Apply $wLabel to all sets?",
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
                            .clickable {
                                focusManager.clearFocus()
                                onApplyAll(pendingApplyWeight)
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text("Apply", color = palette.onAccent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceHigh)
                            .clickable {
                                focusManager.clearFocus()
                                onDismissApply()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(GymFolioIcons.Close, contentDescription = "Dismiss", tint = palette.labelSecondary, modifier = Modifier.size(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactNumberBox(
    value: String,
    placeholder: String,
    modifier: Modifier,
    onValueChange: (String) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val focusManager = LocalFocusManager.current
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.surfaceHigh)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (value.isEmpty()) {
            Text(placeholder, color = palette.labelTertiary, fontSize = 12.sp, textAlign = TextAlign.Center)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            cursorBrush = SolidColor(palette.accent),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            textStyle = TextStyle(
                color = palette.label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                fontFeatureSettings = "tnum",
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
