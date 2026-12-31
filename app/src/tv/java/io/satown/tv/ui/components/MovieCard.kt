package io.satown.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import io.satown.tv.data.Movie
import io.satown.tv.ui.theme.AccentBlue
import io.satown.tv.ui.theme.CardDark
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.TextPrimary

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun MovieCard(
    movie: Movie,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .width(150.dp)
            .bringIntoViewOnChildFocus()
            .onFocusChanged { focused = it.isFocused || it.hasFocus },
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f),
            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
            // Remove scale animation and glow — both are expensive on TV hardware
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = CardDark,
                focusedContainerColor = CardDark,
            ),
            border = ClickableSurfaceDefaults.border(
                focusedBorder = Border(
                    border = androidx.compose.foundation.BorderStroke(2.dp, AccentBlue),
                    shape = RoundedCornerShape(12.dp),
                ),
            ),
        ) {
            Box {
                AsyncImage(
                    model = movie.posterUrl.takeIf { it.isNotBlank() },
                    contentDescription = movie.title,
                    modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f),
                    contentScale = ContentScale.Crop,
                )
                // Focus overlay — simple tint instead of glow
                if (focused) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Color(0x22FFFFFF)),
                    )
                }
                // Progress bar
                if (movie.progress != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color(0x55FFFFFF)),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(movie.progress.coerceIn(0f, 1f))
                            .height(3.dp)
                            .background(AccentBlue),
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = movie.title,
            fontSize = 12.sp,
            fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = if (focused) TextPrimary else Muted,
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun EpisodeCard(
    movie: Movie,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .width(220.dp)
            .rememberedFocus()
            .onFocusChanged { focused = it.isFocused || it.hasFocus },
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f),
            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = CardDark,
                focusedContainerColor = CardDark,
            ),
            border = ClickableSurfaceDefaults.border(
                focusedBorder = Border(
                    border = androidx.compose.foundation.BorderStroke(2.dp, AccentBlue),
                    shape = RoundedCornerShape(10.dp),
                ),
            ),
        ) {
            Box {
                AsyncImage(
                    model = (movie.backdropUrl.ifBlank { movie.posterUrl }).takeIf { it.isNotBlank() },
                    contentDescription = movie.title,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                    contentScale = ContentScale.Crop,
                )
                if (focused) {
                    Box(
                        modifier = Modifier.matchParentSize().background(Color(0x44000000)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("▶", fontSize = 28.sp, color = Color.White)
                    }
                }
                if (movie.progress != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color(0x55FFFFFF)),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(movie.progress.coerceIn(0f, 1f))
                            .height(3.dp)
                            .background(AccentBlue),
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = movie.title,
            fontSize = 12.sp,
            fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = if (focused) TextPrimary else Muted,
        )
    }
}
