package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.privacyDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "escudo_tilt_preferences"
)

class PrivacyPreferencesRepository(private val context: Context) {

    private object Keys {
        val TRIGGER_ANGLE = floatPreferencesKey("trigger_angle_deg")
        val FULL_ANGLE = floatPreferencesKey("full_privacy_angle_deg")
        val BLACKOUT_ANGLE = floatPreferencesKey("blackout_angle_deg")
        val MAX_OPACITY = floatPreferencesKey("max_opacity")
        val SIDE_MASK_PERCENT = intPreferencesKey("side_mask_width_percent")
        val MASK_MODE = stringPreferencesKey("mask_mode")
        val MICRO_LOUVERS = booleanPreferencesKey("micro_louvers_enabled")
        val AUTO_BLACKOUT = booleanPreferencesKey("auto_blackout_on_tilt")
        val KEEP_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val ACTIVE_PROFILE_NAME = stringPreferencesKey("active_profile_name")
        val CALIBRATED_PITCH = floatPreferencesKey("calibrated_pitch_deg")
        val CALIBRATED_ROLL = floatPreferencesKey("calibrated_roll_deg")
    }

    val configFlow: Flow<PrivacyConfig> = context.privacyDataStore.data.map { prefs ->
        val modeName = prefs[Keys.MASK_MODE] ?: PrivacyMaskMode.LATERAL.name
        val mode = runCatching { PrivacyMaskMode.valueOf(modeName) }
            .getOrDefault(PrivacyMaskMode.LATERAL)
        PrivacyConfig(
            triggerAngleDeg = prefs[Keys.TRIGGER_ANGLE] ?: 1.0f,
            fullPrivacyAngleDeg = prefs[Keys.FULL_ANGLE] ?: 16.0f,
            blackoutAngleDeg = prefs[Keys.BLACKOUT_ANGLE] ?: 48.0f,
            maxOpacity = prefs[Keys.MAX_OPACITY] ?: 0.90f,
            sideMaskWidthPercent = prefs[Keys.SIDE_MASK_PERCENT] ?: 34,
            maskMode = mode,
            microLouversEnabled = prefs[Keys.MICRO_LOUVERS] ?: true,
            autoBlackoutOnTilt = prefs[Keys.AUTO_BLACKOUT] ?: true,
            keepScreenAwake = prefs[Keys.KEEP_AWAKE] ?: true,
            activeProfileName = prefs[Keys.ACTIVE_PROFILE_NAME] ?: "Escudo 1° Ultra-Sensible",
            calibratedPitchDeg = prefs[Keys.CALIBRATED_PITCH] ?: 0f,
            calibratedRollDeg = prefs[Keys.CALIBRATED_ROLL] ?: 0f
        )
    }

    suspend fun saveConfig(config: PrivacyConfig) {
        context.privacyDataStore.edit { prefs ->
            prefs[Keys.TRIGGER_ANGLE] = config.triggerAngleDeg
            prefs[Keys.FULL_ANGLE] = config.fullPrivacyAngleDeg
            prefs[Keys.BLACKOUT_ANGLE] = config.blackoutAngleDeg
            prefs[Keys.MAX_OPACITY] = config.maxOpacity
            prefs[Keys.SIDE_MASK_PERCENT] = config.sideMaskWidthPercent
            prefs[Keys.MASK_MODE] = config.maskMode.name
            prefs[Keys.MICRO_LOUVERS] = config.microLouversEnabled
            prefs[Keys.AUTO_BLACKOUT] = config.autoBlackoutOnTilt
            prefs[Keys.KEEP_AWAKE] = config.keepScreenAwake
            prefs[Keys.ACTIVE_PROFILE_NAME] = config.activeProfileName
            prefs[Keys.CALIBRATED_PITCH] = config.calibratedPitchDeg
            prefs[Keys.CALIBRATED_ROLL] = config.calibratedRollDeg
        }
    }
}
