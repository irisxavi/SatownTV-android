package io.satown.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import io.satown.tv.data.JellyfinSession
import io.satown.tv.data.PlaybackPrefs
import io.satown.tv.data.SubtitleStylePrefs
import io.satown.tv.ui.theme.AccentBlue
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.NeonCyan
import io.satown.tv.ui.theme.TextPrimary

/** Cài đặt phụ đề trên TV — bấm OK vào từng dòng để xoay vòng giá trị. Áp dụng lần phát kế tiếp. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SubtitleSettingsDialog(session: JellyfinSession, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { SubtitleStylePrefs(context) }
    var size by remember { mutableStateOf(prefs.sizeScale) }
    var color by remember { mutableStateOf(prefs.colorName) }
    var bg by remember { mutableStateOf(prefs.background) }
    var edge by remember { mutableStateOf(prefs.edge) }
    var font by remember { mutableStateOf(prefs.font) }
    val playbackPrefs = remember { PlaybackPrefs(context) }
    var noPassthrough by remember { mutableStateOf(playbackPrefs.disablePassthrough) }
    var lang by remember { mutableStateOf(session.preferredSubtitleLanguage) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(420.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1A2040))
                .padding(vertical = 16.dp),
        ) {
            Text(
                "💬  Cài đặt phụ đề & âm thanh",
                fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Text(
                "Áp dụng cho lần phát kế tiếp",
                fontSize = 11.sp, color = Muted,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(6.dp))

            SettingRow("Ngôn ngữ mặc định", SubtitleStylePrefs.label(SubtitleStylePrefs.LANG_OPTIONS, lang)) {
                lang = SubtitleStylePrefs.next(SubtitleStylePrefs.LANG_OPTIONS, lang)
                session.preferredSubtitleLanguage = lang
            }
            SettingRow("Cỡ chữ", SubtitleStylePrefs.label(SubtitleStylePrefs.SIZE_OPTIONS, size)) {
                size = SubtitleStylePrefs.next(SubtitleStylePrefs.SIZE_OPTIONS, size); prefs.sizeScale = size
            }
            SettingRow("Màu chữ", SubtitleStylePrefs.label(SubtitleStylePrefs.COLOR_OPTIONS, color)) {
                color = SubtitleStylePrefs.next(SubtitleStylePrefs.COLOR_OPTIONS, color); prefs.colorName = color
            }
            SettingRow("Nền chữ", if (bg) "Bật" else "Tắt") {
                bg = !bg; prefs.background = bg
            }
            SettingRow("Viền / bóng", SubtitleStylePrefs.label(SubtitleStylePrefs.EDGE_OPTIONS, edge)) {
                edge = SubtitleStylePrefs.next(SubtitleStylePrefs.EDGE_OPTIONS, edge); prefs.edge = edge
            }
            SettingRow("Font", SubtitleStylePrefs.label(SubtitleStylePrefs.FONT_OPTIONS, font)) {
                font = SubtitleStylePrefs.next(SubtitleStylePrefs.FONT_OPTIONS, font); prefs.font = font
            }
            SettingRow("Âm thanh Dolby (AC3/E-AC3)", if (noPassthrough) "Chuyển sang AAC" else "Passthrough") {
                noPassthrough = !noPassthrough; playbackPrefs.disablePassthrough = noPassthrough
            }

            Spacer(Modifier.height(10.dp))
            Surface(
                onClick = onDismiss,
                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = Color(0xFF1E2845),
                    focusedContainerColor = Color(0xFF2A3A5C),
                ),
                modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth(),
            ) {
                Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Text("Đóng", fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SettingRow(label: String, value: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(8.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            focusedContainerColor = Color(0xFF1E2A45),
        ),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, fontSize = 13.sp, color = TextPrimary)
            Text(value, fontSize = 13.sp, color = NeonCyan, fontWeight = FontWeight.SemiBold)
        }
    }
}
