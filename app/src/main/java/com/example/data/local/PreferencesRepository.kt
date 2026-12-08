package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ThemeMode
import com.example.data.model.VideoQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "download_zone_settings"
)

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val preferredQuality: VideoQuality = VideoQuality.ORIGINAL,
    val autoDownload: Boolean = false,
    val wifiOnlyDownloads: Boolean = false,
    val autoGenerateThumbnails: Boolean = true,
    val notificationsAllowed: Boolean = false,
    val userName: String = "Creator"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PREFERRED_QUALITY = stringPreferencesKey("preferred_quality")
        val AUTO_DOWNLOAD = booleanPreferencesKey("auto_download")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only_downloads")
        val AUTO_THUMBNAILS = booleanPreferencesKey("auto_generate_thumbnails")
        val NOTIFICATIONS_ALLOWED = booleanPreferencesKey("notifications_allowed")
        val USER_NAME = stringPreferencesKey("user_display_name")
    }

    val preferencesFlow: Flow<UserPreferences> = context.settingsDataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            preferredQuality = prefs[Keys.PREFERRED_QUALITY]
                ?.let { runCatching { VideoQuality.valueOf(it) }.getOrNull() }
                ?: VideoQuality.ORIGINAL,
            autoDownload = prefs[Keys.AUTO_DOWNLOAD] ?: false,
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY] ?: false,
            autoGenerateThumbnails = prefs[Keys.AUTO_THUMBNAILS] ?: true,
            notificationsAllowed = prefs[Keys.NOTIFICATIONS_ALLOWED] ?: false,
            userName = prefs[Keys.USER_NAME]?.takeIf { it.isNotBlank() } ?: "Creator"
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setPreferredQuality(quality: VideoQuality) {
        context.settingsDataStore.edit { it[Keys.PREFERRED_QUALITY] = quality.name }
    }

    suspend fun setAutoDownload(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_DOWNLOAD] = enabled }
    }

    suspend fun setWifiOnlyDownloads(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.WIFI_ONLY] = enabled }
    }

    suspend fun setAutoGenerateThumbnails(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_THUMBNAILS] = enabled }
    }

    suspend fun setNotificationsAllowed(allowed: Boolean) {
        context.settingsDataStore.edit { it[Keys.NOTIFICATIONS_ALLOWED] = allowed }
    }

    suspend fun setUserName(name: String) {
        val sanitized = name.trim().take(24).ifEmpty { "Creator" }
        context.settingsDataStore.edit { it[Keys.USER_NAME] = sanitized }
    }
}
