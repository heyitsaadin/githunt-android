package com.githunt.android.ui.ios

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.githunt.android.ui.feed.AiMessage
import kotlinx.coroutines.delay
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.githunt.android.ui.components.AppTab
import com.githunt.android.ui.components.ChatBubble
import com.githunt.android.ui.components.ClipState
import com.githunt.android.ui.components.LocalNavOverlayInset
import com.githunt.android.ui.components.TypingBubble
import com.githunt.android.ui.components.rememberClipState
import com.githunt.android.ui.feed.AiSearchState
import com.githunt.android.ui.feed.aiMessageResults
import com.githunt.android.ui.feed.aiResultItemCount
import com.githunt.android.ui.feed.rememberAiSearchState
import com.githunt.android.ui.theme.LocalGhMono
import io.github.neoruaa.glasmio.core.*
import io.github.neoruaa.glasmio.glass.*
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.icons.*
import io.github.neoruaa.glasmio.scaffold.*
import io.github.neoruaa.glasmio.ui.*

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
    var searchSourceBounds by remember { mutableStateOf<Rect?>(null) }
    val searchTransition = rememberGlasmioSearchTransition(searchActive)

    val scrollHolder = remember { NavScrollHolder() }
    val navigationScroll = rememberGlasmioNavigationScrollState(
        scrollState = scrollHolder.state,
        enabled = !searchActive,
    )

    // The existing GitHunt AI search, unchanged. Only its box is Glasmio's now.
    val ai = rememberAiSearchState()
    val clips = rememberClipState(params.userId)
    // One list state for the conversation, so it keeps its place whether Glasmio draws it (you are
    // typing) or it sits behind the empty search box (you just sent a message).
    val aiListState = rememberLazyListState()
    // Glasmio only hands its results padding to the typing view, so the same padding is rebuilt
    // here: status bar on top, and room at the bottom for the keyboard and the search box.
    val density = LocalDensity.current
    val searchHeight = LocalGlassDimensions.current.iconButtonSize
    val topInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top)
    val navInsets = WindowInsets.navigationBars
    val imeInsets = WindowInsets.ime
    val conversationPadding = remember(topInsets, navInsets, imeInsets, density, searchHeight) {
        topInsets
            .add(navInsets.union(imeInsets.add(WindowInsets(bottom = 8.dp))).only(WindowInsetsSides.Bottom))
            .add(WindowInsets(bottom = searchHeight + 8.dp))
            .asPaddingValues(density)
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

    // Typing a message pops a round send button up beside the cross, like a chat app. Glasmio's
    // search toolbar has no slot for one, so it is drawn over the end of the field (where the
    // field's own clear-text circle sits), on the same bottom insets as the toolbar.
    val sendInsets = remember(navInsets, imeInsets) {
        navInsets.union(imeInsets.add(WindowInsets(bottom = 8.dp))).only(WindowInsetsSides.Bottom)
    }
    val sendNow: () -> Unit = {
        val text = query.text
        if (text.isNotBlank() && !ai.loading) {
            ai.input = text
            ai.submit()
            query = TextFieldValue()
        }
    }

    Box(modifier) {
    GlasmioFloatingSearch(
        active = searchActive,
        query = query,
        onQueryChange = { query = it },
        onSearch = { text ->
            // Send, then empty the box like a chat app. Skipped while a reply is still loading,
            // so the text is not thrown away without being sent.
            if (text.isNotBlank() && !ai.loading) {
                ai.input = text
                ai.submit()
                query = TextFieldValue()
            }
        },
        onDismiss = {
            searchActive = false
            ai.clear()
        },
        placeholder = "Search repositories, users or ask GitHunt AI",
        cancelLabel = "Cancel",
        modifier = Modifier,
        backdrop = navigationBackdrop,
        handleBack = true,
        transition = searchTransition,
        sourceBoundsInWindow = searchSourceBounds,
        results = { padding ->
            AppTheme(theme) { IosAiResults(ai, clips, aiListState, padding) }
        },
    ) {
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

                // Glasmio only draws the results while the box has text, so clearing the box after
                // a send used to blank the chat. While the box is empty the conversation is drawn
                // here instead, inside the recorded layer so the glass search bar refracts it.
                if (searchActive && query.text.isEmpty() && ai.hasConversation) {
                    Box(Modifier.fillMaxSize().background(theme.scheme.background)) {
                        AppTheme(theme) { IosAiResults(ai, clips, aiListState, conversationPadding) }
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
                        onItemBoundsChanged = { key, bounds -> if (key == SearchKey) searchSourceBounds = bounds },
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
    }

    // The send button: pops in beside the cross as soon as there is text to send.
    val sendColor = LocalGlassColors.current.accent
    Box(
        Modifier
            .align(Alignment.BottomEnd)
            .windowInsetsPadding(sendInsets)
            // 8dp page margin + the cross + the 8dp gap + the field's 12dp end padding.
            .padding(end = 8.dp + searchHeight + 8.dp + 12.dp)
            .height(searchHeight),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = searchActive && query.text.isNotBlank(),
            enter = scaleIn(spring(dampingRatio = 0.55f, stiffness = 600f), initialScale = 0.3f) + fadeIn(),
            exit = scaleOut(targetScale = 0.3f) + fadeOut(),
        ) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(sendColor.copy(alpha = if (ai.loading) 0.4f else 1f))
                    .clickable(enabled = !ai.loading, onClick = sendNow),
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
    }
}

/**
 * The AI search's conversation and results, in the floating search's results area. It is the same
 * AiSearchState the Home search box uses: the same replies, the same "Search for this repo" link
 * and the same repo cards. Press the search key on the keyboard to ask.
 */
@Composable
private fun IosAiResults(
    state: AiSearchState,
    clips: ClipState,
    listState: LazyListState,
    padding: PaddingValues,
) {
    val direction = LocalLayoutDirection.current

    // Ask the server which of the found repos are already clipped, so the cards show it.
    val found = state.messages.sumOf { it.block?.items?.size ?: 0 }
    LaunchedEffect(found) {
        state.messages.forEach { message -> message.block?.items?.let { clips.sync(it) } }
    }
    val shown = state.messages.filter { it.role == "user" || it.content.isNotBlank() }
    // Keep the newest message in view. Repo cards are list items of their own under each reply, so
    // the newest message's position is the rows before it plus the cards under those rows.
    val newestRow = (if (state.hasConversation) 0 else 1) +
        shown.dropLast(1).sumOf { 1 + aiResultItemCount(it) }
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
        if (!state.hasConversation) {
            item(key = "ai-hint") {
                Text(
                    text = "Press search on the keyboard to ask GitHunt AI or find a repo.",
                    fontFamily = LocalGhMono.current,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                )
            }
        }
        // Glasmio's own Messages look: blue bubbles on the right for you, grey ones on the left for
        // the AI, and the little tail only on the last bubble of a run.
        // Each reply that found repos has its cards right under it, like a message from GitHunt AI.
        shown.forEachIndexed { index, message ->
            item(key = message.id) {
                AiMessageRow(
                    state = state,
                    message = message,
                    outgoing = message.role == "user",
                    showTail = shown.getOrNull(index + 1)?.role != message.role,
                )
            }
            aiMessageResults(message, clips)
        }
        if (state.loading) item(key = "ai-typing") { AiTypingRow() }
    }
}

/** One chat message in a Glasmio bubble: yours on the right, the AI's on the left. */
@Composable
private fun AiMessageRow(
    state: AiSearchState,
    message: AiMessage,
    outgoing: Boolean,
    showTail: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val pending = message.pending
    Column(
        Modifier.fillMaxWidth(),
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

/** Three pulsing dots in a grey bubble while the AI is working on a reply. */
@Composable
private fun AiTypingRow() {
    val dotAlpha by rememberInfiniteTransition(label = "ai-typing").animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "ai-typing-alpha",
    )
    GlasmioMessageBubble(outgoing = false) {
        Text("\u2022 \u2022 \u2022", modifier = Modifier.graphicsLayer { alpha = dotAlpha })
    }
}
