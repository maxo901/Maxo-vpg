package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.ConnectedEmerald
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GarnetSurface
import com.example.ui.theme.LalezarFamily
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseGold
import com.example.ui.theme.SmokedBurgundy
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WineBorder
import com.example.vpn.ConnectionState

@Composable
fun ConnectionOrb(
    state: ConnectionState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent by animateColorAsState(
        targetValue = when (state) {
            ConnectionState.CONNECTED -> ConnectedEmerald
            ConnectionState.CONNECTING -> CrimsonGlow
            ConnectionState.ERROR -> ErrorCoral
            ConnectionState.DISCONNECTING -> RoseGold
            ConnectionState.DISCONNECTED -> BurgundyPrimary
        },
        animationSpec = tween(260),
        label = "orb_color"
    )

    val ringScale = if (state == ConnectionState.CONNECTING) {
        val inf = rememberInfiniteTransition(label = "connecting_pulse")
        val s by inf.animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "scale"
        )
        s
    } else 1f

    val statusText = when (state) {
        ConnectionState.CONNECTED -> stringResource(R.string.status_connected)
        ConnectionState.CONNECTING -> stringResource(R.string.status_connecting)
        ConnectionState.DISCONNECTING -> stringResource(R.string.status_disconnecting)
        ConnectionState.ERROR -> stringResource(R.string.status_error)
        ConnectionState.DISCONNECTED -> stringResource(R.string.status_disconnected)
    }

    val hintText = when (state) {
        ConnectionState.CONNECTED -> stringResource(R.string.tap_to_disconnect)
        ConnectionState.CONNECTING -> "لطفاً صبر کنید…"
        else -> stringResource(R.string.tap_to_connect)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(196.dp)
                .scale(ringScale)
                .clip(CircleShape)
                .background(SmokedBurgundy.copy(alpha = 0.55f))
                .border(1.5.dp, accent.copy(alpha = 0.45f), CircleShape)
        ) {
            if (state == ConnectionState.CONNECTING || state == ConnectionState.DISCONNECTING) {
                CircularProgressIndicator(
                    color = accent,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(164.dp)
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(144.dp)
                    .clip(CircleShape)
                    .background(
                        if (state == ConnectionState.CONNECTED) Color(0xFF102A20)
                        else GarnetSurface
                    )
                    .border(
                        width = 2.5.dp,
                        color = if (state == ConnectionState.DISCONNECTED) WineBorder else accent,
                        shape = CircleShape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true, color = accent),
                        onClick = onClick
                    )
                    .semantics { contentDescription = "$statusText - $hintText" }
                    .testTag("vpn_connect_button")
            ) {
                Icon(
                    imageVector = if (state == ConnectionState.CONNECTED) Icons.Rounded.Shield else Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    tint = if (state == ConnectionState.CONNECTED) ConnectedEmerald else WarmIvory,
                    modifier = Modifier.size(54.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = statusText,
            fontFamily = LalezarFamily,
            fontSize = 26.sp,
            color = if (state == ConnectionState.CONNECTED) ConnectedEmerald else WarmIvory
        )
        Text(
            text = hintText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
