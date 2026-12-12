package com.crunchy.cero.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

private val Context.syncCursorDataStore by preferencesDataStore(name = "sync_cursors")

enum class SyncTable { GROUPS, GROUP_MEMBERS, EXPENSES, EXPENSE_SHARES }

@Singleton
class SyncCursorStore @Inject constructor(@ApplicationContext private val context: Context) {

    private fun key(userId: String, table: SyncTable) =
        stringPreferencesKey("${table.name}:$userId:v${AppDatabase.VERSION}")

    suspend fun get(userId: String, table: SyncTable): String? =
        context.syncCursorDataStore.data.first()[key(userId, table)]

    suspend fun set(userId: String, table: SyncTable, cursor: String) {
        context.syncCursorDataStore.edit { prefs -> prefs[key(userId, table)] = cursor }
    }

    suspend fun clear() {
        context.syncCursorDataStore.edit { prefs -> prefs.clear() }
    }
}
