package io.satown.tv.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ── Liquid Glass palette ─────────────────────────────────────────────
// Neon cyan → violet, nền tối trong mờ, viền gradient phát sáng.
val NeonCyan = Color(0xFF3BE1FF)
val NeonBlue = Color(0xFF4C8DFF)
val NeonPurple = Color(0xFFA46BFF)  // tím lệch xanh, không ngả hồng

// Nền kính: màu ĐỤC (opaque) — phải đục để bóng glow phía sau không xuyên qua thành mảng tối.
val GlassFill = Color(0xFF161E36)      // nền field/tab/card
val GlassFillSoft = Color(0xFF131A30)  // nhạt hơn cho vùng lớn
val GlassFillStrong = Color(0xFF0F1626) // đậm hơn cho modal

// Gradient viền neon chuẩn (cyan → tím) và bản mềm cho trạng thái nghỉ.
val NeonBorderGradient = Brush.linearGradient(listOf(NeonCyan, NeonPurple))
val NeonBorderGradientSoft = Brush.linearGradient(
    listOf(NeonCyan.copy(alpha = 0.55f), NeonPurple.copy(alpha = 0.55f)),
)
val NeonFillGradient = Brush.linearGradient(listOf(NeonCyan, NeonPurple))
// Highlight dọc mỏng phía trên tạo cảm giác "kính" (sáng trên → tối dưới).
val GlassSheen = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.10f),
    0.5f to Color.Transparent,
    1f to Color.Black.copy(alpha = 0.12f),
)

/**
 * Glow neon DUAL-TONE quanh 1 shape — ambient = tím, spot = cyan → bóng pha cả tím/xanh
 * (giống viền gradient), thay vì glow một màu. Đặt TRƯỚC .background/.border.
 * Tham số `color` giữ lại cho tương thích nguồn nhưng glow luôn là tím+xanh.
 */
fun Modifier.neonGlow(
    shape: Shape,
    color: Color = NeonPurple, // giữ để không vỡ call-site cũ; glow thực tế luôn dual-tone
    radius: Dp = 16.dp,
    alpha: Float = 0.6f,
): Modifier = this.shadow(
    elevation = radius,
    shape = shape,
    ambientColor = NeonPurple.copy(alpha = alpha),
    spotColor = NeonCyan.copy(alpha = alpha),
)

/**
 * Bề mặt kính: nền tối trong mờ + viền gradient neon + (tùy chọn) glow.
 * Dùng cho: text field, search field, select, card, tab item, toast, modal.
 */
fun Modifier.liquidGlass(
    shape: Shape,
    fill: Color = GlassFill,
    borderBrush: Brush = NeonBorderGradientSoft,
    borderWidth: Dp = 1.5.dp,
    glow: Boolean = false,
    glowColor: Color = NeonPurple,
    glowRadius: Dp = 14.dp,
): Modifier {
    var m = this
    if (glow) m = m.neonGlow(shape, glowColor, glowRadius)
    return m
        .background(fill, shape)
        .background(GlassSheen, shape)
        .border(BorderStroke(borderWidth, borderBrush), shape)
}

/** Bề mặt kính đang "active" — viền gradient đậm + glow rõ (tab chọn, field focus, primary). */
fun Modifier.liquidGlassActive(
    shape: Shape,
    fill: Color = GlassFill,
    glowColor: Color = NeonCyan,
): Modifier = this.liquidGlass(
    shape = shape,
    fill = fill,
    borderBrush = NeonBorderGradient,
    borderWidth = 1.5.dp,
    glow = true,
    glowColor = glowColor,
    glowRadius = 18.dp,
)

/** Màu overlay dùng cho ripple/nền nhấn nhẹ trên nền kính. */
val GlassRipple = NeonCyan.copy(alpha = 0.25f).compositeOver(Color.Transparent)
