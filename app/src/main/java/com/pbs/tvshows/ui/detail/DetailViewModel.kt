package com.pbs.tvshows.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pbs.tvshows.data.local.entity.Episode
import com.pbs.tvshows.data.local.entity.Show
import com.pbs.tvshows.data.repository.ShowRepository
import com.pbs.tvshows.ui.navigation.TvShowsDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    repository: ShowRepository,
) : ViewModel() {

    private val showId: Long = checkNotNull(savedStateHandle[TvShowsDestinations.ARG_SHOW_ID])

    val show: StateFlow<Show?> = repository.observeShow(showId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null,
        )

    val episodes: StateFlow<List<Episode>> = repository.observeEpisodes(showId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList(),
        )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}