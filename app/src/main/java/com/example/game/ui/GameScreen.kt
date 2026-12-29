package com.example.game.ui

import android.content.Context
import android.opengl.GLSurfaceView
import android.os.Build
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.data.GamePhase
import com.example.game.data.MedalTier
import com.example.game.data.RunRecord
import com.example.game.data.TouchVisibilityMode
import com.example.game.engine.InputController
import com.example.game.render.RetroGlRenderer
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.AshBone
import com.example.ui.theme.BloodGem
import com.example.ui.theme.BoneIvory
import com.example.ui.theme.HomingViolet
import com.example.ui.theme.InfernalEmber
import com.example.ui.theme.InfernalGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameScreen(
    viewModel: GameViewModel,
    onRequestPointerCapture: () -> Unit,
    onReleasePointerCapture: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hud by viewModel.hud.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var showSkinGallery by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(hud.phase) {
        if (hud.phase != GamePhase.PAUSED) showSkinGallery = false
    }

    BackHandler(enabled = (hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.PAUSED) && !showSkinGallery) {
        if (hud.phase == GamePhase.PLAYING) {
            onReleasePointerCapture()
            viewModel.pauseGame()
        } else if (hud.phase == GamePhase.PAUSED) {
            viewModel.resumeGame()
        }
    }

    Box(modifier = modifier.fillMaxSize().background(AbyssBlack)) {
        // 480x270 nearest-neighbor OpenGL ES 3.0 arena surface
        AndroidView(
            factory = { ctx ->
                RetroGlSurfaceView(ctx, viewModel.renderer, viewModel.input)
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("game_gl_surface")
        )

        // Minimalist active-play HUD
        if (hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.PAUSED) {
            val showTouch = when (settings.touchVisibility) {
                TouchVisibilityMode.ALWAYS -> true
                TouchVisibilityMode.HIDDEN -> false
                TouchVisibilityMode.AUTO -> hud.activeInputIsTouch
            }
            if (showTouch && hud.phase == GamePhase.PLAYING && hud.perkChoices.isEmpty()) {
                TouchControlsOverlay(
                    settings = settings,
                    powerTier = hud.powerTier,
                    homingCharges = hud.homingCharges,
                    activeWeaponName = hud.activeWeaponName,
                    secondaryWeaponName = hud.secondaryWeaponName,
                    input = viewModel.input
                )
            }

            // Sharp tabular Timer + Compact Tactical Counters
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(top = 4.dp)
            ) {
                Text(
                    text = formatTime(hud.elapsedSeconds),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = MonoFontFamily,
                        fontSize = 24.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = when {
                        hud.levelUpPulse > 0.1f -> InfernalGold
                        hud.powerTier >= 4 -> HomingViolet
                        else -> BoneIvory
                    },
                    modifier = Modifier.testTag("hud_timer")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(AbyssBlack.copy(alpha = 0.48f), RoundedCornerShape(2.dp))
                        .border(1.dp, ObsidianBorder.copy(alpha = 0.7f), RoundedCornerShape(2.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    HudMiniStat(
                        label = stringResource(R.string.hud_tier),
                        value = "${hud.powerTier}",
                        valueColor = if (hud.powerTier >= 4) HomingViolet else InfernalGold,
                        tag = "hud_tier"
                    )
                    val gemLabel = if (hud.powerTier >= 3) stringResource(R.string.hud_homing) else stringResource(R.string.hud_gems)
                    val gemVal = when {
                        hud.powerTier == 1 || hud.powerTier == 2 -> "${hud.totalGems}/${hud.nextTierGemsTarget}"
                        hud.powerTier == 3 -> "${hud.homingCharges}/150"
                        else -> "${hud.homingCharges}"
                    }
                    HudMiniStat(
                        label = gemLabel,
                        value = gemVal,
                        valueColor = if (hud.magnetActive) InfernalGold else BloodGem,
                        tag = "hud_gems"
                    )
                    HudMiniStat(
                        label = stringResource(R.string.hud_wave),
                        value = "${hud.waveNumber}",
                        valueColor = BoneIvory,
                        tag = "hud_wave"
                    )
                    HudMiniStat(
                        label = stringResource(R.string.hud_kills),
                        value = "${hud.totalKills}",
                        valueColor = InfernalEmber,
                        tag = "hud_kills"
                    )
                    if (hud.wardCharges > 0) {
                        HudMiniStat(
                            label = stringResource(R.string.hud_ward),
                            value = "${hud.wardCharges}",
                            valueColor = MaterialTheme.colorScheme.secondary,
                            tag = "hud_ward"
                        )
                    }
                }

                // Weapon badge (tappable to cycle) + active Power-Up timers
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(28.dp)
                            .background(ObsidianSurface.copy(alpha = 0.72f), RoundedCornerShape(2.dp))
                            .border(1.dp, InfernalGold.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
                            .clickable { viewModel.cycleWeapon() }
                            .padding(horizontal = 8.dp)
                            .testTag("hud_weapon_badge")
                    ) {
                        Text(
                            text = "${stringResource(R.string.hud_weapon)}: ${hud.activeWeaponName}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp
                            ),
                            color = InfernalGold
                        )
                    }
                    // Instant Quick-Swap HUD chip (Primary Daggers <-> Secondary Tier Weapon)
                    val isOnPrimary = hud.activeWeaponName == "DAGGERS"
                    val swapTargetShort = if (isOnPrimary) {
                        if (hud.secondaryWeaponName == "SCYTHE") "SCY" else "LNC"
                    } else {
                        "DAG"
                    }
                    val swapAccent = if (isOnPrimary) HomingViolet else InfernalEmber
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(28.dp)
                            .background(ObsidianSurface.copy(alpha = 0.78f), RoundedCornerShape(2.dp))
                            .border(1.dp, swapAccent.copy(alpha = 0.85f), RoundedCornerShape(2.dp))
                            .clickable { viewModel.quickSwapWeapon() }
                            .padding(horizontal = 7.dp)
                            .testTag("hud_quick_swap_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = stringResource(R.string.action_quick_swap),
                            tint = swapAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = swapTargetShort,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = swapAccent
                        )
                    }
                    if (hud.overdriveRemaining > 0.05f) {
                        Text(
                            text = "${stringResource(R.string.hud_overdrive)} ${String.format(Locale.US, "%.1fs", hud.overdriveRemaining)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontSize = 10.sp),
                            color = InfernalGold,
                            modifier = Modifier
                                .background(AbyssBlack.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("hud_overdrive_badge")
                        )
                    }
                    if (hud.timeRiftRemaining > 0.05f) {
                        Text(
                            text = "${stringResource(R.string.hud_timerift)} ${String.format(Locale.US, "%.1fs", hud.timeRiftRemaining)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontSize = 10.sp),
                            color = HomingViolet,
                            modifier = Modifier
                                .background(AbyssBlack.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("hud_timerift_badge")
                        )
                    }
                }

                // Active Centipede / Gigapede boss HP bar
                if (hud.wormActive) {
                    val barAccent = when {
                        hud.wormEnraged -> BloodGem
                        hud.wormIsGigapede -> InfernalGold
                        else -> BloodGem
                    }
                    val barBorder = when {
                        hud.wormEnraged -> BloodGem
                        hud.wormIsGigapede -> InfernalEmber
                        else -> ObsidianBorder
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .widthIn(min = 188.dp, max = 264.dp)
                            .background(AbyssBlack.copy(alpha = 0.72f), RoundedCornerShape(2.dp))
                            .border(if (hud.wormEnraged) 2.dp else 1.dp, barBorder.copy(alpha = 0.9f), RoundedCornerShape(2.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("hud_worm_hp_bar")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (hud.wormEnraged) "${hud.wormLabel} · ${stringResource(R.string.hud_enraged)}" else hud.wormLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontSize = 9.sp,
                                    letterSpacing = 1.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = barAccent
                            )
                            Text(
                                text = "${hud.wormSegmentsLeft} ${stringResource(R.string.hud_segs)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontSize = 9.sp
                                ),
                                color = BoneIvory.copy(alpha = 0.88f)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .background(ObsidianSurface.copy(alpha = 0.9f), RoundedCornerShape(1.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(hud.wormHpRatio.coerceIn(0f, 1f))
                                    .height(6.dp)
                                    .background(barAccent, RoundedCornerShape(1.dp))
                            )
                        }
                    }
                }

                if (hud.incomingAlertPulse > 0.05f && hud.incomingAlert.isNotEmpty() && hud.perkChoices.isEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    IncomingAlertBanner(
                        text = hud.incomingAlert,
                        pulse = hud.incomingAlertPulse
                    )
                }

                if (settings.bestTimeSeconds > 0.0) {
                    Text(
                        text = "${stringResource(R.string.hud_best)} ${formatTime(settings.bestTimeSeconds)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = AshBone.copy(alpha = 0.78f),
                        modifier = Modifier.testTag("hud_best_time")
                    )
                }
            }

            // Transient Power-Up / Perk / Weapon banner flash
            if (hud.powerUpBannerPulse > 0.05f && hud.powerUpBanner.isNotEmpty() && hud.perkChoices.isEmpty()) {
                Text(
                    text = hud.powerUpBanner,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MonoFontFamily,
                        letterSpacing = 3.sp
                    ),
                    color = InfernalGold.copy(alpha = hud.powerUpBannerPulse.coerceIn(0f, 1f)),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 110.dp)
                        .testTag("hud_banner")
                )
            }

            // Pause IconButton (top-right, or top-left for Lefty preset)
            IconButton(
                onClick = {
                    onReleasePointerCapture()
                    viewModel.pauseGame()
                },
                modifier = Modifier
                    .align(
                        if (settings.touchPreset == com.example.game.data.TouchLayoutPreset.LEFT_HANDED)
                            Alignment.TopStart
                        else Alignment.TopEnd
                    )
                    .safeDrawingPadding()
                    .padding(6.dp)
                    .testTag("hud_pause_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Pause,
                    contentDescription = stringResource(R.string.action_pause),
                    tint = BoneIvory.copy(alpha = 0.85f),
                    modifier = Modifier.size(26.dp)
                )
            }

            // Void-edge danger vignette & radial off-screen threat arcs
            if (hud.phase == GamePhase.PLAYING && hud.perkChoices.isEmpty()) {
                VoidEdgeWarningOverlay(danger = hud.voidEdgeDanger)

                ComboHudBadge(
                    comboCount = hud.comboCount,
                    comboTimerRatio = hud.comboTimerRatio,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .safeDrawingPadding()
                        .padding(end = 18.dp, bottom = 84.dp)
                )

                SpeedDaggerJumpGauge(
                    speed = hud.playerSpeed,
                    djCharge = hud.daggerJumpCharge,
                    djAimReady = hud.daggerJumpAimReady,
                    djFlash = hud.daggerJumpFlash,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .safeDrawingPadding()
                        .padding(bottom = 10.dp)
                )

                ThreatArcIndicator(
                    threats = hud.threatMarkers,
                    modifier = Modifier.align(Alignment.Center)
                )

                MicroCrosshair(
                    hitPulse = hud.hitMarkerPulse,
                    weakPulse = hud.weakPointPulse,
                    shotPulse = hud.shotPulse,
                    homingLocked = hud.isHomingTargetLocked,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Wave Milestone 1-of-3 Perk Picker Overlay
            if (hud.phase == GamePhase.PLAYING && hud.perkChoices.isNotEmpty()) {
                androidx.compose.runtime.LaunchedEffect(hud.perkChoices) {
                    onReleasePointerCapture()
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AbyssBlack.copy(alpha = 0.78f))
                        .safeDrawingPadding()
                        .padding(horizontal = 20.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.widthIn(max = 660.dp).fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.perk_choose_title),
                            style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 3.sp),
                            color = InfernalGold,
                            modifier = Modifier.testTag("perk_picker_title")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            hud.perkChoices.forEachIndexed { idx, title ->
                                val id = hud.perkChoiceIds.getOrNull(idx).orEmpty()
                                val desc = hud.perkChoiceDescs.getOrNull(idx).orEmpty()
                                Column(
                                    verticalArrangement = Arrangement.SpaceBetween,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(132.dp)
                                        .background(ObsidianElevated.copy(alpha = 0.96f), RoundedCornerShape(4.dp))
                                        .border(1.dp, InfernalEmber.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
                                        .clickable {
                                            viewModel.selectPerk(id)
                                            onRequestPointerCapture()
                                        }
                                        .padding(12.dp)
                                        .testTag("perk_card_$idx")
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = MonoFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = InfernalGold
                                    )
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = BoneIvory.copy(alpha = 0.9f)
                                    )
                                    Text(
                                        text = "SELECT",
                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                                        color = InfernalEmber
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Title Overlay floating over live rotating 3D obsidian arena
        AnimatedVisibility(
            visible = hud.phase == GamePhase.TITLE,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, AbyssBlack.copy(alpha = 0.72f))
                        )
                    )
                    .safeDrawingPadding()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text(
                        text = stringResource(R.string.title_main),
                        style = MaterialTheme.typography.displayLarge,
                        color = BoneIvory
                    )
                    Text(
                        text = stringResource(R.string.title_sub),
                        style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 6.sp),
                        color = InfernalEmber
                    )
                    Spacer(Modifier.height(14.dp))
                    if (settings.bestTimeSeconds > 0.0) {
                        val bestMedal = MedalTier.fromSeconds(settings.bestTimeSeconds)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${stringResource(R.string.hud_best)}  ${formatTime(settings.bestTimeSeconds)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = InfernalGold
                            )
                            if (bestMedal != MedalTier.NONE) {
                                MedalBadge(tier = bestMedal, tag = "title_best_medal")
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        if (settings.topRuns.isNotEmpty()) {
                            TopRunsStrip(
                                runs = settings.topRuns,
                                tag = "title_top_runs"
                            )
                            Spacer(Modifier.height(14.dp))
                        } else {
                            Spacer(Modifier.height(8.dp))
                        }
                    } else {
                        Spacer(Modifier.height(10.dp))
                    }
                    Button(
                        onClick = {
                            viewModel.startPlay()
                            onRequestPointerCapture()
                        },
                        shape = RoundedCornerShape(2.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = InfernalEmber),
                        modifier = Modifier
                            .height(52.dp)
                            .width(184.dp)
                            .border(1.dp, InfernalGold.copy(alpha = 0.65f), RoundedCornerShape(2.dp))
                            .testTag("title_play_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.action_play),
                            tint = AbyssBlack
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_play),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AbyssBlack
                        )
                    }
                }
            }
        }

        // Pause & Settings Overlay
        AnimatedVisibility(
            visible = hud.phase == GamePhase.PAUSED && !showSkinGallery,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            PauseSettingsOverlay(
                settings = settings,
                onResume = {
                    showSkinGallery = false
                    viewModel.resumeGame()
                    onRequestPointerCapture()
                },
                onRestart = {
                    showSkinGallery = false
                    viewModel.restartGame()
                    onRequestPointerCapture()
                },
                onSensitivityChange = viewModel::setSensitivity,
                onSfxVolumeChange = viewModel::setSfxVolume,
                onAmbientVolumeChange = viewModel::setAmbientVolume,
                onToggleMute = viewModel::toggleMute,
                onFovChange = viewModel::setFov,
                onInvertYChange = viewModel::setInvertY,
                onHapticsChange = viewModel::setHapticsEnabled,
                onAutoFireChange = viewModel::setAutoFireTouch,
                onCrtFilterChange = viewModel::setCrtFilter,
                onSkinSelect = viewModel::selectWeaponSkin,
                onOpenSkinGallery = { showSkinGallery = true },
                onPresetChange = viewModel::setTouchPreset,
                onScaleChange = viewModel::setTouchScale,
                onOpacityChange = viewModel::setTouchOpacity,
                onVisibilityChange = viewModel::setTouchVisibility
            )
        }

        // Dedicated 3D Rotating Weapon Skin Challenge Gallery
        AnimatedVisibility(
            visible = hud.phase == GamePhase.PAUSED && showSkinGallery,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            WeaponSkinGalleryOverlay(
                settings = settings,
                onSelectSkin = viewModel::selectWeaponSkin,
                onSelectSlotPreset = viewModel::selectSlotPreset,
                onUpdateSlotRgb = viewModel::updateSlotRgb,
                onUpdateSlotTrail = viewModel::updateSlotTrail,
                onApplyStyleToDaggers = viewModel::applyStyleToDaggerTiers,
                onApplyStyleToAll = viewModel::applyStyleToAllSlots,
                onResetSlotStyle = viewModel::resetSlotStyle,
                onClose = { showSkinGallery = false }
            )
        }

        // Instant Death Overlay
        AnimatedVisibility(
            visible = hud.phase == GamePhase.DEAD,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(AbyssBlack.copy(alpha = 0.62f))
                    .safeDrawingPadding()
            ) {
                val db = hud.deathBreakdown
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = hud.deathReason.label.ifEmpty { stringResource(R.string.hud_slain) },
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp, letterSpacing = 8.sp),
                        color = BloodGem
                    )
                    if (db.causeLabel.isNotEmpty()) {
                        Text(
                            text = db.causeLabel,
                            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
                            color = InfernalEmber,
                            modifier = Modifier.testTag("death_cause_label")
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = formatTime(hud.elapsedSeconds),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontSize = 32.sp
                        ),
                        color = BoneIvory,
                        modifier = Modifier.testTag("death_final_time")
                    )
                    if (hud.isNewBest) {
                        Text(
                            text = stringResource(R.string.hud_new_best),
                            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 3.sp),
                            color = InfernalGold,
                            modifier = Modifier.testTag("death_new_best_badge")
                        )
                    } else if (settings.bestTimeSeconds > 0.0) {
                        Text(
                            text = "${stringResource(R.string.hud_best)} ${formatTime(settings.bestTimeSeconds)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AshBone
                        )
                    }
                    val nextMedal = MedalTier.nextTargetFor(hud.elapsedSeconds)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        MedalBadge(tier = hud.runMedal, tag = "death_medal_badge")
                        if (nextMedal != null) {
                            val remain = (nextMedal.thresholdSeconds - hud.elapsedSeconds).coerceAtLeast(0.0)
                            Text(
                                text = "${stringResource(R.string.hud_next_medal)}: ${nextMedal.label} (+${String.format(Locale.US, "%.1fs", remain)})",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontSize = 10.sp
                                ),
                                color = AshBone,
                                modifier = Modifier.testTag("death_next_medal")
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    // Primary run stats strip
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .background(ObsidianSurface.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(4.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("death_stats_summary")
                    ) {
                        HudMiniStat(stringResource(R.string.hud_kills), "${db.totalKills}", InfernalEmber, "death_kills")
                        HudMiniStat(stringResource(R.string.hud_gems), "${db.gemsCollected}", BloodGem, "death_gems")
                        HudMiniStat(stringResource(R.string.hud_wave), "${db.waveReached}", BoneIvory, "death_wave")
                        HudMiniStat(stringResource(R.string.hud_tier), "${db.peakTier}", InfernalGold, "death_tier")
                        HudMiniStat(stringResource(R.string.hud_perks), "${db.perksTaken}", HomingViolet, "death_perks")
                    }

                    // Per-enemy kill breakdown (compact flow chips)
                    val breakdownItems = buildList {
                        if (db.skull1Kills > 0) add("SKULL I" to db.skull1Kills)
                        if (db.skull2Kills > 0) add("SKULL II" to db.skull2Kills)
                        if (db.squidKills > 0) add("SQUID" to db.squidKills)
                        if (db.centipedeKills > 0) add("CENTIPEDE" to db.centipedeKills)
                        if (db.gigapedeKills > 0) add("GIGAPEDE" to db.gigapedeKills)
                        if (db.spiderKills > 0) add("SPIDER" to db.spiderKills)
                        if (db.eggKills > 0) add("EGG" to db.eggKills)
                        if (db.cultistKills > 0) add("ACOLYTE" to db.cultistKills)
                        if (db.abominationKills > 0) add("ELDER EYE" to db.abominationKills)
                        if (db.tendrilKills > 0) add("TENDRIL" to db.tendrilKills)
                        if (db.bestCombo > 1) add("MAX COMBO" to db.bestCombo)
                    }
                    if (breakdownItems.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            breakdownItems.forEach { (name, count) ->
                                Text(
                                    text = "$name: $count",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontSize = 10.sp
                                    ),
                                    color = AshBone,
                                    modifier = Modifier
                                        .background(AbyssBlack.copy(alpha = 0.65f), RoundedCornerShape(2.dp))
                                        .border(1.dp, ObsidianBorder.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (settings.topRuns.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        TopRunsStrip(
                            runs = settings.topRuns,
                            highlightTime = hud.elapsedSeconds,
                            tag = "death_top_runs"
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            viewModel.restartGame()
                            onRequestPointerCapture()
                        },
                        shape = RoundedCornerShape(2.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = InfernalEmber),
                        modifier = Modifier
                            .height(50.dp)
                            .width(204.dp)
                            .testTag("death_restart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.action_restart),
                            tint = AbyssBlack
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.hud_restart_hint),
                            style = MaterialTheme.typography.labelLarge,
                            color = AbyssBlack
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HudMiniStat(
    label: String,
    value: String,
    valueColor: Color,
    tag: String
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.testTag(tag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = AshBone
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            ),
            color = valueColor
        )
    }
}

@Composable
private fun MicroCrosshair(
    hitPulse: Float,
    weakPulse: Float,
    shotPulse: Float,
    homingLocked: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(32.dp)) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val gap = 4.dp.toPx() + shotPulse * 3.dp.toPx()
        val arm = 3.dp.toPx()
        val col = when {
            weakPulse > 0.1f -> BloodGem
            hitPulse > 0.1f -> InfernalGold
            homingLocked -> HomingViolet
            else -> BoneIvory.copy(alpha = 0.85f)
        }
        val stroke = if (hitPulse > 0.1f || weakPulse > 0.1f) 2.dp.toPx() else 1.2.dp.toPx()
        drawLine(col, Offset(cx - gap - arm, cy), Offset(cx - gap, cy), strokeWidth = stroke)
        drawLine(col, Offset(cx + gap, cy), Offset(cx + gap + arm, cy), strokeWidth = stroke)
        drawLine(col, Offset(cx, cy - gap - arm), Offset(cx, cy - gap), strokeWidth = stroke)
        drawLine(col, Offset(cx, cy + gap), Offset(cx, cy + gap + arm), strokeWidth = stroke)
        drawCircle(col, radius = 1.1.dp.toPx(), center = Offset(cx, cy))
    }
}

private fun formatTime(seconds: Double): String {
    return String.format(Locale.US, "%.3f", seconds.coerceAtLeast(0.0))
}

@Composable
private fun medalColor(tier: MedalTier): Color = when (tier) {
    MedalTier.BRONZE -> InfernalEmber
    MedalTier.SILVER -> BoneIvory
    MedalTier.GOLD -> InfernalGold
    MedalTier.INFERNAL -> BloodGem
    MedalTier.NONE -> AshBone
}

@Composable
private fun MedalBadge(tier: MedalTier, tag: String) {
    val accent = medalColor(tier)
    Text(
        text = tier.label,
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = MonoFontFamily,
            fontSize = 9.sp,
            letterSpacing = 1.4.sp,
            fontWeight = FontWeight.Bold
        ),
        color = accent,
        modifier = Modifier
            .background(accent.copy(alpha = 0.14f), RoundedCornerShape(2.dp))
            .border(1.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(2.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .testTag(tag)
    )
}

@Composable
private fun TopRunsStrip(
    runs: List<RunRecord>,
    highlightTime: Double? = null,
    tag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .widthIn(min = 250.dp, max = 330.dp)
            .background(ObsidianSurface.copy(alpha = 0.78f), RoundedCornerShape(3.dp))
            .border(1.dp, ObsidianBorder.copy(alpha = 0.8f), RoundedCornerShape(3.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(tag)
    ) {
        Text(
            text = stringResource(R.string.hud_top_runs),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFontFamily,
                fontSize = 9.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Bold
            ),
            color = InfernalGold
        )
        runs.take(5).forEachIndexed { idx, run ->
            val isCurrent = highlightTime != null && kotlin.math.abs(run.timeSeconds - highlightTime) < 0.0005
            val tierColor = medalColor(run.medal)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isCurrent) InfernalGold.copy(alpha = 0.14f) else Color.Transparent,
                        RoundedCornerShape(2.dp)
                    )
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${idx + 1}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontSize = 9.sp),
                    color = if (isCurrent) InfernalGold else AshBone
                )
                Text(
                    text = formatTime(run.timeSeconds),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isCurrent) InfernalGold else BoneIvory
                )
                Text(
                    text = "W${run.wave} · ${run.kills}K",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontSize = 9.sp),
                    color = AshBone
                )
                Text(
                    text = run.medal.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = tierColor
                )
            }
        }
    }
}

/**
 * Custom GLSurfaceView enabling OpenGL ES 3.0 with native Pointer Capture,
 * mouse buttons, keyboard events, and gamepad analog sticks.
 */
private class RetroGlSurfaceView(
    context: Context,
    renderer: RetroGlRenderer,
    private val input: InputController
) : GLSurfaceView(context) {
    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 0, 16, 0)
        preserveEGLContextOnPause = true
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
        isFocusable = true
        isFocusableInTouchMode = true
    }

    private var lastDragX = 0f
    private var lastDragY = 0f
    private var draggingMouse = false

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val isMouse = (event.source and InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE
        val captured = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && hasPointerCapture()
        if (isMouse && !captured) {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    draggingMouse = true
                    lastDragX = event.x
                    lastDragY = event.y
                    if (event.buttonState and MotionEvent.BUTTON_SECONDARY != 0) {
                        input.setMouseHoming(true)
                    } else {
                        input.setMouseFire(true)
                    }
                }
                MotionEvent.ACTION_MOVE -> {
                    if (draggingMouse) {
                        val dx = event.x - lastDragX
                        val dy = event.y - lastDragY
                        lastDragX = event.x
                        lastDragY = event.y
                        input.addMouseLookDelta(dx, dy)
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    draggingMouse = false
                    input.setMouseFire(false)
                    input.setMouseHoming(false)
                }
            }
            return true
        }
        return super.onTouchEvent(event)
    }

    override fun onCapturedPointerEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE, MotionEvent.ACTION_HOVER_MOVE -> {
                input.addMouseLookDelta(event.x, event.y)
            }
            MotionEvent.ACTION_BUTTON_PRESS -> {
                if (event.actionButton == MotionEvent.BUTTON_PRIMARY) input.setMouseFire(true)
                if (event.actionButton == MotionEvent.BUTTON_SECONDARY) input.setMouseHoming(true)
            }
            MotionEvent.ACTION_BUTTON_RELEASE -> {
                if (event.actionButton == MotionEvent.BUTTON_PRIMARY) input.setMouseFire(false)
                if (event.actionButton == MotionEvent.BUTTON_SECONDARY) input.setMouseHoming(false)
            }
            MotionEvent.ACTION_DOWN -> input.setMouseFire(true)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                input.setMouseFire(false)
                input.setMouseHoming(false)
            }
        }
        return true
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        val src = event.source
        if ((src and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK &&
            event.action == MotionEvent.ACTION_MOVE
        ) {
            val moveX = event.getAxisValue(MotionEvent.AXIS_X)
            val moveY = event.getAxisValue(MotionEvent.AXIS_Y)
            val lookX = event.getAxisValue(MotionEvent.AXIS_Z)
            val lookY = event.getAxisValue(MotionEvent.AXIS_RZ)
            input.setGamepadAxes(moveX, moveY, lookX, lookY)

            val rt = maxOf(
                event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
                event.getAxisValue(MotionEvent.AXIS_GAS)
            )
            val lt = maxOf(
                event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
                event.getAxisValue(MotionEvent.AXIS_BRAKE)
            )
            input.setGamepadFire(rt > 0.35f)
            input.setGamepadHoming(lt > 0.35f)
            return true
        }
        if ((src and InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !hasPointerCapture()
        ) {
            return super.onGenericMotionEvent(event)
        }
        return super.onGenericMotionEvent(event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        return handleKey(keyCode, down = true, repeat = event.repeatCount > 0) || super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        return handleKey(keyCode, down = false, repeat = false) || super.onKeyUp(keyCode, event)
    }

    private fun handleKey(keyCode: Int, down: Boolean, repeat: Boolean): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_DPAD_UP -> input.setKeyMove(w = down)
            KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN -> input.setKeyMove(s = down)
            KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT -> input.setKeyMove(a = down)
            KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> input.setKeyMove(d = down)
            KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> input.setKeyHoming(down)
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_BUTTON_A -> if (down && !repeat) input.triggerJump(fromTouch = false)
            KeyEvent.KEYCODE_R, KeyEvent.KEYCODE_BUTTON_B -> if (down && !repeat) input.triggerRestart()
            KeyEvent.KEYCODE_BUTTON_Y, KeyEvent.KEYCODE_Q, KeyEvent.KEYCODE_TAB -> if (down && !repeat) input.triggerCycleWeapon()
            KeyEvent.KEYCODE_F -> if (down && !repeat) input.triggerQuickSwapWeapon()
            KeyEvent.KEYCODE_1 -> if (down && !repeat) input.triggerSelectWeapon(0)
            KeyEvent.KEYCODE_2 -> if (down && !repeat) input.triggerSelectWeapon(1)
            KeyEvent.KEYCODE_3 -> if (down && !repeat) input.triggerSelectWeapon(2)
            KeyEvent.KEYCODE_ESCAPE, KeyEvent.KEYCODE_P, KeyEvent.KEYCODE_BUTTON_START -> if (down && !repeat) input.triggerPause()
            KeyEvent.KEYCODE_BUTTON_R1 -> input.setGamepadFire(down)
            KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_X -> input.setGamepadHoming(down)
            else -> return false
        }
        return true
    }
}
