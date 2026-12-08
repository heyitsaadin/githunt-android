package com.githunt.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import coil.decode.DataSource

/**
 * An image that never pops in.
 *
 * The size comes from [modifier], so the space is reserved before anything loads and the layout
 * never jumps. A plain grey placeholder fills that space while the image loads, then fades out
 * over the picture as it arrives. Images already in Coil's memory cache skip the fade and show
 * straight away.
 *
 * Kept deliberately cheap, because a feed can have many of these loading at once:
 * - the placeholder is static (no per-image infinite shimmer animation or offscreen layer),
 * - its fade runs in the draw phase only (no recomposition on every frame),
 * - the picture itself is not cross-faded by Coil on top of that fade (so don't add
 *   `crossfade(...)` to the request; this composable already fades the placeholder).
 *
 * [onFailed] is called if the image can't be loaded. The placeholder goes away either way.
 */
@Composable
fun ShimmerImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    onFailed: () -> Unit = {},
    onLoaded: (width: Float, height: Float) -> Unit = { _, _ -> },
) {
    var loaded by remember(model) { mutableStateOf(false) }
    var fromMemory by remember(model) { mutableStateOf(false) }
    var placeholderVisible by remember(model) { mutableStateOf(true) }
    val placeholderAlpha = remember(model) { Animatable(1f) }

    LaunchedEffect(loaded) {
        if (loaded) {
            if (fromMemory) {
                placeholderAlpha.snapTo(0f)
            } else {
                placeholderAlpha.animateTo(0f, tween(durationMillis = 200))
            }
            // Once it is invisible, take it out of the tree.
            placeholderVisible = false
        }
    }

    Box(modifier) {
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            contentScale = contentScale,
            onSuccess = { state ->
                fromMemory = state.result.dataSource == DataSource.MEMORY_CACHE
                loaded = true
                val size = state.painter.intrinsicSize
                if (size.isSpecified && size.width > 0f && size.height > 0f) {
                    onLoaded(size.width, size.height)
                }
            },
            onError = {
                loaded = true
                onFailed()
            },
            modifier = Modifier.matchParentSize(),
        )
        if (placeholderVisible) {
            Box(
                Modifier
                    .matchParentSize()
                    // Read in the draw phase, so the fade never recomposes anything.
                    .graphicsLayer {
                        alpha = placeholderAlpha.value
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    }
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
        }
    }
}
