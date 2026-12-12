package com.crunchy.cero.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class Appearance { System, Dark, Light }

private val Context.appearanceDataStore by preferencesDataStore(name = "appearance_preferences")

@Singleton
class AppearancePreferences @Inject constructor(@ApplicationContext private val context: Context) {

    private val key = stringPreferencesKey("appearance")

    val appearance: Flow<Appearance> = context.appearanceDataStore.data.map { prefs ->
        Appearance.entries.find { it.name == prefs[key] } ?: Appearance.System
    }

    suspend fun setAppearance(appearance: Appearance) {
        context.appearanceDataStore.edit { prefs -> prefs[key] = appearance.name }
    }
}
