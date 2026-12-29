package com.shafin.gymfolio.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.shafin.gymfolio.domain.ActiveWorkoutLogic
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.shafin.gymfolio.ui.theme.GymFolioMotion
import com.shafin.gymfolio.ui.theme.GymFolioThemeDefaults

enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", GymFolioIcons.Home),
    PLANS("Plans", GymFolioIcons.Plans),
    STATS("Stats", GymFolioIcons.Stats),
    EXERCISES("Exercises", GymFolioIcons.Dumbbell),
}

/**
 * 4-tab bottom navigation bar with the signature raised center control
 * sitting half-above the top bar edge:
 * - Idle: 58dp circular Start button (offset y = -29dp)
 * - Active minimized draft: 150x52dp diagonal-slash split Resume / End capsule (offset y = -26dp)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GymFolioBottomBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    startedAtMs: Long?,
    onStartClick: () -> Unit,
    onStartLongClick: () -> Unit = {},
    onResumeClick: () -> Unit,
    onEndClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasActiveDraft = startedAtMs != null
    val palette = GymFolioThemeDefaults.palette
    val centerSpacerWidth by animateDpAsState(
        targetValue = if (hasActiveDraft) 112.dp else 72.dp,
        animationSpec = GymFolioMotion.SpringSnappyDp,
        label = "centerSpacerWidth",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.barBackground)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        // Main 68dp bar row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            TabItem(MainTab.HOME, currentTab == MainTab.HOME, Modifier.weight(1f)) { onSelectTab(MainTab.HOME) }
            TabItem(MainTab.PLANS, currentTab == MainTab.PLANS, Modifier.weight(1f)) { onSelectTab(MainTab.PLANS) }
            Spacer(modifier = Modifier.width(centerSpacerWidth))
            TabItem(MainTab.STATS, currentTab == MainTab.STATS, Modifier.weight(1f)) { onSelectTab(MainTab.STATS) }
            TabItem(MainTab.EXERCISES, currentTab == MainTab.EXERCISES, Modifier.weight(1f)) { onSelectTab(MainTab.EXERCISES) }
        }

        // Center bottom label ("Start" or isolated live stopwatch timer)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp),
        ) {
            if (startedAtMs != null) {
                var nowMs by remember(startedAtMs) { mutableLongStateOf(System.currentTimeMillis()) }
                LaunchedEffect(startedAtMs) {
                    while (true) {
                        nowMs = System.currentTimeMillis()
                        delay(1000L)
                    }
                }
                val elapsedText = ActiveWorkoutLogic.formatElapsed(((nowMs - startedAtMs) / 1000L).coerceAtLeast(0L))
                Text(
                    text = elapsedText,
                    color = palette.accentInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            } else {
                Text(
                    text = "Start",
                    color = palette.accentInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
        }

        // Raised center Start circle or slash-split Resume / End capsule (half above top edge)
        if (!hasActiveDraft) {
            val discInteraction = remember { MutableInteractionSource() }
            val discPressed by discInteraction.collectIsPressedAsState()
            val discScale by animateFloatAsState(
                targetValue = if (discPressed) 0.93f else 1f,
                animationSpec = GymFolioMotion.SpringSnappyFloat,
                label = "startDiscScale",
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-29).dp)
                    .zIndex(2f)
                    .graphicsLayer {
                        scaleX = discScale
                        scaleY = discScale
                    }
                    .size(58.dp)
                    .shadow(elevation = 10.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(palette.accent)
                    .border(width = 3.5.dp, color = palette.barBackground, shape = CircleShape)
                    .combinedClickable(
                        interactionSource = discInteraction,
                        indication = null,
                        onClick = onStartClick,
                        onLongClick = onStartLongClick,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = GymFolioIcons.Play,
                    contentDescription = "Start workout",
                    tint = palette.onAccent,
                    modifier = Modifier
                        .size(26.dp)
                        .offset(x = 1.5.dp),
                )
            }
        } else {
            val capsuleShape = RoundedCornerShape(999.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-26).dp)
                    .zIndex(2f)
                    .width(150.dp)
                    .height(52.dp)
                    .shadow(elevation = 10.dp, shape = capsuleShape)
                    .clip(capsuleShape)
                    .border(width = 3.5.dp, color = palette.barBackground, shape = capsuleShape),
            ) {
                // Diagonal slash background split
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val leftPath = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w * 0.56f, 0f)
                        lineTo(w * 0.44f, h)
                        lineTo(0f, h)
                        close()
                    }
                    val rightPath = Path().apply {
                        moveTo(w * 0.56f, 0f)
                        lineTo(w, 0f)
                        lineTo(w, h)
                        lineTo(w * 0.44f, h)
                        close()
                    }
                    clipPath(leftPath) { drawRect(palette.accent) }
                    clipPath(rightPath) { drawRect(palette.surfaceHigh) }
                    drawLine(
                        color = palette.barBackground,
                        start = Offset(w * 0.56f, 0f),
                        end = Offset(w * 0.44f, h),
                        strokeWidth = 3.2.dp.toPx(),
                    )
                }

                // Touch targets
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(onClick = onResumeClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Resume",
                            color = palette.onAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.offset(x = (-2).dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(onClick = onEndClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Finish",
                            color = palette.label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.offset(x = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabItem(
    tab: MainTab,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = GymFolioThemeDefaults.palette
    val color = if (selected) palette.accentInk else palette.labelTertiary
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = color,
            modifier = Modifier.size(21.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = tab.label,
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}
