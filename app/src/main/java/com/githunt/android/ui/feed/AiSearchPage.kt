package com.githunt.android.ui.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.githunt.android.ui.components.SubPageBar
import com.githunt.android.ui.components.rememberClipState

/**
 * The GitHunt AI search as its own page. It is opened from the search button in the bottom
 * navigation (Android appearance) and is the same AI search that used to sit at the top of Home:
 * the same box, the same replies and the same repo cards. Leaving the page clears the conversation.
 */
@Composable
fun AiSearchPage(userId: Long, onBack: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val state = rememberAiSearchState()
    val clips = rememberClipState(userId)

    // Ask the server which of the found repos are already clipped, so the cards show it.
    LaunchedEffect(state, clips) {
        snapshotFlow { state.messages.flatMap { it.block?.items.orEmpty() } }
            .collect { clips.sync(it) }
    }

    Column(modifier = Modifier.fillMaxSize().background(scheme.background)) {
        SubPageBar(title = "Search", subtitle = "Repositories, or ask GitHunt AI", onBack = onBack)
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .imePadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "ai-search") { AiSearchPanel(state = state) }
            aiSearchResults(state, clips)
        }
    }
}
