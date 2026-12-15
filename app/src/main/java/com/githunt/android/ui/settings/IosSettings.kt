package com.githunt.android.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.githunt.android.ui.components.AppIcons
import com.githunt.android.ui.components.GhLoadingIndicator
import com.githunt.android.ui.components.LocalIosSettings
import com.githunt.android.ui.components.NavIcons
import com.githunt.android.ui.components.PathIcon
import com.githunt.android.ui.components.rememberTick
import io.github.neoruaa.glasmio.core.*
import io.github.neoruaa.glasmio.glass.*
import io.github.neoruaa.glasmio.icons.*
import io.github.neoruaa.glasmio.scaffold.*
import io.github.neoruaa.glasmio.ui.*

/*
 * Settings in the iOS appearance, built from Glasmio's own parts: the large collapsing title with a
 * glass back button, inset grouped lists, section headers and footers, text fields and alerts.
 * SettingsComponents.kt switches to these, so every settings page gets them.
 */

private val LocalInIosGroup = compositionLocalOf { false }

private val LocalAppScheme = compositionLocalOf<androidx.compose.material3.ColorScheme?> { null }

/** Draws [content] in the app's normal colours and controls (repo and post cards keep their design). */
@Composable
internal fun AppStyled(content: @Composable () -> Unit) {
    val app = LocalAppScheme.current
    if (app == null) {
        content()
    } else {
        MaterialTheme(colorScheme = app, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
            CompositionLocalProvider(
                LocalIosSettings provides false,
                LocalContentColor provides app.onBackground,
                content = content,
            )
        }
    }
}

/** Glasmio's theme and backdrop around one settings page, with the app's colours set to iOS ones. */
@Composable
internal fun IosSettingsTheme(content: @Composable () -> Unit) {
    val app = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val shapes = MaterialTheme.shapes
    val dark = app.background.luminance() < 0.5f
    val page = if (dark) Color.Black else Color(0xFFF2F2F7)
    val cell = if (dark) Color(0xFF1C1C1E) else Color.White
    val label = if (dark) Color.White else Color.Black
    val secondary = if (dark) Color(0xFF98989F) else Color(0xFF6C6C70)
    val separator = if (dark) Color(0xFF38383A) else Color(0xFFD1D1D6)
    val blue = if (dark) Color(0xFF0A84FF) else Color(0xFF007AFF)
    val red = if (dark) Color(0xFFFF453A) else Color(0xFFFF3B30)
    val scheme = app.copy(
        primary = blue,
        onPrimary = Color.White,
        primaryContainer = cell,
        onPrimaryContainer = label,
        background = page,
        onBackground = label,
        surface = cell,
        onSurface = label,
        surfaceVariant = if (dark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA),
        onSurfaceVariant = secondary,
        surfaceContainerHigh = cell,
        outline = separator,
        outlineVariant = separator,
        error = red,
        onError = Color.White,
    )
    CompositionLocalProvider(LocalGlasmioDisplayCutoutFixEnabled provides false) {
        GlasmioIconProvider(symbolTypeface = null) {
            GlasmioTheme(isDark = dark) {
                GlasmioBackdropHost(sampledColor = page, modifier = Modifier.fillMaxSize()) { _ ->
                    MaterialTheme(colorScheme = scheme, typography = typography, shapes = shapes) {
                        CompositionLocalProvider(
                            LocalContentColor provides label,
                            LocalIosSettings provides true,
                            LocalAppScheme provides app,
                            content = content,
                        )
                    }
                }
            }
        }
    }
}

/** Wraps one settings page, in Glasmio's theme when the iOS appearance is on. */
@Composable
internal fun SettingsPageFrame(
    prefs: com.githunt.android.data.settings.AppPreferences,
    page: SettingsPageState,
    content: @Composable () -> Unit,
) {
    val skin by prefs.appearanceSkin.collectAsState()
    val ios = skin == com.githunt.android.data.settings.AppearanceSkin.Ios &&
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
    CompositionLocalProvider(LocalSettingsPageState provides page) {
        if (ios) IosSettingsTheme(content) else content()
    }
}

@Composable
internal fun IosSettingsScaffold(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val page = LocalSettingsPageState.current
    val listState = page?.list ?: rememberLazyListState()
    GlasmioPinnedListPage(
        title = title,
        horizontalContentPadding = 0.dp,
        modifier = Modifier.imePadding(),
        listState = listState,
        largeTitleHorizontalPadding = 20.dp,
        onNavigateBack = onBack,
    ) {
        item(key = "settings-content") {
            Column(Modifier.fillMaxWidth()) { content() }
        }
    }
}

/** A grouped card, unless already inside one. */
@Composable
private fun IosCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    if (LocalInIosGroup.current) {
        Column(modifier.fillMaxWidth(), content = content)
    } else {
        GlasmioGroupedList(modifier.padding(horizontal = 16.dp, vertical = 4.dp), content = content)
    }
}

@Composable
internal fun IosSettingsSection(
    title: String,
    modifier: Modifier,
    description: String?,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        GlasmioSectionTitle(title, Modifier.padding(horizontal = 16.dp))
        content()
        if (description != null) {
            GlasmioGroupedTableFooter(description, Modifier.padding(horizontal = 16.dp))
        }
    }
}

@Composable
internal fun IosSettingsGroup(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    GlasmioGroupedList(modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        val column = this
        CompositionLocalProvider(LocalInIosGroup provides true) { column.content() }
    }
}

@Composable
internal fun IosSettingsRow(
    title: String,
    modifier: Modifier,
    subtitle: String?,
    icon: String?,
    leading: (@Composable () -> Unit)?,
    danger: Boolean,
    enabled: Boolean,
    selected: Boolean,
    onClick: (() -> Unit)?,
    trailing: (@Composable () -> Unit)?,
) {
    val colors = LocalGlassColors.current
    val tick = rememberTick()
    val lead: (@Composable () -> Unit)? = when {
        leading != null -> leading
        icon != null -> {
            {
                PathIcon(
                    pathData = icon,
                    tint = if (danger) colors.destructive else colors.accent,
                    iconSize = 23.dp,
                )
            }
        }
        else -> null
    }
    val end: (@Composable () -> Unit)? = when {
        trailing != null -> trailing
        selected -> {
            { PathIcon(pathData = NavIcons.Check, tint = colors.accent, iconSize = 22.dp) }
        }
        else -> null
    }
    val click: (() -> Unit)? = if (onClick != null) {
        {
            tick()
            onClick()
        }
    } else {
        null
    }
    IosCard(modifier) {
        GlasmioListRow(
            title = title,
            subtitle = subtitle,
            leading = lead,
            onClick = click,
            trailing = end,
            enabled = enabled,
            showDisclosure = false,
            titleColor = if (danger) colors.destructive else Color.Unspecified,
        )
    }
}

@Composable
internal fun IosSettingsPickerRow(title: String, modifier: Modifier, subtitle: String?, content: @Composable () -> Unit) {
    IosCard(modifier) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            GlasmioListRowText(title)
            if (subtitle != null) GlasmioListRowText(subtitle, secondary = true)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
internal fun IosSettingsText(text: String, modifier: Modifier, error: Boolean = false) {
    if (error) {
        Text(
            text = text,
            style = IosTypography.subheadline,
            color = LocalGlassColors.current.destructive,
            modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 8.dp),
        )
    } else {
        GlasmioGroupedTableFooter(text, modifier.padding(horizontal = 16.dp))
    }
}

@Composable
internal fun IosSettingsCallout(iconPath: String, title: String, body: String, modifier: Modifier, iconTint: Color) {
    IosCard(modifier) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            PathIcon(pathData = iconPath, tint = iconTint)
            Column(Modifier.weight(1f)) {
                GlasmioListRowText(title, maxLines = 2)
                GlasmioListRowText(body, secondary = true, maxLines = Int.MAX_VALUE)
            }
        }
    }
}

@Composable
internal fun IosSettingsField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    hint: String?,
    placeholder: String?,
    password: Boolean,
    enabled: Boolean,
    singleLine: Boolean,
    minLines: Int,
    maxLength: Int?,
) {
    val colors = LocalGlassColors.current
    var visible by remember { mutableStateOf(false) }
    val change: (String) -> Unit = { typed -> onValueChange(if (maxLength != null) typed.take(maxLength) else typed) }
    Column(modifier.fillMaxWidth()) {
        GlasmioGroupedTableFooter(label, Modifier.padding(horizontal = 16.dp))
        GlasmioGroupedList(Modifier.padding(horizontal = 16.dp)) {
            if (singleLine) {
                GlasmioTextField(
                    value = value,
                    onValueChange = change,
                    placeholder = placeholder ?: label,
                    enabled = enabled,
                    trailing = if (password) {
                        {
                            IconButton(onClick = { visible = !visible }) {
                                PathIcon(
                                    pathData = if (visible) AppIcons.EyeOff else AppIcons.Eye,
                                    tint = colors.secondaryContent,
                                    iconSize = 22.dp,
                                )
                            }
                        }
                    } else {
                        null
                    },
                    visualTransformation = if (password && !visible) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (password) KeyboardType.Password else KeyboardType.Text,
                    ),
                )
            } else {
                BasicTextField(
                    value = value,
                    onValueChange = change,
                    enabled = enabled,
                    minLines = minLines,
                    textStyle = IosTypography.body.copy(color = colors.content),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    decorationBox = { inner ->
                        Box {
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder ?: label,
                                    style = IosTypography.body,
                                    color = colors.tertiaryContent,
                                )
                            }
                            inner()
                        }
                    },
                )
            }
        }
        if (hint != null) GlasmioGroupedTableFooter(hint, Modifier.padding(horizontal = 16.dp))
    }
}

/** iOS Settings actions are centred, tinted rows in their own group. */
@Composable
internal fun IosSettingsButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    kind: ButtonKind,
    loading: Boolean,
    enabled: Boolean,
    leading: (@Composable () -> Unit)?,
) {
    val colors = LocalGlassColors.current
    val tint = if (kind == ButtonKind.Danger) colors.destructive else colors.accent
    GlasmioGroupedList(modifier) {
        GlasmioListRow(
            titleContent = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CompositionLocalProvider(LocalContentColor provides tint) {
                        if (loading) {
                            GhLoadingIndicator(diameter = 22.dp, color = tint)
                            Spacer(Modifier.width(8.dp))
                        } else if (leading != null) {
                            leading()
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = text,
                            style = IosTypography.body,
                            fontWeight = if (kind == ButtonKind.Primary) FontWeight.SemiBold else FontWeight.Normal,
                            color = tint,
                            maxLines = 1,
                        )
                    }
                }
            },
            onClick = if (enabled && !loading) onClick else null,
            enabled = enabled,
            showDisclosure = false,
        )
    }
}

@Composable
internal fun IosConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    cancelLabel: String,
    destructive: Boolean,
) {
    GlasmioAlertDialog(
        onDismissRequest = onDismiss,
        title = title,
        message = text,
        buttons = listOf(
            GlasmioAlertButtonSpec(cancelLabel, onDismiss, GlasmioAlertButtonRole.Cancel),
            GlasmioAlertButtonSpec(
                confirmLabel,
                onConfirm,
                if (destructive) GlasmioAlertButtonRole.Destructive else GlasmioAlertButtonRole.Default,
            ),
        ),
    )
}

@Composable
internal fun IosChevron() {
    PathIcon(pathData = NavIcons.ChevronRight, tint = LocalGlassColors.current.tertiaryContent, iconSize = 18.dp)
}
