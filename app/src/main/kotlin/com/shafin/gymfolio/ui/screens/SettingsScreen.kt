package com.shafin.gymfolio.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shafin.gymfolio.data.prefs.AccentPreset
import com.shafin.gymfolio.data.prefs.AppPreferences
import com.shafin.gymfolio.data.prefs.ArtTheme
import com.shafin.gymfolio.data.prefs.BodyFigure
import com.shafin.gymfolio.data.prefs.HeatmapPalette
import com.shafin.gymfolio.data.prefs.HeightUnit
import com.shafin.gymfolio.data.prefs.SetBoxSize
import com.shafin.gymfolio.data.prefs.ThemeMode
import com.shafin.gymfolio.ui.components.GymFolioIcons
import com.shafin.gymfolio.ui.components.GymFolioLogo
import com.shafin.gymfolio.ui.theme.GymFolioThemeDefaults

@Composable
fun SettingsScreen(
    prefs: AppPreferences,
    onBack: () -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onAmoledDark: (Boolean) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
    onAccentPreset: (AccentPreset) -> Unit,
    onArtTheme: (ArtTheme) -> Unit,
    onHeightUnit: (HeightUnit) -> Unit,
    onBodyFigure: (BodyFigure) -> Unit,
    onHeatmapPalette: (HeatmapPalette) -> Unit,
    onRestTimerEnabled: (Boolean) -> Unit,
    onRestDefaultSec: (Int) -> Unit,
    onSetBoxSize: (SetBoxSize) -> Unit = {},
    onExportAiMarkdown: () -> Unit = {},
    onBackupJson: () -> Unit = {},
    onRestoreJson: () -> Unit = {},
    onUserNameChange: (String) -> Unit = {},
    onExportPlaceholder: (String) -> Unit = {},
) {
    val palette = GymFolioThemeDefaults.palette
    var draftName by remember(prefs.userName) { mutableStateOf(prefs.userName) }
    val nameDirty = draftName.trim() != prefs.userName
    val themeSubtitle = when (prefs.themeMode) {
        ThemeMode.SYSTEM -> "Follows device (${if (palette.isDark) "Dark" else "Light"})"
        ThemeMode.LIGHT -> "Clean light"
        ThemeMode.DARK -> if (prefs.amoledDark) "Pure black (AMOLED)" else "Material 3 tonal dark"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        // Material 3 Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.barBackground)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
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
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(6.dp))
            Column {
                Text("Settings", color = palette.label, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text("Appearance, workout, data & about", color = palette.labelSecondary, fontSize = 12.sp)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Profile
            SettingsSection("Profile") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Display name", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (draftName.isEmpty()) {
                                Text("Stranger", color = palette.labelTertiary, fontSize = 13.sp)
                            }
                            BasicTextField(
                                value = draftName,
                                onValueChange = { draftName = it.take(32) },
                                singleLine = true,
                                cursorBrush = SolidColor(palette.accent),
                                textStyle = TextStyle(color = palette.labelSecondary, fontSize = 13.sp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (nameDirty) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.accent)
                                .clickable { onUserNameChange(draftName.trim()) }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        ) {
                            Text("Save", color = palette.onAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Appearance
            SettingsSection("Appearance") {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column {
                        Text("Theme", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(themeSubtitle, color = palette.labelSecondary, fontSize = 12.sp)
                    }
                    SegmentedRow(
                        items = listOf(
                            ThemeMode.SYSTEM to "System",
                            ThemeMode.LIGHT to "Light",
                            ThemeMode.DARK to "Dark",
                        ),
                        selected = prefs.themeMode,
                        onSelect = onThemeMode,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (palette.isDark) {
                    SectionDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Pure black (AMOLED)", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Switch(
                            checked = prefs.amoledDark,
                            onCheckedChange = onAmoledDark,
                            colors = gymSwitchColors(),
                        )
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SectionDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dynamic color", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("Use colors from your wallpaper", color = palette.labelSecondary, fontSize = 12.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = prefs.dynamicColor,
                            onCheckedChange = onDynamicColor,
                            colors = gymSwitchColors(),
                        )
                    }
                }

                SectionDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .alpha(if (prefs.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.55f else 1f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Accent color", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (prefs.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "Using wallpaper colors"
                            else prefs.accentPreset.label,
                            color = palette.labelSecondary,
                            fontSize = 12.sp,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AccentPreset.entries.forEach { preset ->
                            val selected = (!prefs.dynamicColor || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) && prefs.accentPreset == preset
                            val swatchColor = Color(if (palette.isDark) preset.darkHex else preset.lightHex)
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (selected) 2.dp else 0.dp,
                                        color = if (selected) palette.label else Color.Transparent,
                                        shape = CircleShape,
                                    )
                                    .clickable { onAccentPreset(preset) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = GymFolioIcons.Check,
                                        contentDescription = preset.label,
                                        tint = if (preset == AccentPreset.LIME || preset == AccentPreset.GREEN || preset == AccentPreset.ORANGE) Color.Black else Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                SectionDivider()
                ToggleRow(
                    title = "Exercise illustrations",
                    subtitle = when (prefs.artTheme) {
                        ArtTheme.AUTO -> "Follows theme (${if (palette.isDark) "Dark" else "Light"})"
                        ArtTheme.DARK -> "Always Dark (custom)"
                        ArtTheme.LIGHT -> "Always Light (custom)"
                    },
                    items = listOf(ArtTheme.AUTO to "Auto", ArtTheme.DARK to "Dark", ArtTheme.LIGHT to "Light"),
                    selected = prefs.artTheme,
                    onSelect = onArtTheme,
                )

                SectionDivider()
                ToggleRow(
                    title = "Body figure",
                    subtitle = "Muscle heatmaps & body guide",
                    items = listOf(BodyFigure.MALE to "Male", BodyFigure.FEMALE to "Female"),
                    selected = prefs.bodyFigure,
                    onSelect = onBodyFigure,
                )

                SectionDivider()
                ToggleRow(
                    title = "Heatmap palette",
                    subtitle = "Intensity colors on body map",
                    items = listOf(HeatmapPalette.RED_HEAT to "Red heat", HeatmapPalette.ACCENT to "Accent"),
                    selected = prefs.heatmapPalette,
                    onSelect = onHeatmapPalette,
                )
            }

            // Workout
            SettingsSection("Workout") {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column {
                        Text("Set box size", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Input row height during active workouts", color = palette.labelSecondary, fontSize = 12.sp)
                    }
                    SegmentedRow(
                        items = listOf(
                            SetBoxSize.SLIM to "Slim",
                            SetBoxSize.MEDIUM to "Medium",
                            SetBoxSize.TALL to "Tall",
                        ),
                        selected = prefs.setBoxSize,
                        onSelect = onSetBoxSize,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                SectionDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto rest timer", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Start countdown after marking a set done", color = palette.labelSecondary, fontSize = 12.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = prefs.restTimerEnabled,
                        onCheckedChange = onRestTimerEnabled,
                        colors = gymSwitchColors(),
                    )
                }
                if (prefs.restTimerEnabled) {
                    SectionDivider()
                    ToggleRow(
                        title = "Rest duration",
                        subtitle = null,
                        items = listOf(60 to "60s", 90 to "90s", 120 to "120s"),
                        selected = prefs.restDefaultSec,
                        onSelect = onRestDefaultSec,
                    )
                }
            }

            // Data & backup
            SettingsSection("Data & backup") {
                ActionRow("Export for AI (.md)", "Full training overview, logs & PRs", accentChevron = true, onClick = onExportAiMarkdown)
                SectionDivider()
                ActionRow("Back up data (.json)", "Save routines, workouts & body logs locally", onClick = onBackupJson)
                SectionDivider()
                ActionRow("Restore from backup (.json)", "Import a previously saved backup file", onClick = onRestoreJson)
                SectionDivider()
                ToggleRow(
                    title = "Height unit",
                    subtitle = if (prefs.heightUnit == HeightUnit.FT) "Feet & inches (ft / in)" else "Centimeters (cm)",
                    items = listOf(HeightUnit.CM to "cm", HeightUnit.FT to "ft"),
                    selected = prefs.heightUnit,
                    onSelect = onHeightUnit,
                )
                SectionDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Weight & body", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Metric (kg · cm)", color = palette.labelSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }

            // About
            SettingsSection("About") {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GymFolioLogo(
                            bodyColor = palette.label,
                            accentColor = palette.accent,
                            modifier = Modifier.size(24.dp),
                        )
                        Text("GymFolio", color = palette.label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = "Hi, I'm Shafin — I made GymFolio as a simple, quiet companion for my own training. It's a modest, offline-first space to log workouts, track progress, and keep your data in your own hands.",
                        color = palette.labelSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                }
                SectionDivider()
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("Open-source licenses", color = palette.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("GymFolio source code (GPL-3.0-or-later) · Copyright © 2026 Shafin", color = palette.labelSecondary, fontSize = 12.sp)
                    Text("Body map (MIT) · MuscleMap by Melih Colpan via openGym", color = palette.labelSecondary, fontSize = 12.sp)
                    Text("Exercise illustrations (CC BY-SA 4.0) · 473 aligned 2-frame vectors from Everkinetic & Workout Guide (Bryl Lim)", color = palette.labelSecondary, fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    val palette = GymFolioThemeDefaults.palette
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            color = palette.accentInk,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(palette.cardSurface),
            content = content,
        )
    }
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(color = GymFolioThemeDefaults.palette.hairline, thickness = 0.5.dp)
}

@Composable
private fun <T> ToggleRow(
    title: String,
    subtitle: String?,
    items: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) {
                Text(subtitle, color = palette.labelSecondary, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        SegmentedRow(items = items, selected = selected, onSelect = onSelect)
    }
}

@Composable
private fun <T> SegmentedRow(
    items: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = GymFolioThemeDefaults.palette
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surfaceHigh)
            .padding(3.dp),
    ) {
        items.forEach { (value, label) ->
            val active = value == selected
            Box(
                modifier = Modifier
                    .then(if (modifier == Modifier) Modifier else Modifier.weight(1f))
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (active) palette.surfaceHighest else Color.Transparent)
                    .clickable { onSelect(value) }
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (active) palette.label else palette.labelSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ActionRow(
    title: String,
    subtitle: String,
    accentChevron: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = palette.labelSecondary, fontSize = 12.sp)
        }
        Icon(
            imageVector = GymFolioIcons.ChevronRight,
            contentDescription = null,
            tint = if (accentChevron) palette.accentInk else palette.labelTertiary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun gymSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = GymFolioThemeDefaults.palette.onAccent,
    checkedTrackColor = GymFolioThemeDefaults.palette.accent,
    checkedBorderColor = GymFolioThemeDefaults.palette.accent,
    uncheckedThumbColor = GymFolioThemeDefaults.palette.labelSecondary,
    uncheckedTrackColor = GymFolioThemeDefaults.palette.surfaceHighest,
    uncheckedBorderColor = GymFolioThemeDefaults.palette.labelTertiary,
)
