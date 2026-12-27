package io.github.expressivekit.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.expressivekit.motion.LocalExpressiveMotionConfig

enum class ExpressiveEdgePosition {
    TOP,
    BOTTOM,
}

/**
 * Material 3 Expressive progressive edge dissolution overlay for top and bottom screen edges.
 *
 * Smoothly eases scrolled content into and out of sticky top app bars and floating bottom docks
 * using a non-linear 5-stop tonal gradient computed inside `drawWithCache` (zero per-frame
 * recomposition or allocations). Automatically simplifies when `isCalm` (Lite/Reduced) is active.
 */
@Composable
fun ExpressiveProgressiveEdgeBlur(
    edge: ExpressiveEdgePosition,
    modifier: Modifier = Modifier,
    height: Dp = if (edge == ExpressiveEdgePosition.TOP) 64.dp else 96.dp,
    surfaceColor: Color = MaterialTheme.colorScheme.surface,
) {
    val motion = LocalExpressiveMotionConfig.current
    val stops = if (motion.isCalm) {
        if (edge == ExpressiveEdgePosition.TOP) {
            listOf(surfaceColor.copy(alpha = 0.92f), surfaceColor.copy(alpha = 0f))
        } else {
            listOf(surfaceColor.copy(alpha = 0f), surfaceColor.copy(alpha = 0.92f))
        }
    } else {
        if (edge == ExpressiveEdgePosition.TOP) {
            listOf(
                surfaceColor.copy(alpha = 0.96f),
                surfaceColor.copy(alpha = 0.78f),
                surfaceColor.copy(alpha = 0.42f),
                surfaceColor.copy(alpha = 0.14f),
                surfaceColor.copy(alpha = 0f),
            )
        } else {
            listOf(
                surfaceColor.copy(alpha = 0f),
                surfaceColor.copy(alpha = 0.14f),
                surfaceColor.copy(alpha = 0.42f),
                surfaceColor.copy(alpha = 0.78f),
                surfaceColor.copy(alpha = 0.96f),
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .drawWithCache {
                val brush = Brush.verticalGradient(colors = stops)
                onDrawBehind {
                    drawRect(brush = brush)
                }
            },
    )
}
