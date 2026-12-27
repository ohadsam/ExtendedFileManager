package com.efm.filemanager.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape

private const val SHIMMER_DURATION_MS = 1100
private const val SHIMMER_TRAVEL_PX = 1200f

/**
 * A single first-of-its-kind shimmer effect for this app -- every other loading state is a
 * centered [androidx.compose.material3.CircularProgressIndicator] (see `BrowseScreen`'s own
 * `LoadingState`, `StatisticsScreen`, `DashboardScreen`), which fits a whole-screen wait but reads
 * oddly repeated once per tile across a thumbnail grid. [FileThumbnail] is this effect's only user
 * today; reach for it again rather than inventing a second shimmer style if another per-item
 * loading placeholder shows up later.
 */
@Composable
fun Modifier.shimmerPlaceholder(shape: Shape = RectangleShape): Modifier {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateX by transition.animateFloat(
        initialValue = -SHIMMER_TRAVEL_PX,
        targetValue = SHIMMER_TRAVEL_PX,
        animationSpec = infiniteRepeatable(animation = tween(SHIMMER_DURATION_MS, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "shimmerTranslateX",
    )
    val baseColor = MaterialTheme.colorScheme.surfaceVariant
    val highlightColor = MaterialTheme.colorScheme.surface
    val brush =
        Brush.linearGradient(
            colors = listOf(baseColor, highlightColor, baseColor),
            start = Offset(translateX - SHIMMER_TRAVEL_PX / 2, 0f),
            end = Offset(translateX + SHIMMER_TRAVEL_PX / 2, 0f),
        )
    return background(brush, shape)
}
