package com.shafin.gymfolio.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shafin.gymfolio.data.assets.AssetCatalogLoader
import com.shafin.gymfolio.data.assets.BodyFigurePaths
import com.shafin.gymfolio.data.db.ExerciseEntity
import com.shafin.gymfolio.domain.ExerciseSearch
import com.shafin.gymfolio.domain.MuscleMapExerciseInput
import com.shafin.gymfolio.domain.MuscleMapMapping
import com.shafin.gymfolio.domain.MuscleSlugBreakdown
import com.shafin.gymfolio.ui.components.ClearFocusOnImeHide
import com.shafin.gymfolio.ui.components.ClearFocusOnScroll
import com.shafin.gymfolio.ui.components.ExerciseIllustration
import com.shafin.gymfolio.ui.components.GymFolioIcons
import com.shafin.gymfolio.ui.components.MuscleMapView
import com.shafin.gymfolio.ui.theme.GymFolioThemeDefaults
import kotlinx.serialization.json.Json

private val EQUIPMENT_FILTERS = listOf("All", "Barbell", "Dumbbell", "Cable", "Machine", "Bodyweight", "Cardio", "Custom")
private val PRIMARY_MUSCLE_OPTIONS = listOf(
    "chest", "upper-back", "lats", "deltoids", "biceps", "triceps",
    "forearm", "abs", "quadriceps", "hamstring", "gluteal", "calves", "lower-back",
)

/**
 * Exercises Library Tab (GM-403):
 * - Smart Search with gym abbreviation expansion
 * - Static Frame 0 B&W thumbnails (0% idle animation CPU while scrolling)
 * - "+ Custom" CTA launching PickVisualMedia creator sheet
 */
@Composable
fun ExercisesScreen(
    exercises: List<ExerciseEntity>,
    parsedMusclesById: Map<String, Pair<List<String>, List<String>>> = emptyMap(),
    assetCatalog: AssetCatalogLoader,
    artIsDark: Boolean,
    onOpenDemo: (ExerciseEntity) -> Unit,
    onOpenCustom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = GymFolioThemeDefaults.palette
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()

    ClearFocusOnImeHide()
    ClearFocusOnScroll(listState)

    var searchQuery by remember { mutableStateOf("") }
    var eqFilter by remember { mutableStateOf("All") }
    var pageLimit by remember { mutableIntStateOf(40) }

    val filtered = remember(exercises, parsedMusclesById, searchQuery, eqFilter) {
        exercises.filter { ex ->
            val eqOk = eqFilter == "All" ||
                (eqFilter == "Custom" && ex.isCustom) ||
                ex.equipment.equals(eqFilter, ignoreCase = true)
            if (!eqOk) return@filter false
            if (searchQuery.isBlank()) return@filter true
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
    val shown = filtered.take(pageLimit)

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(top = 10.dp, bottom = 56.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Search bar + Custom button
        item(key = "search_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.cardSurface)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(GymFolioIcons.Search, contentDescription = null, tint = palette.labelTertiary, modifier = Modifier.size(18.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text("Search ('db', 'tri', 'rdl', 'lat')…", color = palette.labelTertiary, fontSize = 13.sp)
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it; pageLimit = 40 },
                            singleLine = true,
                            cursorBrush = SolidColor(palette.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                            textStyle = TextStyle(color = palette.label, fontSize = 14.sp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable { searchQuery = ""; pageLimit = 40 },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(GymFolioIcons.Close, contentDescription = "Clear", tint = palette.labelSecondary, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.accent)
                        .clickable(onClick = onOpenCustom)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(GymFolioIcons.Plus, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(15.dp))
                        Text("Custom", color = palette.onAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Equipment filters
        item(key = "eq_filters") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(EQUIPMENT_FILTERS, key = { it }) { eq ->
                    val on = eqFilter == eq
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (on) palette.accent else palette.cardSurface)
                            .clickable { eqFilter = eq; pageLimit = 40 }
                            .padding(horizontal = 13.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = eq,
                            color = if (on) palette.onAccent else palette.labelSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        items(shown, key = { it.id }, contentType = { "exercise_row" }) { ex ->
            val primaryNames = remember(ex.id, parsedMusclesById) {
                parsedMusclesById[ex.id]?.first.orEmpty()
                    .joinToString(", ") { MuscleMapMapping.displayNameFor(MuscleMapMapping.mapTagToSlugs(it).firstOrNull() ?: it).substringBefore(' ') }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.cardSurface)
                    .clickable { onOpenDemo(ex) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExerciseIllustration(
                    artKey = ex.artKey,
                    customMediaUri = ex.customMediaUri,
                    assetCatalog = assetCatalog,
                    artIsDark = artIsDark,
                    animate = false, // Static Frame 0 in scrolling lists for 0% idle CPU
                    modifier = Modifier.size(56.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = ex.name,
                        color = palette.label,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${ex.equipment} · ${primaryNames.ifBlank { ex.muscleGroup }}",
                        color = palette.labelSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(GymFolioIcons.ChevronRight, contentDescription = null, tint = palette.labelTertiary, modifier = Modifier.size(18.dp))
            }
        }

        if (filtered.size > shown.size) {
            item(key = "load_more") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.cardSurface)
                        .clickable { pageLimit += 40 },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Show more (${filtered.size - shown.size} remaining)",
                        color = palette.accentInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

/**
 * Full-screen Exercise Demo (GM-403):
 * Animated 2-frame B&W vector illustration (700ms toggle), Pause/Play, form cues, and interactive muscle map.
 */
@Composable
fun ExerciseDemoScreen(
    exercise: ExerciseEntity,
    assetCatalog: AssetCatalogLoader,
    bodyPaths: BodyFigurePaths?,
    artIsDark: Boolean,
    isRedHeat: Boolean,
    onBack: () -> Unit,
    onTapMuscle: (String, Map<String, MuscleSlugBreakdown>) -> Unit,
    onExpandMap: (String, Map<String, MuscleSlugBreakdown>) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val json = remember { Json { ignoreUnknownKeys = true } }
    var paused by remember { mutableStateOf(false) }
    var currentFrame by remember { mutableIntStateOf(0) }
    var frameCount by remember { mutableIntStateOf(2) }

    val primary = remember(exercise.primaryMusclesJson) {
        runCatching { json.decodeFromString<List<String>>(exercise.primaryMusclesJson) }.getOrDefault(emptyList())
    }
    val secondary = remember(exercise.secondaryMusclesJson) {
        runCatching { json.decodeFromString<List<String>>(exercise.secondaryMusclesJson) }.getOrDefault(emptyList())
    }
    val cues = remember(exercise.cuesJson) {
        runCatching { json.decodeFromString<List<String>>(exercise.cuesJson) }.getOrDefault(emptyList())
    }
    val breakdown = remember(exercise, primary, secondary) {
        MuscleMapMapping.computeBreakdown(
            listOf(MuscleMapExerciseInput(exercise.name, 1, primary, secondary)),
        )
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
                Text(exercise.name, color = palette.label, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${exercise.equipment} · ${exercise.muscleGroup}",
                    color = palette.labelSecondary,
                    fontSize = 12.sp,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ExerciseIllustration(
                artKey = exercise.artKey,
                customMediaUri = exercise.customMediaUri,
                assetCatalog = assetCatalog,
                artIsDark = artIsDark,
                animate = true,
                paused = paused,
                onFrameChanged = { idx, total ->
                    currentFrame = idx
                    frameCount = total.coerceAtLeast(1)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .border(0.5.dp, palette.hairline, RoundedCornerShape(14.dp)),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(frameCount.coerceAtMost(4)) { idx ->
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (idx == currentFrame) palette.accent else palette.surfaceHighest),
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("${frameCount}-frame vector", color = palette.labelSecondary, fontSize = 12.sp)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surfaceHigh)
                        .clickable { paused = !paused }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (paused) GymFolioIcons.Play else GymFolioIcons.Pause,
                            contentDescription = null,
                            tint = palette.label,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (paused) "Play" else "Pause",
                            color = palette.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            if (cues.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.cardSurface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Form cues", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    cues.forEachIndexed { idx, cue ->
                        Text("${idx + 1}. $cue", color = palette.labelSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.cardSurface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Muscles worked", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                MuscleMapView(
                    bodyPaths = bodyPaths,
                    breakdown = breakdown,
                    isRedHeat = isRedHeat,
                    showExpandButton = true,
                    onTapMuscle = { slug -> onTapMuscle(slug, breakdown) },
                    onExpand = { onExpandMap(exercise.name, breakdown) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp),
                )
            }

            Text(
                text = "Illustrations: Everkinetic & Workout Guide (Bryl Lim) · CC BY-SA 4.0",
                color = palette.labelTertiary,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
    }
}

/**
 * Custom Exercise creator using zero-permission Android Photo Picker (GM-404).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomExerciseSheet(
    onDismiss: () -> Unit,
    onCreate: (name: String, eq: String, muscle: String, defaultWeightKg: Double?, mediaUri: String?) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf("") }
    var equipment by remember { mutableStateOf("Dumbbell") }
    var primaryMuscle by remember { mutableStateOf("chest") }
    var defaultWeight by remember { mutableStateOf("") }
    var mediaUri by remember { mutableStateOf<String?>(null) }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            mediaUri = uri.toString()
        }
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("New Custom Exercise", color = palette.label, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            Text("Metric kg · attach your own photo/GIF if you like", color = palette.labelSecondary, fontSize = 12.sp)

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text("Exercise name") },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.hairline,
                    focusedTextColor = palette.label,
                    unfocusedTextColor = palette.label,
                ),
            )

            OutlinedTextField(
                value = defaultWeight,
                onValueChange = { defaultWeight = it.take(6) },
                singleLine = true,
                label = { Text("Default weight (kg, optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.hairline,
                    focusedTextColor = palette.label,
                    unfocusedTextColor = palette.label,
                ),
            )

            Text("Equipment", color = palette.labelSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Dumbbell", "Barbell", "Cable", "Machine", "Bodyweight", "Cardio").forEach { eq ->
                    val on = equipment == eq
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (on) palette.accent else palette.surfaceHigh)
                            .clickable { equipment = eq }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(eq, color = if (on) palette.onAccent else palette.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Text("Primary muscle", color = palette.labelSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PRIMARY_MUSCLE_OPTIONS.forEach { slug ->
                    val on = primaryMuscle == slug
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (on) palette.accent else palette.surfaceHigh)
                            .clickable { primaryMuscle = slug }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = MuscleMapMapping.displayNameFor(slug).substringBefore(' '),
                            color = if (on) palette.onAccent else palette.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surfaceHigh)
                    .clickable {
                        mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (mediaUri != null) "Photo attached ✓ (tap to change)" else "Attach photo / GIF (optional)",
                    color = if (mediaUri != null) palette.accentInk else palette.label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.accent)
                    .clickable {
                        if (name.isNotBlank()) {
                            onCreate(
                                name.trim(),
                                equipment,
                                primaryMuscle,
                                defaultWeight.trim().toDoubleOrNull()?.takeIf { it >= 0.0 },
                                mediaUri,
                            )
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("Add Exercise", color = palette.onAccent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
