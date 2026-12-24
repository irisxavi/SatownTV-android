package io.satown.tv.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.satown.tv.ui.theme.GlassFill
import io.satown.tv.ui.theme.NeonBorderGradient
import io.satown.tv.ui.theme.NeonCyan
import io.satown.tv.ui.theme.NeonFillGradient
import io.satown.tv.ui.theme.neonGlow

/**
 * Switch kính kiểu Liquid Glass — track gradient neon + glow khi bật, thumb trắng trượt.
 * Chưa gắn ở màn nào (app chưa có settings toggle) — sẵn sàng dùng khi cần.
 */
@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val trackShape = RoundedCornerShape(50)
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 3.dp,
        animationSpec = tween(180),
        label = "thumbOffset",
    )
    Box(
        modifier = modifier
            .then(if (checked) Modifier.neonGlow(trackShape, NeonCyan, 12.dp) else Modifier)
            .size(width = 50.dp, height = 28.dp)
            .clip(trackShape)
            .background(if (checked) NeonFillGradient else Brush.linearGradient(listOf(GlassFill, GlassFill)))
            .border(
                BorderStroke(
                    1.dp,
                    if (checked) NeonBorderGradient
                    else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.12f))),
                ),
                trackShape,
            )
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .clip(CircleShape)
                .then(if (checked) Modifier.neonGlow(CircleShape, NeonCyan, 8.dp) else Modifier)
                .background(Color.White),
        )
    }
}
