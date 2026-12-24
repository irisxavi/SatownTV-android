package io.satown.tv.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.satown.tv.data.DownloadProgress
import io.satown.tv.data.DownloadStatus
import io.satown.tv.data.DownloadedMovie
import io.satown.tv.ui.theme.AccentGradient
import io.satown.tv.ui.theme.Bg
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.TextPrimary

@Composable
fun DownloadsScreen(vm: HomeViewModel) {
    val downloads by vm.downloadRepo!!.downloads.collectAsState()
    val progressMap by vm.downloadRepo.progress.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize().background(Bg).padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            "Đã tải xuống",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            modifier = Modifier.padding(vertical = 12.dp),
        )

        if (downloads.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Default.Download, null, tint = Muted, modifier = Modifier.size(56.dp))
                    Text("Chưa có phim nào được tải", color = Muted, fontSize = 14.sp)
                    Text(
                        "Nhấn \"Tải về\" trong chi tiết phim để xem offline",
                        color = Muted.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(downloads, key = { it.id }) { movie ->
                    DownloadItem(
                        movie = movie,
                        progress = progressMap[movie.id],
                        onPlay = { vm.playLocalFile(movie) },
                        onDelete = { vm.deleteDownload(movie.id) },
                        onPause = { vm.pauseDownload(movie.id) },
                        onResume = { vm.resumeDownload(movie.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadItem(
    movie: DownloadedMovie,
    progress: DownloadProgress?,
    onPlay: () -> Unit,
    onDelete: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
) {
    val isActive = movie.status == "QUEUED" || movie.status == "DOWNLOADING"
    val isPaused = movie.status == "PAUSED"
    val isCompleted = movie.status == "COMPLETED"
    val isFailed = movie.status == "FAILED"

    val animatedProgress by animateFloatAsState(
        targetValue = if (progress != null && progress.percent >= 0) progress.percent / 100f else 0f,
        label = "download_progress",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF111827))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Poster
            Box(
                modifier = Modifier
                    .width(60.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF1E2A45)),
            ) {
                AsyncImage(
                    model = movie.posterUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                // Overlay % khi đang tải
                if ((isActive || isPaused) && progress != null && progress.percent >= 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "${progress.percent}%",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }
            }

            // Info
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(movie.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 2)
                if (movie.runtimeMinutes != null) {
                    val h = movie.runtimeMinutes / 60; val m = movie.runtimeMinutes % 60
                    Text(if (h > 0) "${h}h ${m}m" else "${m}m", fontSize = 11.sp, color = Muted)
                }
                when {
                    isActive -> {
                        val label = if (progress?.status == DownloadStatus.QUEUED) "Đang chờ…"
                            else if (progress?.percent != null && progress.percent >= 0) "Đang tải ${progress.percent}%"
                            else "Đang tải…"
                        Text(label, fontSize = 11.sp, color = Color(0xFF60A5FA), fontWeight = FontWeight.Medium)
                    }
                    isPaused -> Text(
                        if (progress?.percent != null && progress.percent >= 0) "Tạm dừng • ${progress.percent}%" else "Tạm dừng",
                        fontSize = 11.sp, color = Color(0xFFFFB74D), fontWeight = FontWeight.Medium,
                    )
                    isFailed -> Text("Tải thất bại — bấm ↻ để thử lại", fontSize = 11.sp, color = Color(0xFFFF6B6B))
                    else -> Text("Offline", fontSize = 11.sp, color = Color(0xFF4CAF50), fontWeight = FontWeight.Medium)
                }
            }

            // Buttons
            if (isActive) {
                // Đang tải → nút tạm dừng
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1E2A45))
                        .clickable(onClick = onPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Pause, "Tạm dừng", tint = Color(0xFF60A5FA), modifier = Modifier.size(22.dp))
                }
            } else if (isPaused || isFailed) {
                // Tạm dừng / lỗi → nút tiếp tục (resume qua HTTP Range, nối từ byte đang dở)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1E3A2E))
                        .clickable(onClick = onResume),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (isPaused) Icons.Default.PlayArrow else Icons.Default.Refresh,
                        "Tiếp tục", tint = Color(0xFF4CAF50), modifier = Modifier.size(22.dp),
                    )
                }
            } else if (isCompleted) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AccentGradient)
                        .clickable(onClick = onPlay),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
            }

            // Delete always visible
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF2A1515))
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Delete, null, tint = Color(0xFFFF6B6B), modifier = Modifier.size(20.dp))
            }
        }

        // Progress bar khi đang tải / tạm dừng
        if (isActive || isPaused) {
            Spacer(Modifier.height(8.dp))
            if (progress != null && progress.percent >= 0) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                    color = Color(0xFF60A5FA),
                    trackColor = Color(0xFF1E2845),
                )
            } else {
                // indeterminate khi chưa biết tổng size
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                    color = Color(0xFF60A5FA),
                    trackColor = Color(0xFF1E2845),
                )
            }
        }
    }
}
