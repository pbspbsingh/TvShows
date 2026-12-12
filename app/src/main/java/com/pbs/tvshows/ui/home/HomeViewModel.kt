package com.pbs.tvshows.ui.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pbs.tvshows.data.local.entity.Channel
import com.pbs.tvshows.data.local.entity.Show
import com.pbs.tvshows.data.repository.ShowRepository
import com.pbs.tvshows.ui.common.SyncStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val channels: List<Channel> = emptyList(),
    val shows: List<Show> = emptyList(),
    val syncStatus: SyncStatus = SyncStatus.Idle,
)

@HiltViewModel
class HomeViewModel @Inject constructor(private val repository: ShowRepository) : ViewModel() {

    private val syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    private val isRunning = AtomicBoolean(false)
    private var hasRequestedInitialSync = false

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeChannels(),
        repository.observeShows(),
        syncStatus,
    ) { channels, shows, status ->
        HomeUiState(channels = channels, shows = shows, syncStatus = status)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = HomeUiState(),
    )

    /**
     * Called once on first composition. The repository applies the TTL:
     * network work happens only when the catalog is older than 24 h.
     */
    fun onFirstResume() {
        if (hasRequestedInitialSync) return
        hasRequestedInitialSync = true
        sync(force = false)
    }

    /** Top-bar refresh action: scrape again, ignoring the TTL. */
    fun forceRefresh() {
        sync(force = true)
    }

    private fun sync(force: Boolean) {
        if (!isRunning.compareAndSet(false, true)) return
        viewModelScope.launch {
            syncStatus.value = SyncStatus.Syncing
            try {
                repository.syncCatalog(force = force)
                syncStatus.value = SyncStatus.Idle
            } catch (e: Exception) {
                if (e !is CancellationException) Log.e(TAG, "Catalog sync failed (force=$force)", e)
                syncStatus.value = SyncStatus.Failed(e.message ?: "Catalog sync failed")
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
