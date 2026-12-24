package io.satown.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import io.satown.tv.data.Movie
import io.satown.tv.data.jellyfin.SeasonDto
import io.satown.tv.ui.components.NeonCheck
import io.satown.tv.ui.theme.AccentBlue
import io.satown.tv.ui.theme.AccentGradient
import io.satown.tv.ui.theme.AccentPurple
import io.satown.tv.ui.theme.Bg
import io.satown.tv.ui.theme.GlassCard
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.TextPrimary
import io.satown.tv.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesBrowserScreen(vm: HomeViewModel, onBack: () -> Unit) {
    val series by vm.seriesMovie.collectAsState()
    val seasons by vm.seasons.collectAsState()
    val episodes by vm.episodes.collectAsState()
    val episodesLoading by vm.episodesLoading.collectAsState()

    val seriesItem = series ?: return

    var selectedSeason by remember { mutableStateOf<SeasonDto?>(null) }
    var descExpanded by remember { mutableStateOf(false) }

    // Auto-select first season
    LaunchedEffect(seasons) {
        if (selectedSeason == null && seasons.isNotEmpty()) {
            selectedSeason = seasons.first()
            vm.loadEpisodes(seriesItem.id, seasons.first().id)
        }
    }

    // Từ player về: nạp lại tập để dấu "đã xem" và nút "Xem tiếp" cập nhật theo phiên vừa xem.
    val playUrl by vm.playUrl.collectAsState()
    var hasPlayed by remember { mutableStateOf(false) }
    LaunchedEffect(playUrl) {
        if (playUrl != null) hasPlayed = true
        else if (hasPlayed) {
            hasPlayed = false
            selectedSeason?.let { vm.refreshEpisodes(seriesItem.id, it.id) }
        }
    }

    BackHandler { onBack() }

    Box(modifier = Modifier.fillMaxSize().background(Bg)) {
        LazyColumn(
            state = rememberLazyListState(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp),
        ) {
            // ── Hero section ──────────────────────────────────────
            item {
                Box(modifier = Modifier.fillMaxWidth().height(320.dp)) {
                    // Backdrop
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(seriesItem.backdropUrl ?: seriesItem.posterUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Gradient overlay — top (cho back button) và bottom (fade vào nội dung)
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.5f),
                                0.35f to Color.Transparent,
                                0.65f to Color.Transparent,
                                1f to Bg,
                            ),
                        ),
                    )
                    // Back button
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(4.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                    }
                }
            }

            // ── Poster + Info ─────────────────────────────────────
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .offset(y = (-32).dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    // Poster
                    Box(
                        modifier = Modifier
                            .width(110.dp)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1E2A45)),
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(seriesItem.posterUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // Title + meta + play button
                    Column(
                        modifier = Modifier.weight(1f).padding(bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            seriesItem.title,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (seriesItem.subtitle.isNotBlank()) {
                            Text(seriesItem.subtitle, fontSize = 12.sp, color = Muted, maxLines = 1)
                        }

                        // Meta row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (seriesItem.year != null) {
                                Text("${seriesItem.year}", fontSize = 12.sp, color = Muted)
                            }
                            if (seriesItem.communityRating != null) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Default.Star, null, tint = Color(0xFFFFD700), modifier = Modifier.size(13.dp))
                                    Text("%.1f".format(seriesItem.communityRating), fontSize = 12.sp, color = Muted)
                                }
                            }
                            if (seasons.isNotEmpty()) {
                                Text("${seasons.size} mùa", fontSize = 12.sp, color = Muted)
                            }
                        }

                        // Có lịch sử xem → nút chính là "Xem tiếp Tập N", "Xem ngay" lùi về tập đầu
                        val resumeEp = nextEpisodeToWatch(episodes)
                        val context = LocalContext.current
                        Button(
                            onClick = { (resumeEp ?: episodes.firstOrNull())?.let { vm.play(it) } },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.fillMaxWidth().background(AccentGradient, RoundedCornerShape(8.dp)),
                        ) {
                            Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp).padding(end = 4.dp))
                            Text(
                                if (resumeEp != null) {
                                    val label = resumeEp.episodeNumber?.let { "Tập $it" } ?: resumeEp.title
                                    if (resumeEp.isPlayed) "Xem tiếp $label" else "Tiếp tục $label"
                                } else "Xem ngay",
                                fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (resumeEp != null) {
                                OutlinedButton(
                                    onClick = { episodes.firstOrNull()?.let { vm.play(it) } },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f),
                                ) { Text("Xem từ đầu", fontSize = 12.sp, color = TextPrimary) }
                            }
                            OutlinedButton(
                                onClick = {
                                    vm.downloadSeries { n ->
                                        Toast.makeText(
                                            context,
                                            if (n > 0) "Đã thêm $n tập vào hàng đợi tải" else "Tất cả tập đã được tải",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f),
                            ) { Text("Tải series", fontSize = 12.sp, color = TextPrimary) }
                        }
                    }
                }
            }

            // ── Description ───────────────────────────────────────
            if (seriesItem.description.isNotBlank()) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp).offset(y = (-24).dp)) {
                        Text(
                            seriesItem.description,
                            fontSize = 13.sp,
                            color = TextSecondary,
                            maxLines = if (descExpanded) Int.MAX_VALUE else 3,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 19.sp,
                        )
                        if (seriesItem.description.length > 120) {
                            Text(
                                if (descExpanded) "Thu gọn" else "Xem thêm",
                                fontSize = 12.sp,
                                color = AccentBlue,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .clickable { descExpanded = !descExpanded },
                            )
                        }
                    }
                }
            }

            // ── Genre chips ───────────────────────────────────────
            if (seriesItem.genres.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        seriesItem.genres.take(4).forEach { genre ->
                            Text(
                                genre,
                                fontSize = 11.sp,
                                color = AccentBlue,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(AccentBlue.copy(alpha = 0.12f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // ── Season tabs ───────────────────────────────────────
            if (seasons.isNotEmpty()) {
                item {
                    val selectedIndex = seasons.indexOfFirst { it.id == selectedSeason?.id }.coerceAtLeast(0)
                    ScrollableTabRow(
                        selectedTabIndex = selectedIndex,
                        containerColor = Bg,
                        contentColor = TextPrimary,
                        edgePadding = 16.dp,
                        indicator = { tabPositions ->
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedIndex]),
                                color = AccentPurple,
                            )
                        },
                        divider = {},
                        modifier = Modifier.padding(top = 8.dp),
                    ) {
                        seasons.forEachIndexed { index, season ->
                            Tab(
                                selected = index == selectedIndex,
                                onClick = {
                                    selectedSeason = season
                                    vm.loadEpisodes(seriesItem.id, season.id)
                                },
                                text = {
                                    Text(
                                        season.name,
                                        fontSize = 13.sp,
                                        fontWeight = if (index == selectedIndex) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (index == selectedIndex) TextPrimary else Muted,
                                    )
                                },
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }

            // ── Episode list ──────────────────────────────────────
            if (episodesLoading) {
                item {
                    Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        Text("Đang tải…", color = Muted)
                    }
                }
            } else {
                items(episodes, key = { it.id }) { episode ->
                    EpisodeRow(
                        episode = episode,
                        onClick = { vm.play(episode) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EpisodeRow(episode: Movie, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(GlassCard)
            .clickable(onClick = onClick)
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Thumbnail
        Box(
            modifier = Modifier
                .width(120.dp)
                .height(68.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF1A1F36)),
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(episode.backdropUrl)
                    .fallback(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_gallery)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Progress bar
            if ((episode.progress ?: 0f) > 0f) {
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = 0.25f)))
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(episode.progress!!).height(3.dp).background(AccentBlue))
            }
            // Play overlay (tập đã xem tối hơn + dấu tick neon ở góc)
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (episode.isPlayed) 0.45f else 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            if (episode.isPlayed) {
                NeonCheck(modifier = Modifier.align(Alignment.TopEnd).padding(4.dp), size = 18.dp)
            }
        }

        // Episode info
        Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
            val epLabel = if (episode.episodeNumber != null) "Tập ${episode.episodeNumber}" else ""
            Text(
                text = (if (epLabel.isNotBlank()) epLabel else episode.title) + if (episode.isPlayed) " · Đã xem" else "",
                fontSize = 12.sp,
                color = Muted,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = episode.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (episode.description.isNotBlank()) {
                Text(
                    episode.description,
                    fontSize = 11.sp,
                    color = Muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp,
                )
            }
            val meta = listOfNotNull(episode.runtimeMinutes?.let { "$it phút" }) + episode.mediaBadges
            if (meta.isNotEmpty()) {
                Text(meta.joinToString(" · "), fontSize = 10.sp, color = Muted.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
