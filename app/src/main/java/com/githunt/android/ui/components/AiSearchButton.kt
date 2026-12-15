package com.githunt.android.ui.components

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The small AI search entry that lives in the bottom navigation. It opens the AI search (the same
 * GitHunt AI search that used to sit at the top of Home). The iOS appearance uses Glasmio's own
 * search button, drawn with the same icon (see IosSkin.kt); the Android appearance's two bars use
 * the tab and the round button below.
 */

/**
 * The AI search icon: a magnifier whose ring is open at the top right, with a four-point sparkle
 * sitting in the gap. One drawing, shared by every bar, tinted by the caller.
 */
val AiSearchImageVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "AiSearch",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        // The lens: a ring from the top, round the left and bottom, ending just above its right edge.
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(10f, 6f)
            arcTo(
                horizontalEllipseRadius = 6.5f,
                verticalEllipseRadius = 6.5f,
                theta = 0f,
                isMoreThanHalf = true,
                isPositiveArc = false,
                x1 = 16.47f,
                y1 = 11.93f,
            )
            // The handle.
            moveTo(15.4f, 17.9f)
            lineTo(20f, 22.5f)
        }
        // The sparkle, in the gap of the ring.
        path(fill = SolidColor(Color.Black)) {
            moveTo(18.2f, 1.6f)
            quadTo(18.9f, 5.1f, 22.4f, 5.8f)
            quadTo(18.9f, 6.5f, 18.2f, 10f)
            quadTo(17.5f, 6.5f, 14f, 5.8f)
            quadTo(17.5f, 5.1f, 18.2f, 1.6f)
            close()
        }
    }.build()
}

@Composable
fun AiSearchIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Icon(
        imageVector = AiSearchImageVector,
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(size),
    )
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
        AiSearchIcon(tint = scheme.onSurface, size = 24.dp)
    }
}
