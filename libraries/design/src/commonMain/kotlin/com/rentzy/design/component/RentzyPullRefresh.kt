package com.rentzy.design.component

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch

/**
 * Wraps [content] in a pull-to-refresh gesture. [onRefresh] is a suspend maintenance
 * action (for Rentzy: regenerate due bills + resync reminders); the spinner stays until
 * it completes. Screen data updates reactively from the database, so the wrapped content
 * needs no refresh plumbing of its own — the pull just re-runs the shared maintenance.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RentzyPullRefresh(
    onRefresh: suspend () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            scope.launch {
                refreshing = true
                runCatching { onRefresh() }
                refreshing = false
            }
        },
        modifier = modifier.fillMaxSize(),
    ) {
        content()
    }
}
