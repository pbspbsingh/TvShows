package com.pbs.tvshows.ui.player

import android.content.Context
import android.os.SystemClock
import android.util.Base64
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.pbs.tvshows.data.remote.AppDataSourceFactory
import com.pbs.tvshows.data.remote.StreamResolver
import com.pbs.tvshows.ui.navigation.TvShowsDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface PlaybackStatus {
    data object Loading : PlaybackStatus
    data object Ready : PlaybackStatus
    data class Failed(val message: String) : PlaybackStatus
}

@HiltViewModel
class PlayerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
    private val streamResolver: StreamResolver,
    private val dataSourceFactory: AppDataSourceFactory,
) : ViewModel() {

    private val episodeUrl: String = decodeEpisode(
        savedStateHandle[TvShowsDestinations.ARG_EPISODE],
    )

    private val _status = MutableStateFlow<PlaybackStatus>(PlaybackStatus.Loading)
    val status: StateFlow<PlaybackStatus> = _status.asStateFlow()

    private val _hasQualityOptions = MutableStateFlow(false)
    val hasQualityOptions: StateFlow<Boolean> = _hasQualityOptions.asStateFlow()

    val player: ExoPlayer by lazy {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(context).setDataSourceFactory(dataSourceFactory),
            )
            .build()
            .apply {
                playWhenReady = true
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        val state = when (playbackState) {
                            Player.STATE_IDLE -> "idle"
                            Player.STATE_BUFFERING -> "buffering"
                            Player.STATE_READY -> "ready"
                            Player.STATE_ENDED -> "ended"
                            else -> playbackState.toString()
                        }
                        Log.d(TAG, "Player state=$state")
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        Log.d(TAG, "Playing=$isPlaying")
                    }

                    override fun onTracksChanged(tracks: Tracks) {
                        _hasQualityOptions.value = tracks.hasMultipleVideoQualities()
                    }

                    override fun onRenderedFirstFrame() {
                        Log.d(TAG, "Rendered the first video frame")
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        Log.e(
                            TAG,
                            "Playback failed (${error.errorCodeName}, cause=${error.cause?.javaClass?.simpleName})",
                        )
                        _status.value =
                            PlaybackStatus.Failed(error.localizedMessage ?: "Playback failed")
                    }
                })
            }
    }

    init {
        viewModelScope.launch {
            val started = SystemClock.elapsedRealtime()
            Log.d(TAG, "Resolving episode with ${streamResolver.providerId}")
            try {
                // Stream tokens are short-lived: resolve fresh at play time,
                // never cache.
                val stream = withContext(Dispatchers.IO) { streamResolver.resolve(episodeUrl) }
                val elapsed = SystemClock.elapsedRealtime() - started
                Log.d(TAG, "Resolved stream in ${elapsed}ms (adaptive=${stream.isAbrMaster})")
                // Explicit MIME: synthetic megaplays-master:// URIs carry no
                // extension, and the factory needs it to pick the HLS source.
                player.setMediaItem(
                    MediaItem.Builder()
                        .setUri(stream.playbackUrl)
                        .setMimeType(MimeTypes.APPLICATION_M3U8)
                        .build(),
                )
                _status.value = PlaybackStatus.Ready
                player.prepare()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Could not start playback (${e.javaClass.simpleName})")
                _status.value = PlaybackStatus.Failed(e.message ?: "Playback failed")
            }
        }
    }

    override fun onCleared() {
        Log.d(TAG, "Releasing player")
        player.release()
    }

    private fun decodeEpisode(encoded: String?): String = checkNotNull(encoded) { "Missing episode argument" }
        .let {
            String(
                Base64.decode(it, Base64.URL_SAFE or Base64.NO_WRAP),
                Charsets.UTF_8,
            )
        }

    private companion object {
        const val TAG = "EpisodePlayback"
    }
}

internal fun Tracks.hasMultipleVideoQualities(): Boolean = groups
    .filter { it.type == C.TRACK_TYPE_VIDEO }
    .sumOf { group -> (0 until group.length).count(group::isTrackSupported) } > 1
