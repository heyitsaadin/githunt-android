package com.githunt.android.ui.ios

import android.graphics.Shader
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.neoruaa.glasmio.core.*
import io.github.neoruaa.glasmio.glass.*
import io.github.neoruaa.glasmio.scaffold.*
import io.github.neoruaa.glasmio.ui.*

/** A Glasmio page with the collapsing large title and pull to refresh. Rows pad themselves. */
@Composable
internal fun IosLargeTitlePage(
    title: String,
    listState: LazyListState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    bottomInset: Dp,
    actions: @Composable RowScope.() -> Unit,
    content: LazyListScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val collapse = rememberGlasmioHeaderCollapseState(listState)
    val scrollEdge = rememberGlasmioHeaderScrollEdgeState(listState)

    GlasmioPinnedPage(
        title = title,
        scrollBarState = listState,
        bottomPadding = bottomInset,
        backgroundColor = scheme.background,
        collapseProgressProvider = { collapse.value },
        topBarBlurProgressProvider = { scrollEdge.value },
        actions = actions,
    ) { padding ->
        GlasmioPullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
            indicatorPadding = PaddingValues(top = padding.calculateTopPadding()),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "ios-large-title") {
                    Text(
                        text = title,
                        style = IosTypography.largeTitle,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onBackground,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                val progress = collapse.value.coerceIn(0f, 1f)
                                alpha = 1f - progress
                                scaleX = 1f - 0.04f * progress
                                scaleY = scaleX
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                val blurPx = 6.dp.toPx() * progress
                                clip = blurPx >= 0.5f
                                renderEffect = if (blurPx >= 0.5f) {
                                    createAnimatedBlurComposeRenderEffect(blurPx, Shader.TileMode.CLAMP, size)
                                } else {
                                    null
                                }
                            }
                            .offset(y = (-10).dp)
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }
                content()
            }
        }
    }
}
