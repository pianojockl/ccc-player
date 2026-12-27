package org.pianojockl.cccplayer.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class UserSettings(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    private val safeData: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val selectedConference: Flow<String?> = safeData.map { it[KEY_CONFERENCE] }

    val volumePercent: Flow<Int> = safeData.map { (it[KEY_VOLUME] ?: DEFAULT_VOLUME).coerceIn(0, 200) }

    suspend fun setSelectedConference(acronym: String) {
        dataStore.edit { it[KEY_CONFERENCE] = acronym }
    }

    suspend fun setVolumePercent(percent: Int) {
        dataStore.edit { it[KEY_VOLUME] = percent.coerceIn(0, 200) }
    }

    companion object {
        const val DEFAULT_VOLUME = 100
        private val KEY_CONFERENCE = stringPreferencesKey("selected_conference")
        private val KEY_VOLUME = intPreferencesKey("volume_percent")
    }
}
