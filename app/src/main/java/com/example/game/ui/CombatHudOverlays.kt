package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    val d = danger.coerceIn(0f, 1f)
    if (d <= 0.02f) return
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val edgeColor = BloodGem.copy(alpha = d * 0.42f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, edgeColor),
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    radius = size.maxDimension * 0.62f
                )
            )
        }
        if (d > 0.45f) {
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
                    .padding(bottom = 54.dp)
                    .background(AbyssBlack.copy(alpha = 0.55f), RoundedCornerShape(2.dp))
                    .border(1.dp, BloodGem.copy(alpha = 0.7f), RoundedCornerShape(2.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                    .testTag("hud_void_edge_warning")
            )
        }
    }
}

/**
 * Radial threat chevrons around center crosshair pointing toward off-screen/behind enemies & bolts.
 */
@Composable
fun ThreatArcIndicator(
    threats: List<ThreatMarker>,
    modifier: Modifier = Modifier
) {
    if (threats.isEmpty()) return
    val projectileColor = MaterialTheme.colorScheme.secondary
    Canvas(
        modifier = modifier
            .size(164.dp)
            .testTag("hud_threat_arcs")
    ) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val radius = size.minDimension * 0.44f
        val path = Path()
        for (t in threats) {
            // relAngle: 0 = up (-90deg), +PI/2 = right (0deg), PI = down (+90deg), -PI/2 = left (180deg)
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
                3 -> HomingViolet       // Abomination (Elder Eye)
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

/**
 * Compact kill-streak combo badge with live decay bar.
 */
@Composable
fun ComboHudBadge(
    comboCount: Int,
    comboTimerRatio: Float,
    modifier: Modifier = Modifier
) {
    if (comboCount < 2) return
    val accent = when {
        comboCount >= 10 -> HomingViolet
        comboCount >= 5 -> InfernalGold
        else -> InfernalEmber
    }
    Column(
        horizontalAlignment = Alignment.End,
        modifier = modifier
            .background(AbyssBlack.copy(alpha = 0.62f), RoundedCornerShape(2.dp))
            .border(1.dp, accent.copy(alpha = 0.78f), RoundedCornerShape(2.dp))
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
                .width(58.dp)
                .height(3.dp)
                .background(ObsidianSurface, RoundedCornerShape(1.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(comboTimerRatio.coerceIn(0f, 1f))
                    .height(3.dp)
                    .background(accent, RoundedCornerShape(1.dp))
            )
        }
    }
}

/**
 * Compact speedometer + Dagger Jump readiness indicator at bottom-center.
 */
@Composable
fun SpeedDaggerJumpGauge(
    speed: Float,
    djCharge: Float,
    djAimReady: Boolean,
    djFlash: Float,
    modifier: Modifier = Modifier
) {
    val barColor = when {
        djFlash > 0.1f -> InfernalGold
        djAimReady -> InfernalGold
        djCharge >= 0.99f -> BoneIvory.copy(alpha = 0.85f)
        else -> InfernalEmber.copy(alpha = 0.65f)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .background(AbyssBlack.copy(alpha = 0.56f), RoundedCornerShape(2.dp))
            .border(1.dp, (if (djAimReady) InfernalGold else ObsidianBorder).copy(alpha = 0.75f), RoundedCornerShape(2.dp))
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
                        .fillMaxWidth(djCharge.coerceIn(0f, 1f))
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
    val isBoss = text.contains("GIGAPEDE") || text.contains("ELDER EYE") || text.contains("CENTIPEDE")
    val accent = if (text.contains("ELDER EYE")) HomingViolet else if (isBoss) InfernalGold else InfernalEmber
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(
            fontFamily = MonoFontFamily,
            fontSize = 10.sp,
            letterSpacing = 2.sp,
            fontWeight = FontWeight.Bold
        ),
        color = accent.copy(alpha = pulse.coerceIn(0.25f, 1f)),
        modifier = modifier
            .background(AbyssBlack.copy(alpha = (0.68f * pulse).coerceIn(0f, 0.72f)), RoundedCornerShape(2.dp))
            .border(1.dp, accent.copy(alpha = (0.85f * pulse).coerceIn(0f, 0.85f)), RoundedCornerShape(2.dp))
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .testTag("hud_incoming_alert")
    )
}
