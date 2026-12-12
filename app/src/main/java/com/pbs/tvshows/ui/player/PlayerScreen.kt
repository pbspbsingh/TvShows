package com.pbs.tvshows.ui.player

import android.app.Dialog
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import androidx.media3.ui.TrackSelectionDialogBuilder
import com.pbs.tvshows.R

/** Full-screen player: black backdrop, Media3 controller UI, back to exit. */
@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(onBack: () -> Unit, viewModel: PlayerViewModel = hiltViewModel()) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    val hasQualityOptions by viewModel.hasQualityOptions.collectAsStateWithLifecycle()

    BackHandler {
        viewModel.player.pause()
        onBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        when (val current = status) {
            PlaybackStatus.Ready -> {
                val context = LocalContext.current
                val qualityLabel = stringResource(R.string.video_quality)
                var controlsVisible by remember { mutableStateOf(false) }
                var qualityDialog by remember { mutableStateOf<Dialog?>(null) }
                DisposableEffect(Unit) {
                    onDispose { qualityDialog?.dismiss() }
                }
                AndroidView(
                    factory = { viewContext ->
                        PlayerView(viewContext).apply {
                            useController = true
                            setControllerVisibilityListener(
                                PlayerView.ControllerVisibilityListener { visibility ->
                                    controlsVisible = visibility == View.VISIBLE
                                },
                            )
                            player = viewModel.player
                            controlsVisible = isControllerFullyVisible
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    onRelease = { it.player = null },
                )
                if (hasQualityOptions && controlsVisible) {
                    Button(
                        onClick = {
                            qualityDialog = TrackSelectionDialogBuilder(
                                context,
                                qualityLabel,
                                viewModel.player,
                                C.TRACK_TYPE_VIDEO,
                            ).build().also(Dialog::show)
                        },
                        modifier = Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(16.dp),
                    ) {
                        Text(qualityLabel)
                    }
                }
            }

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
