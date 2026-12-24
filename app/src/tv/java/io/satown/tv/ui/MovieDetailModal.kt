package io.satown.tv.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Brush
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
import io.satown.tv.ui.components.MovieCard
import io.satown.tv.ui.theme.AccentBlue
import io.satown.tv.ui.theme.AccentGradient
import io.satown.tv.ui.theme.AccentPurple
import io.satown.tv.ui.theme.GlassBorder
import io.satown.tv.ui.theme.GlassCard
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.TextPrimary
import io.satown.tv.ui.theme.TextSecondary

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun MovieDetailModal(vm: HomeViewModel) {
    val movie = vm.detailMovie.collectAsState().value ?: return
    val similar by vm.similarItems.collectAsState()
    val cast by vm.cast.collectAsState()
    val mediaInfo by vm.detailMediaInfo.collectAsState()
    val watchlist by vm.watchlist.collectAsState()
    val inWatchlist = watchlist.any { it.id == movie.id } || movie.isFavorite
    val isPlayed = movie.isPlayed
    val playFocus = remember { FocusRequester() }

    // BackHandler hooks into Activity's OnBackPressedDispatcher — works regardless of focus
    BackHandler { vm.closeDetail() }

    LaunchedEffect(movie.id) { runCatching { playFocus.requestFocus() } }

    // Dim backdrop
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC000000)),
        contentAlignment = Alignment.Center,
    ) {
        // Modal card
        Box(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF111827)),
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {

                // Header: backdrop + gradient overlay
                Box(modifier = Modifier.fillMaxWidth().height(280.dp)) {
                    AsyncImage(
                        model = movie.backdropUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                    // Gradient overlay — dark at bottom
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                0f to Color(0x33000000),
                                0.55f to Color(0xAA111827),
                                1f to Color(0xFF111827),
                            ),
                        ),
                    )
                    // Genre badge top-left
                    if (movie.genres.isNotEmpty()) {
                        Text(
                            text = movie.genres.first().uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Muted,
                            letterSpacing = 1.5.sp,
                            modifier = Modifier.align(Alignment.TopStart).padding(20.dp),
                        )
                    }
                    // Close button top-right
                    Surface(
                        onClick = { vm.closeDetail() },
                        shape = ClickableSurfaceDefaults.shape(CircleShape),
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = Color(0x88000000),
                            focusedContainerColor = Color(0xAA333333),
                        ),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                            .size(36.dp),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("✕", fontSize = 14.sp, color = TextPrimary)
                        }
                    }
                    // Title bottom-left of header
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 28.dp, vertical = 16.dp),
                    ) {
                        Text(
                            text = movie.title,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary,
                            lineHeight = 34.sp,
                        )
                    }
                }

                // Body
                Column(modifier = Modifier.padding(horizontal = 28.dp)) {
                    Spacer(Modifier.height(12.dp))

                    // Meta row: ⭐ rating · year · runtime · quality badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val metaParts = buildList {
                            if (movie.year != null) add(movie.year.toString())
                            if (movie.rating != null) add(movie.rating)
                            if (movie.runtimeMinutes != null) {
                                val h = movie.runtimeMinutes / 60
                                val m = movie.runtimeMinutes % 60
                                add(if (h > 0) "${h}h ${m}m" else "${m}m")
                            }
                        }
                        if (metaParts.isNotEmpty()) {
                            Text(
                                text = metaParts.joinToString(" · "),
                                fontSize = 13.sp,
                                color = TextSecondary,
                            )
                        }
                        mediaInfo?.badges?.forEach { badge ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(GlassCard)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(badge, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextSecondary, maxLines = 1)
                            }
                        }
                    }
                    listOfNotNull(
                        mediaInfo?.video?.let { "Hình ảnh: $it" },
                        mediaInfo?.audio?.let { "Âm thanh: $it" },
                    ).forEach { line ->
                        Text(
                            line,
                            fontSize = 12.sp,
                            color = Muted,
                            lineHeight = 16.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // Description
                    if (movie.description.isNotBlank()) {
                        Text(
                            text = movie.description,
                            fontSize = 14.sp,
                            color = TextSecondary,
                            lineHeight = 20.sp,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(20.dp))
                    }

                    // Action buttons: Play + My List
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Play button — Series opens episode browser, Movie/Episode plays directly
                        Surface(
                            onClick = {
                                if (movie.type == "Series") vm.openSeries(movie)
                                else vm.play(movie)
                            },
                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = AccentPurple,
                                focusedContainerColor = AccentPurple,
                            ),
                            modifier = Modifier.focusRequester(playFocus),
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(AccentGradient)
                                    .padding(horizontal = 24.dp, vertical = 12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text("▶", fontSize = 14.sp, color = Color.White)
                                    Text(
                                        if (movie.type == "Series") "Xem tập" else "Play",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                    )
                                }
                            }
                        }

                        // Đã xem button
                        Surface(
                            onClick = { vm.togglePlayed(movie) },
                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = if (isPlayed) Color(0xFF1A3020) else Color.Transparent,
                                focusedContainerColor = if (isPlayed) Color(0xFF1E4025) else GlassCard,
                            ),
                            border = ClickableSurfaceDefaults.border(
                                border = Border(
                                    BorderStroke(1.dp, if (isPlayed) Color(0xFF4CAF50) else GlassBorder),
                                    shape = RoundedCornerShape(10.dp),
                                ),
                                focusedBorder = Border(
                                    BorderStroke(1.5.dp, Brush.linearGradient(listOf(AccentPurple, AccentBlue))),
                                    shape = RoundedCornerShape(10.dp),
                                ),
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(if (isPlayed) "✅" else "☑️", fontSize = 14.sp)
                                Text(
                                    if (isPlayed) "Đã xem" else "Đánh dấu",
                                    fontSize = 15.sp,
                                    color = if (isPlayed) Color(0xFF4CAF50) else TextPrimary,
                                )
                            }
                        }

                        // Xem sau button
                        Surface(
                            onClick = { vm.toggleWatchlist(movie) },
                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = if (inWatchlist) AccentBlue.copy(alpha = 0.18f) else Color.Transparent,
                                focusedContainerColor = if (inWatchlist) AccentBlue.copy(alpha = 0.28f) else GlassCard,
                            ),
                            border = ClickableSurfaceDefaults.border(
                                border = Border(
                                    BorderStroke(1.dp, if (inWatchlist) AccentBlue else GlassBorder),
                                    shape = RoundedCornerShape(10.dp),
                                ),
                                focusedBorder = Border(
                                    BorderStroke(1.5.dp, Brush.linearGradient(listOf(AccentPurple, AccentBlue))),
                                    shape = RoundedCornerShape(10.dp),
                                ),
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(if (inWatchlist) "🔖" else "🔖", fontSize = 14.sp)
                                Text(
                                    if (inWatchlist) "Đã lưu" else "Xem sau",
                                    fontSize = 15.sp,
                                    color = if (inWatchlist) AccentBlue else TextPrimary,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(28.dp))

                    // Diễn viên — chỉ người có >= 2 phim trong thư viện, bấm để xem các phim đó
                    if (cast.isNotEmpty()) {
                        Text(
                            "Diễn viên",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                        )
                        Spacer(Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(end = 28.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.focusRestorer(),
                        ) {
                            items(cast, key = { it.id }) { member ->
                                CastChip(member = member, onClick = { vm.openPerson(member) })
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                    }

                    // More like this
                    if (similar.isNotEmpty()) {
                        Text(
                            "More like this",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                        )
                        Spacer(Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(end = 28.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.focusRestorer(),
                        ) {
                            items(similar, key = { it.id }) { item ->
                                MovieCard(
                                    movie = item,
                                    onClick = { vm.openDetail(item) },
                                    modifier = Modifier.width(130.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                    } else {
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}


/**
 * Chip diễn viên. CẢ chip (ảnh + tên + vai) là MỘT Surface nhận focus — nếu để tên nằm ngoài
 * Surface như thẻ phim thì lazy list TV chỉ cuộn tới đáy ảnh, tên bị cắt (xem CLAUDE.md, mục lưới TV).
 * Viền gradient chỉ cho focus (commit 7f4e012).
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CastChip(member: io.satown.tv.data.CastMember, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            focusedContainerColor = Color(0xFF1E2845),
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = Border(
                BorderStroke(1.5.dp, Brush.linearGradient(listOf(io.satown.tv.ui.theme.NeonCyan, io.satown.tv.ui.theme.NeonPurple))),
                shape = shape,
            ),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
        modifier = Modifier.width(112.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CastAvatar(member = member, size = 72.dp)
            Spacer(Modifier.height(8.dp))
            Text(
                member.name,
                fontSize = 13.sp,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            member.role?.let {
                Text(it, fontSize = 11.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Ảnh tròn; không có ảnh (đo: ~50% diễn viên) thì avatar chữ cái trên nền AccentGradient. */
@Composable
private fun CastAvatar(member: io.satown.tv.data.CastMember, size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(AccentGradient),
        contentAlignment = Alignment.Center,
    ) {
        val initials = member.name.trim().split(" ").filter { it.isNotBlank() }
            .let { parts -> listOfNotNull(parts.firstOrNull(), parts.drop(1).lastOrNull()) }
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
        Text(initials, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
        if (member.imageUrl != null) {
            AsyncImage(
                model = member.imageUrl,
                contentDescription = member.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
