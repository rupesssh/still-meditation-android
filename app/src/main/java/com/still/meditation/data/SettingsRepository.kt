package com.still.meditation.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.still.meditation.model.AppThemeMode
import com.still.meditation.model.GuideVoice
import com.still.meditation.model.SoundTrack
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.stillDataStore: DataStore<Preferences> by preferencesDataStore(name = "still_prefs")

data class PersistedSettings(
    val themeMode: AppThemeMode = AppThemeMode.MORNING_LINEN,
    val durationMinutes: Int = 3,
    val voice: GuideVoice = GuideVoice.HINDI_BREATHING,
    val customVoiceUri: String? = null,
    val customVoiceName: String? = null,
    val soundTrack: SoundTrack = SoundTrack.RAIN_LEAVES,
    val useCustomAudio: Boolean = false,
    val customAudioUri: String? = null,
    val customAudioName: String? = null,
    val voiceVolume: Int = 78,
    val backgroundVolume: Int = 42,
    val softenDuringSpeech: Boolean = true
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val DURATION = intPreferencesKey("duration_min")
        val VOICE = stringPreferencesKey("guide_voice")
        val CUSTOM_VOICE_URI = stringPreferencesKey("custom_voice_uri")
        val CUSTOM_VOICE_NAME = stringPreferencesKey("custom_voice_name")
        val SOUND_ID = stringPreferencesKey("sound_id")
        val USE_CUSTOM = booleanPreferencesKey("use_custom_audio")
        val CUSTOM_URI = stringPreferencesKey("custom_audio_uri")
        val CUSTOM_NAME = stringPreferencesKey("custom_audio_name")
        val VOICE_VOL = intPreferencesKey("voice_volume")
        val BG_VOL = intPreferencesKey("background_volume")
        val DUCKING = booleanPreferencesKey("soften_during_speech")
    }

    val settingsFlow: Flow<PersistedSettings> = context.stillDataStore.data.map { prefs ->
        PersistedSettings(
            themeMode = prefs[Keys.THEME]?.let {
                runCatching { AppThemeMode.valueOf(it) }.getOrNull()
            } ?: AppThemeMode.MORNING_LINEN,
            durationMinutes = prefs[Keys.DURATION]?.takeIf { it in listOf(3, 5, 10) } ?: 3,
            voice = prefs[Keys.VOICE]?.let {
                runCatching { GuideVoice.valueOf(it) }.getOrNull()
            } ?: GuideVoice.HINDI_BREATHING,
            customVoiceUri = prefs[Keys.CUSTOM_VOICE_URI],
            customVoiceName = prefs[Keys.CUSTOM_VOICE_NAME],
            soundTrack = SoundTrack.fromId(prefs[Keys.SOUND_ID]),
            useCustomAudio = prefs[Keys.USE_CUSTOM] ?: false,
            customAudioUri = prefs[Keys.CUSTOM_URI],
            customAudioName = prefs[Keys.CUSTOM_NAME],
            voiceVolume = (prefs[Keys.VOICE_VOL] ?: 78).coerceIn(0, 100),
            backgroundVolume = (prefs[Keys.BG_VOL] ?: 42).coerceIn(0, 100),
            softenDuringSpeech = prefs[Keys.DUCKING] ?: true
        )
    }

    suspend fun saveTheme(mode: AppThemeMode) {
        context.stillDataStore.edit { it[Keys.THEME] = mode.name }
    }

    suspend fun saveDuration(minutes: Int) {
        context.stillDataStore.edit { it[Keys.DURATION] = minutes }
    }

    suspend fun saveVoice(voice: GuideVoice) {
        context.stillDataStore.edit { it[Keys.VOICE] = voice.name }
    }

    suspend fun saveCustomVoice(uri: String, name: String) {
        context.stillDataStore.edit {
            it[Keys.CUSTOM_VOICE_URI] = uri
            it[Keys.CUSTOM_VOICE_NAME] = name
            it[Keys.VOICE] = GuideVoice.CUSTOM.name
        }
    }

    suspend fun clearCustomVoice() {
        context.stillDataStore.edit {
            it.remove(Keys.CUSTOM_VOICE_URI)
            it.remove(Keys.CUSTOM_VOICE_NAME)
            it[Keys.VOICE] = GuideVoice.HINDI_BREATHING.name
        }
    }

    suspend fun saveSound(track: SoundTrack) {
        context.stillDataStore.edit {
            it[Keys.SOUND_ID] = track.id
            it[Keys.USE_CUSTOM] = false
        }
    }

    suspend fun saveCustomAudio(uri: String, name: String) {
        context.stillDataStore.edit {
            it[Keys.CUSTOM_URI] = uri
            it[Keys.CUSTOM_NAME] = name
            it[Keys.USE_CUSTOM] = true
        }
    }

    suspend fun clearCustomAudio() {
        context.stillDataStore.edit {
            it.remove(Keys.CUSTOM_URI)
            it.remove(Keys.CUSTOM_NAME)
            it[Keys.USE_CUSTOM] = false
        }
    }

    suspend fun saveVoiceVolume(volume: Int) {
        context.stillDataStore.edit { it[Keys.VOICE_VOL] = volume.coerceIn(0, 100) }
    }

    suspend fun saveBackgroundVolume(volume: Int) {
        context.stillDataStore.edit { it[Keys.BG_VOL] = volume.coerceIn(0, 100) }
    }

    suspend fun saveSoftenDuringSpeech(enabled: Boolean) {
        context.stillDataStore.edit { it[Keys.DUCKING] = enabled }
    }
}
