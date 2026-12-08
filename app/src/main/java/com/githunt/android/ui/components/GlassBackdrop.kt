package com.githunt.android.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * A live copy of the page content, kept in a graphics layer, that a glass bar can draw blurred
 * behind itself. The page draws into [layer] as well as onto the screen ([glassSource]); the bar
 * then draws that layer again, offset to where the bar sits, with a blur effect on it.
 *
 * [sourceCoords] is where the captured content sits on screen, so the bar can work out which part
 * of it is underneath.
 */
@Stable
class GlassBackdrop internal constructor(val layer: GraphicsLayer) {
    var sourceCoords: LayoutCoordinates? = null
}

@Composable
fun rememberGlassBackdrop(): GlassBackdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { GlassBackdrop(layer) }
}

/** Put this on the content that should show through the glass. It still draws as normal. */
fun Modifier.glassSource(backdrop: GlassBackdrop): Modifier = this
    .onGloballyPositioned { backdrop.sourceCoords = it }
    .drawWithContent {
        backdrop.layer.record(
            this,
            layoutDirection,
            IntSize(size.width.roundToInt(), size.height.roundToInt()),
        ) {
            this@drawWithContent.drawContent()
        }
        drawLayer(backdrop.layer)
    }

/** The page content captured for the glass bar. Null when there is nothing to blur. */
val LocalGlassBackdrop = compositionLocalOf<GlassBackdrop?> { null }
