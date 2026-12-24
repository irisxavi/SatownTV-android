package io.satown.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.activity.compose.BackHandler
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import io.satown.tv.data.Movie
import io.satown.tv.data.jellyfin.SeasonDto
import io.satown.tv.ui.theme.AccentBlue
import io.satown.tv.ui.theme.GlassCard
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.NeonCheck
import io.satown.tv.ui.theme.TextPrimary

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SeriesBrowserScreen(vm: HomeViewModel, onBack: () -> Unit) {
    val series by vm.seriesMovie.collectAsState()
    val seasons by vm.seasons.collectAsState()
    val episodes by vm.episodes.collectAsState()
    val episodesLoading by vm.episodesLoading.collectAsState()

    val seriesItem = series ?: return

    var selectedSeason by remember { mutableStateOf<SeasonDto?>(null) }

    // Từ player về: nạp lại tập để dấu "đã xem" và nút "Xem tiếp" cập nhật theo phiên vừa xem.
    val playUrl by vm.playUrl.collectAsState()
    var hasPlayed by remember { mutableStateOf(false) }
    LaunchedEffect(playUrl) {
        if (playUrl != null) hasPlayed = true
        else if (hasPlayed) {
            hasPlayed = false
            (selectedSeason ?: seasons.firstOrNull())?.let { vm.refreshEpisodes(seriesItem.id, it.id) }
        }
    }

    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D1124)),
    ) {
        // Backdrop
        AsyncImage(
            model = seriesItem.backdropUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xF00D1124), Color(0xCC0D1124), Color(0x660D1124)),
                    ),
                ),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            // ── Left panel: series info + season list ─────────────
            Column(
                modifier = Modifier
                    .width(320.dp)
                    .fillMaxHeight()
                    .padding(horizontal = 32.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Back button
                Surface(
                    onClick = onBack,
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = GlassCard,
                        focusedContainerColor = AccentBlue,
                    ),
                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(8.dp)),
                    modifier = Modifier.padding(bottom = 8.dp),
                ) {
                    Text(
                        "‹  Quay lại",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }

                Text(
                    seriesItem.title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(seriesItem.subtitle, fontSize = 13.sp, color = Muted)
                if (seriesItem.description.isNotBlank()) {
                    Text(
                        seriesItem.description,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.7f),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Có lịch sử xem → nút chính là "Xem tiếp Tập N", thêm "Xem từ đầu"
                val resumeEp = nextEpisodeToWatch(episodes)
                if (episodes.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        onClick = { (resumeEp ?: episodes.first()).let { vm.play(it) } },
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = AccentBlue.copy(alpha = 0.5f),
                            focusedContainerColor = AccentBlue,
                        ),
                        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(8.dp)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (resumeEp != null) {
                                val label = resumeEp.episodeNumber?.let { "Tập $it" } ?: resumeEp.title
                                if (resumeEp.isPlayed) "▶  Xem tiếp $label" else "▶  Tiếp tục $label"
                            } else "▶  Xem ngay",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                    }
                    if (resumeEp != null) {
                        Surface(
                            onClick = { vm.play(episodes.first()) },
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = GlassCard,
                                focusedContainerColor = AccentBlue,
                            ),
                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(8.dp)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                "Xem từ đầu",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text("Mùa", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Muted)
                Spacer(Modifier.height(4.dp))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(seasons, key = { it.id }) { season ->
                        val isSelected = selectedSeason?.id == season.id ||
                            (selectedSeason == null && seasons.firstOrNull()?.id == season.id)
                        Surface(
                            onClick = {
                                selectedSeason = season
                                vm.loadEpisodes(seriesItem.id, season.id)
                            },
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = if (isSelected) AccentBlue.copy(alpha = 0.4f) else GlassCard,
                                focusedContainerColor = AccentBlue,
                            ),
                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(8.dp)),
                        ) {
                            Text(
                                season.name,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }

            // ── Right panel: episode list ─────────────────────────
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(end = 32.dp, top = 32.dp, bottom = 32.dp),
            ) {
                Text(
                    "Tập phim",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.padding(bottom = 12.dp),
                )

                if (episodesLoading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Đang tải…", color = Muted)
                    }
                } else {
                    LazyColumn(
                        state = rememberLazyListState(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(episodes, key = { it.id }) { episode ->
                            EpisodeRow(
                                episode = episode,
                                onClick = { vm.play(episode) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun EpisodeRow(episode: Movie, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        colors = ClickableSurfaceDefaults.colors(
            containerColor = GlassCard,
            focusedContainerColor = Color(0xFF1E2A50),
        ),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Thumbnail
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(68.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF1A1F36)),
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(episode.backdropUrl)        // Thumb image
                        .fallback(android.R.drawable.ic_menu_gallery)
                        .error(android.R.drawable.ic_menu_gallery)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (episode.isPlayed) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
                    Box(Modifier.align(Alignment.TopEnd).padding(4.dp)) { NeonCheck(fontSize = 16.sp) }
                }
                // Progress bar
                if ((episode.progress ?: 0f) > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color.White.copy(alpha = 0.3f)),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(episode.progress!!)
                            .height(3.dp)
                            .background(AccentBlue),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                val epLabel = if (episode.episodeNumber != null) "Tập ${episode.episodeNumber}" else ""
                Text(
                    text = (if (epLabel.isNotBlank()) "$epLabel · ${episode.title}" else episode.title) +
                        if (episode.isPlayed) " · Đã xem" else "",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (episode.description.isNotBlank()) {
                    Text(
                        episode.description,
                        fontSize = 12.sp,
                        color = Muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val meta = listOfNotNull(episode.runtimeMinutes?.let { "$it phút" }) + episode.mediaBadges
                if (meta.isNotEmpty()) {
                    Text(meta.joinToString(" · "), fontSize = 11.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
