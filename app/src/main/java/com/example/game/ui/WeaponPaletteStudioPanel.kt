package com.example.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.engine.RETRO_PALETTE_PRESETS
import com.example.game.engine.RetroPalettePreset
import com.example.game.engine.TrailStyle
import com.example.game.engine.WeaponSlotStyle
import com.example.game.engine.WeaponStyleSlot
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
 * Right-hand customization panel inside the 3D Weapon Gallery Overlay for editing
 * retro color palettes (curated presets + custom RGB sliders) and particle trails
 * per primary dagger tier (T1–T4) and secondary weapon slot.
 */
@Composable
fun WeaponPaletteStudioControls(
    slot: WeaponStyleSlot,
    style: WeaponSlotStyle,
    effectiveColor: Color,
    onSelectPreset: (RetroPalettePreset) -> Unit,
    onRgbChange: (Float, Float, Float) -> Unit,
    onTrailStyleChange: (TrailStyle) -> Unit,
    onTrailIntensityChange: (Float) -> Unit,
    onApplyDaggers: () -> Unit,
    onApplyAll: () -> Unit,
    onResetSlot: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(ObsidianElevated.copy(alpha = 0.94f))
            .border(1.dp, effectiveColor.copy(alpha = 0.48f), RoundedCornerShape(4.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Active slot header + color status pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(effectiveColor)
                        .border(1.dp, BoneIvory.copy(alpha = 0.8f), CircleShape)
                )
                Text(
                    text = slot.displayName,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        letterSpacing = 1.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = effectiveColor,
                    modifier = Modifier.testTag("studio_slot_header")
                )
            }
            Text(
                text = when {
                    !style.useCustomColor -> stringResource(R.string.studio_inherited)
                    style.presetId == "CUSTOM" -> stringResource(R.string.studio_custom)
                    else -> style.presetId.replace("_", " ")
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontSize = 9.sp
                ),
                color = if (style.useCustomColor) InfernalGold else AshBone
            )
        }

        // Curated retro palette swatches (2 compact rows of 4)
        Text(
            text = stringResource(R.string.studio_presets),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 1.2.sp),
            color = AshBone
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            RETRO_PALETTE_PRESETS.chunked(4).forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    rowPresets.forEach { preset ->
                        val pColor = Color(preset.r, preset.g, preset.b, 1f)
                        val selected = style.useCustomColor && style.presetId == preset.id
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .height(30.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (selected) pColor.copy(alpha = 0.24f) else ObsidianSurface)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) pColor else ObsidianBorder.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(2.dp)
                                )
                                .clickable { onSelectPreset(preset) }
                                .padding(horizontal = 4.dp)
                                .testTag("studio_preset_${preset.id.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(pColor)
                            )
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontSize = 7.5.sp
                                ),
                                color = if (selected) BoneIvory else AshBone,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Custom RGB sliders
        Text(
            text = stringResource(R.string.studio_rgb),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 1.2.sp),
            color = AshBone
        )
        RgbChannelSlider(
            channel = "R",
            value = effectiveColor.red,
            tint = Color(0.95f, 0.28f, 0.28f),
            onValueChange = { onRgbChange(it, effectiveColor.green, effectiveColor.blue) },
            testTag = "studio_rgb_r"
        )
        RgbChannelSlider(
            channel = "G",
            value = effectiveColor.green,
            tint = Color(0.28f, 0.92f, 0.45f),
            onValueChange = { onRgbChange(effectiveColor.red, it, effectiveColor.blue) },
            testTag = "studio_rgb_g"
        )
        RgbChannelSlider(
            channel = "B",
            value = effectiveColor.blue,
            tint = Color(0.32f, 0.65f, 1.0f),
            onValueChange = { onRgbChange(effectiveColor.red, effectiveColor.green, it) },
            testTag = "studio_rgb_b"
        )

        // Particle trail style selector
        Text(
            text = stringResource(R.string.studio_trail_style),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 1.2.sp),
            color = AshBone
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            TrailStyle.entries.forEach { tStyle ->
                val active = style.trailStyle == tStyle
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(30.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (active) effectiveColor.copy(alpha = 0.24f) else ObsidianSurface)
                        .border(
                            width = 1.dp,
                            color = if (active) effectiveColor else ObsidianBorder,
                            shape = RoundedCornerShape(2.dp)
                        )
                        .clickable { onTrailStyleChange(tStyle) }
                        .testTag("studio_trail_${tStyle.name.lowercase()}")
                ) {
                    Text(
                        text = tStyle.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontSize = 7.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (active) BoneIvory else AshBone,
                        maxLines = 1
                    )
                }
            }
        }

        // Trail density slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.studio_trail_intensity),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                color = AshBone
            )
            Slider(
                value = style.trailIntensity,
                onValueChange = onTrailIntensityChange,
                valueRange = 0.3f..1.0f,
                enabled = style.trailStyle != TrailStyle.NONE,
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
                    .testTag("studio_trail_intensity_slider"),
                colors = SliderDefaults.colors(
                    thumbColor = effectiveColor,
                    activeTrackColor = effectiveColor,
                    inactiveTrackColor = ObsidianBorder
                )
            )
            Text(
                text = "${(style.trailIntensity * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontSize = 9.sp
                ),
                color = BoneIvory
            )
        }

        // Copy / Reset actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StudioActionButton(
                label = stringResource(R.string.studio_apply_daggers),
                accent = InfernalEmber,
                onClick = onApplyDaggers,
                modifier = Modifier
                    .weight(1f)
                    .testTag("studio_apply_daggers_button")
            )
            StudioActionButton(
                label = stringResource(R.string.studio_apply_all),
                accent = InfernalGold,
                onClick = onApplyAll,
                modifier = Modifier
                    .weight(1f)
                    .testTag("studio_apply_all_button")
            )
            StudioActionButton(
                label = stringResource(R.string.studio_reset_slot),
                accent = AshBone,
                onClick = onResetSlot,
                modifier = Modifier
                    .weight(0.75f)
                    .testTag("studio_reset_slot_button")
            )
        }
    }
}

@Composable
private fun RgbChannelSlider(
    channel: String,
    value: Float,
    tint: Color,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = channel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            ),
            color = tint
        )
        Slider(
            value = value.coerceIn(0.05f, 1f),
            onValueChange = onValueChange,
            valueRange = 0.05f..1f,
            modifier = Modifier
                .weight(1f)
                .height(22.dp)
                .testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = tint,
                activeTrackColor = tint,
                inactiveTrackColor = ObsidianBorder
            )
        )
        Text(
            text = "${(value.coerceIn(0f, 1f) * 255).roundToInt()}".padStart(3, ' '),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFontFamily,
                fontSize = 9.sp
            ),
            color = BoneIvory
        )
    }
}

@Composable
private fun StudioActionButton(
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(AbyssBlack.copy(alpha = 0.65f))
            .border(1.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(2.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFontFamily,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold
            ),
            color = accent,
            maxLines = 1
        )
    }
}

@Composable
fun WeaponSlotSelectorRail(
    selectedSlot: WeaponStyleSlot,
    slotColors: Map<WeaponStyleSlot, Color>,
    customizedSlots: Set<WeaponStyleSlot>,
    onSelectSlot: (WeaponStyleSlot) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        WeaponStyleSlot.entries.forEach { s ->
            val selected = s == selectedSlot
            val dotColor = slotColors[s] ?: InfernalEmber
            val isCustom = s in customizedSlots
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (selected) dotColor.copy(alpha = 0.24f) else ObsidianElevated)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = when {
                            selected -> dotColor
                            isCustom -> dotColor.copy(alpha = 0.65f)
                            else -> ObsidianBorder
                        },
                        shape = RoundedCornerShape(3.dp)
                    )
                    .clickable { onSelectSlot(s) }
                    .padding(horizontal = 2.dp)
                    .testTag("studio_slot_${s.name.lowercase()}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Text(
                        text = s.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (selected) BoneIvory else AshBone,
                        maxLines = 1
                    )
                }
                Text(
                    text = if (isCustom) "CUSTOM" else "SKIN",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                    color = if (isCustom) InfernalGold else AshBone.copy(alpha = 0.6f),
                    maxLines = 1
                )
            }
        }
    }
}
