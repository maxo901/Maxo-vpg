package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.ConnectedEmerald
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseGold
import com.example.ui.theme.VelvetWine
import com.example.vpn.ConnectionState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private data class ParticleSpec(
    val baseX: Float,
    val baseY: Float,
    val radiusDp: Float,
    val speedFactor: Float,
    val phase: Float,
    val tintIndex: Int,
    val alpha: Float
)

@Composable
fun BurgundyParticleBackground(
    connectionState: ConnectionState,
    particlesEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val particles = remember {
        val rng = Random(4207)
        List(44) {
            ParticleSpec(
                baseX = rng.nextFloat(),
                baseY = rng.nextFloat(),
                radiusDp = 1.4f + rng.nextFloat() * 3.2f,
                speedFactor = 0.55f + rng.nextFloat() * 1.15f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                tintIndex = rng.nextInt(3),
                alpha = 0.25f + rng.nextFloat() * 0.55f
            )
        }
    }

    val infinite = rememberInfiniteTransition(label = "particle_field")
    val clock by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particle_clock"
    )

    val ambientTopColor = when (connectionState) {
        ConnectionState.CONNECTED -> Color(0xFF1A0A14)
        ConnectionState.CONNECTING -> Color(0xFF220914)
        else -> VelvetWine
    }

    val glowColor = when (connectionState) {
        ConnectionState.CONNECTED -> ConnectedEmerald.copy(alpha = 0.16f)
        ConnectionState.CONNECTING -> CrimsonGlow.copy(alpha = 0.24f)
        ConnectionState.ERROR -> Color(0xFFFF4D5E).copy(alpha = 0.16f)
        else -> BurgundyPrimary.copy(alpha = 0.18f)
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(ambientTopColor, ObsidianVoid, Color(0xFF0E0509))
            )
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowColor, Color.Transparent),
                center = Offset(w * 0.5f, h * 0.30f),
                radius = w.coerceAtLeast(h) * 0.62f
            ),
            radius = w.coerceAtLeast(h) * 0.62f,
            center = Offset(w * 0.5f, h * 0.30f)
        )

        if (!particlesEnabled) return@Canvas

        val t = clock * 2f * PI.toFloat()
        val points = ArrayList<Offset>(particles.size)
        val center = Offset(w * 0.5f, h * 0.36f)

        for (p in particles) {
            val baseAngle = t * p.speedFactor + p.phase
            val driftedX = ((p.baseX + sin(baseAngle) * 0.035f) % 1f + 1f) % 1f
            val driftedY = ((p.baseY - clock * p.speedFactor) % 1f + 1f) % 1f
            var x = driftedX * w
            var y = driftedY * h

            // Connecting pulls particles gently toward the central power orb
            if (connectionState == ConnectionState.CONNECTING) {
                val pull = 0.18f + 0.14f * sin(t * 3f + p.phase)
                x += (center.x - x) * pull
                y += (center.y - y) * pull
            } else if (connectionState == ConnectionState.CONNECTED) {
                val breathe = 1f + 0.045f * sin(t * 2f + p.phase)
                x = center.x + (x - center.x) * breathe
                y = center.y + (y - center.y) * breathe
            }

            val pt = Offset(x, y)
            points.add(pt)

            val tint = when (p.tintIndex) {
                0 -> if (connectionState == ConnectionState.CONNECTED) ConnectedEmerald else CrimsonGlow
                1 -> RoseGold
                else -> BurgundyPrimary
            }

            val radiusPx = p.radiusDp * density
            drawCircle(
                color = tint.copy(alpha = p.alpha * 0.25f),
                radius = radiusPx * 2.8f,
                center = pt
            )
            drawCircle(
                color = tint.copy(alpha = p.alpha),
                radius = radiusPx,
                center = pt
            )
        }

        // Subtle constellation threads between nearby particles
        val maxDist = 112f * density
        for (i in 0 until points.size) {
            for (j in i + 1 until points.size) {
                val a = points[i]
                val b = points[j]
                val d = hypot(a.x - b.x, a.y - b.y)
                if (d < maxDist) {
                    val lineAlpha = (1f - d / maxDist) * 0.14f
                    val lineColor = if (connectionState == ConnectionState.CONNECTED) {
                        ConnectedEmerald.copy(alpha = lineAlpha)
                    } else {
                        CrimsonGlow.copy(alpha = lineAlpha)
                    }
                    drawLine(
                        color = lineColor,
                        start = a,
                        end = b,
                        strokeWidth = 0.8f * density
                    )
                }
            }
        }
    }
}
