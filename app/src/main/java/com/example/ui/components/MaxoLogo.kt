package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.LalezarFamily
import com.example.ui.theme.WarmIvory

/**
 * Clean geometric "M" shield emblem + bold Lalezar MAXO wordmark.
 */
@Composable
fun MaxoBrandLogo(
    modifier: Modifier = Modifier,
    showSubtitle: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.size(34.dp)) {
            val w = size.width
            val h = size.height
            val mPath = Path().apply {
                moveTo(w * 0.14f, h * 0.80f)
                lineTo(w * 0.14f, h * 0.22f)
                lineTo(w * 0.50f, h * 0.58f)
                lineTo(w * 0.86f, h * 0.22f)
                lineTo(w * 0.86f, h * 0.80f)
            }
            drawPath(
                path = mPath,
                color = CrimsonGlow,
                style = Stroke(
                    width = w * 0.16f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            // Subtle center accent dot
            drawCircle(
                color = WarmIvory,
                radius = w * 0.075f,
                center = androidx.compose.ui.geometry.Offset(w * 0.50f, h * 0.26f)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (showSubtitle) "MAXO VPN" else "MAXO",
            fontFamily = LalezarFamily,
            fontSize = 26.sp,
            letterSpacing = 1.sp,
            color = Color.White
        )
    }
}
