package com.shafin.gymfolio.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shafin.gymfolio.data.WorkoutDayWithExercises
import com.shafin.gymfolio.data.db.ExerciseEntity
import com.shafin.gymfolio.domain.CatalogLookup
import com.shafin.gymfolio.domain.ExerciseSearch
import com.shafin.gymfolio.domain.ParsedExercise
import com.shafin.gymfolio.domain.ParsedSet
import com.shafin.gymfolio.domain.WorkoutImporters
import com.shafin.gymfolio.ui.components.GymFolioIcons
import com.shafin.gymfolio.ui.theme.GymFolioMotion
import com.shafin.gymfolio.ui.theme.GymFolioThemeDefaults
import kotlinx.serialization.json.Json

private data class BuilderSetRow(
    val reps: String,
    val weightKg: String,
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
 * - Recently used strip
 * - Collapsible AI Markdown + GymMane .json file importer
 */
@Composable
fun WorkoutBuilderScreen(
    routineName: String,
    editingDay: WorkoutDayWithExercises?,
    exercises: List<ExerciseEntity>,
    recentExerciseIds: List<String>,
    onBack: () -> Unit,
    onSave: (dayName: String, exercises: List<ParsedExercise>) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val json = remember { Json { ignoreUnknownKeys = true } }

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

    val jsonPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        if (raw.isNullOrBlank()) {
            onShowMessage("Could not read selected file")
            return@rememberLauncherForActivityResult
        }
        val parsed = WorkoutImporters.parseGymManeWorkoutJson(raw, catalogLookup)
            ?: WorkoutImporters.parseAiWorkoutMarkdown(raw, catalogLookup)
        if (parsed == null) {
            onShowMessage("Unsupported workout file format")
            return@rememberLauncherForActivityResult
        }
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
                            weightKg = s.weightKg?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }.orEmpty(),
                        )
                    },
                ),
            )
        }
        importExpanded = false
        onShowMessage("Imported ${parsed.exercises.size} exercises from ${parsed.name}")
    }

    val filteredExercises = remember(exercises, searchQuery) {
        if (searchQuery.isBlank()) exercises else exercises.filter { ex ->
            val primary = runCatching { json.decodeFromString<List<String>>(ex.primaryMusclesJson) }.getOrDefault(emptyList())
            val secondary = runCatching { json.decodeFromString<List<String>>(ex.secondaryMusclesJson) }.getOrDefault(emptyList())
            ExerciseSearch.matches(searchQuery, ex.name, ex.equipment, ex.muscleGroup, primary, secondary)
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
            modifier = Modifier
                .weight(1f)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding(),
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

            // Collapsible AI Markdown + GymMane .json importer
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
                            text = "Import from AI (.md) or GymMane (.json)",
                            color = palette.accentInk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(if (importExpanded) "Hide" else "Show", color = palette.labelSecondary, fontSize = 12.sp)
                    }
                    if (importExpanded) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surfaceHigh)
                                .clickable { jsonPicker.launch(arrayOf("application/json", "text/plain", "*/*")) }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(GymFolioIcons.Upload, contentDescription = null, tint = palette.accentInk, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Pick GymMane .json file", color = palette.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }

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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Set", color = palette.labelTertiary, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
                        Text("Reps", color = palette.labelTertiary, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                        Text("Weight (kg, opt.)", color = palette.labelTertiary, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(30.dp))
                    }

                    row.sets.forEachIndexed { si, s ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "S${si + 1}",
                                color = palette.labelSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                modifier = Modifier.width(30.dp),
                            )
                            CompactNumberBox(
                                value = s.reps,
                                placeholder = "10",
                                modifier = Modifier.weight(1f),
                                onValueChange = { nv ->
                                    val updated = row.sets.toMutableList()
                                    updated[si] = s.copy(reps = nv.filter(Char::isDigit).take(3))
                                    items[ei] = row.copy(sets = updated)
                                },
                            )
                            CompactNumberBox(
                                value = s.weightKg,
                                placeholder = "Optional",
                                modifier = Modifier.weight(1f),
                                onValueChange = { nv ->
                                    val updated = row.sets.toMutableList()
                                    updated[si] = s.copy(weightKg = nv.take(6))
                                    items[ei] = row.copy(sets = updated)
                                },
                            )
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = row.sets.size > 1) {
                                        val updated = row.sets.toMutableList()
                                        updated.removeAt(si)
                                        items[ei] = row.copy(sets = updated)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = GymFolioIcons.Minus,
                                    contentDescription = "Remove set",
                                    tint = if (row.sets.size > 1) palette.labelSecondary else palette.labelTertiary.copy(alpha = 0.35f),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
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
                                onValueChange = { defaultWeightInput = it.take(6) },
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
                            .clickable { addExercise(ex) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ex.name, color = palette.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${ex.equipment} · ${ex.muscleGroup}", color = palette.labelTertiary, fontSize = 11.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "+ Add",
                            color = palette.accentInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.accentSoft)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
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
                                        ParsedSet(
                                            reps = (s.reps.toIntOrNull() ?: 10).coerceAtLeast(1),
                                            weightKg = s.weightKg.trim().toDoubleOrNull()?.takeIf { it >= 0.0 },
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
private fun CompactNumberBox(
    value: String,
    placeholder: String,
    modifier: Modifier,
    onValueChange: (String) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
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
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
