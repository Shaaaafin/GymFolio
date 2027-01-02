package com.shafin.gymfolio.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shafin.gymfolio.GymFolioApplication
import com.shafin.gymfolio.data.RoutineWithDays
import com.shafin.gymfolio.data.WorkoutDayWithExercises
import com.shafin.gymfolio.data.assets.BodyFigurePaths
import com.shafin.gymfolio.data.db.ExerciseEntity
import com.shafin.gymfolio.data.prefs.AppPreferences
import com.shafin.gymfolio.data.prefs.ArtTheme
import com.shafin.gymfolio.data.prefs.BodyFigure
import com.shafin.gymfolio.data.prefs.HeatmapPalette
import com.shafin.gymfolio.domain.ActiveWorkoutLogic
import com.shafin.gymfolio.domain.ActiveWorkoutPayload
import com.shafin.gymfolio.domain.CatalogLookup
import com.shafin.gymfolio.domain.CompletedWorkoutSummary
import com.shafin.gymfolio.domain.DataPortability
import com.shafin.gymfolio.domain.MuscleMapExerciseInput
import com.shafin.gymfolio.domain.MuscleMapMapping
import com.shafin.gymfolio.domain.MuscleSlugBreakdown
import com.shafin.gymfolio.domain.RotationQueue
import com.shafin.gymfolio.ui.components.FullscreenMuscleMapOverlay
import com.shafin.gymfolio.ui.components.GymFolioBottomBar
import com.shafin.gymfolio.ui.components.GymFolioIcons
import com.shafin.gymfolio.ui.components.GymFolioLogo
import com.shafin.gymfolio.ui.components.MainTab
import com.shafin.gymfolio.ui.components.MuscleBreakdownSheet
import com.shafin.gymfolio.ui.screens.ActiveWorkoutScreen
import com.shafin.gymfolio.ui.screens.BodyLogScreen
import com.shafin.gymfolio.ui.screens.CardioLogScreen
import com.shafin.gymfolio.ui.screens.CustomExerciseSheet
import com.shafin.gymfolio.ui.screens.ExerciseDemoScreen
import com.shafin.gymfolio.ui.screens.ExercisesScreen
import com.shafin.gymfolio.ui.screens.FinishWorkoutSheet
import com.shafin.gymfolio.ui.screens.HomeScreen
import com.shafin.gymfolio.ui.screens.LogPastWorkoutScreen
import com.shafin.gymfolio.ui.screens.NewRoutineScreen
import com.shafin.gymfolio.ui.screens.OnboardingScreen
import com.shafin.gymfolio.ui.screens.PlansScreen
import com.shafin.gymfolio.ui.screens.QuickStartPickerSheet
import com.shafin.gymfolio.ui.screens.SettingsScreen
import com.shafin.gymfolio.ui.screens.StatsScreen
import com.shafin.gymfolio.ui.screens.WorkoutBuilderScreen
import com.shafin.gymfolio.ui.screens.WorkoutDetailScreen
import com.shafin.gymfolio.ui.theme.GymFolioMotion
import com.shafin.gymfolio.ui.theme.GymFolioThemeDefaults
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private sealed interface FullscreenOverlay {
    data object Settings : FullscreenOverlay
    data object NewRoutine : FullscreenOverlay
    data class ActiveWorkout(val openPickerInitially: Boolean = false) : FullscreenOverlay
    data object BodyLog : FullscreenOverlay
    data object CardioLog : FullscreenOverlay
    data object PastWorkoutLog : FullscreenOverlay
    data class WorkoutDetail(val routineId: String, val dayId: String) : FullscreenOverlay
    data class ExerciseDemo(val exercise: ExerciseEntity) : FullscreenOverlay
    data class WorkoutBuilder(
        val routineId: String,
        val routineName: String,
        val editingDay: WorkoutDayWithExercises?,
        val sortOrder: Int,
    ) : FullscreenOverlay
}

private data class FsMapState(
    val title: String,
    val breakdown: Map<String, MuscleSlugBreakdown>,
)

private data class MuscleSheetState(
    val slug: String,
    val breakdown: Map<String, MuscleSlugBreakdown>,
)

private data class HistoryLookupCache(
    val latestByExercise: Map<String, Pair<Double, List<Pair<Int, Double?>>>> = emptyMap(),
    val bestAssistByExercise: Map<String, Double> = emptyMap(),
)

@Composable
fun GymFolioApp(
    app: GymFolioApplication,
    prefs: AppPreferences,
) {
    val palette = GymFolioThemeDefaults.palette
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val reducedMotion = remember(context) { GymFolioMotion.isReducedMotion(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val routines by app.repository.observeRoutinesWithDays().collectAsState(initial = emptyList())
    val exercises by app.repository.observeExercises().collectAsState(initial = emptyList())
    val fullHistory by app.repository.observeFullHistory().collectAsState(initial = emptyList())
    val history = remember(fullHistory) { fullHistory.map { it.log } }
    val bodyLogs by app.repository.observeBodyMeasurements().collectAsState(initial = emptyList())
    val recentIds by app.repository.observeRecentExerciseIds().collectAsState(initial = emptyList())
    val activeDraftEntity by app.repository.observeActiveDraft().collectAsState(initial = null)
    val json = remember { kotlinx.serialization.json.Json { ignoreUnknownKeys = true } }

    // Buffered active workout state so typing triggers 0ms UI updates & debounced disk writes
    var localActivePayload by remember { mutableStateOf<ActiveWorkoutPayload?>(null) }
    var localRestEndAtMs by remember { mutableStateOf<Long?>(null) }
    var hasPendingDraftWrite by remember { mutableStateOf(false) }
    var draftSaveJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(activeDraftEntity) {
        val draft = activeDraftEntity
        if (draft == null) {
            draftSaveJob?.cancel()
            draftSaveJob = null
            hasPendingDraftWrite = false
            localActivePayload = null
            localRestEndAtMs = null
        } else if (!hasPendingDraftWrite) {
            localActivePayload = withContext(Dispatchers.Default) {
                ActiveWorkoutLogic.decodePayload(draft.payloadJson)
            }
            localRestEndAtMs = draft.restEndAtMs
        }
    }

    fun updateActiveDraft(
        updated: ActiveWorkoutPayload,
        nextRestEndAtMs: Long?,
        immediate: Boolean,
    ) {
        val startedAt = activeDraftEntity?.startedAtMs ?: return
        localActivePayload = updated
        localRestEndAtMs = nextRestEndAtMs
        hasPendingDraftWrite = true
        draftSaveJob?.cancel()
        draftSaveJob = scope.launch {
            if (!immediate) delay(250L)
            app.repository.saveActiveDraft(updated, startedAt, nextRestEndAtMs)
            if (localActivePayload === updated) {
                hasPendingDraftWrite = false
            }
        }
    }

    fun flushPendingDraft() {
        val startedAt = activeDraftEntity?.startedAtMs ?: return
        val pendingPayload = localActivePayload ?: return
        if (!hasPendingDraftWrite) return
        val pendingRest = localRestEndAtMs
        draftSaveJob?.cancel()
        draftSaveJob = scope.launch {
            app.repository.saveActiveDraft(pendingPayload, startedAt, pendingRest)
            if (localActivePayload === pendingPayload) {
                hasPendingDraftWrite = false
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                flushPendingDraft()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val activePayload = localActivePayload

    val exercisesById = remember(exercises) { exercises.associateBy { it.id } }
    val exerciseNames = remember(exercises) { exercises.associate { it.id to it.name } }
    val catalogLookup = remember(exercises) { exercises.map { CatalogLookup(it.id, it.name) } }
    val parsedMusclesById by produceState(
        initialValue = emptyMap<String, Pair<List<String>, List<String>>>(),
        key1 = exercises,
    ) {
        value = withContext(Dispatchers.Default) {
            exercises.associate { ex ->
                val pri = runCatching { json.decodeFromString<List<String>>(ex.primaryMusclesJson) }.getOrDefault(emptyList())
                val sec = runCatching { json.decodeFromString<List<String>>(ex.secondaryMusclesJson) }.getOrDefault(emptyList())
                ex.id to (pri to sec)
            }
        }
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var statsInitialPage by remember { mutableStateOf(0) }
    var selectedRoutineId by remember { mutableStateOf<String?>(null) }
    var overlayStack by remember { mutableStateOf<List<FullscreenOverlay>>(emptyList()) }
    val currentOverlay = overlayStack.lastOrNull()
    var showQuickPicker by remember { mutableStateOf(false) }
    var showQuickLogSheet by remember { mutableStateOf(false) }
    var showEndSheet by remember { mutableStateOf(false) }
    var showCustomExerciseSheet by remember { mutableStateOf(false) }
    var fsMapState by remember { mutableStateOf<FsMapState?>(null) }
    var muscleSheetState by remember { mutableStateOf<MuscleSheetState?>(null) }
    var bodyPaths by remember { mutableStateOf<BodyFigurePaths?>(null) }
    var celebration by remember { mutableStateOf<CompletedWorkoutSummary?>(null) }

    fun pushOverlay(next: FullscreenOverlay) {
        overlayStack = overlayStack + next
    }

    fun popOverlay() {
        if (overlayStack.isNotEmpty()) {
            overlayStack = overlayStack.dropLast(1)
        }
    }

    fun replaceOverlays(next: FullscreenOverlay?) {
        overlayStack = if (next == null) emptyList() else listOf(next)
    }

    val artIsDark = when (prefs.artTheme) {
        ArtTheme.AUTO -> palette.isDark
        ArtTheme.DARK -> true
        ArtTheme.LIGHT -> false
    }
    val isRedHeat = prefs.heatmapPalette == HeatmapPalette.RED_HEAT

    val weeklyBreakdown by produceState(
        initialValue = emptyMap<String, MuscleSlugBreakdown>(),
        key1 = fullHistory,
        key2 = exercisesById,
        key3 = parsedMusclesById,
    ) {
        value = withContext(Dispatchers.Default) {
            val cutoff = LocalDate.now().minusDays(6).toString()
            val inputs = fullHistory
                .filter { it.log.kind != "activity" && it.log.dateIso >= cutoff }
                .flatMap { h ->
                    h.exercises.map { ex ->
                        val meta = exercisesById[ex.entity.exerciseId]
                        val muscles = parsedMusclesById[ex.entity.exerciseId]
                        MuscleMapExerciseInput(
                            meta?.name ?: ex.entity.exerciseId,
                            ex.sets.size,
                            muscles?.first.orEmpty(),
                            muscles?.second.orEmpty(),
                        )
                    }
                }
            MuscleMapMapping.computeBreakdown(inputs)
        }
    }

    val historyCache by produceState(
        initialValue = HistoryLookupCache(),
        key1 = fullHistory,
    ) {
        value = withContext(Dispatchers.Default) {
            val latestSets = mutableMapOf<String, List<Pair<Int, Double?>>>()
            val bestKg = mutableMapOf<String, Double>()
            val bestAssist = mutableMapOf<String, Double>()
            for (h in fullHistory) {
                if (h.log.kind == "activity") continue
                for (ex in h.exercises) {
                    val id = ex.entity.exerciseId
                    val pairs = ex.sets.map { it.reps to it.weightKg }
                    if (id !in latestSets && pairs.isNotEmpty()) {
                        latestSets[id] = pairs
                    }
                    val maxW = ex.sets.mapNotNull { it.weightKg }.maxOrNull()
                    if (maxW != null && maxW > (bestKg[id] ?: 0.0)) bestKg[id] = maxW
                    val minAssist = ex.sets.mapNotNull { it.weightKg }.filter { it >= 0.0 }.minOrNull()
                    if (minAssist != null) {
                        val prev = bestAssist[id]
                        if (prev == null || minAssist < prev) bestAssist[id] = minAssist
                    }
                }
            }
            val latestByEx = (latestSets.keys + bestKg.keys).associateWith { id ->
                (bestKg[id] ?: 0.0) to (latestSets[id] ?: emptyList())
            }
            HistoryLookupCache(latestByExercise = latestByEx, bestAssistByExercise = bestAssist)
        }
    }
    val lastHistoryByExercise = historyCache.latestByExercise
    val lastBestAssistByExercise = historyCache.bestAssistByExercise

    LaunchedEffect(prefs.bodyFigure) {
        bodyPaths = app.assetCatalog.loadBodyFigurePaths(isFemale = prefs.bodyFigure == BodyFigure.FEMALE)
    }

    LaunchedEffect(Unit) {
        app.repository.ensureCatalogSeeded()
    }

    LaunchedEffect(routines) {
        if (selectedRoutineId == null || routines.none { it.routine.id == selectedRoutineId }) {
            selectedRoutineId = routines.firstOrNull { it.routine.isDefault }?.routine?.id
                ?: routines.firstOrNull()?.routine?.id
        }
    }

    // Sync silent ongoing Android Chronometer notification with Room draft state
    LaunchedEffect(activeDraftEntity?.dayId, activeDraftEntity?.startedAtMs) {
        val draft = activeDraftEntity
        if (draft != null) {
            app.workoutNotifications.showOngoing(draft.dayName, draft.startedAtMs)
        } else {
            app.workoutNotifications.cancel()
        }
    }

    // Close ActiveWorkout overlay automatically if draft was cleared
    LaunchedEffect(activeDraftEntity) {
        if (activeDraftEntity == null && overlayStack.any { it is FullscreenOverlay.ActiveWorkout }) {
            overlayStack = overlayStack.filterNot { it is FullscreenOverlay.ActiveWorkout }
        }
    }

    fun showMessage(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    // Zero-permission SAF launchers for AI Markdown export and atomic JSON backup/restore
    val exportMdLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val md = DataPortability.buildAiOverviewMarkdown(prefs, routines, fullHistory, bodyLogs, exercisesById)
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(md) }
            }.isSuccess
            showMessage(if (ok) "Exported AI overview (.md)" else "Could not write Markdown file")
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val backup = app.repository.exportBackupV1(routines, fullHistory, bodyLogs)
            val payload = DataPortability.encodeBackup(backup)
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(payload) }
            }.isSuccess
            showMessage(if (ok) "Backup saved (.json)" else "Could not write backup file")
        }
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (raw.isNullOrBlank()) {
                showMessage("Could not read selected file")
                return@launch
            }
            val parsed = DataPortability.decodeAndValidateBackup(raw)
            parsed.onSuccess { backup ->
                runCatching { app.repository.restoreBackupAtomically(backup) }
                    .onSuccess {
                        app.preferences.setUserProfile(prefs.userName, prefs.userAge, onboardingDone = true)
                        showMessage("Backup restored (${backup.routines.size} plans, ${backup.history.size} logs)")
                    }
                    .onFailure { showMessage("Restore failed — existing data untouched") }
            }.onFailure {
                showMessage(it.message ?: "Invalid GymFolio backup file")
            }
        }
    }

    fun startWorkout(routine: RoutineWithDays, day: WorkoutDayWithExercises) {
        scope.launch {
            celebration = null
            app.repository.startWorkoutDraft(routine, day, exercisesById, bodyLogs.lastOrNull()?.weightKg)
            showQuickPicker = false
            replaceOverlays(FullscreenOverlay.ActiveWorkout(openPickerInitially = false))
        }
    }

    fun startSingleWorkout() {
        scope.launch {
            celebration = null
            app.repository.startSingleWorkoutDraft(bodyWeightKg = bodyLogs.lastOrNull()?.weightKg)
            showQuickPicker = false
            showQuickLogSheet = false
            replaceOverlays(FullscreenOverlay.ActiveWorkout(openPickerInitially = true))
        }
    }

    fun handleCenterStartClick() {
        val def = routines.firstOrNull { it.routine.isDefault }
        val next = def?.let { RotationQueue.computeNextDay(it.days, it.routine.lastCompletedDayId) { d -> d.day.id }.day }
        when {
            def != null && next != null -> startWorkout(def, next)
            routines.any { it.days.isNotEmpty() } -> showQuickPicker = true
            else -> pushOverlay(FullscreenOverlay.NewRoutine)
        }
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
                onRestoreBackupPlaceholder = {
                    restoreJsonLauncher.launch(arrayOf("application/json", "*/*"))
                },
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

    BackHandler(enabled = fsMapState != null || overlayStack.isNotEmpty()) {
        if (fsMapState != null) fsMapState = null else popOverlay()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = palette.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                val showLiveChip = activeDraftEntity != null && currentOverlay !is FullscreenOverlay.ActiveWorkout
                val topBarBg by animateColorAsState(
                    targetValue = if (currentTab == MainTab.HOME) palette.background else palette.barBackground,
                    animationSpec = tween(if (reducedMotion) 0 else GymFolioMotion.MICRO_COLOR_MS),
                    label = "topBarBg",
                )
                val dateEyebrow = remember {
                    LocalDate.now()
                        .format(DateTimeFormatter.ofPattern("EEE · MMM d", Locale.ENGLISH))
                        .uppercase()
                }
                // Single fixed-height 60dp top bar across all tabs so Scaffold padding never jumps
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(topBarBg)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .height(60.dp)
                        .padding(start = 16.dp, end = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (currentTab == MainTab.HOME) {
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
                    } else {
                        val subtitle = when (currentTab) {
                            MainTab.PLANS -> "${routines.size} plan${if (routines.size == 1) "" else "s"}"
                            MainTab.STATS -> "Progress, muscles, body & history"
                            MainTab.EXERCISES -> "${exercises.size} exercises"
                            MainTab.HOME -> ""
                        }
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
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                                Text(
                                    text = subtitle,
                                    color = palette.labelSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (showLiveChip) {
                            activeDraftEntity?.startedAtMs?.let { startedAt ->
                                LiveStopwatchChip(startedAt) { pushOverlay(FullscreenOverlay.ActiveWorkout(openPickerInitially = false)) }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (currentTab == MainTab.HOME) androidx.compose.ui.graphics.Color.Transparent else palette.surfaceHigh)
                                .clickable { pushOverlay(FullscreenOverlay.Settings) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = GymFolioIcons.Settings,
                                contentDescription = "Settings",
                                tint = if (currentTab == MainTab.HOME) palette.labelSecondary else palette.label,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            },
            bottomBar = {
                GymFolioBottomBar(
                    currentTab = currentTab,
                    onSelectTab = { currentTab = it },
                    startedAtMs = activeDraftEntity?.startedAtMs,
                    onStartClick = ::handleCenterStartClick,
                    onStartLongClick = { if (routines.any { it.days.isNotEmpty() }) showQuickPicker = true else startSingleWorkout() },
                    onResumeClick = { pushOverlay(FullscreenOverlay.ActiveWorkout(openPickerInitially = false)) },
                    onEndClick = { showEndSheet = true },
                )
            },
        ) { innerPadding ->
            val tabFadeInMs = if (reducedMotion) 0 else 140
            val tabFadeOutMs = if (reducedMotion) 0 else 110
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    fadeIn(tween(tabFadeInMs)) togetherWith fadeOut(tween(tabFadeOutMs))
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                label = "mainTabCrossfade",
            ) { tab ->
                when (tab) {
                    MainTab.HOME -> HomeScreen(
                        prefs = prefs,
                        routines = routines,
                        history = history,
                        bodyLogs = bodyLogs,
                        exerciseNames = exerciseNames,
                        bodyPaths = bodyPaths,
                        weeklyBreakdown = weeklyBreakdown,
                        isRedHeat = isRedHeat,
                        celebration = celebration,
                        onDismissCelebration = { celebration = null },
                        onOpenNewRoutine = { pushOverlay(FullscreenOverlay.NewRoutine) },
                        onOpenPlans = { currentTab = MainTab.PLANS },
                        onPreviewDay = { day ->
                            val r = routines.firstOrNull { rt -> rt.days.any { it.day.id == day.day.id } }
                            if (r != null) pushOverlay(FullscreenOverlay.WorkoutDetail(r.routine.id, day.day.id))
                        },
                        onOpenStatsMuscles = { statsInitialPage = 1; currentTab = MainTab.STATS },
                        onOpenStatsBody = { statsInitialPage = 2; currentTab = MainTab.STATS },
                        onQuickBodyLog = { pushOverlay(FullscreenOverlay.BodyLog) },
                        onOpenQuickLog = { showQuickLogSheet = true },
                    )
                    MainTab.PLANS -> PlansScreen(
                        routines = routines,
                        selectedRoutineId = selectedRoutineId,
                        exerciseNames = exerciseNames,
                        onSelectRoutine = { selectedRoutineId = it },
                        onOpenNewRoutine = { pushOverlay(FullscreenOverlay.NewRoutine) },
                        onAddWorkout = { rId ->
                            val r = routines.firstOrNull { it.routine.id == rId }
                            if (r != null) {
                                pushOverlay(
                                    FullscreenOverlay.WorkoutBuilder(
                                        routineId = r.routine.id,
                                        routineName = r.routine.name,
                                        editingDay = null,
                                        sortOrder = r.days.size,
                                    ),
                                )
                            }
                        },
                        onOpenWorkout = { rId, day ->
                            pushOverlay(FullscreenOverlay.WorkoutDetail(rId, day.day.id))
                        },
                        onStartWorkout = { day ->
                            val r = routines.firstOrNull { rt -> rt.days.any { it.day.id == day.day.id } }
                            if (r != null) startWorkout(r, day)
                        },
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
                        onExportMarkdownPlaceholder = {
                            exportMdLauncher.launch("gymfolio-overview-${LocalDate.now()}.md")
                        },
                    )
                    MainTab.STATS -> StatsScreen(
                        prefs = prefs,
                        initialPage = statsInitialPage,
                        fullHistory = fullHistory,
                        exercisesById = exercisesById,
                        bodyLogs = bodyLogs,
                        bodyPaths = bodyPaths,
                        isRedHeat = isRedHeat,
                        parsedMusclesById = parsedMusclesById,
                        onTapMuscle = { slug, bd -> muscleSheetState = MuscleSheetState(slug, bd) },
                        onExpandMap = { title, bd -> fsMapState = FsMapState(title, bd) },
                        onOpenBodyLog = { pushOverlay(FullscreenOverlay.BodyLog) },
                        onOpenLogActivity = { pushOverlay(FullscreenOverlay.CardioLog) },
                        onDeleteHistoryEntry = { id ->
                            scope.launch {
                                app.repository.deleteHistoryEntry(id)
                                showMessage("Entry deleted")
                            }
                        },
                    )
                    MainTab.EXERCISES -> ExercisesScreen(
                        exercises = exercises,
                        parsedMusclesById = parsedMusclesById,
                        assetCatalog = app.assetCatalog,
                        artIsDark = artIsDark,
                        onOpenDemo = { ex -> pushOverlay(FullscreenOverlay.ExerciseDemo(ex)) },
                        onOpenCustom = { showCustomExerciseSheet = true },
                    )
                }
            }
        }

        // Full-screen GPU-composited overlay host (respects system reduced motion)
        AnimatedVisibility(
            visible = currentOverlay != null,
            enter = fadeIn(tween(enterMs)) + slideInVertically(tween(enterMs)) { slidePx },
            exit = fadeOut(tween(exitMs)) + slideOutVertically(tween(exitMs)) { slidePx },
            modifier = Modifier.fillMaxSize(),
        ) {
            when (val current = currentOverlay) {
                FullscreenOverlay.Settings -> SettingsScreen(
                    prefs = prefs,
                    onBack = ::popOverlay,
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
                    onSetBoxSize = { scope.launch { app.preferences.setSetBoxSize(it) } },
                    onExportAiMarkdown = { exportMdLauncher.launch("gymfolio-overview-${LocalDate.now()}.md") },
                    onBackupJson = { exportJsonLauncher.launch("gymfolio-backup-${LocalDate.now()}.json") },
                    onRestoreJson = { restoreJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                    onUserNameChange = { newName ->
                        scope.launch {
                            app.preferences.setUserProfile(newName, prefs.userAge, onboardingDone = true)
                            showMessage(if (newName.isBlank()) "Name cleared" else "Updated name to $newName")
                        }
                    },
                )
                FullscreenOverlay.NewRoutine -> NewRoutineScreen(
                    catalog = catalogLookup,
                    defaultMakeDefault = routines.none { it.routine.isDefault },
                    onBack = ::popOverlay,
                    onCreateManual = { rName, firstDay, makeDef ->
                        scope.launch {
                            val newId = app.repository.createRoutine(rName, firstDay, makeDef)
                            selectedRoutineId = newId
                            currentTab = MainTab.PLANS
                            replaceOverlays(null)
                            showMessage("Created \"$rName\"")
                        }
                    },
                    onImportAiRoutine = { parsed, makeDef ->
                        scope.launch {
                            val newId = app.repository.importParsedRoutine(parsed, makeDef)
                            selectedRoutineId = newId
                            currentTab = MainTab.PLANS
                            replaceOverlays(null)
                            showMessage("Imported \"${parsed.name}\" (${parsed.days.size} workouts)")
                        }
                    },
                    onShowMessage = ::showMessage,
                )
                is FullscreenOverlay.WorkoutDetail -> {
                    val routine = routines.firstOrNull { it.routine.id == current.routineId }
                    val day = routine?.days?.firstOrNull { it.day.id == current.dayId }
                    if (routine == null || day == null) {
                        LaunchedEffect(current.routineId, current.dayId) { popOverlay() }
                    } else {
                        WorkoutDetailScreen(
                            routineName = routine.routine.name,
                            day = day,
                            exercisesById = exercisesById,
                            parsedMusclesById = parsedMusclesById,
                            assetCatalog = app.assetCatalog,
                            bodyPaths = bodyPaths,
                            artIsDark = artIsDark,
                            isRedHeat = isRedHeat,
                            onBack = ::popOverlay,
                            onEdit = {
                                pushOverlay(
                                    FullscreenOverlay.WorkoutBuilder(
                                        routineId = routine.routine.id,
                                        routineName = routine.routine.name,
                                        editingDay = day,
                                        sortOrder = day.day.sortOrder,
                                    ),
                                )
                            },
                            onStartWorkout = { startWorkout(routine, day) },
                            onOpenExerciseDemo = { ex -> pushOverlay(FullscreenOverlay.ExerciseDemo(ex)) },
                            onTapMuscle = { slug, bd -> muscleSheetState = MuscleSheetState(slug, bd) },
                            onExpandMap = { title, bd -> fsMapState = FsMapState(title, bd) },
                        )
                    }
                }
                is FullscreenOverlay.ActiveWorkout -> {
                    val draft = activeDraftEntity
                    val payload = activePayload
                    if (draft != null && payload != null) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            ActiveWorkoutScreen(
                                payload = payload,
                                startedAtMs = draft.startedAtMs,
                                restEndAtMs = localRestEndAtMs,
                                exercises = exercises,
                                exercisesById = exercisesById,
                                parsedMusclesById = parsedMusclesById,
                                assetCatalog = app.assetCatalog,
                                artIsDark = artIsDark,
                                setBoxSize = prefs.setBoxSize,
                                restDefaultSec = prefs.restDefaultSec,
                                lastHistoryByExercise = lastHistoryByExercise,
                                lastBestAssistByExercise = lastBestAssistByExercise,
                                openPickerInitially = current.openPickerInitially,
                                bodyPaths = bodyPaths,
                                isRedHeat = isRedHeat,
                                onTapMuscle = { slug, bd -> muscleSheetState = MuscleSheetState(slug, bd) },
                                onExpandMap = { title, bd -> fsMapState = FsMapState(title, bd) },
                                onOpenExerciseDemo = { ex -> pushOverlay(FullscreenOverlay.ExerciseDemo(ex)) },
                                onMinimize = {
                                    flushPendingDraft()
                                    popOverlay()
                                },
                                onUpdatePayload = { updated, startRest ->
                                    val nextRestEnd = if (startRest && prefs.restTimerEnabled) {
                                        System.currentTimeMillis() + prefs.restDefaultSec * 1000L
                                    } else {
                                        localRestEndAtMs
                                    }
                                    updateActiveDraft(updated, nextRestEnd, immediate = startRest)
                                },
                                onCommitImmediate = { updated ->
                                    updateActiveDraft(updated, localRestEndAtMs, immediate = true)
                                },
                                onStartManualRest = { sec ->
                                    if (sec != prefs.restDefaultSec) {
                                        scope.launch { app.preferences.setRestDefaultSec(sec) }
                                    }
                                    updateActiveDraft(
                                        payload,
                                        System.currentTimeMillis() + sec * 1000L,
                                        immediate = true,
                                    )
                                },
                                onAdjustRest = { deltaSec ->
                                    val currentEnd = localRestEndAtMs ?: return@ActiveWorkoutScreen
                                    val now = System.currentTimeMillis()
                                    val adjusted = (currentEnd + deltaSec * 1000L).coerceAtLeast(now)
                                    updateActiveDraft(
                                        payload,
                                        if (adjusted <= now) null else adjusted,
                                        immediate = true,
                                    )
                                },
                                onSkipRest = {
                                    updateActiveDraft(payload, null, immediate = true)
                                },
                                onRemoveSetWithUndo = { ei, si ->
                                    val ex = payload.exercises.getOrNull(ei) ?: return@ActiveWorkoutScreen
                                    val removed = ex.sets.getOrNull(si) ?: return@ActiveWorkoutScreen
                                    if (ex.sets.size <= 1) return@ActiveWorkoutScreen
                                    val withoutSet = payload.copy(
                                        exercises = payload.exercises.mapIndexed { idx, item ->
                                            if (idx == ei) item.copy(sets = item.sets.filterIndexed { sIdx, _ -> sIdx != si })
                                            else item
                                        },
                                    )
                                    updateActiveDraft(withoutSet, localRestEndAtMs, immediate = true)
                                    scope.launch {
                                        val res = snackbarHostState.showSnackbar(
                                            message = "Set removed",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Short,
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            val currentBase = localActivePayload ?: withoutSet
                                            val restored = currentBase.copy(
                                                exercises = currentBase.exercises.mapIndexed { idx, item ->
                                                    if (idx == ei) {
                                                        val list = item.sets.toMutableList()
                                                        list.add(si.coerceIn(0, list.size), removed)
                                                        item.copy(sets = list)
                                                    } else item
                                                },
                                            )
                                            updateActiveDraft(restored, localRestEndAtMs, immediate = true)
                                        }
                                    }
                                },
                                onRemoveExerciseWithUndo = { ei ->
                                    val removed = payload.exercises.getOrNull(ei) ?: return@ActiveWorkoutScreen
                                    val withoutEx = ActiveWorkoutLogic.removeExercise(payload, ei)
                                    updateActiveDraft(withoutEx, localRestEndAtMs, immediate = true)
                                    scope.launch {
                                        val res = snackbarHostState.showSnackbar(
                                            message = "Removed ${removed.displayName}",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Long,
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            val currentBase = localActivePayload ?: withoutEx
                                            val list = currentBase.exercises.toMutableList()
                                            list.add(ei.coerceIn(0, list.size), removed)
                                            updateActiveDraft(currentBase.copy(exercises = list), localRestEndAtMs, immediate = true)
                                        }
                                    }
                                },
                                onCompleteConfirm = { updateTpl, completedOnly ->
                                    val finalPayload = localActivePayload ?: payload
                                    draftSaveJob?.cancel()
                                    draftSaveJob = null
                                    hasPendingDraftWrite = false
                                    scope.launch {
                                        val summary = app.repository.completeActiveWorkout(
                                            payload = finalPayload,
                                            startedAtMs = draft.startedAtMs,
                                            updateTemplate = updateTpl,
                                            completedSetsOnly = completedOnly,
                                        )
                                        celebration = summary
                                        currentTab = MainTab.HOME
                                        replaceOverlays(null)
                                    }
                                },
                                onPromptEnd = {
                                    flushPendingDraft()
                                    showEndSheet = true
                                },
                            )
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 78.dp),
                            )
                        }
                    }
                }
                FullscreenOverlay.BodyLog -> BodyLogScreen(
                    prefs = prefs,
                    latest = bodyLogs.lastOrNull(),
                    bodyPaths = bodyPaths,
                    onBack = ::popOverlay,
                    onSave = { entry ->
                        scope.launch {
                            app.repository.saveBodyMeasurement(entry)
                            popOverlay()
                            showMessage("Body measurements saved")
                        }
                    },
                )
                FullscreenOverlay.CardioLog -> CardioLogScreen(
                    defaultBodyWeightKg = bodyLogs.lastOrNull()?.weightKg,
                    onBack = ::popOverlay,
                    onSave = { title, category, dateIso, durMin, distKm, inclinePct, speedKmh, steps, caloriesKcal, notes ->
                        scope.launch {
                            app.repository.logActivity(
                                title = title,
                                category = category,
                                dateIso = dateIso,
                                durationMin = durMin,
                                distanceKm = distKm,
                                notes = notes,
                                inclinePct = inclinePct,
                                speedKmh = speedKmh,
                                steps = steps,
                                caloriesKcal = caloriesKcal,
                            )
                            popOverlay()
                            showMessage("Saved \"$title\" (~${caloriesKcal ?: 0} kcal)")
                        }
                    },
                )
                FullscreenOverlay.PastWorkoutLog -> LogPastWorkoutScreen(
                    routines = routines,
                    latestWorkoutDateIso = history.firstOrNull { it.kind != "activity" }?.dateIso,
                    exercises = exercises,
                    exercisesById = exercisesById,
                    parsedMusclesById = parsedMusclesById,
                    lastHistoryByExercise = lastHistoryByExercise,
                    lastBestAssistByExercise = lastBestAssistByExercise,
                    bodyWeightKg = bodyLogs.lastOrNull()?.weightKg,
                    assetCatalog = app.assetCatalog,
                    artIsDark = artIsDark,
                    onOpenExerciseDemo = { ex -> pushOverlay(FullscreenOverlay.ExerciseDemo(ex)) },
                    onBack = ::popOverlay,
                    onSave = { dateIso, timestampMs, durationSec, title, routineId, routineName, dayId, exList, advanceRotation, notes ->
                        scope.launch {
                            app.repository.logCompletedWorkout(
                                dateIso = dateIso,
                                timestampMs = timestampMs,
                                durationSec = durationSec,
                                title = title,
                                routineId = routineId,
                                routineName = routineName,
                                dayId = dayId,
                                exercises = exList,
                                bodyWeightKg = bodyLogs.lastOrNull()?.weightKg,
                                advanceRotation = advanceRotation,
                                notes = notes,
                            )
                            popOverlay()
                            val timeStr = ActiveWorkoutLogic.formatTimeOfDay(timestampMs)
                            showMessage("Logged \"$title\" ($dateIso · $timeStr)")
                        }
                    },
                    onShowMessage = ::showMessage,
                )
                is FullscreenOverlay.ExerciseDemo -> ExerciseDemoScreen(
                    exercise = current.exercise,
                    assetCatalog = app.assetCatalog,
                    bodyPaths = bodyPaths,
                    artIsDark = artIsDark,
                    isRedHeat = isRedHeat,
                    onBack = ::popOverlay,
                    onTapMuscle = { slug, bd -> muscleSheetState = MuscleSheetState(slug, bd) },
                    onExpandMap = { title, bd -> fsMapState = FsMapState(title, bd) },
                )
                is FullscreenOverlay.WorkoutBuilder -> WorkoutBuilderScreen(
                    routineName = current.routineName,
                    editingDay = current.editingDay,
                    exercises = exercises,
                    recentExerciseIds = recentIds,
                    assetCatalog = app.assetCatalog,
                    artIsDark = artIsDark,
                    parsedMusclesById = parsedMusclesById,
                    onOpenExerciseDemo = { ex -> pushOverlay(FullscreenOverlay.ExerciseDemo(ex)) },
                    onBack = ::popOverlay,
                    onSave = { dName, parsedExercises ->
                        scope.launch {
                            app.repository.saveWorkoutDay(
                                routineId = current.routineId,
                                existingDayId = current.editingDay?.day?.id,
                                dayName = dName,
                                sortOrder = current.sortOrder,
                                exercises = parsedExercises,
                            )
                            popOverlay()
                            showMessage("Saved \"$dName\"")
                        }
                    },
                    onShowMessage = ::showMessage,
                )
                null -> Unit
            }
        }
    }

    val activeFsMap = fsMapState
    if (activeFsMap != null) {
        FullscreenMuscleMapOverlay(
            title = activeFsMap.title,
            bodyPaths = bodyPaths,
            breakdown = activeFsMap.breakdown,
            isRedHeat = isRedHeat,
            selectedSlug = muscleSheetState?.slug,
            onTapMuscle = { slug -> muscleSheetState = MuscleSheetState(slug, activeFsMap.breakdown) },
            onClose = { fsMapState = null },
        )
    }

    val activeMuscleSheet = muscleSheetState
    if (activeMuscleSheet != null) {
        MuscleBreakdownSheet(
            slug = activeMuscleSheet.slug,
            breakdown = activeMuscleSheet.breakdown[activeMuscleSheet.slug],
            onDismiss = { muscleSheetState = null },
        )
    }

    if (showQuickLogSheet) {
        HomeQuickLogSheet(
            onDismiss = { showQuickLogSheet = false },
            onLogCompletedWorkout = {
                showQuickLogSheet = false
                pushOverlay(FullscreenOverlay.PastWorkoutLog)
            },
            onStartSingleWorkout = ::startSingleWorkout,
            onOpenCardio = {
                showQuickLogSheet = false
                pushOverlay(FullscreenOverlay.CardioLog)
            },
        )
    }

    if (showCustomExerciseSheet) {
        CustomExerciseSheet(
            onDismiss = { showCustomExerciseSheet = false },
            onCreate = { name, eq, muscle, defW, mediaUri ->
                showCustomExerciseSheet = false
                scope.launch {
                    app.repository.createCustomExercise(name, eq, muscle, defW, mediaUri)
                    showMessage("Added \"$name\"")
                }
            },
        )
    }

    if (showQuickPicker) {
        QuickStartPickerSheet(
            routines = routines,
            onDismiss = { showQuickPicker = false },
            onStartSingleWorkout = ::startSingleWorkout,
            onPickDay = { r, d -> startWorkout(r, d) },
        )
    }

    if (showEndSheet && activeDraftEntity != null && activePayload != null) {
        val draft = activeDraftEntity!!
        val payload = activePayload
        val currentElapsedSec = ((System.currentTimeMillis() - draft.startedAtMs) / 1000L).coerceAtLeast(0L)
        FinishWorkoutSheet(
            payload = payload,
            elapsedSec = currentElapsedSec,
            onDismiss = { showEndSheet = false },
            onSave = { updateTpl, completedOnly ->
                showEndSheet = false
                val finalPayload = localActivePayload ?: payload
                draftSaveJob?.cancel()
                draftSaveJob = null
                hasPendingDraftWrite = false
                scope.launch {
                    val summary = app.repository.completeActiveWorkout(
                        payload = finalPayload,
                        startedAtMs = draft.startedAtMs,
                        updateTemplate = updateTpl,
                        completedSetsOnly = completedOnly,
                    )
                    celebration = summary
                    currentTab = MainTab.HOME
                    replaceOverlays(null)
                }
            },
            onDiscard = {
                showEndSheet = false
                draftSaveJob?.cancel()
                draftSaveJob = null
                hasPendingDraftWrite = false
                scope.launch {
                    app.repository.clearActiveDraft()
                    replaceOverlays(null)
                    showMessage("Workout discarded")
                }
            },
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun HomeQuickLogSheet(
    onDismiss: () -> Unit,
    onLogCompletedWorkout: () -> Unit,
    onStartSingleWorkout: () -> Unit,
    onOpenCardio: () -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    androidx.compose.material3.ModalBottomSheet(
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Quick Log", color = palette.label, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surfaceHigh)
                    .clickable(onClick = onLogCompletedWorkout)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(GymFolioIcons.Check, contentDescription = null, tint = palette.accentInk, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Log Completed Workout", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Already finished · pick date, time & workout", color = palette.labelSecondary, fontSize = 11.5.sp)
                }
                Icon(GymFolioIcons.ChevronRight, contentDescription = null, tint = palette.labelTertiary, modifier = Modifier.size(18.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surfaceHigh)
                    .clickable(onClick = onStartSingleWorkout)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(GymFolioIcons.Dumbbell, contentDescription = null, tint = palette.accentInk, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Single Workout (Freestyle)", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Ad-hoc session · doesn't shift plan rotation", color = palette.labelSecondary, fontSize = 11.5.sp)
                }
                Icon(GymFolioIcons.ChevronRight, contentDescription = null, tint = palette.labelTertiary, modifier = Modifier.size(18.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surfaceHigh)
                    .clickable(onClick = onOpenCardio)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.cardSurface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(GymFolioIcons.Timer, contentDescription = null, tint = palette.cyan, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Cardio / Treadmill", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Incline, speed, optional steps & burnt kcal", color = palette.labelSecondary, fontSize = 11.5.sp)
                }
                Icon(GymFolioIcons.ChevronRight, contentDescription = null, tint = palette.labelTertiary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun LiveStopwatchChip(startedAtMs: Long, onClick: () -> Unit) {
    val palette = GymFolioThemeDefaults.palette
    var nowMs by remember(startedAtMs) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAtMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val elapsedText = ActiveWorkoutLogic.formatElapsed(((nowMs - startedAtMs) / 1000L).coerceAtLeast(0L))
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(palette.accent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(palette.onAccent),
        )
        Text(
            text = elapsedText,
            color = palette.onAccent,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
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
