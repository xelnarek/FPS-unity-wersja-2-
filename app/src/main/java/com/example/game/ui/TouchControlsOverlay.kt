package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.data.GameSettings
import com.example.game.data.TouchLayoutPreset
import com.example.game.engine.InputController
import com.example.ui.theme.BoneIvory
import com.example.ui.theme.HomingViolet
import com.example.ui.theme.InfernalEmber
import com.example.ui.theme.InfernalGold
import com.example.ui.theme.ObsidianSurface
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Multi-touch landscape controls with strict pointerId isolation:
 * - Left drag area: movement joystick
 * - Right drag area: relative camera look
 * - Independent buttons: FIRE (tap = Shotgun, hold = Spray), HOME, JUMP, R
 */
@Composable
fun TouchControlsOverlay(
    settings: GameSettings,
    powerTier: Int,
    homingCharges: Int,
    activeWeaponName: String,
    secondaryWeaponName: String,
    input: InputController,
    modifier: Modifier = Modifier
) {
    val scale = settings.touchScale
    val opacity = settings.touchOpacity
    val isLefty = settings.touchPreset == TouchLayoutPreset.LEFT_HANDED
    val presetPad = when (settings.touchPreset) {
        TouchLayoutPreset.COMPACT -> 12.dp
        TouchLayoutPreset.WIDE -> 30.dp
        else -> 20.dp
    }
    val fireSize = (84f * scale).dp.coerceAtLeast(62.dp)
    val subSize = (58f * scale).dp.coerceAtLeast(48.dp)

    var joyOrigin by remember { mutableStateOf<Offset?>(null) }
    var joyKnob by remember { mutableStateOf(Offset.Zero) }
    var firePressed by remember { mutableStateOf(false) }
    var homingPressed by remember { mutableStateOf(false) }
    var jumpPressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
        // Movement Drag Zone (left half normally, right half for Left-Handed preset)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.46f)
                .align(if (isLefty) Alignment.CenterEnd else Alignment.CenterStart)
                .pointerInput(isLefty) {
                    var activeId: PointerId? = null
                    val maxRadius = 115f
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            for (change in event.changes) {
                                if (activeId == null && change.changedToDown()) {
                                    activeId = change.id
                                    joyOrigin = change.position
                                    joyKnob = Offset.Zero
                                    change.consume()
                                } else if (change.id == activeId) {
                                    if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                                        activeId = null
                                        joyOrigin = null
                                        joyKnob = Offset.Zero
                                        input.setTouchMove(0f, 0f)
                                    } else {
                                        val origin = joyOrigin ?: change.position
                                        val dx = change.position.x - origin.x
                                        val dy = change.position.y - origin.y
                                        val len = hypot(dx, dy)
                                        val clamped = if (len > maxRadius) maxRadius / len else 1f
                                        val kx = dx * clamped
                                        val ky = dy * clamped
                                        joyKnob = Offset(kx, ky)
                                        input.setTouchMove(kx / maxRadius, ky / maxRadius)
                                    }
                                    change.consume()
                                }
                            }
                        }
                    }
                }
        ) {
            val origin = joyOrigin
            if (origin != null) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(opacity)
                ) {
                    drawCircle(
                        color = InfernalEmber.copy(alpha = 0.35f),
                        radius = 54.dp.toPx() * scale,
                        center = origin,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = BoneIvory.copy(alpha = 0.6f),
                        radius = 20.dp.toPx() * scale,
                        center = Offset(origin.x + joyKnob.x, origin.y + joyKnob.y)
                    )
                }
            }
        }

        // Camera Look Drag Zone (opposite half)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.54f)
                .align(if (isLefty) Alignment.CenterStart else Alignment.CenterEnd)
                .pointerInput(isLefty) {
                    var activeId: PointerId? = null
                    var lastPos = Offset.Zero
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            for (change in event.changes) {
                                if (activeId == null && change.changedToDown()) {
                                    activeId = change.id
                                    lastPos = change.position
                                    change.consume()
                                } else if (change.id == activeId) {
                                    if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                                        activeId = null
                                    } else {
                                        val dx = change.position.x - lastPos.x
                                        val dy = change.position.y - lastPos.y
                                        lastPos = change.position
                                        input.addTouchLookDelta(dx, dy)
                                    }
                                    change.consume()
                                }
                            }
                        }
                    }
                }
        )

        // Action Buttons cluster
        val clusterAlign = if (isLefty) Alignment.BottomStart else Alignment.BottomEnd
        val sign = if (isLefty) 1 else -1

        Box(
            modifier = Modifier
                .align(clusterAlign)
                .padding(horizontal = presetPad, vertical = 18.dp)
                .alpha(opacity)
        ) {
            // Primary FIRE button (tap = Shotgun burst, hold = Spray)
            TouchHoldButton(
                label = stringResource(R.string.btn_fire),
                size = fireSize,
                accent = InfernalEmber,
                pressed = firePressed,
                onStateChange = { down ->
                    firePressed = down
                    input.setTouchFire(down)
                },
                modifier = Modifier
                    .align(clusterAlign)
                    .testTag("touch_fire_button")
            )

            // JUMP button
            TouchHoldButton(
                label = stringResource(R.string.btn_jump),
                size = subSize,
                accent = BoneIvory,
                pressed = jumpPressed,
                onStateChange = { down ->
                    jumpPressed = down
                    if (down) input.triggerJump(fromTouch = true)
                },
                modifier = Modifier
                    .align(clusterAlign)
                    .offset {
                        IntOffset(
                            x = (sign * (fireSize + 14.dp).roundToPx()),
                            y = (-4.dp).roundToPx()
                        )
                    }
                    .testTag("touch_jump_button")
            )

            // HOMING button (highlighted when Tier 3+ and charges available)
            val homingReady = powerTier >= 3 && homingCharges > 0
            TouchHoldButton(
                label = if (powerTier >= 3) homingCharges.toString() else stringResource(R.string.btn_homing),
                size = subSize,
                accent = if (homingReady) HomingViolet else BoneIvory.copy(alpha = 0.45f),
                pressed = homingPressed,
                onStateChange = { down ->
                    homingPressed = down
                    input.setTouchHoming(down)
                },
                modifier = Modifier
                    .align(clusterAlign)
                    .offset {
                        IntOffset(
                            x = (sign * 8.dp.roundToPx()),
                            y = (-(fireSize + 12.dp).roundToPx())
                        )
                    }
                    .testTag("touch_homing_button")
            )

            // Weapon Cycle chip (cycles DAGGERS / LANCE / SCYTHE)
            TouchTapChip(
                label = when (activeWeaponName) {
                    "LANCE" -> "LNC"
                    "SCYTHE" -> "SCY"
                    else -> "DAG"
                },
                accent = InfernalGold,
                onTap = { input.triggerCycleWeapon() },
                modifier = Modifier
                    .align(clusterAlign)
                    .offset {
                        IntOffset(
                            x = (sign * (fireSize + 16.dp).roundToPx()),
                            y = (-(subSize + 18.dp).roundToPx())
                        )
                    }
                    .testTag("touch_weapon_button")
            )

            // Instant Quick-Swap button (toggle Primary Daggers <-> Secondary Tier Weapon)
            val isOnPrimary = activeWeaponName == "DAGGERS"
            val swapTargetShort = if (isOnPrimary) {
                if (secondaryWeaponName == "SCYTHE") "SCY" else "LNC"
            } else {
                "DAG"
            }
            val swapAccent = if (isOnPrimary) HomingViolet else InfernalEmber
            TouchQuickSwapChip(
                targetLabel = swapTargetShort,
                accent = swapAccent,
                onTap = { input.triggerQuickSwapWeapon() },
                modifier = Modifier
                    .align(clusterAlign)
                    .offset {
                        IntOffset(
                            x = (sign * (fireSize + 16.dp).roundToPx()),
                            y = (-(subSize + 74.dp).roundToPx())
                        )
                    }
                    .testTag("touch_quick_swap_button")
            )
        }

        // Instant Restart micro button (top-left opposite Pause, guaranteed 48.dp target)
        TouchTapChip(
            label = stringResource(R.string.btn_r),
            accent = InfernalGold,
            onTap = { input.triggerRestart() },
            modifier = Modifier
                .align(if (isLefty) Alignment.TopEnd else Alignment.TopStart)
                .padding(top = 6.dp, start = 10.dp, end = 10.dp)
                .alpha(opacity * 0.9f)
                .testTag("touch_restart_button")
        )
    }
}

@Composable
private fun TouchHoldButton(
    label: String,
    size: Dp,
    accent: Color,
    pressed: Boolean,
    onStateChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                if (pressed) accent.copy(alpha = 0.38f)
                else ObsidianSurface.copy(alpha = 0.56f)
            )
            .border(
                width = if (pressed) 2.dp else 1.dp,
                color = accent.copy(alpha = if (pressed) 0.95f else 0.7f),
                shape = CircleShape
            )
            .pointerInput(Unit) {
                var activeId: PointerId? = null
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        for (change in event.changes) {
                            if (activeId == null && change.changedToDown()) {
                                activeId = change.id
                                onStateChange(true)
                                change.consume()
                            } else if (change.id == activeId &&
                                (change.changedToUpIgnoreConsumed() || !change.pressed)
                            ) {
                                activeId = null
                                onStateChange(false)
                                change.consume()
                            }
                        }
                    }
                }
            }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
            color = BoneIvory
        )
    }
}

@Composable
private fun TouchTapChip(
    label: String,
    accent: Color,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(ObsidianSurface.copy(alpha = 0.55f))
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        for (change in event.changes) {
                            if (change.changedToDown()) {
                                onTap()
                                change.consume()
                            }
                        }
                    }
                }
            }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = accent
        )
    }
}

@Composable
private fun TouchQuickSwapChip(
    targetLabel: String,
    accent: Color,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(ObsidianSurface.copy(alpha = 0.65f))
            .border(1.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        for (change in event.changes) {
                            if (change.changedToDown()) {
                                onTap()
                                change.consume()
                            }
                        }
                    }
                }
            }
    ) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.SwapHoriz,
                contentDescription = stringResource(R.string.action_quick_swap),
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = targetLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                color = BoneIvory
            )
        }
    }
}
