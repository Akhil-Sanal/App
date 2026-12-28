package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ResponseDetailLevel
import com.example.data.model.SightlinePreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sightlineDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sightline_preferences",
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val AUTO_WATCH_INTERVAL = intPreferencesKey("auto_watch_interval_seconds")
        val SPEAK_RESPONSES = booleanPreferencesKey("speak_responses")
        val SHOW_RETICLE = booleanPreferencesKey("show_reticle")
        val ENABLE_HAPTICS = booleanPreferencesKey("enable_haptics")
        val DEFAULT_FRONT_CAMERA = booleanPreferencesKey("default_front_camera")
        val DETAIL_LEVEL = stringPreferencesKey("detail_level")
    }

    val preferences: Flow<SightlinePreferences> = context.sightlineDataStore.data.map { prefs ->
        val detailRaw = prefs[Keys.DETAIL_LEVEL]
        val detailLevel = runCatching {
            if (detailRaw != null) ResponseDetailLevel.valueOf(detailRaw) else ResponseDetailLevel.CONCISE
        }.getOrDefault(ResponseDetailLevel.CONCISE)

        SightlinePreferences(
            autoWatchIntervalSeconds = (prefs[Keys.AUTO_WATCH_INTERVAL] ?: 5).coerceIn(3, 15),
            speakResponses = prefs[Keys.SPEAK_RESPONSES] ?: true,
            showReticle = prefs[Keys.SHOW_RETICLE] ?: true,
            enableHaptics = prefs[Keys.ENABLE_HAPTICS] ?: true,
            defaultFrontCamera = prefs[Keys.DEFAULT_FRONT_CAMERA] ?: false,
            detailLevel = detailLevel,
        )
    }

    suspend fun setAutoWatchInterval(seconds: Int) {
        context.sightlineDataStore.edit { it[Keys.AUTO_WATCH_INTERVAL] = seconds.coerceIn(3, 15) }
    }

    suspend fun setSpeakResponses(enabled: Boolean) {
        context.sightlineDataStore.edit { it[Keys.SPEAK_RESPONSES] = enabled }
    }

    suspend fun setShowReticle(enabled: Boolean) {
        context.sightlineDataStore.edit { it[Keys.SHOW_RETICLE] = enabled }
    }

    suspend fun setEnableHaptics(enabled: Boolean) {
        context.sightlineDataStore.edit { it[Keys.ENABLE_HAPTICS] = enabled }
    }

    suspend fun setDefaultFrontCamera(useFront: Boolean) {
        context.sightlineDataStore.edit { it[Keys.DEFAULT_FRONT_CAMERA] = useFront }
    }

    suspend fun setDetailLevel(level: ResponseDetailLevel) {
        context.sightlineDataStore.edit { it[Keys.DETAIL_LEVEL] = level.name }
    }
}
