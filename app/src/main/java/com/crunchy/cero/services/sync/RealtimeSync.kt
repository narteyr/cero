package com.crunchy.cero.services.sync

import android.util.Log
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

@OptIn(FlowPreview::class)
@Singleton
class RealtimeSync @Inject constructor(
    private val supabase: SupabaseClient,
    private val syncService: SyncService,
) {

    suspend fun listen() {
        val channel = supabase.channel(CHANNEL)
        val changes = TABLES.map { name ->
            channel.postgresChangeFlow<PostgresAction>(schema = SCHEMA) { table = name }
        }.merge()
        try {
            channel.subscribe()
            changes.debounce(DEBOUNCE_MILLIS.milliseconds).collect { syncService.sync() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "realtime stopped: ${e.message}")
        } finally {
            withContext(NonCancellable) { supabase.realtime.removeChannel(channel) }
        }
    }

    private companion object {
        const val TAG = "RealtimeSync"
        const val CHANNEL = "group-changes"
        const val SCHEMA = "public"
        const val DEBOUNCE_MILLIS = 500L
        val TABLES = listOf("groups", "group_members", "expenses", "expense_shares")
    }
}
