package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.ConnectedEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.VelvetWine
import com.example.vpn.ConnectionState

/**
 * Calm, minimal obsidian-burgundy background with a subtle state-tinted radial glow.
 */
@Composable
fun BurgundyParticleBackground(
    connectionState: ConnectionState,
    particlesEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val accentGlow = when (connectionState) {
        ConnectionState.CONNECTED -> ConnectedEmerald.copy(alpha = 0.14f)
        ConnectionState.CONNECTING -> BurgundyPrimary.copy(alpha = 0.24f)
        ConnectionState.ERROR -> Color(0xFFFF4D5E).copy(alpha = 0.16f)
        else -> BurgundyPrimary.copy(alpha = 0.15f)
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(VelvetWine, ObsidianVoid, Color(0xFF070406))
            )
        )
        if (particlesEnabled) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentGlow, Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.26f),
                    radius = size.minDimension * 0.72f
                ),
                radius = size.minDimension * 0.72f,
                center = Offset(size.width * 0.5f, size.height * 0.26f)
            )
        }
    }
}
