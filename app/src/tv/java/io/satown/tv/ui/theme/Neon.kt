package io.satown.tv.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text

// Neon tokens cho TV (mirror bản mobile) — flavor riêng nên không đụng nhau.
val NeonCyan = Color(0xFF3BE1FF)
val NeonPurple = Color(0xFFA46BFF)

/** Dấu tick neon cyan phát sáng — đồng bộ với bản mobile. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun NeonCheck(fontSize: TextUnit = 13.sp) {
    Box(contentAlignment = Alignment.Center) {
        Text("✓", fontSize = fontSize, fontWeight = FontWeight.Bold, color = NeonCyan.copy(alpha = 0.6f), modifier = Modifier.blur(4.dp))
        Text("✓", fontSize = fontSize, fontWeight = FontWeight.Bold, color = NeonCyan)
    }
}
