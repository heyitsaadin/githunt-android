package com.githunt.android.ui.ios

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import com.githunt.android.ui.components.AppTab
import com.githunt.android.ui.components.ClipState
import com.githunt.android.ui.components.GhLoadingIndicator
import com.githunt.android.ui.components.LocalNavOverlayInset
import com.githunt.android.ui.components.RepoCard
import com.githunt.android.ui.components.RepoCardSkeleton
import com.githunt.android.ui.components.rememberClipState
import com.githunt.android.ui.feed.AiMessage
import com.githunt.android.ui.feed.AiSearchState
import com.githunt.android.ui.feed.AiSearchSteps
import com.githunt.android.ui.feed.aiResultItemCount
import com.githunt.android.ui.feed.rememberAiSearchState
import com.githunt.android.ui.theme.LocalGhMono
import io.github.neoruaa.glasmio.core.*
import io.github.neoruaa.glasmio.glass.*
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.icons.*
import io.github.neoruaa.glasmio.scaffold.*
import io.github.neoruaa.glasmio.ui.*
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/*
 * The iOS appearance. The bottom navigation and the search button are Glasmio's own components
 * (Glasmio is the Liquid Glass library for Compose), not a copy, so they look and move exactly like
 * Glasmio's: the glass bar, the liquid lens that follows the selected tab, the separate floating
 * search button, the bar shrinking while you scroll down, and the search bar growing out of the
 * search button.
 *
 * Only the navigation is iOS-styled so far. The pages themselves are untouched: they are drawn
 * inside the app's own Material theme, exactly as in the Android appearance.
 */

/** What the iOS skin needs from the signed-in app. */
internal class IosSkinParams(
    val selected: AppTab,
    val onSelect: (AppTab) -> Unit,
    val userId: Long,
    val darkTheme: Boolean,
)

/**
 * Each tab page hands its list state here so the bar knows when to shrink: scroll down and the bar
 * becomes a small round button, scroll up (or tap it) and it opens again.
 */
class NavScrollHolder {
    var state by mutableStateOf<ScrollableState?>(null)
}

val LocalNavScrollHolder = staticCompositionLocalOf<NavScrollHolder?> { null }

/** Call from a tab page with its main vertical list state. Does nothing outside the iOS skin. */
@Composable
fun RegisterNavScroll(state: ScrollableState) {
    val holder = LocalNavScrollHolder.current ?: return
    DisposableEffect(holder, state) {
        holder.state = state
        onDispose { if (holder.state === state) holder.state = null }
    }
}

private const val SearchKey = "Search"

/** The longest message the AI search box accepts. */
private const val MaxMessageChars = 1000

/** The arrow on the round send button, like a chat app's. White; the button supplies the colour. */
private val SendArrowIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SendArrow",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2.6f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(12f, 19f)
            lineTo(12f, 5.5f)
            moveTo(6f, 11f)
            lineTo(12f, 5f)
            lineTo(18f, 11f)
        }
    }.build()
}

/**
 * A magnifying glass whose ring is open at the top right, with a four-point sparkle filling the
 * gap. Same idea as SF Symbols' "sparkle.magnifyingglass". Drawn as a vector because Glasmio's
 * SfSymbol list is fixed; [IosIconResolver] hands it out in place of the "sparkles" symbol.
 */
private val SearchSparkleIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SearchSparkle",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        // Ring (centre 10.5, 12.5, radius 7.3): from just right of the top, round the left and
        // bottom, up to the right-hand side. The gap between is where the sparkle sits.
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.1f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(12.02f, 5.36f)
            arcTo(7.3f, 7.3f, 0f, true, false, 17.77f, 11.86f)
        }
        // Handle, leaving the ring at the lower right.
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.1f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(15.66f, 17.66f)
            lineTo(20.5f, 22.5f)
        }
        // Four-point sparkle with curved-in sides.
        path(fill = SolidColor(Color.Black)) {
            moveTo(18.4f, 2.1f)
            quadTo(19.3f, 4.7f, 21.9f, 5.6f)
            quadTo(19.3f, 6.5f, 18.4f, 9.1f)
            quadTo(17.5f, 6.5f, 14.9f, 5.6f)
            quadTo(17.5f, 4.7f, 18.4f, 2.1f)
            close()
        }
    }.build()
}

/**
 * Swaps Glasmio's "sparkles" symbol for [SearchSparkleIcon]. The skin uses that symbol for the
 * search button only; every other name returns null, so Glasmio draws it as usual.
 */
private val IosIconResolver = GlasmioIconResolver { systemName ->
    if (systemName == "sparkles") SearchSparkleIcon else null
}

/** The app's own Material theme, put back around the pages (Glasmio's theme would replace it). */
private class AppThemeSnapshot(
    val scheme: ColorScheme,
    val typography: Typography,
    val shapes: Shapes,
    val contentColor: Color,
)

@Composable
private fun AppTheme(snapshot: AppThemeSnapshot, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = snapshot.scheme, typography = snapshot.typography, shapes = snapshot.shapes) {
        CompositionLocalProvider(LocalContentColor provides snapshot.contentColor, content = content)
    }
}

@Composable
internal fun IosSkinHost(
    params: IosSkinParams,
    modifier: Modifier,
    content: @Composable (Modifier) -> Unit,
) {
    val snapshot = AppThemeSnapshot(
        scheme = MaterialTheme.colorScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        contentColor = LocalContentColor.current,
    )
    // GitHunt handles its own window insets, so Glasmio's cut-out repair stays off.
    CompositionLocalProvider(LocalGlasmioDisplayCutoutFixEnabled provides false) {
        GlasmioIconProvider(resolver = IosIconResolver, symbolTypeface = null) {
            GlasmioTheme(isDark = params.darkTheme) {
                IosSkinBody(params, modifier, snapshot, content)
            }
        }
    }
}

private fun tabItems(selected: AppTab): List<GlasmioTabItem<String>> = listOf(
    GlasmioTabItem(AppTab.Home.name, "Home", if (selected == AppTab.Home) SfSymbol.HouseFilled else SfSymbol.House),
    GlasmioTabItem(AppTab.Discover.name, "Explore", if (selected == AppTab.Discover) SfSymbol.SafariFilled else SfSymbol.Safari),
    GlasmioTabItem(AppTab.Profile.name, "Profile", SfSymbol.PersonFilled),
)

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        val base = current.baseContext
        if (base === current) return null
        current = base
    }
    return current as? Activity
}

@Composable
private fun IosSkinBody(
    params: IosSkinParams,
    modifier: Modifier,
    theme: AppThemeSnapshot,
    content: @Composable (Modifier) -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current
    // The page is recorded into this layer; the glass bar samples it to refract what is behind it.
    val navigationBackdrop = rememberLayerBackdrop()
    val bottomBackdrop = rememberSharedGlassBackdrop(navigationBackdrop, navigationBackdrop)

    var searchActive by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    val searchTransition = rememberGlasmioSearchTransition(searchActive)

    val scrollHolder = remember { NavScrollHolder() }
    val navigationScroll = rememberGlasmioNavigationScrollState(
        scrollState = scrollHolder.state,
        enabled = !searchActive,
    )

    // The existing GitHunt AI search, unchanged. Only its box is Glasmio-styled now.
    val ai = rememberAiSearchState()
    val clips = rememberClipState(params.userId)
    val aiListState = rememberLazyListState()

    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val searchHeight = LocalGlassDimensions.current.iconButtonSize
    val topInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top)
    val navInsets = WindowInsets.navigationBars
    val imeInsets = WindowInsets.ime
    // The composer rides on the keyboard: nav bar or keyboard, whichever is taller, plus a gap.
    val bottomInsets = remember(navInsets, imeInsets) {
        navInsets.union(imeInsets.add(WindowInsets(bottom = 8.dp))).only(WindowInsetsSides.Bottom)
    }
    // The composer grows upwards as the message gets longer, so the conversation keeps clear of
    // however tall it is right now.
    var composerHeightPx by remember { mutableIntStateOf(0) }
    val composerHeight = maxOf(with(density) { composerHeightPx.toDp() }, searchHeight)
    val conversationPadding = remember(topInsets, bottomInsets, density, composerHeight) {
        topInsets
            .add(bottomInsets)
            .add(WindowInsets(bottom = composerHeight + 8.dp))
            .asPaddingValues(density)
    }

    // The composer places itself on the keyboard, so the window must not also resize or pan.
    val view = LocalView.current
    DisposableEffect(searchActive, view) {
        val window = (view.parent as? DialogWindowProvider)?.window ?: view.context.findActivity()?.window
        val previous = window?.attributes?.softInputMode
        if (searchActive && window != null && previous != null) {
            window.setSoftInputMode(
                (previous and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST.inv()) or
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING,
            )
        }
        onDispose {
            if (searchActive && window != null && previous != null) window.setSoftInputMode(previous)
        }
    }

    val imeVisible by remember(imeInsets, density) { derivedStateOf { imeInsets.getBottom(density) > 0 } }
    val dismiss: () -> Unit = {
        focusManager.clearFocus()
        keyboard?.hide()
        query = TextFieldValue()
        searchActive = false
        ai.clear()
    }
    // Back first closes the keyboard (the system does that); the next Back closes the search.
    BackHandler(enabled = searchActive && !imeVisible, onBack = dismiss)

    val sendText: (String) -> Unit = { text ->
        val trimmed = text.trim()
        if (trimmed.isNotEmpty() && !ai.loading) {
            ai.input = trimmed
            ai.submit()
            query = TextFieldValue()
        }
    }

    // Glasmio 0.1.6 only has the portrait bar. The landscape style (glasmioNavigationBarStyle and
    // friends) was added to Glasmio's main branch after that release, so it is not used here.
    val barInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout.only(WindowInsetsSides.Bottom))
    val barMargin = 8.dp
    // How much of the page's bottom the bar covers, so lists can scroll their last item clear of it.
    val bottomPadding = barInsets.asPaddingValues().calculateBottomPadding() + NavigationBarSurfaceHeight + barMargin

    val onSelected: (String) -> Unit = { key ->
        if (key == SearchKey) {
            searchActive = true
        } else {
            AppTab.entries.firstOrNull { it.name == key }?.let(params.onSelect)
        }
    }

    Box(modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier.fillMaxSize()
                    .layerBackdrop(navigationBackdrop, reuseContent = true)
                    .trackBackdropPosition(navigationBackdrop)
                    .background(theme.scheme.background),
            ) {
                AppTheme(theme) {
                    CompositionLocalProvider(
                        LocalNavScrollHolder provides scrollHolder,
                        LocalNavOverlayInset provides bottomPadding,
                    ) {
                        content(Modifier.fillMaxSize().nestedScroll(navigationScroll.nestedScrollConnection))
                    }
                }

                // The AI chat lives here, inside the recorded layer, so the glass composer
                // refracts it. With nothing said yet it shows the GitHunt AI welcome.
                AnimatedVisibility(visible = searchActive, enter = fadeIn(), exit = fadeOut()) {
                    Box(Modifier.fillMaxSize().background(theme.scheme.background)) {
                        AppTheme(theme) {
                            if (ai.hasConversation) {
                                IosAiResults(ai, clips, aiListState, conversationPadding)
                            } else {
                                AiWelcome(onPick = sendText, padding = conversationPadding)
                            }
                        }
                    }
                }
            }

            val searchMorph = searchTransition.progressState.value.coerceIn(0f, 1f)
            if (!searchActive || searchMorph > 0f) {
                GlasmioBackdropProvider(bottomBackdrop) {
                    val horizontalMargin = 20.dp
                    GlasmioNavigationBarWithTrailingItem(
                        items = tabItems(params.selected),
                        trailingItem = GlasmioTabItem(SearchKey, "Search", SfSymbol.Sparkles),
                        selectedKey = if (searchActive) SearchKey else params.selected.name,
                        onSelected = onSelected,
                        onReselect = onSelected,
                        onExpand = navigationScroll::expand,
                        compactProgress = navigationScroll.compactProgress,
                        detachTrailingItem = true,
                        backdrop = bottomBackdrop,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .graphicsLayer {
                                alpha = 1f - searchMorph
                                val scale = 1f - 0.08f * searchMorph
                                scaleX = scale
                                scaleY = scale
                                transformOrigin = TransformOrigin(
                                    if (layoutDirection == LayoutDirection.Rtl) 0f else 1f,
                                    1f,
                                )
                            }
                            .fillMaxWidth()
                            .padding(horizontal = horizontalMargin)
                            .padding(bottom = barMargin)
                            .glasmioNavigationScrollHint(navigationScroll.scrollHintProgress)
                            .windowInsetsPadding(barInsets),
                    )
                }
            }
        }

        IosAiComposer(
            active = searchActive,
            progress = searchTransition.progressState,
            query = query,
            onQueryChange = { query = it },
            loading = ai.loading,
            onSend = { sendText(query.text) },
            onCancel = dismiss,
            backdrop = navigationBackdrop,
            onHeightChanged = { composerHeightPx = it },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(bottomInsets)
                .padding(horizontal = 8.dp),
        )
    }
}

/**
 * The message box. It grows out of the search button, sits on the keyboard, and gets taller
 * upwards as the message gets longer (up to six lines, then it scrolls inside). A round send
 * button pops in at its end as soon as there is something to send; the cross closes the search.
 */
@Composable
private fun IosAiComposer(
    active: Boolean,
    progress: State<Float>,
    query: TextFieldValue,
    onQueryChange: (TextFieldValue) -> Unit,
    loading: Boolean,
    onSend: () -> Unit,
    onCancel: () -> Unit,
    backdrop: Backdrop,
    onHeightChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalGlassColors.current
    val controlHeight = LocalGlassDimensions.current.iconButtonSize
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(active) {
        if (active) {
            withFrameNanos { }
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
        }
    }

    val p = progress.value.coerceIn(0f, 1f)
    if (!active && p <= 0f) return
    val reveal = ((p - 0.25f) / 0.45f).coerceIn(0f, 1f)
    val cancelReveal = ((p - 0.35f) / 0.45f).coerceIn(0f, 1f)
    val hasText = query.text.isNotBlank()

    Row(
        modifier = modifier
            // Grows leftwards from the size of the search button to the full width.
            .layout { measurable, constraints ->
                val maxWidth = constraints.maxWidth
                val start = minOf(controlHeight.roundToPx(), maxWidth)
                val width = (start + (maxWidth - start) * p).roundToInt().coerceIn(start, maxWidth)
                val placeable = measurable.measure(
                    Constraints(minWidth = width, maxWidth = width, minHeight = 0, maxHeight = constraints.maxHeight),
                )
                layout(maxWidth, placeable.height) { placeable.place(maxWidth - width, 0) }
            }
            .onSizeChanged { onHeightChanged(it.height) },
        verticalAlignment = Alignment.Bottom,
    ) {
        GlassSurface(
            modifier = Modifier.weight(1f).heightIn(min = controlHeight),
            backdrop = backdrop,
            shape = RoundedCornerShape(controlHeight / 2),
            style = GlassSurfaceStyle.Navigation,
            contentAlignment = Alignment.BottomStart,
        ) {
            val glass = LocalGlassColors.current
            Row(
                Modifier.fillMaxWidth().graphicsLayer { alpha = reveal },
                verticalAlignment = Alignment.Bottom,
            ) {
                Box(
                    Modifier.padding(start = 12.dp).height(controlHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    SfIcon("magnifyingglass", null, size = 16.dp, tint = glass.secondaryContent)
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.weight(1f).heightIn(min = controlHeight).padding(vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicTextField(
                        value = query,
                        onValueChange = { if (it.text.length <= MaxMessageChars) onQueryChange(it) },
                        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                        textStyle = IosTypography.body.copy(color = glass.content),
                        cursorBrush = SolidColor(glass.accent),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Default,
                        ),
                        maxLines = 6,
                        decorationBox = { inner ->
                            Box {
                                if (query.text.isEmpty()) {
                                    Text(
                                        text = "Search repositories, users or ask GitHunt AI",
                                        style = IosTypography.body,
                                        color = glass.tertiaryContent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                }
                AnimatedVisibility(
                    visible = hasText,
                    enter = scaleIn(spring(dampingRatio = 0.55f, stiffness = 600f), initialScale = 0.3f) +
                        fadeIn() + expandHorizontally(),
                    exit = scaleOut(targetScale = 0.3f) + fadeOut() + shrinkHorizontally(),
                ) {
                    Box(
                        Modifier.padding(horizontal = 7.dp).height(controlHeight),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(colors.accent.copy(alpha = if (loading) 0.4f else 1f))
                                .clickable(enabled = !loading, onClick = onSend),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = SendArrowIcon,
                                contentDescription = "Send",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                if (!hasText) Spacer(Modifier.width(12.dp))
            }
        }
        Spacer(Modifier.width(8.dp * cancelReveal))
        Box(
            Modifier
                .width(controlHeight * cancelReveal)
                .height(controlHeight)
                .graphicsLayer {
                    alpha = cancelReveal
                    val scale = 0.85f + 0.15f * cancelReveal
                    scaleX = scale
                    scaleY = scale
                },
            contentAlignment = Alignment.Center,
        ) {
            GlasmioIconButton(
                onClick = onCancel,
                backdrop = backdrop,
                style = GlassSurfaceStyle.Navigation,
                size = controlHeight,
                enabled = cancelReveal > 0.5f,
            ) {
                SfIcon("xmark", "Cancel", size = 20.dp, tint = LocalGlassColors.current.content)
            }
        }
    }
}

/** What the search shows before anything has been said: who is here, and a few ways to start. */
@Composable
private fun AiWelcome(onPick: (String) -> Unit, padding: PaddingValues) {
    val direction = LocalLayoutDirection.current
    val scheme = MaterialTheme.colorScheme
    val accent = LocalGlassColors.current.accent
    val suggestions = listOf(
        "Find me a random repository",
        "Best Kotlin libraries for Android",
        "Trending Python projects",
        "Cool open-source tools for developers",
    )
    Box(
        Modifier
            .fillMaxSize()
            .padding(
                start = padding.calculateStartPadding(direction) + 20.dp,
                end = padding.calculateEndPadding(direction) + 20.dp,
                top = padding.calculateTopPadding() + 20.dp,
                bottom = padding.calculateBottomPadding() + 4.dp,
            ),
    ) {
        Column(Modifier.align(Alignment.TopStart), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = SearchSparkleIcon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(30.dp),
                )
                Text("GitHunt AI", style = IosTypography.largeTitle, color = scheme.onBackground)
            }
            Text(
                text = "Ask anything, or describe the repo you want. I'll find it and show it right here.",
                style = IosTypography.subheadline,
                color = scheme.onSurfaceVariant,
            )
        }
        Column(
            Modifier.align(Alignment.BottomStart),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Try asking", style = IosTypography.caption, color = scheme.onSurfaceVariant)
            suggestions.forEach { suggestion ->
                Text(
                    text = suggestion,
                    style = IosTypography.subheadline,
                    color = scheme.onSurface,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(scheme.surfaceVariant)
                        .clickable { onPick(suggestion) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    }
}

/**
 * The AI search's conversation, in the same AiSearchState the Home search box uses: the same
 * replies, the same "Search for this repo" link and the same repo cards. Each reply that found
 * repos has its cards right under it, like a message from GitHunt AI.
 */
@Composable
private fun IosAiResults(
    state: AiSearchState,
    clips: ClipState,
    listState: LazyListState,
    padding: PaddingValues,
) {
    val direction = LocalLayoutDirection.current
    // Messages already shown once; only a message seen for the first time animates in.
    val seen = remember { mutableSetOf<Long>() }

    // Ask the server which of the found repos are already clipped, so the cards show it.
    val found = state.messages.sumOf { it.block?.items?.size ?: 0 }
    LaunchedEffect(found) {
        state.messages.forEach { message -> message.block?.items?.let { clips.sync(it) } }
    }

    val shown = state.messages.filter { it.role == "user" || it.content.isNotBlank() }
    // Keep the newest message in view. Repo cards are list items of their own under each reply, so
    // the newest message's position is the header, the rows before it, and the cards under those.
    val newestRow = 1 + shown.dropLast(1).sumOf { 1 + aiResultItemCount(it) }
    LaunchedEffect(shown.size, state.loading, shown.lastOrNull()?.block?.items?.size) {
        if (shown.isNotEmpty()) listState.animateScrollToItem(newestRow)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = padding.calculateStartPadding(direction) + 16.dp,
            end = padding.calculateEndPadding(direction) + 16.dp,
            top = padding.calculateTopPadding() + 8.dp,
            bottom = padding.calculateBottomPadding() + 8.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "ai-header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = SearchSparkleIcon,
                    contentDescription = null,
                    tint = LocalGlassColors.current.accent,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "GitHunt AI",
                    style = IosTypography.headline,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
        // Glasmio's own Messages look: blue bubbles on the right for you, grey ones on the left for
        // the AI, and the little tail only on the last bubble of a run.
        shown.forEachIndexed { index, message ->
            item(key = message.id) {
                AiMessageRow(
                    state = state,
                    message = message,
                    outgoing = message.role == "user",
                    showTail = shown.getOrNull(index + 1)?.role != message.role,
                    enter = remember(message.id) { seen.add(message.id) },
                )
            }
            iosMessageResults(message, clips)
        }
        if (state.loading) item(key = "ai-typing") { Box(Modifier.animateItem()) { AiTypingRow() } }
    }
}

/** The repo cards under one AI reply. Same cards as the feed; they ease in and slide into place. */
private fun LazyListScope.iosMessageResults(m: AiMessage, clips: ClipState) {
    val block = m.block ?: return
    when {
        block.loading -> item(key = "ai-res-${m.id}-loading") {
            Box(Modifier.animateItem()) { RepoCardSkeleton() }
        }
        block.error != null -> item(key = "ai-res-${m.id}-error") {
            Text(
                text = block.error,
                fontFamily = LocalGhMono.current,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.animateItem(),
            )
        }
        block.items.isNullOrEmpty() -> item(key = "ai-res-${m.id}-empty") {
            Text(
                text = "Nothing matched. Try describing it differently.",
                fontFamily = LocalGhMono.current,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp).animateItem(),
            )
        }
        else -> items(block.items.orEmpty(), key = { "ai-res-${m.id}-${it.fullName}" }) { repo ->
            Box(Modifier.animateItem()) {
                RepoCard(
                    item = repo,
                    clipped = clips.isClipped(repo.fullName),
                    onClipToggle = if (clips.enabled) ({ clips.toggle(repo) }) else null,
                    showClipButton = false,
                    onClipToCollection = { collection -> clips.save(repo, collection) },
                )
            }
        }
    }
}

/** One chat message in a Glasmio bubble: yours on the right, the AI's on the left. */
@Composable
private fun LazyItemScope.AiMessageRow(
    state: AiSearchState,
    message: AiMessage,
    outgoing: Boolean,
    showTail: Boolean,
    enter: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val pending = message.pending
    // A new message rises from the bottom corner it speaks from, with a soft spring.
    val appear = remember(message.id) { Animatable(if (enter) 0f else 1f) }
    LaunchedEffect(message.id) {
        if (enter) appear.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 320f))
    }
    Column(
        Modifier
            .animateItem()
            .fillMaxWidth()
            .graphicsLayer {
                val v = appear.value
                alpha = v.coerceIn(0f, 1f)
                translationY = (1f - v) * 28.dp.toPx()
                val s = 0.9f + 0.1f * v
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(if (outgoing) 1f else 0f, 1f)
            },
        horizontalAlignment = if (outgoing) Alignment.End else Alignment.Start,
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = if (outgoing) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            GlasmioMessageBubble(
                outgoing = outgoing,
                modifier = Modifier.widthIn(max = maxWidth * 0.8f),
                showTail = showTail,
                color = if (message.isError) scheme.errorContainer else Color.Unspecified,
                contentColor = if (message.isError) scheme.onErrorContainer else Color.Unspecified,
            ) {
                if (outgoing) Text(message.content) else AiReplyText(state, message)
                if (!outgoing) {
                    AiSearchSteps(
                        searches = message.searches,
                        color = LocalContentColor.current.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                if (pending != null) {
                    val busy = message.block != null
                    Text(
                        text = when {
                            message.block?.loading == true -> "Searching\u2026"
                            busy -> "Searched \u2014 see results below"
                            else -> "Search for this repo  \u203A"
                        },
                        style = IosTypography.subheadline,
                        color = LocalGlassColors.current.accent.copy(alpha = if (busy) 0.6f else 1f),
                        textDecoration = if (busy) TextDecoration.None else TextDecoration.Underline,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .clickable(enabled = !busy) { state.runSearch(message.id, pending) },
                    )
                }
            }
        }
    }
}

/**
 * The AI's reply, typed in as it arrives. The part not typed yet is drawn invisible instead of
 * left out, so the bubble is already its final size and does not grow while the text appears.
 */
@Composable
private fun AiReplyText(state: AiSearchState, message: AiMessage) {
    val text = message.content
    var typed by remember(message.id) { mutableIntStateOf(if (message.animate) 0 else text.length) }
    if (message.animate) {
        LaunchedEffect(message.id) {
            while (typed < text.length) {
                delay(16)
                typed = (typed + 2).coerceAtMost(text.length)
            }
            state.finishAnimation(message.id)
        }
    }
    val count = typed.coerceAtMost(text.length)
    val styled = remember(text, count) {
        buildAnnotatedString {
            append(text.substring(0, count))
            if (count < text.length) {
                withStyle(SpanStyle(color = Color.Transparent)) { append(text.substring(count)) }
            }
        }
    }
    Text(styled)
}

/** While the AI works on a reply: the app's own morphing loader in a grey bubble. */
@Composable
private fun AiTypingRow() {
    GlasmioMessageBubble(outgoing = false) {
        GhLoadingIndicator(color = MaterialTheme.colorScheme.onSurface, diameter = 24.dp)
    }
}
