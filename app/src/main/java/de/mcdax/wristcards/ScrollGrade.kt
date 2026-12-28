package de.mcdax.wristcards

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import kotlin.math.roundToInt

/** Scroll distance past the end of the answer text before the first rating appears. */
internal const val SCROLL_GRADE_THRESHOLD_DP = 16f

/** Scroll distance for each rating step (Again → Hard → Good → Easy). */
internal const val SCROLL_GRADE_STEP_DP = 56f

/**
 * Extra scroll space below the answer text for the rating steps: a short [thresholdPx] buffer followed by [count]
 * equal bands of [stepPx]. Zero when no rating buttons are enabled.
 */
internal fun scrollGradeRunway(count: Int, thresholdPx: Float, stepPx: Float): Float =
    if (count <= 0) 0f else thresholdPx + count * stepPx

/**
 * Index of the active rating button for the current [scrollValue] within a scrollable range of `0..maxValue`,
 * or null while the user is above the rating zone (still reading the card or within the threshold).
 */
internal fun scrollGradeIndex(
    scrollValue: Int,
    maxValue: Int,
    count: Int,
    stepPx: Float,
): Int? {
    if (count <= 0 || stepPx <= 0f || maxValue <= 0) return null
    val zoneStart = maxValue - count * stepPx
    if (scrollValue < zoneStart) return null
    return ((scrollValue - zoneStart) / stepPx).toInt().coerceIn(0, count - 1)
}

/**
 * Scroll offset to snap to once scrolling stops inside the rating zone, centered on the active step.
 * Returns null if the user is above the rating zone or there are no steps.
 */
internal fun scrollGradeSnapTarget(
    scrollValue: Int,
    maxValue: Int,
    count: Int,
    stepPx: Float,
): Int? {
    val index = scrollGradeIndex(scrollValue, maxValue, count, stepPx) ?: return null
    val zoneStart = maxValue - count * stepPx
    return (zoneStart + (index + 0.5f) * stepPx).roundToInt().coerceIn(0, maxValue)
}

/**
 * Visual vertical offset (in px, >= 0) to apply to the card content while scrolling in the rating zone.
 * Keeps the card frozen at `zoneStart` so only the EdgeButton changes as the user scrolls through the grades.
 */
internal fun scrollGradeFreezeOffset(
    scrollValue: Int,
    maxValue: Int,
    count: Int,
    stepPx: Float,
): Float {
    if (count <= 0 || stepPx <= 0f || maxValue <= 0) return 0f
    val zoneStart = maxValue - count * stepPx
    return (scrollValue - zoneStart).coerceAtLeast(0f)
}

/** Fallback symbols when both button labels and intervals are turned off. */
private val SCROLL_GRADE_SYMBOLS = listOf("✕", "–", "✓", "★")

/** Discrete size tier for the scroll-driven EdgeButton derived from [AppSettings.gradeBarHeight]. */
internal enum class ScrollGradeSize { EXTRA_SMALL, SMALL, MEDIUM, LARGE }

/** Maps the bar height setting (in dp) to a Wear Material 3 EdgeButton size tier. */
internal fun scrollGradeSize(heightDp: Int): ScrollGradeSize = when {
    heightDp < 30 -> ScrollGradeSize.EXTRA_SMALL
    heightDp < 37 -> ScrollGradeSize.SMALL
    heightDp < 43 -> ScrollGradeSize.MEDIUM
    else -> ScrollGradeSize.LARGE
}

/**
 * Single rating button that slides up from the bottom edge once the user scrolls past the answer text.
 * Switching grades updates both the solid fill colour and the text immediately (no fade).
 */
@Composable
internal fun ScrollGradeButton(
    grade: Grade?,
    interval: String,
    showLabels: Boolean,
    showIntervals: Boolean,
    enabled: Boolean,
    onRate: (Grade) -> Unit,
    modifier: Modifier = Modifier,
    heightDp: Int = 35,
) {
    // Keep the last shown grade so the exit animation slides out cleanly with its colour and label.
    val lastGrade = remember { mutableStateOf(grade) }
    if (grade != null) lastGrade.value = grade

    AnimatedVisibility(
        visible = grade != null,
        enter = slideInVertically { it },
        exit = slideOutVertically { it },
        modifier = modifier,
    ) {
        val shown = lastGrade.value ?: return@AnimatedVisibility
        val c = LocalAnkiColors.current
        val fill = when (shown) {
            Grade.AGAIN -> c.again
            Grade.HARD -> c.hard
            Grade.GOOD -> c.good
            Grade.EASY -> c.easy
        }
        val colors = ButtonDefaults.buttonColors(
            containerColor = fill,
            contentColor = Color.Black,
            disabledContainerColor = fill.copy(alpha = 0.4f),
            disabledContentColor = Color.Black.copy(alpha = 0.6f),
        )
        val label = stringResource(shown.label)
        val round = LocalConfiguration.current.isScreenRound
        val content: @Composable () -> Unit = {
            ScrollGradeLabel(shown, label, interval, showLabels, showIntervals)
        }
        if (round) {
            val edgeSize = when (scrollGradeSize(heightDp)) {
                ScrollGradeSize.EXTRA_SMALL -> EdgeButtonSize.ExtraSmall
                ScrollGradeSize.SMALL -> EdgeButtonSize.Small
                ScrollGradeSize.MEDIUM -> EdgeButtonSize.Medium
                ScrollGradeSize.LARGE -> EdgeButtonSize.Large
            }
            EdgeButton(
                onClick = { onRate(shown) },
                enabled = enabled,
                buttonSize = edgeSize,
                colors = colors,
            ) {
                content()
            }
        } else {
            Button(
                onClick = { onRate(shown) },
                enabled = enabled,
                colors = colors,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
                modifier = Modifier
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .heightIn(min = heightDp.dp),
            ) {
                Box(Modifier.widthIn(min = 60.dp), contentAlignment = Alignment.Center) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun ScrollGradeLabel(
    grade: Grade,
    name: String,
    interval: String,
    showLabels: Boolean,
    showIntervals: Boolean,
) {
    val style = MaterialTheme.typography.labelSmall.copy(
        color = Color.Black,
        letterSpacing = 0.sp,
        textAlign = TextAlign.Center,
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        when {
            showLabels && showIntervals && interval.isNotEmpty() -> {
                Text(
                    name,
                    style = style.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 14.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    interval,
                    style = style.copy(color = Color.Black.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.Normal, lineHeight = 12.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            showLabels -> Text(
                name,
                style = style.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            showIntervals && interval.isNotEmpty() -> Text(
                interval,
                style = style.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            else -> Text(
                SCROLL_GRADE_SYMBOLS[grade.ordinal],
                style = style.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
}
