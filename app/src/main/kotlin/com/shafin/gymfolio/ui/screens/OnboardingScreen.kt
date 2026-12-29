package com.shafin.gymfolio.ui.screens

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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shafin.gymfolio.data.prefs.AppPreferences
import com.shafin.gymfolio.data.prefs.BodyFigure
import com.shafin.gymfolio.data.prefs.HeightUnit
import com.shafin.gymfolio.domain.HeightFormatter
import com.shafin.gymfolio.ui.components.GymFolioLogo
import com.shafin.gymfolio.ui.theme.GymFolioThemeDefaults

/**
 * Minimalist fresh-install onboarding (GM-201).
 * Collects optional profile basics without creating any built-in routines.
 */
@Composable
fun OnboardingScreen(
    prefs: AppPreferences,
    onBodyFigureChange: (BodyFigure) -> Unit,
    onFinish: (name: String, age: Int?, weightKg: Double?, heightCm: Double?) -> Unit,
    onSkip: () -> Unit,
    onRestoreBackupPlaceholder: () -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    var name by remember { mutableStateOf(prefs.userName) }
    var ageText by remember { mutableStateOf(prefs.userAge?.toString().orEmpty()) }
    var weightText by remember { mutableStateOf("") }
    var heightCmText by remember { mutableStateOf("") }
    var heightFtText by remember { mutableStateOf("") }
    var heightInText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(24.dp))
        GymFolioLogo(
            bodyColor = palette.label,
            accentColor = palette.accent,
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Welcome to GymFolio",
            color = palette.label,
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Offline, quiet, and built around your own routines.\nEverything below is optional.",
            color = palette.labelSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(28.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(palette.cardSurface),
        ) {
            InputRow(
                label = "Name",
                value = name,
                placeholder = "Optional",
                keyboardType = KeyboardType.Text,
                suffix = null,
                onValueChange = { name = it },
            )
            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
            InputRow(
                label = "Age",
                value = ageText,
                placeholder = "24",
                keyboardType = KeyboardType.Number,
                suffix = "yrs",
                onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
            )
            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
            InputRow(
                label = "Weight",
                value = weightText,
                placeholder = "75.0",
                keyboardType = KeyboardType.Decimal,
                suffix = "kg",
                onValueChange = { weightText = it },
            )
            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
            if (prefs.heightUnit == HeightUnit.FT) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Height", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        InlineNumericField(heightFtText, "5", Modifier.width(38.dp)) { heightFtText = it.filter(Char::isDigit).take(2) }
                        Text("ft", color = palette.labelTertiary, fontSize = 12.sp)
                        InlineNumericField(heightInText, "10", Modifier.width(42.dp)) { heightInText = it.take(4) }
                        Text("in", color = palette.labelTertiary, fontSize = 12.sp)
                    }
                }
            } else {
                InputRow(
                    label = "Height",
                    value = heightCmText,
                    placeholder = "178",
                    keyboardType = KeyboardType.Decimal,
                    suffix = "cm",
                    onValueChange = { heightCmText = it },
                )
            }
            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Body figure", color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surfaceHigh)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    listOf(BodyFigure.MALE to "Male", BodyFigure.FEMALE to "Female").forEach { (fig, lbl) ->
                        val selected = prefs.bodyFigure == fig
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) palette.cardSurface else androidx.compose.ui.graphics.Color.Transparent)
                                .clickable { onBodyFigureChange(fig) }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = lbl,
                                color = if (selected) palette.label else palette.labelSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(palette.accent)
                .clickable {
                    val age = ageText.toIntOrNull()?.takeIf { it > 0 }
                    val wt = weightText.trim().toDoubleOrNull()?.takeIf { it > 0 }
                    val htCm = if (prefs.heightUnit == HeightUnit.FT) {
                        val ft = heightFtText.toIntOrNull()
                        val inches = heightInText.toDoubleOrNull()
                        if (ft != null || inches != null) {
                            HeightFormatter.ftInToCm(ft ?: 0, inches ?: 0.0)
                        } else null
                    } else {
                        heightCmText.trim().toDoubleOrNull()?.takeIf { it > 0 }
                    }
                    onFinish(name.trim(), age, wt, htCm)
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Get started",
                color = palette.onAccent,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.surfaceHigh)
                    .clickable(onClick = onRestoreBackupPlaceholder),
                contentAlignment = Alignment.Center,
            ) {
                Text("Restore backup", color = palette.label, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onSkip),
                contentAlignment = Alignment.Center,
            ) {
                Text("Skip for now", color = palette.labelSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun InputRow(
    label: String,
    value: String,
    placeholder: String,
    keyboardType: KeyboardType,
    suffix: String?,
    onValueChange: (String) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = palette.label, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier.width(if (suffix == null) 180.dp else 90.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = palette.labelTertiary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.End,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    cursorBrush = SolidColor(palette.accent),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    textStyle = TextStyle(
                        color = palette.label,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.End,
                        fontFeatureSettings = if (suffix != null) "tnum" else null,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (suffix != null) {
                Text(suffix, color = palette.labelTertiary, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun InlineNumericField(
    value: String,
    placeholder: String,
    modifier: Modifier,
    onValueChange: (String) -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    Box(modifier = modifier, contentAlignment = Alignment.CenterEnd) {
        if (value.isEmpty()) {
            Text(placeholder, color = palette.labelTertiary, fontSize = 14.sp)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            cursorBrush = SolidColor(palette.accent),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = TextStyle(
                color = palette.label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.End,
                fontFeatureSettings = "tnum",
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
