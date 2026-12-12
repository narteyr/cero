package com.crunchy.cero.services.sync

import com.crunchy.cero.services.network.ConnectivityMonitor
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AutoSync @Inject constructor(
    private val syncService: SyncService,
    private val connectivity: ConnectivityMonitor,
    private val realtimeSync: RealtimeSync,
) {

    suspend fun runWhileVisible() = coroutineScope {
        launch { syncIfStale() }
        launch { realtimeSync.listen() }
        connectivity.isOnline
            .drop(1)
            .filter { it }
            .collect { syncService.sync() }
    }

    private suspend fun syncIfStale() {
        if (syncService.status.value == SyncStatus.Syncing) return
        if (System.currentTimeMillis() - syncService.lastSyncedAt < STALE_AFTER_MILLIS) return
        syncService.sync()
    }

    private companion object {
        const val STALE_AFTER_MILLIS = 30_000L
    }
}
