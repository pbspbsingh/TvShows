package com.pbs.tvshows.ui.player

import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import android.util.Base64
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.pbs.tvshows.data.remote.AppDataSourceFactory
import com.pbs.tvshows.data.remote.EpisodeInfo
import com.pbs.tvshows.data.remote.ResolvedStream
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
    data class Ready(
        val alternateQualities: Map<String, String>,
        val partCount: Int,
        val currentPart: Int,
    ) : PlaybackStatus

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

    /** Part structure of the episode; null until [episodeInfo] resolves. */
    private var episodeInfo: EpisodeInfo? = null

    private var partSwitchInFlight = false
    private var isPlayerVisible = false
    private var autoplayPending = true
    private var activePlayer: ExoPlayer? = null

    val player: ExoPlayer
        get() = activePlayer ?: createPlayer().also { activePlayer = it }

    private fun createPlayer(): ExoPlayer = ExoPlayer.Builder(context)
        .setMediaSourceFactory(
            DefaultMediaSourceFactory(context).setDataSourceFactory(dataSourceFactory),
        )
        .build()
        .apply {
            setRepeatMode(Player.REPEAT_MODE_OFF)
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
                    if (playbackState == Player.STATE_ENDED) advancePart()
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    Log.d(TAG, "Playing=$isPlaying")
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

    init {
        viewModelScope.launch {
            val started = SystemClock.elapsedRealtime()
            Log.d(TAG, "Resolving episode with ${streamResolver.providerId}")
            try {
                // Stream tokens are short-lived: resolve fresh at play time,
                // never cache.
                val info = withContext(Dispatchers.IO) { streamResolver.episodeInfo(episodeUrl) }
                episodeInfo = info
                val stream = withContext(Dispatchers.IO) { streamResolver.resolve(episodeUrl, 1) }
                val elapsed = SystemClock.elapsedRealtime() - started
                Log.d(TAG, "Resolved ${stream.mimeType} stream in ${elapsed}ms")
                preparePart(stream, PlaybackStatus.Ready(stream.alternateQualities, info.partCount, 1))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Could not start playback (${e.javaClass.simpleName})")
                _status.value = PlaybackStatus.Failed(e.message ?: "Playback failed")
            }
        }
    }

    fun onPlayerVisible() {
        isPlayerVisible = true
        autoplayIfReady()
    }

    fun onPlayerHidden() {
        isPlayerVisible = false
        autoplayPending = false
        activePlayer?.pause()
    }

    /** Switches playback to [part] (1-based). Returns false when it is already playing. */
    fun selectPart(part: Int): Boolean {
        val info = episodeInfo ?: return false
        if (part !in 1..info.partCount || partSwitchInFlight) return false
        val current = (_status.value as? PlaybackStatus.Ready)?.currentPart ?: return false
        if (part == current) return false
        val qualities = (_status.value as? PlaybackStatus.Ready)?.alternateQualities.orEmpty()
        partSwitchInFlight = true
        autoplayPending = isPlayerVisible
        viewModelScope.launch {
            try {
                val stream = withContext(Dispatchers.IO) { streamResolver.resolve(episodeUrl, part) }
                preparePart(stream, PlaybackStatus.Ready(qualities, info.partCount, part))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Could not switch to part $part (${e.javaClass.simpleName})")
                _status.value = PlaybackStatus.Failed(e.message ?: "Part $part failed to load")
            } finally {
                partSwitchInFlight = false
            }
        }
        return true
    }

    private fun preparePart(stream: ResolvedStream, ready: PlaybackStatus.Ready) {
        player.setMediaItem(buildMediaItem(stream, ready.currentPart))
        _status.value = ready
        player.prepare()
        autoplayIfReady()
    }

    private fun autoplayIfReady() {
        if (!isPlayerVisible || !autoplayPending || _status.value !is PlaybackStatus.Ready) return
        autoplayPending = false
        player.play()
    }

    private fun advancePart() {
        val info = episodeInfo ?: return
        val current = (_status.value as? PlaybackStatus.Ready)?.currentPart ?: return
        val next = current + 1
        if (next > info.partCount) {
            Log.d(TAG, "Reached the last part ($current of ${info.partCount})")
            return
        }
        Log.d(TAG, "Part $current ended; advancing to part $next")
        selectPart(next)
    }

    override fun onCleared() {
        Log.d(TAG, "Releasing player")
        activePlayer?.release()
        activePlayer = null
    }

    private fun buildMediaItem(stream: ResolvedStream, part: Int) = MediaItem.Builder()
        .setUri(stream.playbackUrl)
        .setMimeType(stream.mimeType)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setExtras(Bundle().apply { putInt(EXTRA_PART, part) })
                .build(),
        )
        .build()

    private fun decodeEpisode(encoded: String?): String = checkNotNull(encoded) { "Missing episode argument" }
        .let {
            String(
                Base64.decode(it, Base64.URL_SAFE or Base64.NO_WRAP),
                Charsets.UTF_8,
            )
        }

    private companion object {
        const val TAG = "EpisodePlayback"
        const val EXTRA_PART = "com.pbs.tvshows.part"
    }
}
