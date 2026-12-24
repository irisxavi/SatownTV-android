package io.satown.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.satown.tv.ui.theme.AccentGradient
import io.satown.tv.ui.theme.Bg
import io.satown.tv.ui.theme.GlassBorder
import io.satown.tv.ui.theme.GlassCard
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.NeonCyan
import io.satown.tv.ui.theme.NeonPurple
import io.satown.tv.ui.theme.TextPrimary
import io.satown.tv.ui.components.GlassPrimaryButton

@Composable
fun LoginScreen(vm: HomeViewModel) {
    var server by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val error by vm.loginError.collectAsState()

    // Seerr optional section
    val seerrSession = vm.seerrRepo?.session
    var seerrUrl by remember { mutableStateOf(seerrSession?.serverUrl ?: "") }
    val seerrError by vm.seerrLoginError.collectAsState()

    val passFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedBorderColor = NeonCyan,
        unfocusedBorderColor = NeonPurple.copy(alpha = 0.45f),
        cursorColor = NeonCyan,
        focusedLabelColor = NeonCyan,
        unfocusedLabelColor = Muted,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0D1124), Color(0xFF111B35))))
            .imePadding(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x403C2A66), Color.Transparent),
                        center = Offset(Float.MAX_VALUE, 0f),
                        radius = 800f,
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .verticalScroll(rememberScrollState())
                .background(GlassCard, RoundedCornerShape(20.dp))
                .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Title
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.ExtraBold)) { append("SatownTV") }
                    withStyle(SpanStyle(color = Muted, fontWeight = FontWeight.Normal)) { append(" × ") }
                    withStyle(SpanStyle(brush = AccentGradient, fontWeight = FontWeight.ExtraBold)) { append("Jellyfin") }
                },
                fontSize = 22.sp,
            )
            Text("Đăng nhập để tiếp tục", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))

            // ── Jellyfin section ──
            OutlinedTextField(
                value = server,
                onValueChange = { server = it },
                label = { Text("Server URL") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(10.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Tên đăng nhập") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(10.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { passFocus.requestFocus() }),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Mật khẩu") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                colors = fieldColors,
                shape = RoundedCornerShape(10.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth().focusRequester(passFocus),
            )

                    if (error != null) {
                Text(text = error!!, color = Color(0xFFFF6B6B), fontSize = 12.sp)
            }

            // ── Seerr URL (optional) ──
            HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(vertical = 4.dp))

            OutlinedTextField(
                value = seerrUrl,
                onValueChange = { seerrUrl = it },
                label = { Text("Seerr URL (tùy chọn)") },
                placeholder = { Text("https://seerr.example.com", color = Muted.copy(alpha = 0.5f)) },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(10.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth(),
            )
            if (seerrUrl.isNotBlank()) {
                Text(
                    "Sẽ tự động đăng nhập Seerr bằng tài khoản Jellyfin",
                    fontSize = 11.sp, color = Muted.copy(alpha = 0.7f),
                )
            }
            if (seerrError != null) {
                Text(text = seerrError!!, color = Color(0xFFFF6B6B), fontSize = 12.sp)
            }

            Spacer(Modifier.height(4.dp))
            GlassPrimaryButton(
                text = "Đăng nhập",
                onClick = {
                    focusManager.clearFocus()
                    vm.login(server, username, password)
                    if (seerrUrl.isNotBlank()) {
                        vm.seerrLogin(seerrUrl, username, password)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
            )
        }
    }
}
