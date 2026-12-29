package com.example.game.ui

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.game.data.GameSettings
import com.example.game.engine.RetroPalettePreset
import com.example.game.engine.TrailStyle
import com.example.game.engine.WeaponMode
import com.example.game.engine.WeaponSkin
import com.example.game.engine.WeaponStyleSlot
import com.example.game.engine.defaultStyleForSlot
import com.example.game.engine.resolveWeaponSlotRgb
import com.example.game.render.WeaponPreviewRenderer
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.AshBone
import com.example.ui.theme.BoneIvory
import com.example.ui.theme.InfernalEmber
import com.example.ui.theme.InfernalGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import kotlin.math.roundToInt

/**
 * Full-screen 3D rotating weapon skin gallery modal with interactive drag-to-orbit,
 * weapon model switcher (Daggers / Void Lance / Reaper Scythe), and challenge progress cards.
 */
@Composable
fun WeaponSkinGalleryOverlay(
    settings: GameSettings,
    onSelectSkin: (WeaponSkin) -> Unit,
    onSelectSlotPreset: (WeaponStyleSlot, RetroPalettePreset) -> Unit,
    onUpdateSlotRgb: (WeaponStyleSlot, Float, Float, Float) -> Unit,
    onUpdateSlotTrail: (WeaponStyleSlot, TrailStyle, Float) -> Unit,
    onApplyStyleToDaggers: (WeaponStyleSlot) -> Unit,
    onApplyStyleToAll: (WeaponStyleSlot) -> Unit,
    onResetSlotStyle: (WeaponStyleSlot) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val initialSkin = WeaponSkin.entries.firstOrNull { it.name == settings.selectedSkinName } ?: WeaponSkin.EMBER
    var studioTab by remember { mutableStateOf(0) } // 0 = SKINS, 1 = PALETTE & TRAILS
    var previewSkin by remember { mutableStateOf(initialSkin) }
    var previewWeapon by remember { mutableStateOf(WeaponMode.DAGGERS) }
    var selectedSlot by remember { mutableStateOf(WeaponStyleSlot.DAGGER_T1) }
    val renderer = remember { WeaponPreviewRenderer() }

    val equippedSkin = WeaponSkin.entries.firstOrNull { it.name == settings.selectedSkinName } ?: WeaponSkin.EMBER
    val isUnlocked = if (studioTab == 1) true else (previewSkin == WeaponSkin.EMBER || previewSkin.name in settings.unlockedSkins)
    val isEquipped = settings.selectedSkinName == previewSkin.name && isUnlocked

    val activeSlotStyle = settings.weaponStyles[selectedSlot] ?: defaultStyleForSlot(selectedSlot)
    val slotRgbOut = remember { FloatArray(3) }
    resolveWeaponSlotRgb(selectedSlot, activeSlotStyle, equippedSkin, slotRgbOut)
    val slotEffectiveColor = Color(slotRgbOut[0], slotRgbOut[1], slotRgbOut[2], 1f)

    val skinAccent = if (studioTab == 1) slotEffectiveColor else Color(previewSkin.r, previewSkin.g, previewSkin.b, 1f)

    val slotColorMap = remember(settings.weaponStyles, equippedSkin) {
        val tmp = FloatArray(3)
        WeaponStyleSlot.entries.associateWith { slot ->
            resolveWeaponSlotRgb(slot, settings.weaponStyles[slot], equippedSkin, tmp)
            Color(tmp[0], tmp[1], tmp[2], 1f)
        }
    }
    val customizedSlots = remember(settings.weaponStyles) {
        settings.weaponStyles.filterValues { it.useCustomColor }.keys
    }

    LaunchedEffect(
        studioTab,
        previewSkin,
        previewWeapon,
        isUnlocked,
        selectedSlot,
        activeSlotStyle,
        slotRgbOut[0],
        slotRgbOut[1],
        slotRgbOut[2]
    ) {
        renderer.skin = if (studioTab == 1) equippedSkin else previewSkin
        renderer.weaponMode = if (studioTab == 1) selectedSlot.previewWeapon else previewWeapon
        renderer.isUnlocked = isUnlocked
        if (studioTab == 1) {
            renderer.useCustomColor = true
            renderer.customR = slotRgbOut[0]
            renderer.customG = slotRgbOut[1]
            renderer.customB = slotRgbOut[2]
            renderer.previewTier = selectedSlot.tierLevel
            renderer.trailStyle = activeSlotStyle.trailStyle
            renderer.trailIntensity = activeSlotStyle.trailIntensity
        } else {
            renderer.useCustomColor = false
            renderer.previewTier = 2
            val previewSlot = when (previewWeapon) {
                WeaponMode.VOID_LANCE -> WeaponStyleSlot.VOID_LANCE
                WeaponMode.REAPER_SCYTHE -> WeaponStyleSlot.REAPER_SCYTHE
                WeaponMode.DAGGERS -> WeaponStyleSlot.DAGGER_T2
            }
            val pStyle = settings.weaponStyles[previewSlot] ?: defaultStyleForSlot(previewSlot)
            renderer.trailStyle = pStyle.trailStyle
            renderer.trailIntensity = pStyle.trailIntensity
        }
    }

    var surfaceRef by remember { mutableStateOf<WeaponPreviewGlSurfaceView?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            surfaceRef?.queueEvent { renderer.release() }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(AbyssBlack.copy(alpha = 0.90f))
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("skin_gallery_overlay")
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(ObsidianSurface.copy(alpha = 0.98f))
                .border(1.dp, skinAccent.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                .padding(14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top bar: Back, Gallery Title, Unlocked count, Reset Camera
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("skin_gallery_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = BoneIvory
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.gallery_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                letterSpacing = 2.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = BoneIvory
                        )
                        Text(
                            text = "${settings.unlockedSkins.size}/${WeaponSkin.entries.size} ${stringResource(R.string.gallery_unlocked_count)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp
                            ),
                            color = InfernalGold
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        0 to stringResource(R.string.gallery_tab_skins),
                        1 to stringResource(R.string.gallery_tab_palette)
                    ).forEach { (tabIdx, tabLabel) ->
                        val active = studioTab == tabIdx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (active) skinAccent.copy(alpha = 0.24f) else ObsidianElevated)
                                .border(
                                    1.dp,
                                    if (active) skinAccent else ObsidianBorder,
                                    RoundedCornerShape(2.dp)
                                )
                                .clickable { studioTab = tabIdx }
                                .padding(horizontal = 10.dp)
                                .testTag(if (tabIdx == 0) "gallery_tab_skins" else "gallery_tab_palette")
                        ) {
                            Text(
                                text = tabLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontSize = 9.sp,
                                    letterSpacing = 1.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (active) BoneIvory else AshBone
                            )
                        }
                    }
                    IconButton(
                        onClick = { renderer.resetCamera() },
                        modifier = Modifier.testTag("skin_gallery_reset_cam_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.gallery_reset_view),
                            tint = AshBone
                        )
                    }
                }
            }

            // Main Split Layout: 3D Rotating Viewport (left) + Challenge Details (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Interactive 3D OpenGL ES 3.0 rotating viewport
                Column(
                    modifier = Modifier.weight(1.18f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(AbyssBlack)
                            .border(1.dp, skinAccent.copy(alpha = 0.72f), RoundedCornerShape(4.dp))
                            .testTag("skin_gallery_3d_viewport")
                    ) {
                        // Crisp non-overlapping status strip above GL surface
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ObsidianElevated.copy(alpha = 0.85f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.gallery_drag_hint),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontSize = 9.sp
                                ),
                                color = AshBone.copy(alpha = 0.88f)
                            )
                            if (!isUnlocked) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = stringResource(R.string.gallery_locked),
                                        tint = AshBone,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.gallery_locked),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontSize = 9.sp
                                        ),
                                        color = AshBone
                                    )
                                }
                            } else {
                                Text(
                                    text = if (studioTab == 1) "${selectedSlot.shortLabel} · ${activeSlotStyle.trailStyle.label}" else previewWeapon.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontSize = 9.sp
                                    ),
                                    color = skinAccent
                                )
                            }
                        }

                        AndroidView(
                            factory = { ctx ->
                                WeaponPreviewGlSurfaceView(ctx, renderer).also {
                                    surfaceRef = it
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                        )
                    }

                    // Weapon model preview selector chips (in Skins tab)
                    if (studioTab == 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WeaponMode.entries.forEach { mode ->
                                val selected = previewWeapon == mode
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(if (selected) skinAccent.copy(alpha = 0.22f) else ObsidianElevated)
                                        .border(
                                            1.dp,
                                            if (selected) skinAccent else ObsidianBorder,
                                            RoundedCornerShape(2.dp)
                                        )
                                        .clickable { previewWeapon = mode }
                                        .testTag("gallery_weapon_${mode.name.lowercase()}")
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontSize = 10.sp
                                        ),
                                        color = if (selected) BoneIvory else AshBone
                                    )
                                }
                            }
                        }
                    } else {
                        // Compact live readout strip underneath 3D trail preview
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(2.dp))
                                .background(ObsidianElevated.copy(alpha = 0.9f))
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(2.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MODEL: ${selectedSlot.previewWeapon.label}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontSize = 9.sp),
                                color = BoneIvory
                            )
                            Text(
                                text = "TRAIL: ${activeSlotStyle.trailStyle.label} ${(activeSlotStyle.trailIntensity * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontSize = 9.sp),
                                color = skinAccent
                            )
                        }
                    }
                }

                // Right Column: Challenge Details OR Palette & Trail Studio Controls
                if (studioTab == 1) {
                    WeaponPaletteStudioControls(
                        slot = selectedSlot,
                        style = activeSlotStyle,
                        effectiveColor = slotEffectiveColor,
                        onSelectPreset = { preset -> onSelectSlotPreset(selectedSlot, preset) },
                        onRgbChange = { r, g, b -> onUpdateSlotRgb(selectedSlot, r, g, b) },
                        onTrailStyleChange = { tStyle -> onUpdateSlotTrail(selectedSlot, tStyle, activeSlotStyle.trailIntensity) },
                        onTrailIntensityChange = { density -> onUpdateSlotTrail(selectedSlot, activeSlotStyle.trailStyle, density) },
                        onApplyDaggers = { onApplyStyleToDaggers(selectedSlot) },
                        onApplyAll = { onApplyStyleToAll(selectedSlot) },
                        onResetSlot = { onResetSlotStyle(selectedSlot) },
                        modifier = Modifier.weight(1.12f)
                    )
                } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(ObsidianElevated.copy(alpha = 0.92f))
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(4.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(skinAccent)
                                .border(1.dp, BoneIvory.copy(alpha = 0.7f), CircleShape)
                        )
                        Text(
                            text = previewSkin.displayName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            ),
                            color = skinAccent,
                            modifier = Modifier.testTag("gallery_selected_skin_name")
                        )
                    }

                    val (challengeDesc, progressRatio, progressLabel) = challengeProgressFor(
                        skin = previewSkin,
                        settings = settings,
                        unlocked = isUnlocked
                    )

                    Text(
                        text = challengeDesc,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = BoneIvory.copy(alpha = 0.92f)
                    )

                    // Challenge Progress Bar
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isUnlocked) stringResource(R.string.gallery_status_done) else stringResource(R.string.gallery_status_progress),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = if (isUnlocked) InfernalGold else AshBone
                            )
                            Text(
                                text = progressLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontSize = 9.sp
                                ),
                                color = BoneIvory
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(AbyssBlack)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progressRatio.coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .background(if (isUnlocked) skinAccent else InfernalEmber)
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Equip / Equipped / Locked action button
                    Button(
                        onClick = { onSelectSkin(previewSkin) },
                        enabled = isUnlocked && !isEquipped,
                        shape = RoundedCornerShape(2.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = skinAccent,
                            disabledContainerColor = if (isEquipped) InfernalGold.copy(alpha = 0.22f) else ObsidianSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .border(
                                1.dp,
                                when {
                                    isEquipped -> InfernalGold
                                    isUnlocked -> skinAccent
                                    else -> ObsidianBorder
                                },
                                RoundedCornerShape(2.dp)
                            )
                            .testTag("gallery_equip_button")
                    ) {
                        when {
                            isEquipped -> {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = stringResource(R.string.gallery_equipped),
                                    tint = InfernalGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.gallery_equipped),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = InfernalGold
                                )
                            }
                            isUnlocked -> {
                                Text(
                                    text = stringResource(R.string.gallery_equip),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = AbyssBlack
                                )
                            }
                            else -> {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = stringResource(R.string.gallery_locked),
                                    tint = AshBone,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = previewSkin.requirementLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AshBone
                                )
                            }
                        }
                    }
                }
            }
            }

            // Bottom Strip: All 5 Skin Selector Chips OR 7 Weapon/Tier Style Slots
            if (studioTab == 1) {
                WeaponSlotSelectorRail(
                    selectedSlot = selectedSlot,
                    slotColors = slotColorMap,
                    customizedSlots = customizedSlots,
                    onSelectSlot = { selectedSlot = it }
                )
            } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WeaponSkin.entries.forEach { skin ->
                    val unlocked = skin == WeaponSkin.EMBER || skin.name in settings.unlockedSkins
                    val selected = previewSkin == skin
                    val equipped = settings.selectedSkinName == skin.name && unlocked
                    val chipAccent = Color(skin.r, skin.g, skin.b, 1f)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                when {
                                    selected -> chipAccent.copy(alpha = 0.25f)
                                    unlocked -> ObsidianElevated
                                    else -> AbyssBlack.copy(alpha = 0.7f)
                                }
                            )
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = when {
                                    selected -> chipAccent
                                    equipped -> InfernalGold
                                    unlocked -> chipAccent.copy(alpha = 0.48f)
                                    else -> ObsidianBorder.copy(alpha = 0.55f)
                                },
                                shape = RoundedCornerShape(3.dp)
                            )
                            .clickable { previewSkin = skin }
                            .padding(horizontal = 4.dp)
                            .testTag("gallery_skin_chip_${skin.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (unlocked) chipAccent else AshBone.copy(alpha = 0.35f))
                            )
                            Text(
                                text = skin.displayName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (unlocked) BoneIvory else AshBone.copy(alpha = 0.5f),
                                maxLines = 1
                            )
                        }
                        Text(
                            text = when {
                                equipped -> "EQUIPPED"
                                unlocked -> "UNLOCKED"
                                else -> skin.requirementLabel
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = when {
                                equipped -> InfernalGold
                                unlocked -> chipAccent.copy(alpha = 0.85f)
                                else -> AshBone.copy(alpha = 0.55f)
                            },
                            maxLines = 1
                        )
                    }
                }
            }
            }
        }
    }
}

private data class ChallengeProgress(
    val description: String,
    val ratio: Float,
    val label: String
)

private fun challengeProgressFor(
    skin: WeaponSkin,
    settings: GameSettings,
    unlocked: Boolean
): ChallengeProgress = when (skin) {
    WeaponSkin.EMBER -> ChallengeProgress(
        description = "Standard infernal alloy bestowed to every challenger.",
        ratio = 1f,
        label = "DEFAULT"
    )
    WeaponSkin.BLOODMOON -> {
        val sec = settings.bestTimeSeconds.toFloat().coerceAtMost(60f)
        ChallengeProgress(
            description = "Survive 60 seconds in a single arena run.",
            ratio = if (unlocked) 1f else sec / 60f,
            label = if (unlocked) "60s / 60s" else "${sec.roundToInt()}s / 60s"
        )
    }
    WeaponSkin.AMETHYST -> {
        val combo = settings.bestComboRecord.coerceAtMost(10)
        ChallengeProgress(
            description = "Chain a x10 kill combo before the decay timer ends.",
            ratio = if (unlocked) 1f else combo / 10f,
            label = if (unlocked) "x10 / x10" else "x$combo / x10"
        )
    }
    WeaponSkin.VERDANT -> ChallengeProgress(
        description = "Defeat a Lovecraftian Elder Eye Abomination.",
        ratio = if (unlocked) 1f else 0f,
        label = if (unlocked) "1 / 1" else "0 / 1"
    )
    WeaponSkin.SOLARIS -> ChallengeProgress(
        description = "Shatter every segment of a colossal Gigapede.",
        ratio = if (unlocked) 1f else 0f,
        label = if (unlocked) "1 / 1" else "0 / 1"
    )
}

@SuppressLint("ViewConstructor")
private class WeaponPreviewGlSurfaceView(
    context: Context,
    private val previewRenderer: WeaponPreviewRenderer
) : GLSurfaceView(context) {
    private var lastX = 0f
    private var lastY = 0f

    init {
        setEGLContextClientVersion(3)
        setZOrderMediaOverlay(true)
        preserveEGLContextOnPause = true
        setRenderer(previewRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x
                lastY = event.y
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - lastX
                val dy = event.y - lastY
                lastX = event.x
                lastY = event.y
                previewRenderer.addDragDelta(dx, dy)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
        return true
    }
}
