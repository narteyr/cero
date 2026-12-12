package com.crunchy.cero.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.activityDataStore by preferencesDataStore(name = "activity_preferences")

@Singleton
class ActivityPreferences @Inject constructor(@ApplicationContext private val context: Context) {

    private val lastSeenKey = longPreferencesKey("last_seen_at")

    val lastSeenAt: Flow<Long> = context.activityDataStore.data.map { prefs -> prefs[lastSeenKey] ?: 0L }

    suspend fun markSeen(at: Long = System.currentTimeMillis()) {
        context.activityDataStore.edit { prefs -> prefs[lastSeenKey] = at }
    }
}
