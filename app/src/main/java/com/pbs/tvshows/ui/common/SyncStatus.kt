package com.pbs.tvshows.ui.common

/** UI state of a background catalog/episode sync. */
sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Syncing : SyncStatus
    data class Failed(val message: String) : SyncStatus
}
