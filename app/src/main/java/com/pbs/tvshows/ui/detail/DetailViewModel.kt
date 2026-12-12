package com.pbs.tvshows.ui.detail

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pbs.tvshows.data.local.entity.Episode
import com.pbs.tvshows.data.local.entity.Show
import com.pbs.tvshows.data.repository.ShowRepository
import com.pbs.tvshows.ui.common.SyncStatus
import com.pbs.tvshows.ui.navigation.TvShowsDestinations
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class DetailViewModel @Inject constructor(savedStateHandle: SavedStateHandle, private val repository: ShowRepository) :
    ViewModel() {

    private val showSlug: String =
        checkNotNull(savedStateHandle[TvShowsDestinations.ARG_SHOW_SLUG])

    val show: StateFlow<Show?> = repository.observeShow(showSlug)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val episodes: StateFlow<List<Episode>> = repository.observeEpisodes(showSlug)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    private val isRunning = AtomicBoolean(false)

    init {
        // TTL applies: scrapes only when this show's episodes were last
        // synced more than 24 h ago (or never).
        sync(force = false)
    }

    /** Top-bar refresh action: scrape again, ignoring the TTL. */
    fun forceRefresh() {
        sync(force = true)
    }

    private fun sync(force: Boolean) {
        if (!isRunning.compareAndSet(false, true)) return
        viewModelScope.launch {
            _syncStatus.value = SyncStatus.Syncing
            try {
                repository.syncEpisodes(showSlug, force = force)
                _syncStatus.value = SyncStatus.Idle
            } catch (e: Exception) {
                if (e !is CancellationException) {
                    Log.e(
                        TAG,
                        "Episode sync failed for $showSlug (force=$force)",
                        e,
                    )
                }
                _syncStatus.value = SyncStatus.Failed(e.message ?: "Episode sync failed")
            } finally {
                isRunning.set(false)
            }
        }
    }

    private companion object {
        const val TAG = "CatalogSync"
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
