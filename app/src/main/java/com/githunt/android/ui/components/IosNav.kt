package com.githunt.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.githunt.android.ui.theme.GhMotion

private val IosBarHeight = 60.dp

// Each tab is a fixed, compact width so the three tabs sit close together instead of being
// stretched across the whole screen.
private val IosTabWidth = 78.dp

// Gap between the bar's edge and the highlight behind the active tab.
private val IosHighlightInset = 4.dp

// Space above and below the bar.
private val IosBarMargin = 8.dp

/** Height the floating bar covers (bar + margins), without the system navigation bar inset. */
val IosNavOverlayHeight = IosBarHeight + IosBarMargin * 2

/**
 * How much of the bottom of the page the floating iOS bar covers. The iOS bar floats over the
 * content, so each tab's scrolling list adds this to its bottom padding to let the last item
 * scroll clear of the bar. It is 0.dp for the classic bar, which sits below the content.
 */
val LocalNavOverlayInset = compositionLocalOf { 0.dp }

/**
 * True while the iOS navigation style is on. The top bars read it to switch to the iOS look: the
 * wordmark in a rounded pill and the menu / search buttons in circles, on the plain page background.
 */
val LocalIosChrome = compositionLocalOf { false }

/** The GitHunt wordmark in a rounded (squircle-style) pill, for the iOS top bar. */
@Composable
fun IosWordmarkPill(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .background(scheme.surface)
            .border(1.dp, scheme.outline.copy(alpha = 0.7f), shape)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Wordmark(size = 22.sp)
    }
}

/** Circle fill and thin outline for a round top-bar button in the iOS style. */
@Composable
fun Modifier.iosCircleButton(): Modifier {
    val scheme = MaterialTheme.colorScheme
    return this
        .clip(CircleShape)
        .background(scheme.surface)
        .border(1.dp, scheme.outline.copy(alpha = 0.7f), CircleShape)
}

/**
 * The iOS-style bottom bar: one compact, fully rounded bar floating at the bottom of the screen,
 * icon over label, with a soft rounded highlight behind the active tab that slides between tabs.
 *
 * It is drawn in plain solid colours from the theme (a surface fill and a thin outline), with
 * no blur or glass effect. Nothing is drawn around the bar, so the page content shows through
 * on either side of it and underneath it.
 */
@Composable
fun IosBottomNav(
    selected: AppTab,
    avatarUrl: String?,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val tabs = AppTab.entries

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(vertical = IosBarMargin),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(IosTabWidth * tabs.size + IosHighlightInset * 2)
                .height(IosBarHeight)
                .clip(CircleShape)
                .background(scheme.surface)
                .border(1.dp, scheme.outline.copy(alpha = 0.7f), CircleShape),
        ) {
            val highlightLeft = animateDpAsState(
                targetValue = IosHighlightInset + IosTabWidth * selected.ordinal,
                animationSpec = spring<Dp>(dampingRatio = 0.8f, stiffness = 500f),
                label = "iosNavHighlight",
            )
            val highlightColor = scheme.onSurface.copy(alpha = 0.10f)

            // The highlight is drawn straight from the animated value, so moving it never
            // recomposes the bar.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val inset = IosHighlightInset.toPx()
                        val h = size.height - inset * 2f
                        drawRoundRect(
                            color = highlightColor,
                            topLeft = Offset(highlightLeft.value.toPx(), inset),
                            size = Size(IosTabWidth.toPx(), h),
                            cornerRadius = CornerRadius(h / 2f, h / 2f),
                        )
                    },
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = IosHighlightInset),
            ) {
                tabs.forEach { tab ->
                    IosNavTab(
                        tab = tab,
                        active = tab == selected,
                        avatarUrl = avatarUrl,
                        onClick = {
                            if (tab != selected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onSelect(tab)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.IosNavTab(
    tab: AppTab,
    active: Boolean,
    avatarUrl: String?,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val tint by animateColorAsState(
        targetValue = if (active) scheme.onSurface else scheme.onSurfaceVariant,
        animationSpec = GhMotion.defaultEffects(),
        label = "iosNavTint",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = GhMotion.fastSpatial(),
        label = "iosNavScale",
    )
    val ringColor by animateColorAsState(
        targetValue = if (active) scheme.onSurface else Color.Transparent,
        animationSpec = GhMotion.defaultEffects(),
        label = "iosNavAvatarRing",
    )

    Column(
        modifier = Modifier
            .width(IosTabWidth)
            .fillMaxHeight()
            .selectable(
                selected = active,
                onClick = onClick,
                role = Role.Tab,
                interactionSource = interaction,
                indication = null,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            contentAlignment = Alignment.Center,
        ) {
            if (tab == AppTab.Profile && !avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, ringColor, CircleShape),
                )
            } else {
                val iconPath = when (tab) {
                    AppTab.Home -> if (active) NavIcons.Home else NavIcons.HomeOutline
                    AppTab.Discover -> NavIcons.Search
                    AppTab.Profile -> tab.icon
                }
                PathIcon(pathData = iconPath, tint = tint, iconSize = 24.dp)
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = tab.label,
            color = tint,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}
