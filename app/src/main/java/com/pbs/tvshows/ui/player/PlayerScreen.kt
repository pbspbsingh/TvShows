package com.pbs.tvshows.ui.player

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.pbs.tvshows.R

/** Full-screen player: black backdrop, Media3 controller UI, back to exit. */
@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(onBack: () -> Unit, viewModel: PlayerViewModel = hiltViewModel()) {
    val status by viewModel.status.collectAsStateWithLifecycle()

    LifecycleStartEffect(viewModel) {
        viewModel.onPlayerVisible()
        onStopOrDispose { viewModel.onPlayerHidden() }
    }

    BackHandler {
        viewModel.onPlayerHidden()
        onBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        when (val current = status) {
            is PlaybackStatus.Ready -> AndroidView(
                factory = { context ->
                    EpisodePlayerView(
                        context,
                        current.alternateQualities,
                        current.partCount,
                        viewModel::selectPart,
                    ).apply { player = viewModel.player }
                },
                modifier = Modifier.fillMaxSize(),
                onRelease = { it.player = null },
            )

            PlaybackStatus.Loading -> CircularProgressIndicator(color = Color.White)

            is PlaybackStatus.Failed -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = current.message,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = onBack) {
                    Text(stringResource(R.string.back))
                }
            }
        }
    }
}
