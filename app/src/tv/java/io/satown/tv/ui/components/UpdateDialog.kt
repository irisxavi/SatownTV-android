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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import io.satown.tv.ui.UpdateUi
import io.satown.tv.ui.UpdateViewModel
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.NeonCyan
import io.satown.tv.ui.theme.TextPrimary

/** Hộp thoại "Có phiên bản mới" (TV, điều khiển D-pad). Bản Mobile ở mobile/.../UpdateDialog.kt. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun UpdateDialog(vm: UpdateViewModel) {
    val state by vm.state.collectAsState()
    val s = state
    if (s is UpdateUi.None) return
    val busy = s is UpdateUi.Downloading
    val focus = remember { FocusRequester() }
    // runCatching: nút chưa gắn vào cây focus ở khung đầu → requestFocus ném IllegalStateException (xem bẫy D-pad)
    LaunchedEffect(busy) { if (!busy) runCatching { focus.requestFocus() } }

    Dialog(onDismissRequest = { if (!busy) vm.dismiss() }) {
        Column(
            modifier = Modifier
                .width(420.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1A2040))
                .padding(20.dp),
        ) {
            Text("Có phiên bản mới", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.height(8.dp))
            val msg = when (s) {
                is UpdateUi.Available -> "Phiên bản ${s.info.versionName} (${s.info.versionCode}) đã sẵn sàng."
                is UpdateUi.Downloading -> "Đang tải ${s.info.versionName}… ${(s.progress * 100).toInt()}%"
                is UpdateUi.Failed -> s.message
                UpdateUi.None -> ""
            }
            Text(msg, fontSize = 13.sp, color = Muted)
            if (s is UpdateUi.Downloading) {
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF2A3350))) {
                    Box(Modifier.fillMaxWidth(s.progress.coerceIn(0f, 1f)).height(6.dp).background(NeonCyan))
                }
            }
            if (!busy) {
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    UpdateButton(
                        if (s is UpdateUi.Failed && !s.needsPermission) "Thử lại" else "Cập nhật",
                        Modifier.weight(1f).focusRequester(focus),
                    ) { vm.start() }
                    UpdateButton("Để sau", Modifier.weight(1f)) { vm.dismiss() }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun UpdateButton(label: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color(0xFF1E2845),
            focusedContainerColor = Color(0xFF2A3A5C),
        ),
        modifier = modifier,
    ) {
        Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
            Text(label, fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
        }
    }
}
