package com.pbs.tvshows.ui.player

import android.content.Context
import android.util.Base64
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.pbs.tvshows.data.remote.AppDataSourceFactory
import com.pbs.tvshows.data.remote.StreamResolver
import com.pbs.tvshows.ui.navigation.TvShowsDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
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

    val player: ExoPlayer by lazy {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(context).setDataSourceFactory(dataSourceFactory),
            )
            .build()
            .apply { playWhenReady = true }
    }

    init {
        viewModelScope.launch {
            _status.value = try {
                // Stream tokens are short-lived: resolve fresh at play time,
                // never cache.
                val stream = withContext(Dispatchers.IO) { streamResolver.resolve(episodeUrl) }
                // Explicit MIME: synthetic megaplays-master:// URIs carry no
                // extension, and the factory needs it to pick the HLS source.
                player.setMediaItem(
                    MediaItem.Builder()
                        .setUri(stream.playbackUrl)
                        .setMimeType(MimeTypes.APPLICATION_M3U8)
                        .build(),
                )
                player.prepare()
                PlaybackStatus.Ready
            } catch (e: Exception) {
                PlaybackStatus.Failed(e.message ?: "Playback failed")
            }
        }
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }

    private fun decodeEpisode(encoded: String?): String =
        checkNotNull(encoded) { "Missing episode argument" }
            .let {
                String(
                    Base64.decode(it, Base64.URL_SAFE or Base64.NO_WRAP),
                    Charsets.UTF_8,
                )
            }
}