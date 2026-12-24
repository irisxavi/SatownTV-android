package io.satown.tv.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.satown.tv.ui.theme.NeonCyan

/**
 * Dấu tick neon dùng chung cho toàn app — check cyan phát sáng.
 * Dùng cho mọi trạng thái "đã chọn" (track, quality, sub, tab…).
 */
@Composable
fun NeonCheck(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        // Lớp glow (mờ + to hơn); dưới API 31 blur là no-op nhưng vẫn cho quầng nhạt
        Icon(
            Icons.Default.Check,
            contentDescription = null,
            tint = NeonCyan.copy(alpha = 0.6f),
            modifier = Modifier.size(size).blur(5.dp),
        )
        // Lớp nét chính
        Icon(
            Icons.Default.Check,
            contentDescription = "Đã chọn",
            tint = NeonCyan,
            modifier = Modifier.size(size * 0.85f),
        )
    }
}
