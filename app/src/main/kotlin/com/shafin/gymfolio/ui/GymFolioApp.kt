package com.shafin.gymfolio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shafin.gymfolio.GymFolioApplication
import com.shafin.gymfolio.data.prefs.AppPreferences
import com.shafin.gymfolio.ui.components.GymFolioBottomBar
import com.shafin.gymfolio.ui.components.GymFolioIcons
import com.shafin.gymfolio.ui.components.GymFolioLogo
import com.shafin.gymfolio.ui.components.MainTab
import com.shafin.gymfolio.ui.screens.SettingsScreen
import com.shafin.gymfolio.ui.theme.GymFolioThemeDefaults
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun GymFolioApp(
    app: GymFolioApplication,
    prefs: AppPreferences,
) {
    val palette = GymFolioThemeDefaults.palette
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var settingsOpen by remember { mutableStateOf(false) }
    var exerciseCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        exerciseCount = app.assetCatalog.loadExercises().size
    }

    if (settingsOpen) {
        SettingsScreen(
            prefs = prefs,
            onBack = { settingsOpen = false },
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
            onExportPlaceholder = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
        )
        return
    }

    Scaffold(
        containerColor = palette.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.barBackground)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.surfaceHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        GymFolioLogo(
                            bodyColor = palette.label,
                            accentColor = palette.accent,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Text(
                        text = if (currentTab == MainTab.HOME) "GymFolio" else currentTab.label,
                        color = palette.label,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceHigh)
                        .clickable { settingsOpen = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = GymFolioIcons.Settings,
                        contentDescription = "Settings",
                        tint = palette.label,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
        bottomBar = {
            GymFolioBottomBar(
                currentTab = currentTab,
                onSelectTab = { currentTab = it },
                hasActiveDraft = false,
                elapsedText = "00:00",
                onStartClick = {
                    scope.launch { snackbarHostState.showSnackbar("Workout logging arrives in Sprint 3") }
                },
                onResumeClick = {},
                onEndClick = {},
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (currentTab) {
                MainTab.HOME -> {
                    val today = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.ENGLISH)).uppercase()
                    Column {
                        Text(today, color = palette.labelTertiary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (prefs.userName.isNotBlank()) "Welcome, ${prefs.userName}" else "Welcome",
                            color = palette.label,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Small steps every session build lasting strength.",
                            color = palette.labelSecondary,
                            fontSize = 13.sp,
                        )
                    }
                    SprintCard(
                        title = "Foundation ready",
                        body = "Sprint 1 is live: Material 3 + Dynamic Color theme, Room DB (10 tables), $exerciseCount bundled exercises, aligned 2-frame B&W vectors, MIT MuscleMap paths, and Full-Screen Settings.",
                    )
                }
                MainTab.PLANS -> SprintCard(
                    title = "Plans (Sprint 2)",
                    body = "Zero built-in routines. Sprint 2 adds Fresh-Install Onboarding, custom rotation plans, AI Markdown import, and GymMane workout .json import.",
                )
                MainTab.STATS -> SprintCard(
                    title = "Stats & Body (Sprint 5)",
                    body = "Progress charts, expandable zoomable muscle heatmap, auto-estimated US Navy Body Fat %, BMI, Lean/Fat Mass, FFMI, WHtR, and serial Strength + Cardio History.",
                )
                MainTab.EXERCISES -> SprintCard(
                    title = "$exerciseCount Offline Exercises",
                    body = "Compressed 2-frame black & white illustrations (65 Everkinetic + 408 Workout Guide fallback) loaded lazily with EvenOdd fill rule. Full browser arrives in Sprint 4.",
                )
            }
        }
    }
}

@Composable
private fun SprintCard(title: String, body: String) {
    val palette = GymFolioThemeDefaults.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.cardSurface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, color = palette.label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(body, color = palette.labelSecondary, fontSize = 13.sp, lineHeight = 19.sp)
    }
}
