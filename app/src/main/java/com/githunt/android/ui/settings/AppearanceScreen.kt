package com.githunt.android.ui.settings

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.githunt.android.data.settings.AppPreferences
import com.githunt.android.data.settings.AppearanceSkin
import com.githunt.android.ui.theme.GhMotion

/**
 * Settings > Appearance: pick the look of the app. Android is the app exactly as it is. iOS is the
 * Glasmio liquid glass look, which is being added piece by piece (so far the bottom navigation).
 * The choice is saved on the device and applies straight away.
 */
@Composable
fun AppearanceScreen(prefs: AppPreferences, onBack: () -> Unit) {
    val selected by prefs.appearanceSkin.collectAsState()
    val iosSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    SettingsScaffold(title = "Appearance", onBack = onBack) {
        SettingsSection(
            title = "Look of the app",
            description = "Choose how GitHunt looks. It changes right away.",
            first = true,
        ) {
            SettingsGroup {
                AppearanceSkin.entries.forEach { skin ->
                    SkinOption(
                        skin = skin,
                        selected = selected == skin,
                        enabled = skin != AppearanceSkin.Ios || iosSupported,
                        onClick = { prefs.setAppearanceSkin(skin) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SkinOption(skin: AppearanceSkin, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (selected) scheme.primaryContainer else scheme.surface,
        animationSpec = GhMotion.defaultEffects(),
        label = "appearance-option-container",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .clip(RoundedCornerShape(6.dp))
            .background(container)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = skin.label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurface,
            )
            Text(
                text = if (enabled) skin.description else "${skin.description} Needs Android 12 or newer.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
        }
        RadioButton(selected = selected, onClick = null, enabled = enabled)
    }
}
