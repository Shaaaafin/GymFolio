package com.shafin.gymfolio.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shafin.gymfolio.data.WorkoutDayWithExercises
import com.shafin.gymfolio.data.assets.AssetCatalogLoader
import com.shafin.gymfolio.data.assets.BodyFigurePaths
import com.shafin.gymfolio.data.db.ExerciseEntity
import com.shafin.gymfolio.data.db.TemplateSetEntity
import com.shafin.gymfolio.domain.MuscleMapExerciseInput
import com.shafin.gymfolio.domain.MuscleMapMapping
import com.shafin.gymfolio.domain.MuscleSlugBreakdown
import com.shafin.gymfolio.ui.components.ExerciseIllustration
import com.shafin.gymfolio.ui.components.GymFolioIcons
import com.shafin.gymfolio.ui.components.MuscleMapView
import com.shafin.gymfolio.ui.theme.GymFolioThemeDefaults
import kotlin.math.roundToInt

/**
 * Full-screen Workout Detail / Preview screen shared by:
 * - Tapping any workout card in Plans
 * - Tapping the "Up Next" Hero card on Home
 *
 * Keeps "Edit" inside this view instead of cluttering the plan card face.
 * Tapping any exercise row opens its animated ExerciseDemoScreen.
 */
@Composable
fun WorkoutDetailScreen(
    routineName: String,
    day: WorkoutDayWithExercises,
    exercisesById: Map<String, ExerciseEntity>,
    parsedMusclesById: Map<String, Pair<List<String>, List<String>>>,
    assetCatalog: AssetCatalogLoader,
    bodyPaths: BodyFigurePaths?,
    artIsDark: Boolean,
    isRedHeat: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onStartWorkout: () -> Unit,
    onOpenExerciseDemo: (ExerciseEntity) -> Unit,
    onTapMuscle: (String, Map<String, MuscleSlugBreakdown>) -> Unit,
    onExpandMap: (String, Map<String, MuscleSlugBreakdown>) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette

    LaunchedEffect(day.day.id, artIsDark) {
        val artKeys = day.exercises.mapNotNull { exercisesById[it.entity.exerciseId]?.artKey }
        if (artKeys.isNotEmpty()) {
            assetCatalog.prewarmThumbnails(artKeys, artIsDark)
        }
    }

    val breakdown = remember(day, exercisesById, parsedMusclesById) {
        val inputs = day.exercises.map { te ->
            val meta = exercisesById[te.entity.exerciseId]
            val muscles = parsedMusclesById[te.entity.exerciseId]
            MuscleMapExerciseInput(
                exerciseName = meta?.name ?: te.entity.exerciseId,
                setCount = te.sets.size,
                primaryMuscles = muscles?.first.orEmpty(),
                secondaryMuscles = muscles?.second.orEmpty(),
            )
        }
        MuscleMapMapping.computeBreakdown(inputs)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        // Fixed Top Bar with Edit action inside
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.barBackground)
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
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
                    Icon(
                        imageVector = GymFolioIcons.Back,
                        contentDescription = "Back",
                        tint = palette.label,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = day.day.name,
                        color = palette.label,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$routineName · ${day.exercises.size} exercises · ${day.totalSets} sets",
                        color = palette.labelSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surfaceHigh)
                        .clickable(onClick = onEdit)
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = GymFolioIcons.Pen,
                            contentDescription = null,
                            tint = palette.label,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Edit",
                            color = palette.label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
        }

        // Scrollable Workout Content
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Interactive Muscle Map summary
            item(key = "muscle_map", contentType = "muscle_map") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.cardSurface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Muscles targeted",
                        color = palette.label,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    MuscleMapView(
                        bodyPaths = bodyPaths,
                        breakdown = breakdown,
                        isRedHeat = isRedHeat,
                        showExpandButton = true,
                        onTapMuscle = { slug -> onTapMuscle(slug, breakdown) },
                        onExpand = { onExpandMap(day.day.name, breakdown) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp),
                    )
                }
            }

            item(key = "exercises_header", contentType = "section_header") {
                Text(
                    text = "Exercises (${day.exercises.size})",
                    color = palette.labelSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.3.sp,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                )
            }

            if (day.exercises.isEmpty()) {
                item(key = "empty_day", contentType = "empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(palette.cardSurface)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "No exercises yet",
                            color = palette.label,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "No exercises yet — tap Edit to add some.",
                            color = palette.labelSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = day.exercises,
                    key = { idx, ex -> "${ex.entity.id}_$idx" },
                    contentType = { _, _ -> "detail_ex" },
                ) { _, ex ->
                    val meta = exercisesById[ex.entity.exerciseId]
                    val displayName = meta?.name ?: ex.entity.exerciseId
                    val equipment = meta?.equipment ?: "Custom"
                    val primaryName = remember(ex.entity.exerciseId, parsedMusclesById) {
                        parsedMusclesById[ex.entity.exerciseId]?.first.orEmpty()
                            .firstOrNull()
                            ?.let { tag ->
                                val slug = MuscleMapMapping.mapTagToSlugs(tag).firstOrNull() ?: tag
                                MuscleMapMapping.displayNameFor(slug).substringBefore(' ')
                            }
                            ?: meta?.muscleGroup.orEmpty()
                    }
                    val setSummary = remember(ex.sets) { formatRepsFirstSets(ex.sets) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.cardSurface)
                            .then(
                                if (meta != null) Modifier.clickable { onOpenExerciseDemo(meta) }
                                else Modifier,
                            )
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ExerciseIllustration(
                            artKey = meta?.artKey,
                            customMediaUri = meta?.customMediaUri,
                            assetCatalog = assetCatalog,
                            artIsDark = artIsDark,
                            animate = false,
                            modifier = Modifier.size(52.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = displayName,
                                color = palette.label,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (primaryName.isNotBlank()) "$equipment · $primaryName" else equipment,
                                color = palette.labelTertiary,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = setSummary,
                                color = palette.accentInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                        if (meta != null) {
                            Icon(
                                imageVector = GymFolioIcons.ChevronRight,
                                contentDescription = "View exercise demo",
                                tint = palette.labelTertiary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // Fixed Bottom Start Workout CTA
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.barBackground)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.accent)
                    .clickable(onClick = onStartWorkout),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = GymFolioIcons.Play,
                        contentDescription = null,
                        tint = palette.onAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Start Workout",
                        color = palette.onAccent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

private fun formatRepsFirstSets(sets: List<TemplateSetEntity>): String {
    if (sets.isEmpty()) return "0 sets"
    val allSameReps = sets.all { it.reps == sets.first().reps }
    val allSameWeight = sets.all { it.weightKg == sets.first().weightKg }
    val weightLabel: (Double?) -> String = { w ->
        when {
            w == null -> ""
            w == 0.0 -> "BW"
            w % 1.0 == 0.0 -> "${w.toInt()} kg"
            else -> "${((w * 10.0).roundToInt() / 10.0)} kg"
        }
    }
    val w0 = weightLabel(sets.first().weightKg)
    return when {
        allSameReps && allSameWeight -> {
            val base = "${sets.size} × ${sets.first().reps} reps"
            if (w0.isNotBlank()) "$base · $w0" else base
        }
        allSameWeight -> {
            val repsList = sets.joinToString(", ") { it.reps.toString() }
            if (w0.isNotBlank()) "$repsList reps · $w0" else "$repsList reps"
        }
        else -> {
            val repsList = sets.joinToString(", ") { it.reps.toString() }
            "${sets.size} sets · $repsList reps"
        }
    }
}
