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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

private val IosBarHeight = 64.dp

// Gap between the bar's edge and the highlight behind the active tab.
private val IosHighlightInset = 4.dp

/**
 * The iOS-style bottom bar: one floating, fully rounded bar with the tabs inside it, icon over
 * label, and a soft rounded highlight behind the active tab that slides between them.
 *
 * It is drawn in plain solid colours from the theme (a surface fill and a thin outline), with
 * no blur or glass effect.
 *
 * Like [AppBottomNav] it sits below the content in a Column (nothing scrolls underneath it), so
 * no screen needs extra bottom padding. The strip around the bar uses the page background, so
 * the bar looks like it floats above it.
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
            .background(scheme.background)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(IosBarHeight)
                .clip(CircleShape)
                .background(scheme.surface)
                .border(1.dp, scheme.outline.copy(alpha = 0.7f), CircleShape),
        ) {
            val tabWidth = (maxWidth - IosHighlightInset * 2) / tabs.size
            val highlightLeft = animateDpAsState(
                targetValue = IosHighlightInset + tabWidth * selected.ordinal,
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
                            size = Size(tabWidth.toPx(), h),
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
            .weight(1f)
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
