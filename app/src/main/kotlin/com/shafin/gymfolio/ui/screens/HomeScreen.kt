package com.shafin.gymfolio.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shafin.gymfolio.data.RoutineWithDays
import com.shafin.gymfolio.data.WorkoutDayWithExercises
import com.shafin.gymfolio.data.assets.BodyFigurePaths
import com.shafin.gymfolio.data.db.BodyMeasurementEntity
import com.shafin.gymfolio.data.db.HistoryLogEntity
import com.shafin.gymfolio.data.prefs.AppPreferences
import com.shafin.gymfolio.data.prefs.BodyFigure
import com.shafin.gymfolio.domain.BodyMetricsCalculator
import com.shafin.gymfolio.domain.CompletedWorkoutSummary
import com.shafin.gymfolio.domain.MuscleSlugBreakdown
import com.shafin.gymfolio.domain.RotationQueue
import com.shafin.gymfolio.ui.components.GymFolioIcons
import com.shafin.gymfolio.ui.components.MuscleMapView
import com.shafin.gymfolio.ui.theme.GymFolioThemeDefaults
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Calm 4-band Google Material 3 Home Screen (GM-205):
 * 1) Editorial greeting ("Welcome stranger" when unnamed)
 * 2) Floating open 21-day scrollable strip directly on canvas
 * 3) Single Hero "Up Next" card (no duplicate Start button)
 * 4) Balanced 2-tile Glance row ("This week" + "Body")
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    prefs: AppPreferences,
    routines: List<RoutineWithDays>,
    history: List<HistoryLogEntity>,
    bodyLogs: List<BodyMeasurementEntity>,
    exerciseNames: Map<String, String>,
    bodyPaths: BodyFigurePaths? = null,
    weeklyBreakdown: Map<String, MuscleSlugBreakdown> = emptyMap(),
    isRedHeat: Boolean = true,
    celebration: CompletedWorkoutSummary? = null,
    onDismissCelebration: () -> Unit = {},
    onOpenNewRoutine: () -> Unit,
    onOpenPlans: () -> Unit,
    onPreviewDay: (WorkoutDayWithExercises) -> Unit,
    onOpenStatsMuscles: () -> Unit,
    onOpenStatsBody: () -> Unit,
    onQuickBodyLog: () -> Unit,
    onOpenQuickLog: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = GymFolioThemeDefaults.palette
    val today = remember { LocalDate.now() }
    val dayOffsets = remember { (-10..10).toList() }
    val dayListState = rememberLazyListState(initialFirstVisibleItemIndex = 7)

    val defaultRoutine = routines.firstOrNull { it.routine.isDefault }
    val nextInfo = remember(defaultRoutine) {
        if (defaultRoutine == null) {
            RotationQueue.computeNextDay(emptyList<WorkoutDayWithExercises>(), null) { it.day.id }
        } else {
            RotationQueue.computeNextDay(
                defaultRoutine.days,
                defaultRoutine.routine.lastCompletedDayId,
            ) { it.day.id }
        }
    }

    val historyByDate = remember(history) { history.groupBy { it.dateIso } }
    val weekStartIso = remember(today) { today.minusDays(6).toString() }
    val weekSessions = remember(history, weekStartIso) {
        history.count { it.dateIso >= weekStartIso && it.kind != "activity" }
    }

    val greeting = if (prefs.userName.isNotBlank()) "Welcome, ${prefs.userName}" else "Welcome stranger"
    val isCompletelyEmpty = routines.isEmpty() && history.isEmpty() && bodyLogs.isEmpty()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(top = 6.dp, bottom = 44.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Band 1: Airy editorial greeting + clean "+ Quick Log" pill
        item(key = "greeting") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting,
                        color = palette.label,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.5).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Small steps build lasting strength.",
                        color = palette.labelSecondary,
                        fontSize = 13.sp,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accentSoft)
                        .border(1.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                        .clickable(onClick = onOpenQuickLog)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = GymFolioIcons.Plus,
                        contentDescription = null,
                        tint = palette.accentInk,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Quick Log",
                        color = palette.accentInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        if (celebration != null) {
            item(key = "celebration") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(palette.cardSurface)
                        .border(1.2.dp, palette.accent, RoundedCornerShape(24.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(GymFolioIcons.Check, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(18.dp))
                            }
                            Column {
                                Text("Great work — ${celebration.dayName} complete!", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("Logged to History for today", color = palette.labelSecondary, fontSize = 11.sp)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceHigh)
                                .clickable(onClick = onDismissCelebration),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(GymFolioIcons.Close, contentDescription = "Dismiss", tint = palette.labelSecondary, modifier = Modifier.size(14.dp))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "Time" to celebration.durationText,
                            "Sets" to celebration.totalSets.toString(),
                            "Volume" to "${fmt1(celebration.volumeKg)} kg",
                        ).forEach { (lbl, value) ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surfaceHigh)
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(lbl, color = palette.labelSecondary, fontSize = 11.sp)
                                Text(value, color = palette.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, style = TextStyle(fontFeatureSettings = "tnum"))
                            }
                        }
                    }
                    celebration.prs.forEach { pr ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.goldInk.copy(alpha = 0.14f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text("★ New PR · $pr", color = palette.goldInk, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }

        if (isCompletelyEmpty) {
            item(key = "empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(palette.cardSurface)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = GymFolioIcons.Dumbbell,
                            contentDescription = null,
                            tint = palette.accentInk,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Text(
                        text = "Start your first cycle",
                        color = palette.label,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "GymFolio ships clean with no built-in routines. Create a plan, import one from AI, or log a quick measurement.",
                        color = palette.labelSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.accent)
                            .clickable(onClick = onOpenNewRoutine),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Create or import routine",
                            color = palette.onAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.surfaceHigh)
                            .clickable(onClick = onQuickBodyLog),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Log starting measurements",
                            color = palette.label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
            return@LazyColumn
        }

        // Band 2: Floating open 21-day strip directly on canvas
        item(key = "day_strip") {
            LazyRow(
                state = dayListState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(dayOffsets, key = { it }) { offset ->
                    val date = today.plusDays(offset.toLong())
                    val iso = date.toString()
                    val isToday = offset == 0
                    val isFuture = offset > 0
                    val logs = historyByDate[iso].orEmpty()
                    val primaryLog = logs.firstOrNull { it.kind != "activity" } ?: logs.firstOrNull()
                    val weekday = date.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, Locale.ENGLISH)

                    Column(
                        modifier = Modifier
                            .width(52.dp)
                            .alpha(if (isFuture) 0.42f else 1f)
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = weekday,
                            color = if (isToday) palette.accentInk else palette.labelTertiary,
                            fontSize = 11.sp,
                            fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                        )
                        val circleModifier = when {
                            isToday && primaryLog != null -> Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                            isToday -> Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(palette.accentSoft)
                                .border(1.5.dp, palette.accent, CircleShape)
                            primaryLog != null -> Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(palette.cardSurface)
                            else -> Modifier.size(36.dp)
                        }
                        Box(modifier = circleModifier, contentAlignment = Alignment.Center) {
                            Text(
                                text = date.dayOfMonth.toString(),
                                color = when {
                                    isToday && primaryLog != null -> palette.onAccent
                                    isToday -> palette.accentInk
                                    primaryLog != null -> palette.label
                                    isFuture -> palette.labelTertiary
                                    else -> palette.labelSecondary
                                },
                                fontSize = 14.sp,
                                fontWeight = if (isToday || primaryLog != null) FontWeight.SemiBold else FontWeight.Normal,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                        Column(
                            modifier = Modifier.height(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            if (primaryLog != null) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(if (primaryLog.kind == "activity") palette.cyan else palette.accent),
                                )
                                Text(
                                    text = shortLabel(primaryLog.title),
                                    color = palette.labelSecondary,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            } else if (isToday) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Band 3: Single Hero "Up Next" card (tap to inspect; raised center Start disc is the sole primary CTA)
        item(key = "up_next") {
            val nextDay = nextInfo.day
            if (nextDay != null && defaultRoutine != null) {
                val previewNames = nextDay.exercises.take(3).map { ex ->
                    (exerciseNames[ex.entity.exerciseId] ?: ex.entity.exerciseId)
                        .replace(Regex("^(Barbell|Dumbbell|Cable|Machine|Lever)\\s+", RegexOption.IGNORE_CASE), "")
                }
                val overflow = (nextDay.exercises.size - 3).coerceAtLeast(0)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(palette.cardSurface)
                        .clickable { onPreviewDay(nextDay) }
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.accentSoft)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "UP NEXT · ${nextInfo.index + 1} OF ${defaultRoutine.days.size}",
                                color = palette.accentInk,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.4.sp,
                            )
                        }
                        Text(
                            text = defaultRoutine.routine.name,
                            color = palette.labelTertiary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = nextDay.day.name,
                                color = palette.label,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${nextDay.exercises.size} exercises · ${nextDay.totalSets} sets",
                                color = palette.labelSecondary,
                                fontSize = 12.sp,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = GymFolioIcons.ChevronRight,
                                contentDescription = "Open workout",
                                tint = palette.labelSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    if (previewNames.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            previewNames.forEach { chipName ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(palette.surfaceHigh)
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = chipName,
                                        color = palette.labelSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (overflow > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(palette.surfaceHigh)
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = "+$overflow",
                                        color = palette.labelTertiary,
                                        fontSize = 11.sp,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(palette.cardSurface)
                        .clickable { if (routines.isNotEmpty()) onOpenPlans() else onOpenNewRoutine() }
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "No default plan active",
                            color = palette.label,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (routines.isNotEmpty()) "Open Plans to pick a default routine." else "Create a plan or import one from AI.",
                            color = palette.labelSecondary,
                            fontSize = 12.sp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = GymFolioIcons.ChevronRight,
                            contentDescription = null,
                            tint = palette.accentInk,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Band 4: Balanced 2-tile Glance row ("This week" + "Body")
        item(key = "glance_row") {
            val latestB = bodyLogs.lastOrNull()
            val firstB = bodyLogs.firstOrNull()
            val comp = remember(latestB, prefs.bodyFigure) {
                if (latestB == null) null else {
                    BodyMetricsCalculator.calculate(
                        weightKg = latestB.weightKg,
                        heightCm = latestB.heightCm,
                        neckCm = latestB.neckCm,
                        waistCm = latestB.waistCm,
                        hipsCm = latestB.hipsCm,
                        isFemale = prefs.bodyFigure == BodyFigure.FEMALE,
                    )
                }
            }
            val weightDelta = if (latestB?.weightKg != null && firstB?.weightKg != null) {
                ((latestB.weightKg - firstB.weightKg) * 10.0).roundToInt() / 10.0
            } else null

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // This week tile
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(palette.cardSurface)
                        .clickable(onClick = onOpenStatsMuscles)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("This week", color = palette.labelSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = weekSessions.toString(),
                            color = palette.label,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                        Text(
                            text = if (weekSessions == 1) "session" else "sessions",
                            color = palette.labelSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    Text(
                        text = if (weekSessions > 0) "Tap to inspect muscles" else "Ready when you are",
                        color = palette.labelTertiary,
                        fontSize = 11.sp,
                    )
                    if (bodyPaths != null) {
                        MuscleMapView(
                            bodyPaths = bodyPaths,
                            breakdown = weeklyBreakdown,
                            isRedHeat = isRedHeat,
                            mini = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(62.dp),
                        )
                    }
                }

                // Body tile
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(palette.cardSurface)
                        .clickable(onClick = onOpenStatsBody)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Body", color = palette.labelSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceHigh)
                                .clickable(onClick = onQuickBodyLog),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = GymFolioIcons.Plus,
                                contentDescription = "Log measurements",
                                tint = palette.accentInk,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = latestB?.weightKg?.let { fmt1(it) } ?: "—",
                            color = palette.label,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                        Text(
                            text = "kg",
                            color = palette.labelSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    Text(
                        text = when {
                            weightDelta != null && weightDelta != 0.0 -> "${if (weightDelta > 0) "+" else ""}${fmt1(weightDelta)} kg"
                            latestB?.weightKg != null -> "Baseline logged"
                            else -> "Tap + to log"
                        },
                        color = palette.accentInk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    Text(
                        text = if (comp != null && (comp.estimatedBodyFatPct != null || comp.bmi != null)) {
                            val bf = comp.estimatedBodyFatPct?.let { "${fmt1(it)}% BF" } ?: "—"
                            val bmi = comp.bmi?.let { fmt1(it) } ?: "—"
                            "Est. $bf · BMI $bmi"
                        } else {
                            "Auto BF% & BMI"
                        },
                        color = palette.labelSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun shortLabel(title: String): String {
    val clean = title.trim()
    return when {
        clean.contains("upper", ignoreCase = true) -> "Upper"
        clean.contains("lower", ignoreCase = true) -> "Lower"
        clean.contains("treadmill", ignoreCase = true) -> "Run"
        clean.length <= 6 -> clean
        else -> clean.substringBefore(' ').take(6)
    }
}

private fun fmt1(v: Double): String {
    val r = (v * 10.0).roundToInt() / 10.0
    return if (r % 1.0 == 0.0) r.toInt().toString() else r.toString()
}
