package com.githunt.android.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.githunt.android.data.settings.AppPreferences
import com.githunt.android.data.settings.NavStyle
import com.githunt.android.data.settings.NavTheme
import com.githunt.android.ui.components.AppTab
import com.githunt.android.ui.components.NavIcons
import com.githunt.android.ui.components.PathIcon
import com.githunt.android.ui.theme.GhMotion

/**
 * Settings > Navigation: pick the bottom bar. The choice is saved on the device and the bar
 * changes straight away.
 */
@Composable
fun NavigationScreen(prefs: AppPreferences, onBack: () -> Unit) {
    val selected by prefs.navStyle.collectAsState()
    val navTheme by prefs.navTheme.collectAsState()
    SettingsScaffold(title = "Navigation", onBack = onBack) {
        SettingsSection(
            title = "Bottom bar",
            description = "Choose how the bar at the bottom of the app looks. It changes right away.",
            first = true,
        ) {
            SettingsGroup {
                NavStyle.entries.forEach { style ->
                    NavStyleOption(
                        style = style,
                        selected = selected == style,
                        onClick = { prefs.setNavStyle(style) },
                    )
                }
            }
        }
        SettingsSection(
            title = "Theme",
            description = "The material of the floating iOS bar. The glass themes let the page show through. No effect on the classic bar.",
        ) {
            SettingsGroup {
                NavTheme.entries.forEach { option ->
                    NavThemeOption(
                        theme = option,
                        selected = navTheme == option,
                        onClick = { prefs.setNavTheme(option) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NavThemeOption(theme: NavTheme, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (selected) scheme.primaryContainer else scheme.surface,
        animationSpec = GhMotion.defaultEffects(),
        label = "nav-theme-container",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(container)
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = theme.label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurface,
                )
                Text(
                    text = theme.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
            RadioButton(selected = selected, onClick = null)
        }
        Spacer(Modifier.height(14.dp))
        NavThemePreview(theme)
    }
}

/**
 * A still drawing of each material over some colourful shapes, so you can see how much shows
 * through. The real bar also blurs what is behind it; this preview only shows the tint and edge.
 */
@Composable
private fun NavThemePreview(theme: NavTheme) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val tabs = AppTab.entries
    val rim = Brush.linearGradient(
        0f to Color.White.copy(alpha = if (dark) 0.55f else 0.95f),
        0.4f to Color.White.copy(alpha = 0.10f),
        0.6f to Color.White.copy(alpha = 0.10f),
        1f to Color.White.copy(alpha = if (dark) 0.4f else 0.65f),
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        scheme.primary.copy(alpha = 0.85f),
                        scheme.tertiary.copy(alpha = 0.85f),
                        scheme.secondary.copy(alpha = 0.85f),
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(4) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.35f)),
                )
            }
        }
        Row(
            modifier = Modifier
                .width(216.dp)
                .height(54.dp)
                .clip(CircleShape)
                .then(
                    when (theme) {
                        NavTheme.Plain -> Modifier
                            .background(scheme.surface)
                            .border(1.dp, scheme.outline.copy(alpha = 0.7f), CircleShape)

                        NavTheme.FrostedGlass -> Modifier
                            .background(scheme.surface.copy(alpha = 0.55f))
                            .border(1.dp, scheme.outline.copy(alpha = 0.4f), CircleShape)

                        NavTheme.LiquidGlass -> Modifier
                            .background(Color.White.copy(alpha = if (dark) 0.10f else 0.24f))
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.White.copy(alpha = if (dark) 0.16f else 0.40f),
                                    0.5f to Color.Transparent,
                                ),
                            )
                            .border(1.2.dp, rim, CircleShape)
                    },
                )
                .padding(3.dp),
        ) {
            tabs.forEachIndexed { index, tab ->
                val active = index == 0
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .then(
                            if (!active) {
                                Modifier
                            } else if (theme == NavTheme.LiquidGlass) {
                                Modifier
                                    .background(Color.White.copy(alpha = if (dark) 0.14f else 0.34f))
                                    .border(1.dp, rim, CircleShape)
                            } else {
                                Modifier.background(scheme.onSurface.copy(alpha = 0.10f))
                            },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    PathIcon(
                        pathData = previewIcon(tab, active),
                        tint = if (active) scheme.onSurface else scheme.onSurfaceVariant,
                        iconSize = 17.dp,
                    )
                    Text(
                        text = tab.label,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (active) scheme.onSurface else scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun NavStyleOption(style: NavStyle, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (selected) scheme.primaryContainer else scheme.surface,
        animationSpec = GhMotion.defaultEffects(),
        label = "nav-option-container",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(container)
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = style.label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurface,
                )
                Text(
                    text = style.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
            RadioButton(selected = selected, onClick = null)
        }
        Spacer(Modifier.height(14.dp))
        NavStylePreview(style)
    }
}

private fun previewIcon(tab: AppTab, active: Boolean): String = when (tab) {
    AppTab.Home -> if (active) NavIcons.Home else NavIcons.HomeOutline
    AppTab.Discover -> NavIcons.Search
    AppTab.Profile -> tab.icon
}

/** A small, non-interactive drawing of each bar, on the page background so the contrast shows. */
@Composable
private fun NavStylePreview(style: NavStyle) {
    val scheme = MaterialTheme.colorScheme
    val tabs = AppTab.entries
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.background),
        contentAlignment = Alignment.BottomCenter,
    ) {
        when (style) {
            NavStyle.Classic -> Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .background(scheme.surfaceVariant),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { index, tab ->
                    val active = index == 0
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 44.dp, height = 24.dp)
                                .clip(CircleShape)
                                .background(if (active) scheme.primaryContainer else Color.Transparent),
                            contentAlignment = Alignment.Center,
                        ) {
                            PathIcon(
                                pathData = previewIcon(tab, active),
                                tint = if (active) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                iconSize = 17.dp,
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) scheme.onBackground else scheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
            NavStyle.Ios -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .width(216.dp)
                        .height(54.dp)
                        .clip(CircleShape)
                        .background(scheme.surface)
                        .border(1.dp, scheme.outline.copy(alpha = 0.7f), CircleShape)
                        .padding(3.dp),
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val active = index == 0
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(if (active) scheme.onSurface.copy(alpha = 0.10f) else Color.Transparent),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            PathIcon(
                                pathData = previewIcon(tab, active),
                                tint = if (active) scheme.onSurface else scheme.onSurfaceVariant,
                                iconSize = 17.dp,
                            )
                            Text(
                                text = tab.label,
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) scheme.onSurface else scheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
