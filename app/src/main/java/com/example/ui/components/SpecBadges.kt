package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.player.HdrFormat
import com.example.player.StreamSpecs
import com.example.ui.theme.AtmosCyan
import com.example.ui.theme.CinemaPlatinum
import com.example.ui.theme.DolbyGold
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily

/**
 * Custom vector double-D cinema audio mark rendered cleanly via Compose Canvas.
 */
@Composable
private fun DoubleDMark(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val gap = w * 0.08f
        val half = (w - gap) / 2f

        // Left D facing right
        val leftPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(half * 0.42f, 0f)
            cubicTo(half * 1.08f, 0f, half * 1.08f, h, half * 0.42f, h)
            lineTo(0f, h)
            close()
        }
        // Right D facing left
        val rx = half + gap
        val rightPath = Path().apply {
            moveTo(w, 0f)
            lineTo(rx + half * 0.58f, 0f)
            cubicTo(rx - half * 0.08f, 0f, rx - half * 0.08f, h, rx + half * 0.58f, h)
            lineTo(w, h)
            close()
        }
        drawPath(leftPath, color = tint)
        drawPath(rightPath, color = tint)
    }
}

@Composable
fun DolbyVisionBadge(
    modifier: Modifier = Modifier,
    emphasized: Boolean = true,
) {
    val bg = if (emphasized) {
        Brush.horizontalGradient(listOf(Color(0xFF1A140B), Color(0xFF281D0D)))
    } else {
        Brush.horizontalGradient(listOf(Color(0xAA0D111A), Color(0xAA161B24)))
    }
    val border = if (emphasized) DolbyGold.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.25f)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DoubleDMark(
            tint = if (emphasized) DolbyGold else CinemaPlatinum,
            modifier = Modifier.size(width = 16.dp, height = 11.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = "VISION",
            color = if (emphasized) DolbyGold else CinemaPlatinum,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 1.4.sp,
        )
    }
}

@Composable
fun DolbyAtmosBadge(
    modifier: Modifier = Modifier,
    emphasized: Boolean = true,
) {
    val bg = if (emphasized) {
        Brush.horizontalGradient(listOf(Color(0xFF061B26), Color(0xFF0A2838)))
    } else {
        Brush.horizontalGradient(listOf(Color(0xAA0D111A), Color(0xAA161B24)))
    }
    val border = if (emphasized) AtmosCyan.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.25f)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DoubleDMark(
            tint = if (emphasized) AtmosCyan else CinemaPlatinum,
            modifier = Modifier.size(width = 16.dp, height = 11.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = "ATMOS",
            color = if (emphasized) AtmosCyan else CinemaPlatinum,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 1.4.sp,
        )
    }
}

@Composable
fun Hdr10PlusBadge(
    isPlus: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val accent = if (isPlus) DolbyGold else CinemaPlatinum
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xCC11151F))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(modifier = Modifier.size(width = 12.dp, height = 10.dp)) {
            drawRoundRect(
                color = accent,
                topLeft = Offset.Zero,
                size = Size(size.width, size.height),
                cornerRadius = CornerRadius(2f, 2f),
                style = Stroke(width = 1.6f),
            )
            drawCircle(
                color = accent,
                radius = size.minDimension * 0.22f,
                center = Offset(size.width * 0.5f, size.height * 0.5f),
            )
        }
        Spacer(Modifier.width(5.dp))
        Text(
            text = if (isPlus) "HDR10+" else "HDR10",
            color = accent,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
        )
    }
}

@Composable
fun ResolutionUhdBadge(
    label: String,
    modifier: Modifier = Modifier,
) {
    val is4k = label.contains("4K", ignoreCase = true)
    val border = if (is4k) CinemaPlatinum.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.28f)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xCC11151F))
            .border(1.dp, border, RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = CinemaPlatinum,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.7.sp,
        )
    }
}

@Composable
fun CompactSpecChip(
    label: String,
    tint: Color = CinemaPlatinum,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(22.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(tint.copy(alpha = 0.12f))
            .border(1.dp, tint.copy(alpha = 0.42f), RoundedCornerShape(5.dp))
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = tint,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 9.5.sp,
            letterSpacing = 0.5.sp,
        )
    }
}

/**
 * Dynamic row of official-style OTT stream spec badges driven by live libmpv properties
 * plus active ExtremePlayer SDR-to-DV / Spatial Audio processing state.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveStreamSpecBadgeRow(
    specs: StreamSpecs,
    spatialActive: Boolean,
    speakerLayoutCode: String,
    isSdrToDvActive: Boolean,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ResolutionUhdBadge(label = specs.resolutionLabel)

        when {
            specs.hdrFormat == HdrFormat.DOLBY_VISION || isSdrToDvActive -> {
                DolbyVisionBadge(emphasized = true)
            }
            specs.hdrFormat == HdrFormat.HDR10_PLUS -> Hdr10PlusBadge(isPlus = true)
            specs.hdrFormat == HdrFormat.HDR10 -> Hdr10PlusBadge(isPlus = false)
            specs.hdrFormat == HdrFormat.HLG -> CompactSpecChip("HLG HDR", DolbyGold)
        }

        if (specs.isAtmos || spatialActive) {
            DolbyAtmosBadge(emphasized = true)
        } else if (specs.isTrueHd) {
            CompactSpecChip("TRUEHD", AtmosCyan)
        } else if (specs.isDtsX) {
            CompactSpecChip("DTS:X", AtmosCyan)
        } else if (specs.isDdp) {
            CompactSpecChip("DDP 5.1", AtmosCyan)
        }

        if (spatialActive) {
            CompactSpecChip("OAR V1 · $speakerLayoutCode", AtmosCyan)
        }

        if (specs.fps >= 23.0) {
            CompactSpecChip(String.format("%.0f FPS", specs.fps), CinemaPlatinum)
        }
        if (specs.hwDecoder.isNotBlank() && specs.hwDecoder != "no") {
            CompactSpecChip("HW · ${specs.hwDecoder.uppercase().take(10)}", Color(0xFF2CE59B))
        }
    }
}
