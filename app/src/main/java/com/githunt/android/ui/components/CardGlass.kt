package com.githunt.android.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape

/** Builds the glass background of a repo card for the given outline. */
typealias CardGlass = @Composable (Shape) -> Modifier

/** Set by the iOS appearance. Null (everywhere else) keeps the plain card. */
val LocalCardGlass = compositionLocalOf<CardGlass?> { null }
