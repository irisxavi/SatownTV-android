package io.satown.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import io.satown.tv.ui.theme.AccentBlue
import io.satown.tv.ui.theme.AccentGradient
import io.satown.tv.ui.theme.AccentPurple
import io.satown.tv.ui.theme.Bg
import io.satown.tv.ui.theme.BorderDark
import io.satown.tv.ui.theme.GlassBorder
import io.satown.tv.ui.theme.GlassCard
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.TextPrimary

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun LoginScreen(vm: HomeViewModel) {
    var server by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val error by vm.loginError.collectAsState()

    val serverFocus = remember { FocusRequester() }
    val userFocus = remember { FocusRequester() }
    val passFocus = remember { FocusRequester() }
    val btnFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) { serverFocus.requestFocus() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0D1124), Color(0xFF111B35)))),
        contentAlignment = Alignment.Center,
    ) {
        // Decorative blobs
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

        // Login card with glassmorphism
        Column(
            modifier = Modifier
                .width(360.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(GlassCard)
                .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.ExtraBold)) {
                        append("Satown")
                    }
                    withStyle(SpanStyle(color = Muted, fontWeight = FontWeight.Normal)) {
                        append(" × ")
                    }
                    withStyle(SpanStyle(brush = AccentGradient, fontWeight = FontWeight.ExtraBold)) {
                        append("Jellyfin")
                    }
                },
                fontSize = 22.sp,
            )
            Text("Sign in to continue", color = Muted, fontSize = 13.sp)

            Spacer(Modifier.height(8.dp))

            TvTextField(
                value = server,
                onValueChange = { server = it },
                label = "Server URL",
                focusRequester = serverFocus,
                imeAction = ImeAction.Next,
                onNext = { userFocus.requestFocus() },
            )
            TvTextField(
                value = username,
                onValueChange = { username = it },
                label = "Username",
                focusRequester = userFocus,
                imeAction = ImeAction.Next,
                onNext = { passFocus.requestFocus() },
            )
            TvTextField(
                value = password,
                onValueChange = { password = it },
                label = "Password",
                isPassword = true,
                focusRequester = passFocus,
                imeAction = ImeAction.Done,
                onNext = { btnFocus.requestFocus() },
            )

            if (error != null) {
                Text(text = error!!, color = Color(0xFFFF6B6B), fontSize = 12.sp)
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = { vm.login(server, username, password) },
                modifier = Modifier
                    .width(296.dp)
                    .focusRequester(btnFocus),
            ) {
                Text("Sign In", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun TvTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    focusRequester: FocusRequester,
    imeAction: ImeAction = ImeAction.Next,
    onNext: () -> Unit = {},
    isPassword: Boolean = false,
) {
    var isFocused by remember { mutableStateOf(false) }
    val accentGradient = Brush.linearGradient(listOf(AccentPurple, AccentBlue))
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(modifier = Modifier.width(296.dp)) {
        Text(label, color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(4.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
            cursorBrush = SolidColor(AccentPurple),
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Text,
                imeAction = imeAction,
            ),
            keyboardActions = KeyboardActions(
                onNext = { onNext() },
                onDone = { onNext() },
            ),
            modifier = Modifier
                .width(296.dp)
                .focusRequester(focusRequester)
                .onFocusChanged {
                    isFocused = it.isFocused
                    if (it.isFocused) keyboardController?.show()
                }
                .background(Color(0xFF0D1527), RoundedCornerShape(10.dp))
                .border(
                    width = if (isFocused) 1.5.dp else 1.dp,
                    brush = if (isFocused) accentGradient else SolidColor(BorderDark),
                    shape = RoundedCornerShape(10.dp),
                )
                .padding(horizontal = 14.dp, vertical = 11.dp),
        )
    }
}
