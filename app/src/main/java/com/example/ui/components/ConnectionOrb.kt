package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.ConnectedEmerald
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.DeepMerlot
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GarnetSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseGold
import com.example.ui.theme.RubyBright
import com.example.ui.theme.WarmIvory
import com.example.vpn.ConnectionState

@Composable
fun ConnectionOrb(
    state: ConnectionState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "orb_anim")

    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (state == ConnectionState.CONNECTING) 1400 else 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_rotation"
    )

    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_pulse"
    )

    val accentColor by animateColorAsState(
        targetValue = when (state) {
            ConnectionState.CONNECTED -> ConnectedEmerald
            ConnectionState.CONNECTING -> RubyBright
            ConnectionState.DISCONNECTING -> RoseGold
            ConnectionState.ERROR -> ErrorCoral
            ConnectionState.DISCONNECTED -> CrimsonGlow
        },
        animationSpec = tween(420),
        label = "orb_accent"
    )

    val buttonScale by animateFloatAsState(
        targetValue = when (state) {
            ConnectionState.CONNECTING -> 0.96f
            ConnectionState.CONNECTED -> 1.03f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 360f),
        label = "orb_scale"
    )

    val statusText = when (state) {
        ConnectionState.CONNECTED -> stringResource(R.string.status_connected)
        ConnectionState.CONNECTING -> stringResource(R.string.status_connecting)
        ConnectionState.DISCONNECTING -> stringResource(R.string.status_disconnecting)
        ConnectionState.ERROR -> stringResource(R.string.status_error)
        ConnectionState.DISCONNECTED -> stringResource(R.string.status_disconnected)
    }

    val hintText = when (state) {
        ConnectionState.CONNECTED -> stringResource(R.string.tap_to_disconnect)
        ConnectionState.CONNECTING -> "در حال برقراری تونل WireGuard…"
        ConnectionState.DISCONNECTING -> "در حال بستن نشست…"
        else -> stringResource(R.string.tap_to_connect)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(258.dp)
        ) {
            // Generated luxury radial energy backdrop
            Image(
                painter = painterResource(id = R.drawable.img_shield_backdrop),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(258.dp)
                    .clip(CircleShape)
                    .alpha(
                        when (state) {
                            ConnectionState.CONNECTED -> 0.85f
                            ConnectionState.CONNECTING -> 0.95f
                            else -> 0.58f
                        }
                    )
            )

            // Animated ripple rings and counter-rotating energy arcs
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension / 2f

                // Expanding pulse wave
                if (state == ConnectionState.CONNECTED || state == ConnectionState.CONNECTING) {
                    val rippleR = maxR * (0.58f + pulse * 0.40f)
                    val rippleAlpha = (1f - pulse) * 0.45f
                    drawCircle(
                        color = accentColor.copy(alpha = rippleAlpha),
                        radius = rippleR,
                        center = c,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                // Outer precision track
                drawCircle(
                    color = accentColor.copy(alpha = 0.22f),
                    radius = maxR * 0.78f,
                    center = c,
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // Segmented rotating arc 1
                val arcSize1 = Size(maxR * 1.56f, maxR * 1.56f)
                val arcTopLeft1 = Offset(c.x - arcSize1.width / 2f, c.y - arcSize1.height / 2f)
                val sweep1 = if (state == ConnectionState.CONNECTING) 115f else 72f
                drawArc(
                    brush = Brush.sweepGradient(
                        0f to Color.Transparent,
                        0.5f to accentColor,
                        1f to Color.Transparent
                    ),
                    startAngle = rotation,
                    sweepAngle = sweep1,
                    useCenter = false,
                    topLeft = arcTopLeft1,
                    size = arcSize1,
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentColor.copy(alpha = 0.7f),
                    startAngle = rotation + 180f,
                    sweepAngle = sweep1,
                    useCenter = false,
                    topLeft = arcTopLeft1,
                    size = arcSize1,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                // Counter-rotating inner ring when connecting
                if (state == ConnectionState.CONNECTING || state == ConnectionState.CONNECTED) {
                    val arcSize2 = Size(maxR * 1.32f, maxR * 1.32f)
                    val arcTopLeft2 = Offset(c.x - arcSize2.width / 2f, c.y - arcSize2.height / 2f)
                    drawArc(
                        color = RoseGold.copy(alpha = if (state == ConnectionState.CONNECTING) 0.72f else 0.35f),
                        startAngle = -rotation * 1.4f,
                        sweepAngle = 60f,
                        useCenter = false,
                        topLeft = arcTopLeft2,
                        size = arcSize2,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Central clickable tactile glassmorphic orb
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .scale(buttonScale)
                    .size(144.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.radialGradient(
                            colors = when (state) {
                                ConnectionState.CONNECTED -> listOf(
                                    Color(0xFF153B2B),
                                    Color(0xFF0E1F19),
                                    ObsidianVoid
                                )
                                ConnectionState.CONNECTING -> listOf(
                                    CrimsonGlow.copy(alpha = 0.85f),
                                    DeepMerlot,
                                    ObsidianVoid
                                )
                                else -> listOf(
                                    BurgundyPrimary.copy(alpha = 0.75f),
                                    GarnetSurface,
                                    ObsidianVoid
                                )
                            }
                        )
                    )
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                accentColor.copy(alpha = 0.95f),
                                accentColor.copy(alpha = 0.25f),
                                RoseGold.copy(alpha = 0.55f)
                            )
                        ),
                        shape = CircleShape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true, color = accentColor),
                        onClick = onClick
                    )
                    .semantics { contentDescription = "$statusText - $hintText" }
                    .testTag("vpn_connect_button")
            ) {
                Icon(
                    imageVector = when (state) {
                        ConnectionState.CONNECTED -> Icons.Rounded.Shield
                        ConnectionState.CONNECTING, ConnectionState.DISCONNECTING -> Icons.Rounded.Sync
                        ConnectionState.ERROR -> Icons.Rounded.Lock
                        ConnectionState.DISCONNECTED -> Icons.Rounded.PowerSettingsNew
                    },
                    contentDescription = null,
                    tint = if (state == ConnectionState.CONNECTED) ConnectedEmerald else WarmIvory,
                    modifier = Modifier.size(54.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = statusText,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = if (state == ConnectionState.CONNECTED) ConnectedEmerald else WarmIvory
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = hintText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
