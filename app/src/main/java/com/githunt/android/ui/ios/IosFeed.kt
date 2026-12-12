package com.githunt.android.ui.ios

import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.githunt.android.ui.components.CardGlass
import com.githunt.android.ui.components.LocalCardGlass
import io.github.neoruaa.glasmio.core.*
import io.github.neoruaa.glasmio.glass.*
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.icons.*
import io.github.neoruaa.glasmio.scaffold.*
import io.github.neoruaa.glasmio.ui.*

private const val HomeTitle = "GitHunt"

// Glass needs colour behind it to show; on a flat page it looks like a plain card.
private val LightWallpaper = listOf(Color(0xFFB99A78), Color(0xFFF1E3D0), Color(0xFFD8C3B4), Color(0xFFA9A6BC))
private val DarkWallpaper = listOf(Color(0xFF3B2A1E), Color(0xFF6A4E3A), Color(0xFF2E2833), Color(0xFF121218))

/**
 * Home in the iOS appearance, built from Glasmio's own page parts: the large title that collapses,
 * the progressive blur under the top bar, pull to refresh, and the glass toolbar pill whose menu
 * morphs out of the button.
 */
@Composable
internal fun IosFeedPage(
    listState: LazyListState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    bottomInset: androidx.compose.ui.unit.Dp,
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenClips: () -> Unit,
    onOpenSettings: () -> Unit,
    content: LazyListScope.() -> Unit,
) {
    // The page's cards keep the app's own theme; only the header and menu are Glasmio's.
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val shapes = MaterialTheme.shapes
    val contentColor = LocalContentColor.current

    var menuOpen by remember { mutableStateOf(false) }
    val collapse = rememberGlasmioHeaderCollapseState(listState)
    val scrollEdge = rememberGlasmioHeaderScrollEdgeState(listState)

    GlasmioTheme(isDark = darkTheme) {
        // The cards sample only this layer. It does not contain them, so glass never draws itself.
        val wallpaper = rememberLayerBackdrop()
        val cardGlass: CardGlass = { shape ->
            Modifier.navigationGlassBackground(
                backdrop = wallpaper,
                shape = { shape },
                containerColor = LocalGlassColors.current.container,
                navigationMaterial = true,
                innerShadows = rememberNavigationInnerShadows(true),
                isDark = darkTheme,
                material = NavigationGlassMaterial.RegularLarge,
            )
        }
        GlasmioPinnedPage(
            title = HomeTitle,
            scrollBarState = listState,
            bottomPadding = bottomInset,
            backgroundColor = scheme.background,
            background = {
                Box(
                    Modifier
                        .fillMaxSize()
                        .layerBackdrop(wallpaper)
                        .background(Brush.linearGradient(if (darkTheme) DarkWallpaper else LightWallpaper)),
                )
            },
            collapseProgressProvider = { collapse.value },
            topBarBlurProgressProvider = { scrollEdge.value },
            actions = {
                val themeIcon = if (darkTheme) "sun.max" else "moon"
                GlasmioIconButton(onClick = { onToggleTheme(!darkTheme) }) {
                    SfIcon(themeIcon, if (darkTheme) "Light appearance" else "Dark appearance")
                }
                // The pinned page's top bar provides the glass backdrop but not the blur one the
                // menu also reads, and Glasmio throws without it. Both sample the page layer.
                CompositionLocalProvider(LocalBlurBackdrop provides LocalGlassBackdrop.current) {
                    GlasmioMenu(
                        expanded = menuOpen,
                        onExpandedChange = { menuOpen = it },
                        itemCount = 3,
                        anchor = { open -> GlasmioIconButton(open) { SfIcon("ellipsis", "Menu") } },
                    ) { backdrop, close ->
                        GlasmioMenuItem("Notifications", { close(); onOpenNotifications() }, systemName = "bell", backdrop = backdrop)
                        GlasmioMenuItem("Clipped repos", { close(); onOpenClips() }, systemName = "bookmark", backdrop = backdrop)
                        GlasmioMenuItem("Settings", { close(); onOpenSettings() }, systemName = "gearshape", backdrop = backdrop)
                    }
                }
            },
        ) { padding ->
            MaterialTheme(colorScheme = scheme, typography = typography, shapes = shapes) {
                CompositionLocalProvider(
                    LocalContentColor provides contentColor,
                    LocalCardGlass provides cardGlass,
                ) {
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
                                start = 16.dp,
                                end = 16.dp,
                                top = padding.calculateTopPadding(),
                                bottom = padding.calculateBottomPadding(),
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item(key = "ios-large-title") {
                                Text(
                                    text = HomeTitle,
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
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                )
                            }
                            content()
                        }
                    }
                }
            }
        }
    }
}
