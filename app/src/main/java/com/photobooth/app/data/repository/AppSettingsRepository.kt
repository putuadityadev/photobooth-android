package com.photobooth.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.photobooth.app.ui.screens.settings.AppSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

@Singleton
class AppSettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val MIRROR_PREVIEW = booleanPreferencesKey("mirror_preview")
    private val SHOW_GALLERY = booleanPreferencesKey("show_gallery")
    private val CAMERA_SOURCE = stringPreferencesKey("camera_source") // "back", "front", "external"
    private val EXTERNAL_CAMERA_ID = stringPreferencesKey("external_camera_id")

    fun getSettings(): Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            mirrorPreview = prefs[MIRROR_PREVIEW] ?: true,
            showGalleryOnFrontpage = prefs[SHOW_GALLERY] ?: true,
            cameraSource = prefs[CAMERA_SOURCE] ?: "front",
            externalCameraId = prefs[EXTERNAL_CAMERA_ID] ?: "",
        )
    }

    suspend fun setMirrorPreview(value: Boolean) {
        context.dataStore.edit { it[MIRROR_PREVIEW] = value }
    }

    suspend fun setShowGallery(value: Boolean) {
        context.dataStore.edit { it[SHOW_GALLERY] = value }
    }

    suspend fun setCameraSource(source: String) {
        context.dataStore.edit { it[CAMERA_SOURCE] = source }
    }

    suspend fun setExternalCameraId(id: String) {
        context.dataStore.edit { it[EXTERNAL_CAMERA_ID] = id }
    }

    suspend fun updateSettings(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[MIRROR_PREVIEW] = settings.mirrorPreview
            prefs[SHOW_GALLERY] = settings.showGalleryOnFrontpage
            prefs[CAMERA_SOURCE] = settings.cameraSource
            prefs[EXTERNAL_CAMERA_ID] = settings.externalCameraId
        }
    }
}
