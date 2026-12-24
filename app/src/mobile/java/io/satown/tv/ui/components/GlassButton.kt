package io.satown.tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.satown.tv.ui.theme.GlassFill
import io.satown.tv.ui.theme.GlassSheen
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.NeonBorderGradient
import io.satown.tv.ui.theme.NeonBorderGradientSoft
import io.satown.tv.ui.theme.NeonCyan
import io.satown.tv.ui.theme.NeonFillGradient
import io.satown.tv.ui.theme.NeonPurple
import io.satown.tv.ui.theme.TextPrimary
import io.satown.tv.ui.theme.neonGlow

/** Primary — nền gradient neon + glow, chữ trắng đậm (nút "Create workspace"). */
@Composable
fun GlassPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .then(if (enabled) Modifier.neonGlow(shape, NeonCyan, 18.dp) else Modifier)
            .clip(shape)
            .background(if (enabled) NeonFillGradient else Brush.linearGradient(listOf(GlassFill, GlassFill)))
            .background(GlassSheen, shape)
            .border(BorderStroke(1.dp, NeonBorderGradient), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (enabled) Color.White else Muted,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** Secondary — nền kính tối trong mờ, viền mờ, chữ dịu (nút "Invite member"). */
@Composable
fun GlassSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(GlassFill, shape)
            .background(GlassSheen, shape)
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = TextPrimary.copy(alpha = 0.85f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Icon button tròn — viền gradient neon + glow (nút "+"). */
@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Int = 52,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .size(size.dp)
            .neonGlow(CircleShape, NeonPurple, 16.dp)
            .clip(CircleShape)
            .background(GlassFill, CircleShape)
            .background(GlassSheen, CircleShape)
            .border(BorderStroke(1.5.dp, NeonBorderGradient), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}
