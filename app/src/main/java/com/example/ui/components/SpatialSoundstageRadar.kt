package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.VirtualSpeakerLayout
import com.example.ui.theme.AtmosCyan
import com.example.ui.theme.CinemaMuted
import com.example.ui.theme.CinemaPlatinum
import com.example.ui.theme.DolbyGold
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated listener-centered 3D acoustic dome visualizing active virtual speaker nodes
 * (ear-level bed, overhead height layer, and LFE sub-bass pulse).
 */
@Composable
fun SpatialSoundstageRadar(
    layout: VirtualSpeakerLayout,
    enabled: Boolean,
    subBassGainDb: Float,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "radar_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse",
    )
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sweep",
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = (size.minDimension / 2f) * 0.86f
            val center = Offset(cx, cy)

            // Ambient radial glow representing overhead Atmos sphere
            if (enabled) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AtmosCyan.copy(alpha = 0.22f),
                            AtmosCyan.copy(alpha = 0.05f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = maxR * 1.1f,
                    ),
                    radius = maxR * 1.1f,
                    center = center,
                )
            }

            // Concentric acoustic dome rings (bed, elevated height dome, listener zone)
            val ringRadii = listOf(maxR, maxR * 0.68f, maxR * 0.36f)
            ringRadii.forEachIndexed { idx, r ->
                drawCircle(
                    color = if (idx == 0) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.09f),
                    radius = r,
                    center = center,
                    style = Stroke(
                        width = if (idx == 1) 1.5f else 1.2f,
                        pathEffect = if (idx == 1) PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) else null,
                    ),
                )
            }

            // Crosshair reference axes (Front/Back, Left/Right)
            drawLine(
                color = Color.White.copy(alpha = 0.08f),
                start = Offset(cx, cy - maxR),
                end = Offset(cx, cy + maxR),
                strokeWidth = 1f,
            )
            drawLine(
                color = Color.White.copy(alpha = 0.08f),
                start = Offset(cx - maxR, cy),
                end = Offset(cx + maxR, cy),
                strokeWidth = 1f,
            )

            // Animated sub-bass LFE shockwave ring
            if (enabled) {
                val bassIntensity = ((subBassGainDb + 2f) / 10f).coerceIn(0.25f, 1.0f)
                val pulseR = maxR * (0.18f + pulse * 0.80f)
                drawCircle(
                    color = DolbyGold.copy(alpha = (1f - pulse) * 0.38f * bassIntensity),
                    radius = pulseR,
                    center = center,
                    style = Stroke(width = 2.5f * bassIntensity),
                )

                // Rotating spatial object sweep arc
                drawArc(
                    color = AtmosCyan.copy(alpha = 0.40f),
                    startAngle = sweep,
                    sweepAngle = 55f,
                    useCenter = false,
                    topLeft = Offset(cx - maxR * 0.68f, cy - maxR * 0.68f),
                    size = androidx.compose.ui.geometry.Size(maxR * 1.36f, maxR * 1.36f),
                    style = Stroke(width = 2.8f),
                )
            }

            // Speaker nodes mapped by spherical azimuth (0° = top/front, CCW positive = left)
            layout.nodes.forEach { node ->
                val rad = (-node.azimuthDeg - 90.0) * PI / 180.0
                val ringFactor = when {
                    node.isLfe -> 0.42f
                    node.isHeight -> 0.66f
                    else -> 0.96f
                }
                val px = cx + (maxR * ringFactor * cos(rad)).toFloat()
                val py = cy + (maxR * ringFactor * sin(rad)).toFloat()
                val pos = Offset(px, py)

                val nodeColor = when {
                    !enabled -> CinemaMuted.copy(alpha = 0.5f)
                    node.isLfe -> DolbyGold
                    node.isHeight -> AtmosCyan
                    else -> CinemaPlatinum
                }

                // Soft beam connecting speaker to listener head
                if (enabled) {
                    drawLine(
                        color = nodeColor.copy(alpha = if (node.isHeight) 0.24f else 0.12f),
                        start = pos,
                        end = center,
                        strokeWidth = 1f,
                    )
                }

                // Outer glow halo
                drawCircle(
                    color = nodeColor.copy(alpha = 0.24f),
                    radius = if (node.isHeight) 11f else 9f,
                    center = pos,
                )
                // Core speaker dot
                drawCircle(
                    color = nodeColor,
                    radius = if (node.isLfe) 5.5f else if (node.isHeight) 4.8f else 4.2f,
                    center = pos,
                )
            }

            // Center listener head marker
            drawCircle(
                color = Color(0xFF0A0F1A),
                radius = 18f,
                center = center,
            )
            drawCircle(
                color = if (enabled) AtmosCyan else CinemaMuted,
                radius = 18f,
                center = center,
                style = Stroke(width = 2.2f),
            )
            // Front orientation triangle indicator
            val noseY = cy - 23f
            drawCircle(
                color = if (enabled) AtmosCyan else CinemaMuted,
                radius = 3.2f,
                center = Offset(cx, noseY),
            )
        }

        // Center label showing active channel architecture
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(48.dp))
            Text(
                text = if (enabled) layout.code else "BYPASS",
                color = if (enabled) AtmosCyan else CinemaMuted,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
            )
            Text(
                text = if (enabled) "${layout.nodes.size} nodes" else "direct",
                style = MaterialTheme.typography.labelSmall,
                color = CinemaMuted,
            )
        }
    }
}
