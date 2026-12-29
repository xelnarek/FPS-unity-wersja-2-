package com.example.game.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.infernalDataStore by preferencesDataStore(name = "infernal_wave_prefs")

enum class TouchLayoutPreset(val label: String) {
    STANDARD("STD"),
    LEFT_HANDED("LEFT"),
    COMPACT("SM"),
    WIDE("WIDE")
}

enum class TouchVisibilityMode(val label: String) {
    AUTO("AUTO"),
    ALWAYS("ON"),
    HIDDEN("OFF")
}

enum class GamePhase {
    TITLE,
    PLAYING,
    PAUSED,
    DEAD
}

enum class DeathReason(val label: String) {
    NONE(""),
    ENEMY("SLAIN"),
    VOID("VOID")
}

data class ThreatMarker(
    val relAngleRad: Float,
    val urgency: Float,
    val kind: Int // 0 = normal/skull, 1 = projectile, 2 = centipede/gigapede, 3 = abomination
)

data class DeathBreakdown(
    val causeLabel: String = "",
    val totalKills: Int = 0,
    val squidKills: Int = 0,
    val skull1Kills: Int = 0,
    val skull2Kills: Int = 0,
    val centipedeKills: Int = 0,
    val gigapedeKills: Int = 0,
    val spiderKills: Int = 0,
    val eggKills: Int = 0,
    val cultistKills: Int = 0,
    val abominationKills: Int = 0,
    val tendrilKills: Int = 0,
    val gemsCollected: Int = 0,
    val waveReached: Int = 1,
    val peakTier: Int = 1,
    val perksTaken: Int = 0,
    val bestCombo: Int = 0
)

data class GameSettings(
    val bestTimeSeconds: Double = 0.0,
    val lookSensitivity: Float = 1.0f,
    val masterVolume: Float = 0.8f,
    val isMuted: Boolean = false,
    val fovDegrees: Float = 92f,
    val invertY: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val autoFireTouch: Boolean = false,
    val selectedSkinName: String = "EMBER",
    val unlockedSkins: Set<String> = setOf("EMBER"),
    val bestComboRecord: Int = 0,
    val touchPreset: TouchLayoutPreset = TouchLayoutPreset.STANDARD,
    val touchScale: Float = 1.0f,
    val touchOpacity: Float = 0.68f,
    val touchVisibility: TouchVisibilityMode = TouchVisibilityMode.AUTO
)

data class HudSnapshot(
    val phase: GamePhase = GamePhase.TITLE,
    val elapsedSeconds: Double = 0.0,
    val bestTimeSeconds: Double = 0.0,
    val isNewBest: Boolean = false,
    val deathReason: DeathReason = DeathReason.NONE,
    val deathBreakdown: DeathBreakdown = DeathBreakdown(),
    val powerTier: Int = 1,
    val totalGems: Int = 0,
    val nextTierGemsTarget: Int = 10,
    val homingCharges: Int = 0,
    val waveNumber: Int = 1,
    val totalKills: Int = 0,
    val activeWeaponName: String = "DAGGERS",
    val activeWeaponIndex: Int = 0,
    val secondaryWeaponName: String = "LANCE",
    val wardCharges: Int = 0,
    val overdriveRemaining: Float = 0f,
    val timeRiftRemaining: Float = 0f,
    val powerUpBanner: String = "",
    val powerUpBannerPulse: Float = 0f,
    val perkChoices: List<String> = emptyList(),
    val perkChoiceIds: List<String> = emptyList(),
    val perkChoiceDescs: List<String> = emptyList(),
    val hitMarkerPulse: Float = 0f,
    val weakPointPulse: Float = 0f,
    val levelUpPulse: Float = 0f,
    val shotPulse: Float = 0f,
    val activeInputIsTouch: Boolean = true,
    val isHomingTargetLocked: Boolean = false,
    val daggerJumpFlash: Float = 0f,
    val magnetActive: Boolean = false,
    val wormActive: Boolean = false,
    val wormLabel: String = "",
    val wormHpRatio: Float = 0f,
    val wormSegmentsLeft: Int = 0,
    val wormIsGigapede: Boolean = false,
    val comboCount: Int = 0,
    val comboTimerRatio: Float = 0f,
    val bestCombo: Int = 0,
    val playerSpeed: Float = 0f,
    val daggerJumpCharge: Float = 1f,
    val daggerJumpAimReady: Boolean = false,
    val voidEdgeDanger: Float = 0f,
    val threatMarkers: List<ThreatMarker> = emptyList(),
    val incomingAlert: String = "",
    val incomingAlertPulse: Float = 0f,
    val activeSkinName: String = "EMBER"
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val BEST_TIME = doublePreferencesKey("best_time_seconds")
        val SENSITIVITY = floatPreferencesKey("look_sensitivity")
        val VOLUME = floatPreferencesKey("master_volume")
        val MUTED = booleanPreferencesKey("audio_muted")
        val FOV = floatPreferencesKey("fov_degrees")
        val INVERT_Y = booleanPreferencesKey("invert_y")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val AUTO_FIRE_TOUCH = booleanPreferencesKey("auto_fire_touch")
        val SELECTED_SKIN = stringPreferencesKey("selected_weapon_skin")
        val UNLOCKED_SKINS = stringPreferencesKey("unlocked_weapon_skins")
        val BEST_COMBO = intPreferencesKey("best_combo_record")
        val TOUCH_PRESET = stringPreferencesKey("touch_layout_preset")
        val TOUCH_SCALE = floatPreferencesKey("touch_scale")
        val TOUCH_OPACITY = floatPreferencesKey("touch_opacity")
        val TOUCH_VISIBILITY = stringPreferencesKey("touch_visibility_mode")
    }

    val settingsFlow: Flow<GameSettings> = context.infernalDataStore.data
        .catch { e ->
            if (e is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw e
            }
        }
        .map { prefs -> prefs.toSettings() }

    private fun Preferences.toSettings(): GameSettings {
        val presetName = this[Keys.TOUCH_PRESET]
        val preset = TouchLayoutPreset.entries.firstOrNull { it.name == presetName }
            ?: TouchLayoutPreset.STANDARD
        val visName = this[Keys.TOUCH_VISIBILITY]
        val vis = TouchVisibilityMode.entries.firstOrNull { it.name == visName }
            ?: TouchVisibilityMode.AUTO
        val unlockedRaw = this[Keys.UNLOCKED_SKINS] ?: "EMBER"
        val unlockedSet = unlockedRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet().apply {
            add("EMBER")
        }
        val selected = this[Keys.SELECTED_SKIN] ?: "EMBER"
        return GameSettings(
            bestTimeSeconds = this[Keys.BEST_TIME] ?: 0.0,
            lookSensitivity = (this[Keys.SENSITIVITY] ?: 1.0f).coerceIn(0.35f, 2.5f),
            masterVolume = (this[Keys.VOLUME] ?: 0.8f).coerceIn(0f, 1f),
            isMuted = this[Keys.MUTED] ?: false,
            fovDegrees = (this[Keys.FOV] ?: 92f).coerceIn(70f, 115f),
            invertY = this[Keys.INVERT_Y] ?: false,
            hapticsEnabled = this[Keys.HAPTICS] ?: true,
            autoFireTouch = this[Keys.AUTO_FIRE_TOUCH] ?: false,
            selectedSkinName = if (selected in unlockedSet) selected else "EMBER",
            unlockedSkins = unlockedSet,
            bestComboRecord = this[Keys.BEST_COMBO] ?: 0,
            touchPreset = preset,
            touchScale = (this[Keys.TOUCH_SCALE] ?: 1.0f).coerceIn(0.75f, 1.35f),
            touchOpacity = (this[Keys.TOUCH_OPACITY] ?: 0.68f).coerceIn(0.25f, 1.0f),
            touchVisibility = vis
        )
    }

    suspend fun saveBestTimeIfGreater(timeSeconds: Double): Boolean {
        var updated = false
        context.infernalDataStore.edit { prefs ->
            val current = prefs[Keys.BEST_TIME] ?: 0.0
            if (timeSeconds > current) {
                prefs[Keys.BEST_TIME] = timeSeconds
                updated = true
            }
        }
        return updated
    }

    suspend fun unlockSkin(skinName: String) {
        context.infernalDataStore.edit { prefs ->
            val current = (prefs[Keys.UNLOCKED_SKINS] ?: "EMBER")
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
            current.add("EMBER")
            current.add(skinName)
            prefs[Keys.UNLOCKED_SKINS] = current.joinToString(",")
        }
    }

    suspend fun saveBestComboIfGreater(combo: Int) {
        context.infernalDataStore.edit { prefs ->
            val current = prefs[Keys.BEST_COMBO] ?: 0
            if (combo > current) prefs[Keys.BEST_COMBO] = combo
        }
    }

    suspend fun updateSettings(transform: (GameSettings) -> GameSettings) {
        context.infernalDataStore.edit { prefs ->
            val next = transform(prefs.toSettings())
            prefs[Keys.SENSITIVITY] = next.lookSensitivity.coerceIn(0.35f, 2.5f)
            prefs[Keys.VOLUME] = next.masterVolume.coerceIn(0f, 1f)
            prefs[Keys.MUTED] = next.isMuted
            prefs[Keys.FOV] = next.fovDegrees.coerceIn(70f, 115f)
            prefs[Keys.INVERT_Y] = next.invertY
            prefs[Keys.HAPTICS] = next.hapticsEnabled
            prefs[Keys.AUTO_FIRE_TOUCH] = next.autoFireTouch
            prefs[Keys.SELECTED_SKIN] = next.selectedSkinName
            prefs[Keys.UNLOCKED_SKINS] = next.unlockedSkins.ifEmpty { setOf("EMBER") }.joinToString(",")
            prefs[Keys.BEST_COMBO] = next.bestComboRecord
            prefs[Keys.TOUCH_PRESET] = next.touchPreset.name
            prefs[Keys.TOUCH_SCALE] = next.touchScale.coerceIn(0.75f, 1.35f)
            prefs[Keys.TOUCH_OPACITY] = next.touchOpacity.coerceIn(0.25f, 1.0f)
            prefs[Keys.TOUCH_VISIBILITY] = next.touchVisibility.name
        }
    }
}
