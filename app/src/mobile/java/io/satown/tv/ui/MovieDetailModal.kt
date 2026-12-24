package io.satown.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import io.satown.tv.data.jellyfin.MediaStream
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.satown.tv.ui.components.MovieCard
import androidx.compose.foundation.BorderStroke
import io.satown.tv.ui.theme.AccentBlue
import io.satown.tv.ui.theme.AccentPurple
import io.satown.tv.ui.theme.GlassFill
import io.satown.tv.ui.theme.GlassFillStrong
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.NeonCyan
import io.satown.tv.ui.theme.TextPrimary
import io.satown.tv.ui.theme.TextSecondary
import io.satown.tv.ui.theme.liquidGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieDetailModal(vm: HomeViewModel) {
    val movie = vm.detailMovie.collectAsState().value ?: return
    val similar by vm.similarItems.collectAsState()
    val cast by vm.cast.collectAsState()
    val mediaInfo by vm.detailMediaInfo.collectAsState()
    val watchlist by vm.watchlist.collectAsState()
    val inWatchlist = watchlist.any { it.id == movie.id } || movie.isFavorite
    val isPlayed = movie.isPlayed
    val downloadRepo = vm.downloadRepo
    val downloadProgressMap by (downloadRepo?.progress?.collectAsState()
        ?: remember { mutableStateOf(emptyMap<String, io.satown.tv.data.DownloadProgress>()) })
    val isQueued = downloadRepo?.isQueued(movie.id) == true
    val isDownloaded = downloadRepo?.isDownloaded(movie.id) == true
    val dlPercent = downloadProgressMap[movie.id]?.percent ?: -1
    val detailAudioTracks by vm.detailAudioTracks.collectAsState()
    val detailSubtitleTracks by vm.detailSubtitleTracks.collectAsState()
    var selectedAudioStream by remember(movie.id) { mutableStateOf<MediaStream?>(null) }
    var selectedSubStream by remember(movie.id) { mutableStateOf<MediaStream?>(null) }
    var showAudioMenu by remember { mutableStateOf(false) }
    var showSubMenu by remember { mutableStateOf(false) }

    BackHandler { vm.closeDetail() }

    ModalBottomSheet(
        onDismissRequest = { vm.closeDetail() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF111827),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF2A3060)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            // Backdrop image
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            ) {
                AsyncImage(
                    model = movie.backdropUrl.takeIf { it.isNotBlank() },
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter, // giữ phần đầu ảnh, tránh crop "mất đầu"
                )
                // Gradient at bottom of backdrop
                Box(
                    Modifier.matchParentSize().background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.6f to Color(0x88111827),
                            1f to Color(0xFF111827),
                        ),
                    ),
                )
                // Genre badge
                if (movie.genres.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(AccentPurple.copy(alpha = 0.85f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(movie.genres.first().uppercase(), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White, letterSpacing = 1.sp)
                    }
                }
                // Play button ở giữa banner — trắng transparent
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.20f))
                        .clickable {
                            if (movie.type == "Series") vm.openSeries(movie) else vm.play(movie, preSelectedAudioIndex = selectedAudioStream?.index, preSelectedSubIndex = selectedSubStream?.index)
                        }
                        .padding(18.dp),
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = "Phát",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp),
                    )
                }
                // Audio / Sub picker — góc dưới phải banner, chỉ hiện với phim lẻ
                if (movie.type != "Series") {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Audio picker
                        Box {
                            Box(
                                modifier = Modifier
                                    .liquidGlass(RoundedCornerShape(8.dp))
                                    .clickable { if (detailAudioTracks.isNotEmpty()) showAudioMenu = true }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = selectedAudioStream?.displayTitle?.take(10)
                                        ?: selectedAudioStream?.language?.uppercase()
                                        ?: "Audio",
                                    color = if (selectedAudioStream != null) NeonCyan else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            DropdownMenu(
                                expanded = showAudioMenu,
                                onDismissRequest = { showAudioMenu = false },
                                containerColor = GlassFillStrong,
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Mặc định", color = if (selectedAudioStream == null) NeonCyan else Color.White, fontSize = 13.sp) },
                                    onClick = { selectedAudioStream = null; showAudioMenu = false },
                                )
                                detailAudioTracks.forEach { track ->
                                    DropdownMenuItem(
                                        text = { Text(track.displayTitle ?: track.language?.uppercase() ?: "Track ${track.index}", color = if (selectedAudioStream?.index == track.index) NeonCyan else Color.White, fontSize = 13.sp) },
                                        onClick = { selectedAudioStream = track; showAudioMenu = false },
                                    )
                                }
                            }
                        }
                        // Sub picker
                        Box {
                            Box(
                                modifier = Modifier
                                    .liquidGlass(RoundedCornerShape(8.dp))
                                    .clickable { if (detailSubtitleTracks.isNotEmpty()) showSubMenu = true }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = selectedSubStream?.displayTitle?.take(10)
                                        ?: selectedSubStream?.language?.uppercase()
                                        ?: "Sub",
                                    color = if (selectedSubStream != null) NeonCyan else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            DropdownMenu(
                                expanded = showSubMenu,
                                onDismissRequest = { showSubMenu = false },
                                containerColor = GlassFillStrong,
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Mặc định", color = if (selectedSubStream == null) NeonCyan else Color.White, fontSize = 13.sp) },
                                    onClick = { selectedSubStream = null; showSubMenu = false },
                                )
                                DropdownMenuItem(
                                    text = { Text("Tắt phụ đề", color = if (selectedSubStream?.index == -1) NeonCyan else Color.White, fontSize = 13.sp) },
                                    onClick = { selectedSubStream = MediaStream(index = -1, type = "Subtitle"); showSubMenu = false },
                                )
                                detailSubtitleTracks.forEach { track ->
                                    DropdownMenuItem(
                                        text = { Text(track.displayTitle ?: track.language?.uppercase() ?: "Track ${track.index}", color = if (selectedSubStream?.index == track.index) NeonCyan else Color.White, fontSize = 13.sp) },
                                        onClick = { selectedSubStream = track; showSubMenu = false },
                                    )
                                }
                            }
                        }
                    }
                }
                // Title
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text(movie.title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary, lineHeight = 26.sp)
                }
            }

            // Meta row
            val metaParts = buildList {
                if (movie.year != null) add(movie.year.toString())
                if (movie.rating != null) add(movie.rating)
                if (movie.runtimeMinutes != null) {
                    val h = movie.runtimeMinutes / 60; val m = movie.runtimeMinutes % 60
                    add(if (h > 0) "${h}h ${m}m" else "${m}m")
                }
            }
            if (metaParts.isNotEmpty()) {
                Text(
                    metaParts.joinToString(" · "),
                    fontSize = 12.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            mediaInfo?.let { MediaInfoSection(it) }

            Spacer(Modifier.height(12.dp))

            // Description
            if (movie.description.isNotBlank()) {
                Text(
                    text = movie.description,
                    fontSize = 13.sp,
                    color = TextSecondary,
                    lineHeight = 18.sp,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(16.dp))
            }

            // Action buttons (Play đã lên banner, còn lại: Xem sau / Đánh dấu / Tải về)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { vm.toggleWatchlist(movie) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (inWatchlist) AccentBlue.copy(alpha = 0.15f) else GlassFill,
                    ),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                ) {
                    Icon(
                        if (inWatchlist) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = null,
                        tint = if (inWatchlist) AccentBlue else TextPrimary,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                    Text("Xem sau", fontSize = 13.sp, color = if (inWatchlist) AccentBlue else TextPrimary)
                }

                OutlinedButton(
                    onClick = { vm.togglePlayed(movie) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isPlayed) Color(0xFF1A3020) else GlassFill,
                    ),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                ) {
                    Icon(
                        if (isPlayed) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = if (isPlayed) Color(0xFF4CAF50) else TextPrimary,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                    Text(
                        if (isPlayed) "Đã xem" else "Đánh dấu",
                        fontSize = 13.sp,
                        color = if (isPlayed) Color(0xFF4CAF50) else TextPrimary,
                    )
                }

                // Download button (chỉ cho phim lẻ, không cho Series)
                if (movie.type != "Series" && downloadRepo != null) {
                    OutlinedButton(
                        onClick = {
                            if (isDownloaded) {
                                vm.deleteDownload(movie.id)
                            } else if (!isQueued) {
                                // Tải theo audio/sub user đã chọn trên banner (nếu có)
                                vm.downloadMovie(
                                    movie,
                                    audioLanguage = selectedAudioStream?.language,
                                    subStreamIndex = selectedSubStream?.index,
                                )
                            }
                        },
                        enabled = !isQueued,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = when {
                                isDownloaded -> Color(0xFF1A3020)
                                isQueued -> Color(0xFF1A2040)
                                else -> GlassFill
                            },
                        ),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                    ) {
                        Icon(
                            when {
                                isDownloaded -> Icons.Default.Delete
                                isQueued -> Icons.Default.DownloadDone
                                else -> Icons.Default.Download
                            },
                            contentDescription = null,
                            tint = when {
                                isDownloaded -> Color(0xFF4CAF50)
                                isQueued -> Color(0xFF60A5FA)
                                else -> TextPrimary
                            },
                            modifier = Modifier.padding(end = 4.dp),
                        )
                        Text(
                            when {
                                isDownloaded -> "Xoá"
                                isQueued -> if (dlPercent >= 0) "$dlPercent%" else "Đang tải…"
                                else -> "Tải về"
                            },
                            fontSize = 13.sp,
                            color = when {
                                isDownloaded -> Color(0xFF4CAF50)
                                isQueued -> Color(0xFF60A5FA)
                                else -> TextPrimary
                            },
                        )
                    }
                }
            }

            // Diễn viên — chỉ người có >= 2 phim trong thư viện, chạm để xem các phim đó
            if (cast.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                Text(
                    "Diễn viên",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(cast, key = { it.id }) { member ->
                        CastChip(member = member, onClick = { vm.openPerson(member) })
                    }
                }
            }

            // Similar
            if (similar.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                Text(
                    "Tương tự",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(similar, key = { it.id }) { item ->
                        MovieCard(movie = item, onClick = { vm.openDetail(item) }, modifier = Modifier.width(95.dp))
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}







@Composable
private fun CastChip(member: io.satown.tv.data.CastMember, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CastAvatar(member = member, size = 64.dp)
        Spacer(Modifier.height(6.dp))
        Text(
            member.name,
            fontSize = 12.sp,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        member.role?.let {
            Text(it, fontSize = 10.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Ảnh tròn; không có ảnh (đo: ~50% diễn viên) thì avatar chữ cái trên nền AccentGradient. */
@Composable
private fun CastAvatar(member: io.satown.tv.data.CastMember, size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(io.satown.tv.ui.theme.AccentGradient),
        contentAlignment = Alignment.Center,
    ) {
        val initials = member.name.trim().split(" ").filter { it.isNotBlank() }
            .let { parts -> listOfNotNull(parts.firstOrNull(), parts.drop(1).lastOrNull()) }
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
        Text(initials, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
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

/** Nhãn 4K/HDR/Dolby + hai dòng thông số của file gốc. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun MediaInfoSection(info: io.satown.tv.data.MediaInfo) {
    Column(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            info.badges.forEach { badge ->
                Text(
                    badge,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        info.video?.let { Text("Hình ảnh: $it", fontSize = 12.sp, lineHeight = 16.sp, color = Muted) }
        info.audio?.let { Text("Âm thanh: $it", fontSize = 12.sp, lineHeight = 16.sp, color = Muted) }
    }
}
