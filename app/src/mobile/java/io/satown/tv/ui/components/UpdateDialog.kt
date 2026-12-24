package io.satown.tv.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.satown.tv.ui.UpdateUi
import io.satown.tv.ui.UpdateViewModel

/** Hộp thoại "Có phiên bản mới" (Mobile). Bản TV nằm ở tv/.../UpdateDialog.kt — giữ logic ở [UpdateViewModel]. */
@Composable
fun UpdateDialog(vm: UpdateViewModel) {
    val state by vm.state.collectAsState()
    val s = state
    if (s is UpdateUi.None) return

    val busy = s is UpdateUi.Downloading
    AlertDialog(
        onDismissRequest = { if (!busy) vm.dismiss() },
        title = { Text("Có phiên bản mới") },
        text = {
            Column {
                when (s) {
                    is UpdateUi.Available -> Text("Phiên bản ${s.info.versionName} (${s.info.versionCode}) đã sẵn sàng.")
                    is UpdateUi.Downloading -> {
                        Text("Đang tải ${s.info.versionName}… ${(s.progress * 100).toInt()}%")
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth())
                    }
                    is UpdateUi.Failed -> Text(s.message)
                    UpdateUi.None -> Unit
                }
            }
        },
        confirmButton = {
            if (!busy) TextButton(onClick = { vm.start() }) {
                Text(if (s is UpdateUi.Failed && !s.needsPermission) "Thử lại" else "Cập nhật")
            }
        },
        dismissButton = {
            if (!busy) TextButton(onClick = { vm.dismiss() }) { Text("Để sau") }
        },
    )
}
