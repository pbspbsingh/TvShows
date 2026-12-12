package com.pbs.tvshows.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.pbs.tvshows.R
import com.pbs.tvshows.data.local.entity.Channel
import com.pbs.tvshows.data.local.entity.Show
import com.pbs.tvshows.ui.common.SyncErrorBanner
import com.pbs.tvshows.ui.common.SyncStatus

/**
 * Home: one section per channel — channel name header above a horizontally
 * scrollable row of show thumbnails. Clicking a show opens its episode list.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(onShowClick: (String) -> Unit, viewModel: HomeViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.onFirstResume() }

    val showsByChannel = uiState.shows.groupBy { it.channelSlug }
    val sections = uiState.channels
        .map { channel -> channel to showsByChannel[channel.slug].orEmpty() }
        .filter { (_, shows) -> shows.isNotEmpty() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    if (uiState.syncStatus is SyncStatus.Syncing) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(16.dp)
                                .size(24.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        IconButton(onClick = viewModel::forceRefresh) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.refresh),
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        val status = uiState.syncStatus
        when {
            sections.isEmpty() && status is SyncStatus.Syncing -> {
                CenteredContent(padding) { CircularProgressIndicator() }
            }

            sections.isEmpty() && status is SyncStatus.Failed -> {
                CenteredContent(padding) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.load_error),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = status.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = viewModel::forceRefresh,
                            modifier = Modifier.padding(top = 12.dp),
                        ) {
                            Text(stringResource(R.string.retry))
                        }
                    }
                }
            }

            sections.isEmpty() -> {
                CenteredContent(padding) {
                    Text(
                        text = stringResource(R.string.no_shows),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                    if (status is SyncStatus.Failed) {
                        SyncErrorBanner(status.message, viewModel::forceRefresh)
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(sections, key = { (channel, _) ->
                            channel.slug
                        }) { (channel, shows) ->
                            ChannelSection(
                                channel = channel,
                                shows = shows,
                                onShowClick = onShowClick,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelSection(
    channel: Channel,
    shows: List<Show>,
    onShowClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = channel.name,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(shows, key = { it.slug }) { show ->
                ShowCard(
                    show = show,
                    onClick = { onShowClick(show.slug) },
                )
            }
        }
    }
}

@Composable
private fun ShowCard(show: Show, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.width(ShowCardWidth),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column {
            AsyncImage(
                model = show.thumbnailUrl,
                contentDescription = show.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(ThumbnailAspectRatio),
            )
            Text(
                text = show.title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun CenteredContent(padding: PaddingValues, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

private val ShowCardWidth = 200.dp
private val ThumbnailAspectRatio = 16f / 9f
