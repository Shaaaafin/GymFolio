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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shafin.gymfolio.data.RoutineWithDays
import com.shafin.gymfolio.data.WorkoutDayWithExercises
import com.shafin.gymfolio.domain.CatalogLookup
import com.shafin.gymfolio.domain.ParsedRoutine
import com.shafin.gymfolio.domain.RotationQueue
import com.shafin.gymfolio.domain.WorkoutImporters
import com.shafin.gymfolio.ui.components.GymFolioIcons
import com.shafin.gymfolio.ui.theme.GymFolioThemeDefaults

/**
 * Plans tab (GM-202):
 * - Horizontal routine chips (no scrollbar chrome) + "+ New Routine"
 * - Pen icon opens Plan Options sheet (Rename, Set/Remove default, Export .md, 2-step Delete)
 * - No destructive actions exposed directly on card faces
 * - Single bottom "+ Add Workout" CTA
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlansScreen(
    routines: List<RoutineWithDays>,
    selectedRoutineId: String?,
    exerciseNames: Map<String, String>,
    onSelectRoutine: (String) -> Unit,
    onOpenNewRoutine: () -> Unit,
    onAddWorkout: (String) -> Unit,
    onEditWorkout: (String, WorkoutDayWithExercises) -> Unit,
    onStartWorkout: (WorkoutDayWithExercises) -> Unit,
    onRenameRoutine: (String, String) -> Unit,
    onSetDefaultRoutine: (String) -> Unit,
    onRemoveDefaultRoutine: (String) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onExportMarkdownPlaceholder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = GymFolioThemeDefaults.palette
    val selected = routines.firstOrNull { it.routine.id == selectedRoutineId } ?: routines.firstOrNull()
    var showPlanOptions by remember { mutableStateOf(false) }

    if (selected == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(palette.background)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.Top,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(palette.cardSurface)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("No plans saved", color = palette.label, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Create a custom rotation manually or import a full multi-day plan from AI.",
                    color = palette.labelSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accent)
                        .clickable(onClick = onOpenNewRoutine)
                        .padding(horizontal = 22.dp, vertical = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(GymFolioIcons.Plus, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(16.dp))
                        Text("New Routine", color = palette.onAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        return
    }

    val nextInfo = remember(selected) {
        RotationQueue.computeNextDay(selected.days, selected.routine.lastCompletedDayId) { it.day.id }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(top = 10.dp, bottom = 56.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Horizontal routine selector strip
        item(key = "routine_chips") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(routines, key = { it.routine.id }) { item ->
                    val active = item.routine.id == selected.routine.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) palette.accent else palette.cardSurface)
                            .clickable { onSelectRoutine(item.routine.id) }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = item.routine.name,
                            color = if (active) palette.onAccent else palette.label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
                item(key = "new_routine_chip") {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.accentSoft)
                            .border(1.dp, palette.accent, RoundedCornerShape(999.dp))
                            .clickable(onClick = onOpenNewRoutine)
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(GymFolioIcons.Plus, contentDescription = null, tint = palette.accentInk, modifier = Modifier.size(14.dp))
                            Text("New Routine", color = palette.accentInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Selected routine title row with hidden pen options button
        item(key = "selected_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = selected.routine.name,
                        color = palette.label,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (selected.routine.isDefault) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.accentSoft)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text("Default", color = palette.accentInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.cardSurface)
                        .clickable { showPlanOptions = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = GymFolioIcons.Pen,
                        contentDescription = "Plan options",
                        tint = palette.label,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }

        if (selected.days.isEmpty()) {
            item(key = "no_days") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.cardSurface)
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("No workouts yet", color = palette.label, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text("Tap below to add or import a workout.", color = palette.labelSecondary, fontSize = 12.sp)
                }
            }
        } else {
            itemsIndexed(selected.days, key = { _, d -> d.day.id }) { idx, dayModel ->
                val isNext = selected.routine.isDefault && idx == nextInfo.index
                val summary = dayModel.exercises.joinToString(" · ") {
                    exerciseNames[it.entity.exerciseId] ?: it.entity.exerciseId
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.cardSurface)
                        .then(
                            if (isNext) Modifier.border(1.2.dp, palette.accent, RoundedCornerShape(22.dp))
                            else Modifier,
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.surfaceHigh)
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    color = palette.labelSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                            Text(
                                text = dayModel.day.name,
                                color = palette.label,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (isNext) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(palette.accentSoft)
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text("Up next", color = palette.accentInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        Text(
                            text = "${dayModel.exercises.size} exercises · ${dayModel.totalSets} sets",
                            color = palette.labelSecondary,
                            fontSize = 12.sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                        if (summary.isNotBlank()) {
                            Text(
                                text = summary,
                                color = palette.labelTertiary,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.accent)
                                .clickable { onStartWorkout(dayModel) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Start", color = palette.onAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Box(
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.surfaceHigh)
                                .clickable { onEditWorkout(selected.routine.id, dayModel) }
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Edit", color = palette.label, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }

        // Single bottom "+ Add Workout" button
        item(key = "add_workout_btn") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.accentSoft)
                    .border(1.dp, palette.accent, RoundedCornerShape(18.dp))
                    .clickable { onAddWorkout(selected.routine.id) },
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(GymFolioIcons.Plus, contentDescription = null, tint = palette.accentInk, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Add Workout to ${selected.routine.name}",
                        color = palette.accentInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    if (showPlanOptions) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var renameText by remember(selected.routine.id) { mutableStateOf(selected.routine.name) }
        var confirmDelete by remember(selected.routine.id) { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { showPlanOptions = false },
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
                Text("Plan Options", color = palette.label, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(selected.routine.name, color = palette.labelSecondary, fontSize = 12.sp)

                // Rename row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        singleLine = true,
                        label = { Text("Rename plan") },
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.hairline,
                            focusedTextColor = palette.label,
                            unfocusedTextColor = palette.label,
                            focusedLabelColor = palette.accentInk,
                            unfocusedLabelColor = palette.labelSecondary,
                        ),
                    )
                    Box(
                        modifier = Modifier
                            .height(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.accent)
                            .clickable {
                                if (renameText.isNotBlank()) {
                                    onRenameRoutine(selected.routine.id, renameText.trim())
                                    showPlanOptions = false
                                }
                            }
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Save", color = palette.onAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Default toggle
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected.routine.isDefault) palette.surfaceHigh else palette.accentSoft)
                        .clickable {
                            if (selected.routine.isDefault) onRemoveDefaultRoutine(selected.routine.id)
                            else onSetDefaultRoutine(selected.routine.id)
                            showPlanOptions = false
                        }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = if (selected.routine.isDefault) "Remove from default" else "Set as default plan",
                        color = if (selected.routine.isDefault) palette.label else palette.accentInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                // Export .md
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surfaceHigh)
                        .clickable {
                            showPlanOptions = false
                            onExportMarkdownPlaceholder()
                        }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = "Export Overview (.md) for AI",
                        color = palette.label,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

                // 2-step delete confirmation
                if (!confirmDelete) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.endBg)
                            .clickable { confirmDelete = true }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = "Delete \"${selected.routine.name}\"",
                            color = palette.danger,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.endBg)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Delete \"${selected.routine.name}\"? This cannot be undone.",
                            color = palette.danger,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.cardSurface)
                                    .clickable { confirmDelete = false },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("Cancel", color = palette.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.danger)
                                    .clickable {
                                        onDeleteRoutine(selected.routine.id)
                                        showPlanOptions = false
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
}

/**
 * Full-screen New Routine creator supporting Manual creation and full-routine AI Markdown import.
 */
@Composable
fun NewRoutineScreen(
    catalog: List<CatalogLookup>,
    defaultMakeDefault: Boolean,
    onBack: () -> Unit,
    onCreateManual: (name: String, firstDay: String?, makeDefault: Boolean) -> Unit,
    onImportAiRoutine: (parsed: ParsedRoutine, makeDefault: Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val clipboard = LocalClipboardManager.current

    var isAiMode by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var firstDay by remember { mutableStateOf("") }
    var aiMarkdown by remember { mutableStateOf("") }
    var makeDefault by remember { mutableStateOf(defaultMakeDefault) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        // Fixed top header with pinned Manual | Import from AI segmented control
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
                    Text("New Routine", color = palette.label, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Text("Manual or full-routine AI import", color = palette.labelSecondary, fontSize = 12.sp)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surfaceHigh)
                    .padding(4.dp),
            ) {
                listOf(false to "Manual", true to "Import from AI").forEach { (ai, lbl) ->
                    val on = isAiMode == ai
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (on) palette.cardSurface else Color.Transparent)
                            .clickable { isAiMode = ai }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = lbl,
                            color = if (on) palette.label else palette.labelSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
        }

        // Scrollable form body between fixed top bar and fixed bottom action bar
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!isAiMode) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text("Routine name") },
                    placeholder = { Text("e.g. Upper / Lower Split") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = textFieldColors(),
                )
                OutlinedTextField(
                    value = firstDay,
                    onValueChange = { firstDay = it },
                    singleLine = true,
                    label = { Text("First workout name (optional)") },
                    placeholder = { Text("e.g. Upper A") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = textFieldColors(),
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.cardSurface)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("1. Prompt for AI", color = palette.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.accentSoft)
                                .clickable {
                                    clipboard.setText(AnnotatedString(WorkoutImporters.AI_ROUTINE_PROMPT))
                                    onShowMessage("Routine AI prompt copied")
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text("Copy prompt", color = palette.accentInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Text(
                        text = WorkoutImporters.AI_ROUTINE_PROMPT,
                        color = palette.labelSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 16.sp,
                    )
                }

                OutlinedTextField(
                    value = aiMarkdown,
                    onValueChange = { aiMarkdown = it },
                    label = { Text("2. Paste AI reply (.md)") },
                    placeholder = { Text("# Routine: My Split\n## Workout: Upper A\n- Barbell Bench Press | 4 x 7") },
                    minLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                    colors = textFieldColors(),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { makeDefault = !makeDefault }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = makeDefault,
                    onCheckedChange = { makeDefault = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = palette.accent,
                        checkmarkColor = palette.onAccent,
                    ),
                )
                Spacer(Modifier.width(4.dp))
                Text("Set as default plan on Home", color = palette.label, fontSize = 13.sp)
            }
        }

        // Fixed bottom primary CTA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.barBackground)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.accent)
                    .clickable {
                        if (!isAiMode) {
                            if (name.isBlank()) {
                                onShowMessage("Enter a routine name")
                            } else {
                                onCreateManual(name.trim(), firstDay.trim().ifBlank { null }, makeDefault)
                            }
                        } else {
                            val parsed = WorkoutImporters.parseAiRoutineMarkdown(aiMarkdown, catalog)
                            if (parsed == null) {
                                onShowMessage("Could not parse workouts — check the Markdown format")
                            } else {
                                onImportAiRoutine(parsed, makeDefault)
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (!isAiMode) "Create Routine" else "Parse & Create Routine",
                    color = palette.onAccent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GymFolioThemeDefaults.palette.accent,
    unfocusedBorderColor = GymFolioThemeDefaults.palette.hairline,
    focusedTextColor = GymFolioThemeDefaults.palette.label,
    unfocusedTextColor = GymFolioThemeDefaults.palette.label,
    focusedLabelColor = GymFolioThemeDefaults.palette.accentInk,
    unfocusedLabelColor = GymFolioThemeDefaults.palette.labelSecondary,
    focusedPlaceholderColor = GymFolioThemeDefaults.palette.labelTertiary,
    unfocusedPlaceholderColor = GymFolioThemeDefaults.palette.labelTertiary,
)
