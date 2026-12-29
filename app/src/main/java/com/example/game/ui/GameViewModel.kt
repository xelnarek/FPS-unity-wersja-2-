package com.example.game.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.audio.GameHaptics
import com.example.game.audio.ProceduralAudioEngine
import com.example.game.data.GamePhase
import com.example.game.data.GameSettings
import com.example.game.data.HudSnapshot
import com.example.game.data.SettingsRepository
import com.example.game.data.TouchLayoutPreset
import com.example.game.data.TouchVisibilityMode
import com.example.game.engine.GameSimulation
import com.example.game.engine.InputController
import com.example.game.engine.WeaponSkin
import com.example.game.render.RetroGlRenderer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SettingsRepository(application.applicationContext)

    val input = InputController()
    val audio = ProceduralAudioEngine()
    val haptics = GameHaptics(application.applicationContext)

    private val _settings = MutableStateFlow(GameSettings())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    private val _hud = MutableStateFlow(HudSnapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    val simulation = GameSimulation(
        input = input,
        audio = audio,
        haptics = haptics,
        onBestTimeCandidate = { time ->
            viewModelScope.launch {
                val saved = repository.saveBestTimeIfGreater(time)
                if (saved) {
                    _settings.value = _settings.value.copy(bestTimeSeconds = time)
                }
            }
        },
        onPhaseChanged = { phase ->
            onPhaseUpdate?.invoke(phase)
        },
        onSkinUnlocked = { skin ->
            viewModelScope.launch {
                repository.unlockSkin(skin.name)
                val updated = _settings.value.unlockedSkins + skin.name
                _settings.value = _settings.value.copy(unlockedSkins = updated)
            }
        },
        onBestComboCandidate = { combo ->
            viewModelScope.launch {
                repository.saveBestComboIfGreater(combo)
                if (combo > _settings.value.bestComboRecord) {
                    _settings.value = _settings.value.copy(bestComboRecord = combo)
                }
            }
        }
    )

    val renderer = RetroGlRenderer(simulation)

    var onPhaseUpdate: ((GamePhase) -> Unit)? = null

    init {
        viewModelScope.launch {
            repository.settingsFlow.collect { s ->
                _settings.value = s
                applySettingsToEngine(s)
            }
        }
        // Poll simulation snapshot at ~30-60 Hz for crisp tabular timer display
        viewModelScope.launch {
            while (isActive) {
                _hud.value = simulation.latestHud
                delay(16L)
            }
        }
        audio.start()
    }

    private fun applySettingsToEngine(s: GameSettings) {
        simulation.bestTimeSeconds = maxOf(simulation.bestTimeSeconds, s.bestTimeSeconds)
        simulation.lookSensitivity = s.lookSensitivity
        simulation.fovDegrees = s.fovDegrees
        simulation.invertY = s.invertY
        simulation.autoFireTouch = s.autoFireTouch
        simulation.unlockedSkinNames = s.unlockedSkins + "EMBER"
        val resolvedSkin = WeaponSkin.entries.firstOrNull { it.name == s.selectedSkinName } ?: WeaponSkin.EMBER
        simulation.activeSkin = if (resolvedSkin.name in simulation.unlockedSkinNames) resolvedSkin else WeaponSkin.EMBER
        haptics.enabled = s.hapticsEnabled
        audio.masterVolume = s.masterVolume
        audio.isMuted = s.isMuted
    }

    fun startPlay() {
        simulation.startNewRun()
    }

    fun pauseGame() {
        simulation.setPaused(true)
    }

    fun resumeGame() {
        simulation.setPaused(false)
    }

    fun restartGame() {
        simulation.startNewRun()
    }

    fun setSensitivity(value: Float) {
        val clamped = value.coerceIn(0.35f, 2.5f)
        _settings.value = _settings.value.copy(lookSensitivity = clamped)
        simulation.lookSensitivity = clamped
        viewModelScope.launch { repository.updateSettings { it.copy(lookSensitivity = clamped) } }
    }

    fun setVolume(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        _settings.value = _settings.value.copy(masterVolume = clamped, isMuted = clamped <= 0.001f)
        audio.masterVolume = clamped
        audio.isMuted = clamped <= 0.001f
        viewModelScope.launch { repository.updateSettings { it.copy(masterVolume = clamped, isMuted = clamped <= 0.001f) } }
    }

    fun toggleMute() {
        val next = !_settings.value.isMuted
        _settings.value = _settings.value.copy(isMuted = next)
        audio.isMuted = next
        viewModelScope.launch { repository.updateSettings { it.copy(isMuted = next) } }
    }

    fun setFov(value: Float) {
        val clamped = value.coerceIn(70f, 115f)
        _settings.value = _settings.value.copy(fovDegrees = clamped)
        simulation.fovDegrees = clamped
        viewModelScope.launch { repository.updateSettings { it.copy(fovDegrees = clamped) } }
    }

    fun setInvertY(enabled: Boolean) {
        _settings.value = _settings.value.copy(invertY = enabled)
        simulation.invertY = enabled
        viewModelScope.launch { repository.updateSettings { it.copy(invertY = enabled) } }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        _settings.value = _settings.value.copy(hapticsEnabled = enabled)
        haptics.enabled = enabled
        viewModelScope.launch { repository.updateSettings { it.copy(hapticsEnabled = enabled) } }
    }

    fun setAutoFireTouch(enabled: Boolean) {
        _settings.value = _settings.value.copy(autoFireTouch = enabled)
        simulation.autoFireTouch = enabled
        viewModelScope.launch { repository.updateSettings { it.copy(autoFireTouch = enabled) } }
    }

    fun selectWeaponSkin(skin: WeaponSkin) {
        if (skin.name !in _settings.value.unlockedSkins && skin != WeaponSkin.EMBER) return
        _settings.value = _settings.value.copy(selectedSkinName = skin.name)
        simulation.activeSkin = skin
        viewModelScope.launch { repository.updateSettings { it.copy(selectedSkinName = skin.name) } }
    }

    fun selectPerk(id: String) {
        simulation.selectPerk(id)
    }

    fun cycleWeapon() {
        input.triggerCycleWeapon()
    }

    fun quickSwapWeapon() {
        input.triggerQuickSwapWeapon()
    }

    fun selectWeapon(index: Int) {
        input.triggerSelectWeapon(index)
    }

    fun setTouchPreset(preset: TouchLayoutPreset) {
        _settings.value = _settings.value.copy(touchPreset = preset)
        viewModelScope.launch { repository.updateSettings { it.copy(touchPreset = preset) } }
    }

    fun setTouchScale(scale: Float) {
        val clamped = scale.coerceIn(0.75f, 1.35f)
        _settings.value = _settings.value.copy(touchScale = clamped)
        viewModelScope.launch { repository.updateSettings { it.copy(touchScale = clamped) } }
    }

    fun setTouchOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0.25f, 1.0f)
        _settings.value = _settings.value.copy(touchOpacity = clamped)
        viewModelScope.launch { repository.updateSettings { it.copy(touchOpacity = clamped) } }
    }

    fun setTouchVisibility(mode: TouchVisibilityMode) {
        _settings.value = _settings.value.copy(touchVisibility = mode)
        viewModelScope.launch { repository.updateSettings { it.copy(touchVisibility = mode) } }
    }

    fun onHostPause() {
        audio.setPaused(true)
        if (simulation.phase == GamePhase.PLAYING) {
            simulation.setPaused(true)
        }
    }

    fun onHostResume() {
        if (simulation.phase != GamePhase.PAUSED) {
            audio.setPaused(false)
        }
    }

    override fun onCleared() {
        super.onCleared()
        audio.stop()
        renderer.release()
    }
}
