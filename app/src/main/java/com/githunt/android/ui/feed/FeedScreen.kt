package com.githunt.android.ui.feed

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.githunt.android.ui.components.GhLoadingIndicator
import com.githunt.android.ui.components.GhPullIndicator
import com.githunt.android.ui.theme.GhMotion
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import coil.compose.AsyncImage
import com.githunt.android.data.auth.User
import com.githunt.android.data.feed.PostItem
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import com.githunt.android.GitHuntApp
import com.githunt.android.data.discover.RailShelf
import com.githunt.android.data.feed.FeedItem
import com.githunt.android.data.feed.RepoItem
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import com.githunt.android.ui.auth.HomeState
import com.githunt.android.ui.components.OutlineButton
import com.githunt.android.ui.components.PrimaryButton
import com.githunt.android.ui.components.RepoCard
import com.githunt.android.ui.components.RepoCardSkeleton
import com.githunt.android.ui.components.ScrollBarsState
import com.githunt.android.ui.components.Wordmark
import com.githunt.android.ui.components.rememberClipState
import com.githunt.android.ui.components.rememberScrollBarsState
import java.util.Locale

/**
 * The signed-in home: the GitHunt feed. If the email is not confirmed yet, a
 * confirm banner sits on top of it instead of blocking the whole app.
 * Grey top bar, grey bottom nav (Home + Sign out) around the feed.
 *
 * Repo cards here are the very same [RepoCard] Discover uses (shared README carousel, fonts,
 * in-card README), so the two screens can never drift apart again.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    user: User,
    feed: FeedUiState,
    home: HomeState,
    onRefreshFeed: () -> Unit,
    onLoadMore: () -> Unit,
    onRefreshUser: (manual: Boolean) -> Unit,
    onResend: () -> Unit,
    onSignOut: () -> Unit,
    onOpenClips: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    scrollToTopTick: Int,
    bars: ScrollBarsState = rememberScrollBarsState(),
) {
    val scheme = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    com.githunt.android.ui.ios.RegisterNavScroll(listState)
    var menuExpanded by remember { mutableStateOf(false) }
    val aiSearch = rememberAiSearchState()

    // Which repos on Home are clipped. It asks the server about each card as it arrives (feed
    // pages and AI search results alike), so the bookmark and the menu show the right state.
    val clips = rememberClipState(user.id)
    LaunchedEffect(feed.items) { clips.sync(feed.items.filterIsInstance<RepoItem>()) }
    LaunchedEffect(aiSearch, clips) {
        snapshotFlow { aiSearch.messages.flatMap { it.block?.items.orEmpty() } }
            .collect { clips.sync(it) }
    }

    // Repos marked "Not interested" leave the feed at once. The server also stops sending them
    // (for about three weeks) and scores down similar repos, so a refresh keeps them gone.
    val appContext = LocalContext.current.applicationContext
    val hiddenFlow = remember(appContext) {
        (appContext as? GitHuntApp)?.container?.engagementTracker?.hidden ?: MutableStateFlow(emptySet<String>())
    }
    val hiddenRepos by hiddenFlow.collectAsState()
    val visibleItems = remember(feed.items, hiddenRepos) {
        if (hiddenRepos.isEmpty()) feed.items
        else feed.items.filterNot { it is RepoItem && it.fullName in hiddenRepos }
    }

    // The website's side-scrolling repo rail, dropped into the feed every ~9-16 cards. Which
    // slots get a rail comes from a seeded random, so adding more items never moves an existing
    // rail; slots whose shelf turned out empty are left out so they don't leave a gap.
    val railStore = remember(appContext) { (appContext as? GitHuntApp)?.container?.railShelves }
    val railSeed = rememberSaveable { Random.nextLong() }
    val shelves by (railStore?.shelves ?: remember { MutableStateFlow(emptyMap<Int, RailShelf>()) })
        .collectAsState()
    val emptySlots = remember(shelves) {
        shelves.filterValues { it is RailShelf.Empty }.keys
    }
    val rows = remember(visibleItems, emptySlots, railSeed, railStore) {
        buildFeedRows(visibleItems, railSeed, emptySlots, withRails = railStore != null)
    }

    LaunchedEffect(scrollToTopTick) {
        if (scrollToTopTick > 0) listState.animateScrollToItem(0)
    }

    // Start each rail loading well before it scrolls into view, so its cards are already there
    // when it arrives instead of a skeleton waiting on the network. The first rail starts at once,
    // alongside the feed's own request; later ones start RAIL_PREFETCH_ROWS cards ahead of the
    // last card on screen. (The list is the rows followed by one footer item, which is how a lazy
    // list position is turned into a row number.) Restarts after a pull-to-refresh cleared them.
    LaunchedEffect(listState, rows, railStore, shelves.isEmpty()) {
        val store = railStore ?: return@LaunchedEffect
        store.ensure(0)
        val rails = rows.mapIndexedNotNull { index, row -> (row as? FeedRow.Rail)?.let { index to it.slot } }
        if (rails.isEmpty()) return@LaunchedEffect
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index
            if (last == null) null else last - (info.totalItemsCount - 1 - rows.size)
        }.collect { lastRow ->
            // Before the list is laid out there is nothing to measure from, so assume the top.
            val reach = (lastRow ?: 0) + RAIL_PREFETCH_ROWS
            rails.forEach { (position, slot) -> if (position <= reach) store.ensure(slot) }
        }
    }

    // Download the first banners of every loaded rail, so they are on the device before the rail
    // is scrolled to.
    RailImagePrefetch(shelves)

    // Fetch the next page while a few cards are still left to read, so more is already there when
    // the person reaches the end (the website does the same with a 600px lookahead). Before this
    // the next page only started once the footer was on screen, i.e. after hitting the bottom.
    val loadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount - 1 - lastVisible
        }.collect { itemsLeft ->
            if (itemsLeft in 0..PREFETCH_ITEMS_LEFT) loadMore()
        }
    }

    // Coming back from the mail app: check whether the link was opened.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onRefreshUser(false)
    }

    // The iOS appearance provides this holder; it is absent in the Android appearance.
    val iosSkin = com.githunt.android.ui.ios.LocalNavScrollHolder.current != null

    FeedShell(
        iosSkin = iosSkin,
        listState = listState,
        refreshing = feed.refreshing,
        onRefresh = {
            railStore?.reset()
            onRefreshFeed()
        },
        bars = bars,
        darkTheme = darkTheme,
        onToggleTheme = onToggleTheme,
        onOpenNotifications = onOpenNotifications,
        onOpenClips = onOpenClips,
        onOpenSettings = onOpenSettings,
    ) {
                    if (!user.emailVerified) {
                        item(key = "confirm-email") {
                            ConfirmEmailBanner(home = home, onRefreshUser = onRefreshUser, onResend = onResend)
                        }
                    }

                    // AI search: the box, then any repos its searches found, then the normal feed.
                    item(key = "ai-search") { AiSearchPanel(state = aiSearch) }
                    aiSearchResults(aiSearch, clips)

                    if (feed.loading && feed.items.isEmpty()) {
                        // Same placeholder cards Discover shows while it loads.
                        items(3, key = { index -> "skeleton-$index" }) {
                            RepoCardSkeleton()
                        }
                    } else if (feed.items.isEmpty()) {
                        item(key = "empty") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = feed.error ?: "Nothing here yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(16.dp))
                                OutlineButton(text = "Try again", onClick = onRefreshFeed)
                            }
                        }
                    }

                    items(
                        rows,
                        key = { it.key },
                        contentType = { row ->
                            when (row) {
                                is FeedRow.Rail -> "rail"
                                is FeedRow.Entry -> if (row.item is RepoItem) "repo" else "post"
                            }
                        },
                    ) { row ->
                        when (row) {
                            is FeedRow.Rail -> if (railStore != null) RepoRail(slot = row.slot, store = railStore)
                            is FeedRow.Entry -> when (val item = row.item) {
                                is RepoItem -> RepoCard(
                                    item = item,
                                    notInterestedEnabled = true,
                                    clipped = clips.isClipped(item.fullName),
                                    onClipToggle = if (clips.enabled) ({ clips.toggle(item) }) else null,
                                    showClipButton = false,
                                    onClipToCollection = { collection -> clips.save(item, collection) },
                                )
                                is PostItem -> PostCard(item)
                            }
                        }
                    }

                    item(key = "footer") {
                        if (feed.hasMore) {
                            // Reaching the footer means the person scrolled to the end: fetch older items.
                            LaunchedEffect(feed.items.size) { onLoadMore() }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (feed.loadingMore) {
                                    GhLoadingIndicator(diameter = 32.dp, color = scheme.onSurfaceVariant)
                                }
                            }
                        }
                        if (feed.error != null && feed.items.isNotEmpty()) {
                            Text(
                                text = "Couldn't load more. Tap to retry.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onLoadMore() }
                                    .padding(16.dp),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
    }
}

/** The page around the feed list: Glasmio's in the iOS appearance, GitHunt's own otherwise. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeedShell(
    iosSkin: Boolean,
    listState: androidx.compose.foundation.lazy.LazyListState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    bars: ScrollBarsState,
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenClips: () -> Unit,
    onOpenSettings: () -> Unit,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    val navInset = com.githunt.android.ui.components.LocalNavOverlayInset.current
    if (iosSkin) {
        com.githunt.android.ui.ios.IosFeedPage(
            listState = listState,
            refreshing = refreshing,
            onRefresh = onRefresh,
            bottomInset = navInset,
            darkTheme = darkTheme,
            onToggleTheme = onToggleTheme,
            onOpenNotifications = onOpenNotifications,
            onOpenClips = onOpenClips,
            onOpenSettings = onOpenSettings,
            content = content,
        )
        return
    }

    val scheme = MaterialTheme.colorScheme
    var menuExpanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(scheme.background),
        ) {
            // Top bar: grey, and it runs up behind the status bar. The status bar strip always
            // stays; the bar itself slides away while scrolling down the feed (ScrollBars.kt).
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .background(scheme.surfaceVariant)
                    .statusBarsPadding(),
            )
            Box(modifier = bars.collapseModifier(slideUp = true)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(scheme.surfaceVariant)
                        .padding(horizontal = MenuBarPadding, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Wordmark(size = 26.sp)
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(MenuButtonSize),
                    ) {
                        Canvas(Modifier.size(width = 22.dp, height = 18.dp)) {
                            val stroke = 2.dp.toPx()
                            drawLine(
                                color = scheme.onSurface,
                                start = Offset(size.width * 0.08f, size.height * 0.30f),
                                end = Offset(size.width * 0.92f, size.height * 0.30f),
                                strokeWidth = stroke,
                                cap = StrokeCap.Round,
                            )
                            drawLine(
                                color = scheme.onSurface,
                                start = Offset(size.width * 0.08f, size.height * 0.72f),
                                end = Offset(size.width * 0.68f, size.height * 0.72f),
                                strokeWidth = stroke,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
            }

            val pullState = rememberPullToRefreshState()
            PullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = onRefresh,
                state = pullState,
                indicator = {
                    GhPullIndicator(
                        state = pullState,
                        isRefreshing = refreshing,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().nestedScroll(bars.connection),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp + navInset),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content,
                )
            }
        }

        // The menu grows out of the menu icon and fully covers it while open.
        ExpandingMenu(
            expanded = menuExpanded,
            onDismiss = { menuExpanded = false },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 12.dp - MenuCardInset, end = MenuBarPadding - MenuCardInset),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onToggleTheme(!darkTheme); menuExpanded = false }
                    .padding(vertical = 8.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        "Appearance",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        if (darkTheme) "Dark" else "Light",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = darkTheme,
                    onCheckedChange = { onToggleTheme(it); menuExpanded = false },
                    modifier = Modifier.scale(0.8f),
                )
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outline.copy(alpha = 0.35f)))
            QuickMenuAction("Notifications", onClick = { menuExpanded = false; onOpenNotifications() })
            QuickMenuAction("Clipped repos", onClick = { menuExpanded = false; onOpenClips() })
            QuickMenuAction("Settings", onClick = { menuExpanded = false; onOpenSettings() })
        }
    }
}

// Menu geometry. The top bar pads its content by MenuBarPadding at the sides and 12.dp on top, and
// the icon button is MenuButtonSize square, so the card (inset by MenuCardInset past the button's
// top/right edges) sits right on top of it and hides it completely.
private val MenuBarPadding = 20.dp
private val MenuButtonSize = 40.dp
private val MenuCardInset = 4.dp
private val MenuWidth = 220.dp

// Where the icon's centre sits inside the card, measured from the card's top-right corner.
private val MenuPivot = MenuCardInset + MenuButtonSize / 2

private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

/**
 * A small floating card that scales up out of the menu icon (and back into it on close).
 * Replaces Material's DropdownMenu, whose own popup container was drawing a square backing
 * rectangle behind the rounded corners.
 *
 * Place it inside a Box, aligned top-end, over the icon.
 */
@Composable
private fun ExpandingMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val progress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = if (expanded) GhMotion.defaultSpatial() else GhMotion.slowEffects(),
        label = "menu-expand",
    )

    if (!expanded && progress <= 0f) return

    BackHandler(enabled = expanded, onBack = onDismiss)

    if (expanded) {
        // Invisible full-screen layer: tap anywhere outside the card to close it.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
    }

    Surface(
        modifier = modifier
            .width(MenuWidth)
            .graphicsLayer {
                scaleX = lerp(0.18f, 1f, progress)
                scaleY = lerp(0.14f, 1f, progress)
                alpha = (progress * 4f).coerceIn(0f, 1f)
                if (size.width > 0f && size.height > 0f) {
                    transformOrigin = TransformOrigin(
                        pivotFractionX = (size.width - MenuPivot.toPx()) / size.width,
                        pivotFractionY = MenuPivot.toPx() / size.height,
                    )
                }
            },
        color = scheme.surface,
        shape = RoundedCornerShape(28.dp),
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = ((progress - 0.3f) / 0.7f).coerceIn(0f, 1f) }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            content = content,
        )
    }
}

@Composable
private fun ConfirmEmailBanner(
    home: HomeState,
    onRefreshUser: (manual: Boolean) -> Unit,
    onResend: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.surface)
            .border(1.dp, scheme.outline, shape)
            .padding(16.dp),
    ) {
        Text(
            text = "Confirm your email",
            style = MaterialTheme.typography.titleMedium,
            color = scheme.onBackground,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Open the link we sent you, then tap the button.",
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        PrimaryButton(
            text = "I've confirmed it",
            onClick = { onRefreshUser(true) },
            enabled = !home.resending,
            loading = home.refreshing,
        )
        Spacer(Modifier.height(8.dp))
        OutlineButton(
            text = "Resend email",
            onClick = onResend,
            enabled = !home.refreshing,
            loading = home.resending,
        )
        home.notice?.let { notice ->
            Spacer(Modifier.height(12.dp))
            Text(
                text = notice,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PostCard(item: PostItem) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.surface)
            .border(1.dp, scheme.outline, shape)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(url = item.avatarUrl)
            Spacer(Modifier.size(10.dp))
            Text(
                text = item.author,
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (item.body.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = item.body,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onBackground,
                maxLines = 8,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                text = "likes ${compact(item.likes)}",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
            Text(
                text = "comments ${compact(item.comments)}",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Avatar(url: String?, size: Dp = 36.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** One row of the feed list: a card, or a side-scrolling rail between cards. */
private sealed interface FeedRow {
    val key: String

    class Entry(val item: FeedItem) : FeedRow {
        override val key: String get() = item.key
    }

    class Rail(val slot: Int) : FeedRow {
        override val key: String get() = "rail-$slot"
    }
}

// A rail goes in every 9-16 cards (random gaps, so it doesn't read as a fixed ad slot), like the website.
// Start loading the next page when this many list rows (the footer counts as one) are left below.
private const val PREFETCH_ITEMS_LEFT = 4

// A rail starts loading when it is this many feed rows below the last card on screen.
private const val RAIL_PREFETCH_ROWS = 14

private const val RAIL_MIN_GAP = 9
private const val RAIL_MAX_GAP = 16

/**
 * Puts a [FeedRow.Rail] before some of the [items]. The positions depend only on [seed], never on
 * how many items there are, so loading more of the feed never shifts a rail that is already there.
 */
private fun buildFeedRows(
    items: List<FeedItem>,
    seed: Long,
    emptySlots: Set<Int>,
    withRails: Boolean,
): List<FeedRow> {
    if (!withRails) return items.map { FeedRow.Entry(it) }

    val random = Random(seed)
    val slotAt = HashMap<Int, Int>() // item index -> rail slot
    var next = RAIL_MIN_GAP + random.nextInt(RAIL_MAX_GAP - RAIL_MIN_GAP)
    var slot = 0
    while (next < items.size) {
        slotAt[next] = slot++
        next += RAIL_MIN_GAP + random.nextInt(RAIL_MAX_GAP - RAIL_MIN_GAP)
    }

    val rows = ArrayList<FeedRow>(items.size + slot)
    items.forEachIndexed { index, item ->
        slotAt[index]?.let { railSlot -> if (railSlot !in emptySlots) rows.add(FeedRow.Rail(railSlot)) }
        rows.add(FeedRow.Entry(item))
    }
    return rows
}

private fun compact(n: Int): String = when {
    n >= 1_000_000 -> String.format(Locale.US, "%.1fM", n / 1_000_000.0)
    n >= 1_000 -> String.format(Locale.US, "%.1fk", n / 1_000.0)
    else -> n.toString()
}

@Composable
private fun QuickMenuAction(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 11.dp),
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}
