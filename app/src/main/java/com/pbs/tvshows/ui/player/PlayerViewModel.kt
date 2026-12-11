package com.pbs.tvshows.ui.player

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.pbs.tvshows.data.local.entity.Episode
import com.pbs.tvshows.data.repository.ShowRepository
import com.pbs.tvshows.ui.navigation.TvShowsDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class PlayerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
    repository: ShowRepository,
) : ViewModel() {

    private val episodeId: Long = checkNotNull(savedStateHandle[TvShowsDestinations.ARG_EPISODE_ID])

    private val _episode = MutableStateFlow<Episode?>(null)
    val episode: StateFlow<Episode?> = _episode.asStateFlow()

    val player: ExoPlayer by lazy {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    init {
        viewModelScope.launch {
            repository.getEpisode(episodeId)?.let { episode ->
                _episode.value = episode
                player.setMediaItem(MediaItem.fromUri(episode.streamUrl))
                player.prepare()
            }
        }
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}