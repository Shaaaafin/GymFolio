package com.shafin.gymfolio.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shafin.gymfolio.GymFolioApplication
import com.shafin.gymfolio.data.WorkoutDayWithExercises
import com.shafin.gymfolio.data.prefs.AppPreferences
import com.shafin.gymfolio.domain.CatalogLookup
import com.shafin.gymfolio.ui.components.GymFolioBottomBar
import com.shafin.gymfolio.ui.components.GymFolioIcons
import com.shafin.gymfolio.ui.components.GymFolioLogo
import com.shafin.gymfolio.ui.components.MainTab
import com.shafin.gymfolio.ui.screens.HomeScreen
import com.shafin.gymfolio.ui.screens.NewRoutineScreen
import com.shafin.gymfolio.ui.screens.OnboardingScreen
import com.shafin.gymfolio.ui.screens.PlansScreen
import com.shafin.gymfolio.ui.screens.SettingsScreen
import com.shafin.gymfolio.ui.screens.WorkoutBuilderScreen
import com.shafin.gymfolio.ui.theme.GymFolioMotion
import com.shafin.gymfolio.ui.theme.GymFolioThemeDefaults
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private sealed interface FullscreenOverlay {
    data object Settings : FullscreenOverlay
    data object NewRoutine : FullscreenOverlay
    data class WorkoutBuilder(
        val routineId: String,
        val routineName: String,
        val editingDay: WorkoutDayWithExercises?,
        val sortOrder: Int,
    ) : FullscreenOverlay
}

@Composable
fun GymFolioApp(
    app: GymFolioApplication,
    prefs: AppPreferences,
) {
    val palette = GymFolioThemeDefaults.palette
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = remember(context) { GymFolioMotion.isReducedMotion(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val routines by app.repository.observeRoutinesWithDays().collectAsState(initial = emptyList())
    val exercises by app.repository.observeExercises().collectAsState(initial = emptyList())
    val history by app.repository.observeHistory().collectAsState(initial = emptyList())
    val bodyLogs by app.repository.observeBodyMeasurements().collectAsState(initial = emptyList())
    val recentIds by app.repository.observeRecentExerciseIds().collectAsState(initial = emptyList())

    val exerciseNames = remember(exercises) { exercises.associate { it.id to it.name } }
    val catalogLookup = remember(exercises) { exercises.map { CatalogLookup(it.id, it.name) } }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var selectedRoutineId by remember { mutableStateOf<String?>(null) }
    var overlay by remember { mutableStateOf<FullscreenOverlay?>(null) }

    LaunchedEffect(Unit) {
        app.repository.ensureCatalogSeeded()
    }

    LaunchedEffect(routines) {
        if (selectedRoutineId == null || routines.none { it.routine.id == selectedRoutineId }) {
            selectedRoutineId = routines.firstOrNull { it.routine.isDefault }?.routine?.id
                ?: routines.firstOrNull()?.routine?.id
        }
    }

    fun showMessage(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    // Minimalist fresh-install onboarding (zero built-in routines)
    if (!prefs.onboardingDone) {
        Box(modifier = Modifier.fillMaxSize()) {
            OnboardingScreen(
                prefs = prefs,
                onBodyFigureChange = { scope.launch { app.preferences.setBodyFigure(it) } },
                onFinish = { name, age, weightKg, heightCm ->
                    scope.launch {
                        app.preferences.setUserProfile(name = name, age = age, onboardingDone = true)
                        app.repository.saveOnboardingMeasurements(weightKg = weightKg, heightCm = heightCm)
                    }
                },
                onSkip = {
                    scope.launch {
                        app.preferences.setUserProfile(name = "", age = null, onboardingDone = true)
                    }
                },
                onRestoreBackupPlaceholder = { showMessage("JSON backup restore arrives in Sprint 6") },
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        return
    }

    val slidePx = with(density) { GymFolioMotion.FullscreenSlideDistance.roundToPx() }
    val enterMs = if (reducedMotion) 0 else GymFolioMotion.FULLSCREEN_ENTER_MS
    val exitMs = if (reducedMotion) 0 else GymFolioMotion.FULLSCREEN_EXIT_MS

    BackHandler(enabled = overlay != null) {
        overlay = null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = palette.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (currentTab == MainTab.HOME) {
                    // Seamless canvas-merged utility bar on Home
                    val dateEyebrow = remember {
                        LocalDate.now()
                            .format(DateTimeFormatter.ofPattern("EEE · MMM d", Locale.ENGLISH))
                            .uppercase()
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.background)
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GymFolioLogo(
                                bodyColor = palette.label,
                                accentColor = palette.accent,
                                modifier = Modifier.size(26.dp),
                            )
                            Text(
                                text = dateEyebrow,
                                color = palette.labelSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.8.sp,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable { overlay = FullscreenOverlay.Settings },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = GymFolioIcons.Settings,
                                contentDescription = "Settings",
                                tint = palette.labelSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                } else {
                    val subtitle = when (currentTab) {
                        MainTab.PLANS -> "${routines.size} plan${if (routines.size == 1) "" else "s"}"
                        MainTab.STATS -> "Progress, muscles, body & history"
                        MainTab.EXERCISES -> "${exercises.size} exercises"
                        MainTab.HOME -> ""
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.barBackground)
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(palette.accentSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = currentTab.icon,
                                    contentDescription = null,
                                    tint = palette.accentInk,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = currentTab.label,
                                    color = palette.label,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = subtitle,
                                    color = palette.labelSecondary,
                                    fontSize = 11.5.sp,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceHigh)
                                .clickable { overlay = FullscreenOverlay.Settings },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = GymFolioIcons.Settings,
                                contentDescription = "Settings",
                                tint = palette.label,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            },
            bottomBar = {
                GymFolioBottomBar(
                    currentTab = currentTab,
                    onSelectTab = { currentTab = it },
                    hasActiveDraft = false,
                    elapsedText = "00:00",
                    onStartClick = { showMessage("Active workout logging arrives in Sprint 3") },
                    onResumeClick = {},
                    onEndClick = {},
                )
            },
        ) { innerPadding ->
            Crossfade(
                targetState = currentTab,
                animationSpec = tween(if (reducedMotion) 0 else GymFolioMotion.TAB_CROSSFADE_MS),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                label = "tabCrossfade",
            ) { tab ->
                when (tab) {
                    MainTab.HOME -> HomeScreen(
                        prefs = prefs,
                        routines = routines,
                        history = history,
                        bodyLogs = bodyLogs,
                        exerciseNames = exerciseNames,
                        onOpenNewRoutine = { overlay = FullscreenOverlay.NewRoutine },
                        onOpenPlans = { currentTab = MainTab.PLANS },
                        onPreviewDay = { day -> showMessage("${day.day.name} — active logging arrives in Sprint 3") },
                        onOpenStatsMuscles = { currentTab = MainTab.STATS },
                        onOpenStatsBody = { currentTab = MainTab.STATS },
                        onQuickBodyLog = { showMessage("Body measurement logger arrives in Sprint 5") },
                    )
                    MainTab.PLANS -> PlansScreen(
                        routines = routines,
                        selectedRoutineId = selectedRoutineId,
                        exerciseNames = exerciseNames,
                        onSelectRoutine = { selectedRoutineId = it },
                        onOpenNewRoutine = { overlay = FullscreenOverlay.NewRoutine },
                        onAddWorkout = { rId ->
                            val r = routines.firstOrNull { it.routine.id == rId }
                            if (r != null) {
                                overlay = FullscreenOverlay.WorkoutBuilder(
                                    routineId = r.routine.id,
                                    routineName = r.routine.name,
                                    editingDay = null,
                                    sortOrder = r.days.size,
                                )
                            }
                        },
                        onEditWorkout = { rId, day ->
                            val r = routines.firstOrNull { it.routine.id == rId }
                            if (r != null) {
                                overlay = FullscreenOverlay.WorkoutBuilder(
                                    routineId = r.routine.id,
                                    routineName = r.routine.name,
                                    editingDay = day,
                                    sortOrder = day.day.sortOrder,
                                )
                            }
                        },
                        onStartWorkout = { day -> showMessage("Starting ${day.day.name} arrives in Sprint 3") },
                        onRenameRoutine = { id, newName ->
                            scope.launch { app.repository.renameRoutine(id, newName) }
                        },
                        onSetDefaultRoutine = { id ->
                            scope.launch { app.repository.setDefaultRoutine(id) }
                        },
                        onRemoveDefaultRoutine = { id ->
                            scope.launch { app.repository.clearDefaultRoutine(id) }
                        },
                        onDeleteRoutine = { id ->
                            scope.launch {
                                app.repository.deleteRoutine(id)
                                showMessage("Plan deleted")
                            }
                        },
                        onExportMarkdownPlaceholder = { showMessage("AI Markdown export arrives in Sprint 6") },
                    )
                    MainTab.STATS -> SprintPlaceholder(
                        title = "Stats & Body (Sprint 5)",
                        body = "Silent HorizontalPager across Progress, Muscles, Body (auto US Navy BF%, BMI, Lean/Fat Mass, FFMI, WHtR), and serial Strength + Cardio History.",
                    )
                    MainTab.EXERCISES -> SprintPlaceholder(
                        title = "${exercises.size} Offline Exercises",
                        body = "Compressed 2-frame black & white illustrations loaded lazily via WeakReference + 64-item LRU cache. Full browser & Exercise Demo arrive in Sprint 4.",
                    )
                }
            }
        }

        // Full-screen GPU-composited overlay host (respects system reduced motion)
        AnimatedVisibility(
            visible = overlay != null,
            enter = fadeIn(tween(enterMs)) + slideInVertically(tween(enterMs)) { slidePx },
            exit = fadeOut(tween(exitMs)) + slideOutVertically(tween(exitMs)) { slidePx },
            modifier = Modifier.fillMaxSize(),
        ) {
            when (val current = overlay) {
                FullscreenOverlay.Settings -> SettingsScreen(
                    prefs = prefs,
                    onBack = { overlay = null },
                    onThemeMode = { scope.launch { app.preferences.setThemeMode(it) } },
                    onAmoledDark = { scope.launch { app.preferences.setAmoledDark(it) } },
                    onDynamicColor = { scope.launch { app.preferences.setDynamicColor(it) } },
                    onAccentPreset = { scope.launch { app.preferences.setAccentPreset(it) } },
                    onArtTheme = { scope.launch { app.preferences.setArtTheme(it) } },
                    onHeightUnit = { scope.launch { app.preferences.setHeightUnit(it) } },
                    onBodyFigure = { scope.launch { app.preferences.setBodyFigure(it) } },
                    onHeatmapPalette = { scope.launch { app.preferences.setHeatmapPalette(it) } },
                    onRestTimerEnabled = { scope.launch { app.preferences.setRestTimerEnabled(it) } },
                    onRestDefaultSec = { scope.launch { app.preferences.setRestDefaultSec(it) } },
                    onExportPlaceholder = { msg -> showMessage(msg) },
                )
                FullscreenOverlay.NewRoutine -> NewRoutineScreen(
                    catalog = catalogLookup,
                    defaultMakeDefault = routines.none { it.routine.isDefault },
                    onBack = { overlay = null },
                    onCreateManual = { rName, firstDay, makeDef ->
                        scope.launch {
                            val newId = app.repository.createRoutine(rName, firstDay, makeDef)
                            selectedRoutineId = newId
                            currentTab = MainTab.PLANS
                            overlay = null
                            showMessage("Created \"$rName\"")
                        }
                    },
                    onImportAiRoutine = { parsed, makeDef ->
                        scope.launch {
                            val newId = app.repository.importParsedRoutine(parsed, makeDef)
                            selectedRoutineId = newId
                            currentTab = MainTab.PLANS
                            overlay = null
                            showMessage("Imported \"${parsed.name}\" (${parsed.days.size} workouts)")
                        }
                    },
                    onShowMessage = ::showMessage,
                )
                is FullscreenOverlay.WorkoutBuilder -> WorkoutBuilderScreen(
                    routineName = current.routineName,
                    editingDay = current.editingDay,
                    exercises = exercises,
                    recentExerciseIds = recentIds,
                    onBack = { overlay = null },
                    onSave = { dName, parsedExercises ->
                        scope.launch {
                            app.repository.saveWorkoutDay(
                                routineId = current.routineId,
                                existingDayId = current.editingDay?.day?.id,
                                dayName = dName,
                                sortOrder = current.sortOrder,
                                exercises = parsedExercises,
                            )
                            overlay = null
                            showMessage("Saved \"$dName\"")
                        }
                    },
                    onShowMessage = ::showMessage,
                )
                null -> Unit
            }
        }
    }
}

@Composable
private fun SprintPlaceholder(title: String, body: String) {
    val palette = GymFolioThemeDefaults.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(palette.cardSurface)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, color = palette.label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(body, color = palette.labelSecondary, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}
