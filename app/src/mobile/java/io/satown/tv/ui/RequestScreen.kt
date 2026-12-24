package io.satown.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.satown.tv.data.jellyseerr.SeerrResult
import io.satown.tv.data.jellyseerr.SeerrStatus
import io.satown.tv.ui.theme.AccentBlue
import io.satown.tv.ui.theme.AccentPurple
import io.satown.tv.ui.theme.BorderDark
import io.satown.tv.ui.theme.GlassCard
import io.satown.tv.ui.theme.AccentGradient
import io.satown.tv.ui.theme.GlassFillStrong
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.NeonPurple
import io.satown.tv.ui.theme.TextPrimary
import io.satown.tv.ui.theme.TextSecondary
import io.satown.tv.ui.theme.liquidGlassActive
import io.satown.tv.ui.components.GlassPrimaryButton
import io.satown.tv.ui.components.GlassSecondaryButton
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce

@OptIn(FlowPreview::class)
@Composable
fun RequestScreen(vm: HomeViewModel) {
    val results by vm.seerrResults.collectAsState()
    val loading by vm.seerrLoading.collectAsState()
    val message by vm.seerrMessage.collectAsState()
    val isLoggedIn by vm.seerrLoggedIn.collectAsState()
    val seerrError by vm.seerrLoginError.collectAsState()

    var query by remember { mutableStateOf("") }
    var confirmTarget by remember { mutableStateOf<SeerrResult?>(null) }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(query) {
        snapshotFlow { query }.debounce(400).collect { vm.searchSeerr(it) }
    }

    LaunchedEffect(message) {
        if (message != null) { kotlinx.coroutines.delay(3000); vm.clearSeerrMessage() }
    }

    if (!isLoggedIn) {
        SeerrLoginPrompt(vm = vm, lastError = seerrError)
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D1124))
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Tìm phim để yêu cầu…", color = Muted) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = Muted) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedBorderColor = AccentPurple,
                unfocusedBorderColor = BorderDark,
                cursorColor = AccentPurple,
                focusedContainerColor = GlassCard,
                unfocusedContainerColor = GlassCard,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                focusManager.clearFocus(); vm.searchSeerr(query)
            }),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(12.dp))

        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AccentPurple, modifier = Modifier.size(36.dp))
            }
            query.isBlank() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🔍", fontSize = 36.sp)
                    Text("Nhập tên phim để tìm kiếm", color = Muted, fontSize = 14.sp)
                }
            }
            results.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Không tìm thấy kết quả", color = Muted, fontSize = 14.sp)
            }
            else -> LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(results, key = { "${it.mediaType}-${it.id}" }) { item ->
                    SeerrResultCard(item = item, onRequest = { confirmTarget = it })
                }
            }
        }
    }

    if (message != null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Box(
                modifier = Modifier
                    .padding(bottom = 80.dp, start = 16.dp, end = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1A2340))
                    .padding(16.dp),
            ) {
                Text(message!!, color = TextPrimary, fontSize = 14.sp)
            }
        }
    }

    if (confirmTarget != null) {
        val target = confirmTarget!!
        Dialog(onDismissRequest = { confirmTarget = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassActive(RoundedCornerShape(20.dp), fill = GlassFillStrong, glowColor = NeonPurple)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Yêu cầu phim", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(
                    "Gửi yêu cầu thêm \"${target.displayTitle}\" (${target.year ?: "?"}) vào Seerr?",
                    color = TextSecondary, fontSize = 14.sp,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlassSecondaryButton("Hủy", onClick = { confirmTarget = null }, modifier = Modifier.weight(1f))
                    GlassPrimaryButton(
                        "Gửi yêu cầu",
                        onClick = { vm.submitSeerrRequest(target); confirmTarget = null },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SeerrLoginPrompt(vm: HomeViewModel, lastError: String?) {
    val jellyfinSession = vm.session
    var seerrUrl by remember { mutableStateOf(vm.seerrRepo?.session?.serverUrl ?: "") }
    var password by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedBorderColor = AccentPurple,
        unfocusedBorderColor = BorderDark,
        cursorColor = AccentPurple,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D1124))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("🎬", fontSize = 40.sp)
            Text("Đăng nhập Seerr", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                "Dùng tài khoản Jellyfin (${jellyfinSession.userName}) để đăng nhập",
                color = Muted, fontSize = 13.sp,
            )

            OutlinedTextField(
                value = seerrUrl,
                onValueChange = { seerrUrl = it },
                label = { Text("Seerr URL") },
                placeholder = { Text("https://seerr.example.com", color = Muted.copy(alpha = 0.5f)) },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(10.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Mật khẩu Jellyfin") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                colors = fieldColors,
                shape = RoundedCornerShape(10.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth(),
            )

            if (lastError != null) {
                Text(
                    "❌  $lastError",
                    color = Color(0xFFFF6B6B),
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Button(
                onClick = {
                    focusManager.clearFocus()
                    vm.seerrLogin(seerrUrl, jellyfinSession.userName, password)
                },
                enabled = seerrUrl.isNotBlank() && password.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(48.dp).background(AccentGradient, RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            ) {
                Text("Đăng nhập", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SeerrResultCard(item: SeerrResult, onRequest: (SeerrResult) -> Unit) {
    val status = item.requestStatus
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = item.posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 56.dp, height = 80.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(GlassCard),
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.displayTitle, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (item.mediaType == "tv") "Phim bộ" else "Phim lẻ", fontSize = 11.sp, color = Muted)
                    if (item.year != null) Text("· ${item.year}", fontSize = 11.sp, color = Muted)
                }
                if (status != SeerrStatus.NONE) {
                    Text(
                        status.label,
                        fontSize = 11.sp,
                        color = when (status) {
                            SeerrStatus.AVAILABLE -> Color(0xFF4CAF50)
                            SeerrStatus.PENDING, SeerrStatus.PROCESSING -> AccentBlue
                            else -> Muted
                        },
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            Spacer(Modifier.width(4.dp))

            when (status) {
                SeerrStatus.AVAILABLE -> Icon(Icons.Default.Check, null, tint = Color(0xFF4CAF50), modifier = Modifier.size(24.dp))
                SeerrStatus.PENDING, SeerrStatus.PROCESSING, SeerrStatus.PARTIAL -> {
                    OutlinedButton(
                        onClick = {},
                        enabled = false,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) { Text(status.label, fontSize = 12.sp) }
                }
                SeerrStatus.NONE -> Button(
                    onClick = { onRequest(item) },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.background(AccentGradient, RoundedCornerShape(8.dp)),
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Yêu cầu", fontSize = 12.sp)
                }
            }
        }
    }
}
