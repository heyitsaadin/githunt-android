package com.githunt.android.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The small AI search entry that lives in the bottom navigation. It opens the AI search page
 * (the same GitHunt AI search that used to sit at the top of Home). The iOS appearance has its own
 * Glasmio search button, so these are only used with the Android appearance's two bars.
 */

/** A magnifier with a small sparkle, so it reads as search + AI and not as the Search tab. */
@Composable
fun AiSearchIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Box(modifier = modifier.size(size)) {
        PathIcon(
            pathData = NavIcons.Search,
            tint = tint,
            iconSize = size * 0.86f,
            modifier = Modifier.align(Alignment.BottomStart),
        )
        Canvas(Modifier.size(size * 0.46f).align(Alignment.TopEnd)) {
            drawPath(sparkle(this.size), tint)
        }
    }
}

/** A four-point sparkle with concave sides. */
private fun sparkle(size: Size): Path {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = minOf(size.width, size.height) / 2f
    val k = r * 0.16f
    return Path().apply {
        moveTo(cx, cy - r)
        quadraticBezierTo(cx + k, cy - k, cx + r, cy)
        quadraticBezierTo(cx + k, cy + k, cx, cy + r)
        quadraticBezierTo(cx - k, cy + k, cx - r, cy)
        quadraticBezierTo(cx - k, cy - k, cx, cy - r)
        close()
    }
}

/** The fourth slot of the classic bottom bar: same height and layout as the three tabs. */
@Composable
fun RowScope.AiSearchTab(onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClickLabel = "Search with AI",
                onClick = onClick,
            )
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Same box the other tabs' icons sit in, so the icons line up.
        Box(modifier = Modifier.size(64.dp, 32.dp), contentAlignment = Alignment.Center) {
            AiSearchIcon(tint = scheme.onSurfaceVariant, size = 24.dp)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Ask AI",
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/** A small round button that sits beside the floating iOS-style bar. */
@Composable
fun AiSearchOrb(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(48.dp)
            .shadow(elevation = 12.dp, shape = CircleShape)
            .clip(CircleShape)
            .background(scheme.surface)
            .border(1.dp, scheme.outline.copy(alpha = 0.7f), CircleShape)
            .clickable(role = Role.Button, onClickLabel = "Search with AI", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AiSearchIcon(tint = scheme.onSurface, size = 22.dp)
    }
}
