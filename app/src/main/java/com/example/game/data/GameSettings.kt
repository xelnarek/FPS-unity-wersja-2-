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
import com.example.game.engine.WeaponSlotStyle
import com.example.game.engine.WeaponStyleSlot
import com.example.game.engine.decodeWeaponStyles
import com.example.game.engine.defaultWeaponStyles
import com.example.game.engine.encodeWeaponStyles
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.infernalDataStore by preferencesDataStore(name = "infernal_wave_prefs")

enum class TouchLayoutPreset(val label: String) {
    STANDARD("STD"),
    LEFT_HANDED("LEWA"),
    COMPACT("MAŁY"),
    WIDE("SZER.")
}

enum class TouchVisibilityMode(val label: String) {
    AUTO("AUTO"),
    ALWAYS("WŁ."),
    HIDDEN("WYŁ.")
}

enum class GamePhase {
    TITLE,
    PLAYING,
    PAUSED,
    DEAD
}

enum class DeathReason(val label: String) {
    NONE(""),
    ENEMY("POLEGŁEŚ"),
    VOID("OTCHŁAŃ")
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

enum class MedalTier(val label: String, val thresholdSeconds: Double) {
    NONE("BRAK", 0.0),
    BRONZE("BRĄZ", 30.0),
    SILVER("SREBRO", 60.0),
    GOLD("ZŁOTO", 120.0),
    INFERNAL("PIEKIELNY", 180.0);

    companion object {
        fun fromSeconds(seconds: Double): MedalTier = when {
            seconds >= INFERNAL.thresholdSeconds -> INFERNAL
            seconds >= GOLD.thresholdSeconds -> GOLD
            seconds >= SILVER.thresholdSeconds -> SILVER
            seconds >= BRONZE.thresholdSeconds -> BRONZE
            else -> NONE
        }

        fun nextTargetFor(seconds: Double): MedalTier? = when {
            seconds < BRONZE.thresholdSeconds -> BRONZE
            seconds < SILVER.thresholdSeconds -> SILVER
            seconds < GOLD.thresholdSeconds -> GOLD
            seconds < INFERNAL.thresholdSeconds -> INFERNAL
            else -> null
        }
    }
}

data class RunRecord(
    val timeSeconds: Double,
    val kills: Int,
    val bestCombo: Int,
    val wave: Int
) {
    val medal: MedalTier
        get() = MedalTier.fromSeconds(timeSeconds)
}

data class GameSettings(
    val bestTimeSeconds: Double = 0.0,
    val lookSensitivity: Float = 1.0f,
    val sfxVolume: Float = 0.85f,
    val ambientVolume: Float = 0.65f,
    val isMuted: Boolean = false,
    val fovDegrees: Float = 92f,
    val invertY: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val autoFireTouch: Boolean = false,
    val crtFilterEnabled: Boolean = false,
    val selectedSkinName: String = "EMBER",
    val unlockedSkins: Set<String> = setOf("EMBER"),
    val weaponStyles: Map<WeaponStyleSlot, WeaponSlotStyle> = defaultWeaponStyles(),
    val bestComboRecord: Int = 0,
    val topRuns: List<RunRecord> = emptyList(),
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
    val activeWeaponName: String = "SZTYLETY",
    val activeWeaponIndex: Int = 0,
    val secondaryWeaponName: String = "LANCA",
    val secondaryWeaponIndex: Int = 1,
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
    val wormEnraged: Boolean = false,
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
    val activeSkinName: String = "EMBER",
    val runMedal: MedalTier = MedalTier.NONE
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val BEST_TIME = doublePreferencesKey("best_time_seconds")
        val SENSITIVITY = floatPreferencesKey("look_sensitivity")
        val VOLUME = floatPreferencesKey("master_volume")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val AMBIENT_VOLUME = floatPreferencesKey("ambient_volume")
        val MUTED = booleanPreferencesKey("audio_muted")
        val FOV = floatPreferencesKey("fov_degrees")
        val INVERT_Y = booleanPreferencesKey("invert_y")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val AUTO_FIRE_TOUCH = booleanPreferencesKey("auto_fire_touch")
        val CRT_FILTER = booleanPreferencesKey("crt_filter_enabled")
        val SELECTED_SKIN = stringPreferencesKey("selected_weapon_skin")
        val UNLOCKED_SKINS = stringPreferencesKey("unlocked_weapon_skins")
        val WEAPON_STYLES = stringPreferencesKey("weapon_styles_v1")
        val BEST_COMBO = intPreferencesKey("best_combo_record")
        val TOP_RUNS = stringPreferencesKey("top_runs_v1")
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
        val legacyVol = (this[Keys.VOLUME] ?: 0.85f).coerceIn(0f, 1f)
        val sfxVol = (this[Keys.SFX_VOLUME] ?: legacyVol).coerceIn(0f, 1f)
        val ambVol = (this[Keys.AMBIENT_VOLUME] ?: 0.65f).coerceIn(0f, 1f)
        return GameSettings(
            bestTimeSeconds = this[Keys.BEST_TIME] ?: 0.0,
            lookSensitivity = (this[Keys.SENSITIVITY] ?: 1.0f).coerceIn(0.35f, 2.5f),
            sfxVolume = sfxVol,
            ambientVolume = ambVol,
            isMuted = this[Keys.MUTED] ?: false,
            fovDegrees = (this[Keys.FOV] ?: 92f).coerceIn(70f, 115f),
            invertY = this[Keys.INVERT_Y] ?: false,
            hapticsEnabled = this[Keys.HAPTICS] ?: true,
            autoFireTouch = this[Keys.AUTO_FIRE_TOUCH] ?: false,
            crtFilterEnabled = this[Keys.CRT_FILTER] ?: false,
            selectedSkinName = if (selected in unlockedSet) selected else "EMBER",
            unlockedSkins = unlockedSet,
            weaponStyles = decodeWeaponStyles(this[Keys.WEAPON_STYLES]),
            bestComboRecord = this[Keys.BEST_COMBO] ?: 0,
            topRuns = decodeTopRuns(this[Keys.TOP_RUNS]),
            touchPreset = preset,
            touchScale = (this[Keys.TOUCH_SCALE] ?: 1.0f).coerceIn(0.75f, 1.35f),
            touchOpacity = (this[Keys.TOUCH_OPACITY] ?: 0.68f).coerceIn(0.25f, 1.0f),
            touchVisibility = vis
        )
    }

    private fun decodeTopRuns(raw: String?): List<RunRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split("|")
            if (parts.size < 4) return@mapNotNull null
            val time = parts[0].toDoubleOrNull() ?: return@mapNotNull null
            val kills = parts[1].toIntOrNull() ?: 0
            val combo = parts[2].toIntOrNull() ?: 0
            val wave = parts[3].toIntOrNull() ?: 1
            RunRecord(time, kills, combo, wave)
        }.sortedByDescending { it.timeSeconds }.take(5)
    }

    private fun encodeTopRuns(runs: List<RunRecord>): String {
        return runs.take(5).joinToString(";") {
            "${it.timeSeconds}|${it.kills}|${it.bestCombo}|${it.wave}"
        }
    }

    suspend fun saveRunRecord(record: RunRecord): List<RunRecord> {
        var updated: List<RunRecord> = emptyList()
        context.infernalDataStore.edit { prefs ->
            val current = decodeTopRuns(prefs[Keys.TOP_RUNS])
            updated = (current + record).sortedByDescending { it.timeSeconds }.take(5)
            prefs[Keys.TOP_RUNS] = encodeTopRuns(updated)
            val bestTime = prefs[Keys.BEST_TIME] ?: 0.0
            if (record.timeSeconds > bestTime) {
                prefs[Keys.BEST_TIME] = record.timeSeconds
            }
        }
        return updated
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
            prefs[Keys.SFX_VOLUME] = next.sfxVolume.coerceIn(0f, 1f)
            prefs[Keys.AMBIENT_VOLUME] = next.ambientVolume.coerceIn(0f, 1f)
            prefs[Keys.VOLUME] = next.sfxVolume.coerceIn(0f, 1f)
            prefs[Keys.MUTED] = next.isMuted
            prefs[Keys.FOV] = next.fovDegrees.coerceIn(70f, 115f)
            prefs[Keys.INVERT_Y] = next.invertY
            prefs[Keys.HAPTICS] = next.hapticsEnabled
            prefs[Keys.AUTO_FIRE_TOUCH] = next.autoFireTouch
            prefs[Keys.CRT_FILTER] = next.crtFilterEnabled
            prefs[Keys.SELECTED_SKIN] = next.selectedSkinName
            prefs[Keys.UNLOCKED_SKINS] = next.unlockedSkins.ifEmpty { setOf("EMBER") }.joinToString(",")
            prefs[Keys.WEAPON_STYLES] = encodeWeaponStyles(next.weaponStyles)
            prefs[Keys.BEST_COMBO] = next.bestComboRecord
            prefs[Keys.TOP_RUNS] = encodeTopRuns(next.topRuns)
            prefs[Keys.TOUCH_PRESET] = next.touchPreset.name
            prefs[Keys.TOUCH_SCALE] = next.touchScale.coerceIn(0.75f, 1.35f)
            prefs[Keys.TOUCH_OPACITY] = next.touchOpacity.coerceIn(0.25f, 1.0f)
            prefs[Keys.TOUCH_VISIBILITY] = next.touchVisibility.name
        }
    }
}
