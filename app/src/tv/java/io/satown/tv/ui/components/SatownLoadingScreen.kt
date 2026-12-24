package io.satown.tv.ui.components

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import io.satown.tv.ui.theme.AccentBlue
import io.satown.tv.ui.theme.AccentPurple

@Composable
fun SatownLoadingScreen() {
    val infiniteTransition = rememberInfiniteTransition(label = "bar")

    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "progress",
    )

    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFF0D1124)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            brush = Brush.linearGradient(listOf(AccentPurple, AccentBlue)),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 56.sp,
                        ),
                    ) { append("Satown") }
                },
            )

            // Track
            Box(
                modifier = Modifier
                    .width(160.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF1A1F2E)),
            ) {
                // Sliding bar — 40% width, bounces left ↔ right
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.4f)
                        .height(3.dp)
                        .offset { IntOffset((progress * 96.dp.toPx()).toInt(), 0) }
                        .clip(RoundedCornerShape(2.dp))
                        .background(Brush.linearGradient(listOf(AccentPurple, AccentBlue))),
                )
            }
        }
    }
}
