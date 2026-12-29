package com.example.game.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.data.ThreatMarker
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.AshBone
import com.example.ui.theme.BloodGem
import com.example.ui.theme.BoneIvory
import com.example.ui.theme.HomingViolet
import com.example.ui.theme.InfernalEmber
import com.example.ui.theme.InfernalGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Subtle crimson perimeter vignette + edge warning label when player approaches the 24m abyss rim.
 */
@Composable
fun VoidEdgeWarningOverlay(
    danger: Float,
    modifier: Modifier = Modifier
) {
    val d by animateFloatAsState(
        targetValue = danger.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 120),
        label = "void_edge_danger"
    )
    if (d <= 0.02f) return
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val edgeColor = BloodGem.copy(alpha = d * 0.44f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, edgeColor),
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    radius = size.maxDimension * 0.62f
                )
            )
        }
        if (d > 0.45f) {
            val warnScale by animateFloatAsState(
                targetValue = if (d > 0.72f) 1.08f else 1.0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                label = "void_edge_scale"
            )
            Text(
                text = stringResource(R.string.hud_edge),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = MonoFontFamily,
                    letterSpacing = 3.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = BloodGem.copy(alpha = (d * 1.15f).coerceIn(0.35f, 1f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 52.dp)
                    .graphicsLayer {
                        scaleX = warnScale
                        scaleY = warnScale
                    }
                    .background(AbyssBlack.copy(alpha = 0.62f), RoundedCornerShape(2.dp))
                    .border(1.dp, BloodGem.copy(alpha = 0.78f), RoundedCornerShape(2.dp))
                    .padding(horizontal = 10.dp, vertical = 2.dp)
                    .testTag("hud_void_edge_warning")
            )
        }
    }
}

/**
 * Responsive radial threat chevrons around center crosshair pointing toward off-screen enemies & bolts.
 */
@Composable
fun ThreatArcIndicator(
    threats: List<ThreatMarker>,
    modifier: Modifier = Modifier
) {
    if (threats.isEmpty()) return
    val projectileColor = MaterialTheme.colorScheme.secondary
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val diameter = (min(maxWidth, maxHeight) * 0.44f).coerceIn(128.dp, 186.dp)
        Canvas(
            modifier = Modifier
                .size(diameter)
                .testTag("hud_threat_arcs")
        ) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val radius = size.minDimension * 0.44f
            val path = Path()
            for (t in threats) {
                val screenAngle = t.relAngleRad - (PI.toFloat() * 0.5f)
                val ux = cos(screenAngle)
                val uy = sin(screenAngle)
                val px = -uy
                val py = ux

                val tipLen = (11f + t.urgency * 6f).dp.toPx() * 0.45f
                val baseHalf = (6f + t.urgency * 3f).dp.toPx() * 0.45f
                val tipX = cx + ux * (radius + tipLen)
                val tipY = cy + uy * (radius + tipLen)
                val baseX = cx + ux * (radius - tipLen * 0.35f)
                val baseY = cy + uy * (radius - tipLen * 0.35f)

                val color = when (t.kind) {
                    3 -> HomingViolet       // Abomination (Pradawne Oko)
                    2 -> InfernalGold       // Centipede / Gigapede
                    1 -> projectileColor    // Incoming projectile
                    else -> BloodGem        // Standard enemy flank
                }.copy(alpha = (0.35f + t.urgency * 0.65f).coerceIn(0.35f, 1f))

                path.reset()
                path.moveTo(tipX, tipY)
                path.lineTo(baseX + px * baseHalf, baseY + py * baseHalf)
                path.lineTo(baseX - px * baseHalf, baseY - py * baseHalf)
                path.close()
                drawPath(path, color = color, style = Fill)
            }
        }
    }
}

/**
 * Compact kill-streak combo badge with spring pop-on-kill and smoothly animated decay bar.
 */
@Composable
fun ComboHudBadge(
    comboCount: Int,
    comboTimerRatio: Float,
    modifier: Modifier = Modifier
) {
    if (comboCount < 2) return
    val targetAccent = when {
        comboCount >= 10 -> HomingViolet
        comboCount >= 5 -> InfernalGold
        else -> InfernalEmber
    }
    val accent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 180),
        label = "combo_accent"
    )
    var popTarget by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(comboCount) {
        popTarget = 1.24f
        kotlinx.coroutines.delay(75)
        popTarget = 1.0f
    }
    val popScale by animateFloatAsState(
        targetValue = popTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "combo_pop_scale"
    )
    val smoothRatio by animateFloatAsState(
        targetValue = comboTimerRatio.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 70),
        label = "combo_timer_fill"
    )

    Column(
        horizontalAlignment = Alignment.End,
        modifier = modifier
            .graphicsLayer {
                scaleX = popScale
                scaleY = popScale
            }
            .background(AbyssBlack.copy(alpha = 0.66f), RoundedCornerShape(2.dp))
            .border(1.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(2.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .testTag("hud_combo_badge")
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = stringResource(R.string.hud_combo),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontSize = 8.sp,
                    letterSpacing = 1.sp
                ),
                color = AshBone
            )
            Text(
                text = "x$comboCount",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontSize = if (comboCount >= 10) 18.sp else 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
        }
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .width(60.dp)
                .height(3.dp)
                .background(ObsidianSurface, RoundedCornerShape(1.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(smoothRatio)
                    .height(3.dp)
                    .background(accent, RoundedCornerShape(1.dp))
            )
        }
    }
}

/**
 * Compact speedometer + animated Dagger Jump readiness indicator at bottom-center.
 */
@Composable
fun SpeedDaggerJumpGauge(
    speed: Float,
    djCharge: Float,
    djAimReady: Boolean,
    djFlash: Float,
    modifier: Modifier = Modifier
) {
    val targetBarColor = when {
        djFlash > 0.1f -> InfernalGold
        djAimReady -> InfernalGold
        djCharge >= 0.99f -> BoneIvory.copy(alpha = 0.88f)
        else -> InfernalEmber.copy(alpha = 0.65f)
    }
    val barColor by animateColorAsState(
        targetValue = targetBarColor,
        animationSpec = tween(durationMillis = 120),
        label = "dj_bar_color"
    )
    val smoothCharge by animateFloatAsState(
        targetValue = djCharge.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 80),
        label = "dj_charge_fill"
    )
    val gaugeScale by animateFloatAsState(
        targetValue = if (djFlash > 0.1f) 1.09f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "dj_flash_scale"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .graphicsLayer {
                scaleX = gaugeScale
                scaleY = gaugeScale
            }
            .background(AbyssBlack.copy(alpha = 0.58f), RoundedCornerShape(2.dp))
            .border(1.dp, (if (djAimReady) InfernalGold else ObsidianBorder).copy(alpha = 0.78f), RoundedCornerShape(2.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .testTag("hud_speed_dj_gauge")
    ) {
        Text(
            text = "${stringResource(R.string.hud_speed)} ${String.format(Locale.US, "%.1f", speed)}",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFontFamily,
                fontSize = 10.sp
            ),
            color = if (speed > 13.5f) InfernalGold else BoneIvory
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.hud_dj),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontSize = 9.sp
                ),
                color = if (djAimReady) InfernalGold else AshBone
            )
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(5.dp)
                    .background(ObsidianSurface, RoundedCornerShape(1.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(smoothCharge)
                        .height(5.dp)
                        .background(barColor, RoundedCornerShape(1.dp))
                )
            }
        }
    }
}

/**
 * High-contrast pulsing telegraph alert for incoming boss or intense wave.
 */
@Composable
fun IncomingAlertBanner(
    text: String,
    pulse: Float,
    modifier: Modifier = Modifier
) {
    if (text.isEmpty() || pulse <= 0.05f) return
    val isEye = text.contains("OKO", ignoreCase = true)
    val isBoss = isEye || text.contains("GIGAPED", ignoreCase = true) || text.contains("STONOGA", ignoreCase = true)
    val accent = when {
        isEye -> HomingViolet
        isBoss -> InfernalGold
        else -> InfernalEmber
    }
    val entryScale by animateFloatAsState(
        targetValue = 0.92f + 0.08f * pulse.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "incoming_alert_scale"
    )
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(
            fontFamily = MonoFontFamily,
            fontSize = 10.sp,
            letterSpacing = 1.6.sp,
            fontWeight = FontWeight.Bold
        ),
        color = accent.copy(alpha = pulse.coerceIn(0.28f, 1f)),
        modifier = modifier
            .graphicsLayer {
                scaleX = entryScale
                scaleY = entryScale
            }
            .background(AbyssBlack.copy(alpha = (0.72f * pulse).coerceIn(0f, 0.78f)), RoundedCornerShape(2.dp))
            .border(1.dp, accent.copy(alpha = (0.9f * pulse).coerceIn(0f, 0.9f)), RoundedCornerShape(2.dp))
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .testTag("hud_incoming_alert")
    )
}
