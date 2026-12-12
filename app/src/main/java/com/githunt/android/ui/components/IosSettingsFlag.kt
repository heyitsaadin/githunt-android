package com.githunt.android.ui.components

import androidx.compose.runtime.compositionLocalOf

/** True inside Settings while the iOS appearance is on. Shared controls then use Glasmio's. */
val LocalIosSettings = compositionLocalOf { false }
