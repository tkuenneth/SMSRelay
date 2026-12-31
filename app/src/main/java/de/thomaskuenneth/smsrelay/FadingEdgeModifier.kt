package de.thomaskuenneth.smsrelay

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal val FADING_EDGE_HEIGHT = 16.dp
internal val CONTENT_SIDE_SPACING = 16.dp

@Composable
private fun topFadingEdgeHeight(): Dp = with(LocalDensity.current) {
    WindowInsets.statusBars.getTop(this).toDp()
}.coerceAtLeast(FADING_EDGE_HEIGHT)

@Composable
private fun bottomFadingEdgeHeight(reachesNavigationBar: Boolean): Dp =
    if (reachesNavigationBar) {
        with(LocalDensity.current) {
            WindowInsets.navigationBars.getBottom(this).toDp()
        }.coerceAtLeast(FADING_EDGE_HEIGHT)
    } else {
        FADING_EDGE_HEIGHT
    }

@Composable
fun Modifier.fadingEdgeForScreens(reachesNavigationBar: Boolean): Modifier {
    val top = topFadingEdgeHeight()
    val bottom = bottomFadingEdgeHeight(reachesNavigationBar)
    val (heightTop, heightBottom) = with(LocalDensity.current) {
        Pair(top.toPx(), bottom.toPx())
    }
    return fadingEdge(MaterialTheme.colorScheme.background, heightTop, heightBottom)
}

private fun Modifier.fadingEdge(
    colorSurface: Color,
    heightTop: Float,
    heightBottom: Float,
): Modifier =
    this
        .drawWithContent {
            drawContent()
            drawRect(
                brush = Brush.verticalGradient(
                    0.0F to colorSurface.copy(alpha = 1F),
                    0.5F to colorSurface.copy(alpha = 0.9F),
                    0.7F to colorSurface.copy(alpha = 0.7F),
                    1.0F to colorSurface.copy(alpha = 0F),
                    startY = 0F,
                    endY = heightTop,
                ),
                size = size.copy(width = size.width, height = heightTop),
            )
            drawRect(
                brush = Brush.verticalGradient(
                    0.0F to colorSurface.copy(alpha = 0F),
                    1.0F to colorSurface.copy(alpha = 1F),
                    startY = size.height - heightBottom,
                    endY = size.height,
                ),
                topLeft = Offset(0F, size.height - heightBottom),
                size = size.copy(width = size.width, height = heightBottom),
            )
        }
