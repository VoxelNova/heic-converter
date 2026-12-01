package com.voxelnova.heicconverter

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class ConvertSettings(
    val quality: Int = FileNames.DEFAULT_QUALITY,
    val keepExif: Boolean = true,
)

class SettingsRepository(private val context: Context) {
    private val qualityKey = intPreferencesKey("quality")
    private val keepExifKey = booleanPreferencesKey("keep_exif")

    val settings: Flow<ConvertSettings> = context.dataStore.data.map { p ->
        ConvertSettings(
            quality = FileNames.clampQuality(p[qualityKey] ?: FileNames.DEFAULT_QUALITY),
            keepExif = p[keepExifKey] ?: true,
        )
    }

    suspend fun setQuality(value: Int) {
        context.dataStore.edit { it[qualityKey] = FileNames.clampQuality(value) }
    }

    suspend fun setKeepExif(value: Boolean) {
        context.dataStore.edit { it[keepExifKey] = value }
    }
}
