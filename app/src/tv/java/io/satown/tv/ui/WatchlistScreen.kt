package io.satown.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import io.satown.tv.ui.components.MovieCard
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.TextPrimary

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun WatchlistScreen(vm: HomeViewModel, onBack: () -> Unit) {
    val watchlist by vm.watchlist.collectAsState()
    val watchlistLoading by vm.watchlistLoading.collectAsState()

    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0D1124), Color(0xFF111B35)))),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 48.dp, vertical = 24.dp),
            ) {
                Text(
                    "🔖  Xem sau",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                )
                Text(
                    if (watchlistLoading) "Đang tải…"
                    else if (watchlist.isEmpty()) "Chưa có phim nào"
                    else "${watchlist.size} phim",
                    fontSize = 13.sp,
                    color = Muted,
                )
            }

            when {
                watchlistLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Đang tải…", color = Muted, fontSize = 16.sp)
                    }
                }
                watchlist.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text("🔖", fontSize = 48.sp)
                            Text("Chưa có phim nào trong danh sách", color = Muted, fontSize = 16.sp)
                            Text(
                                "Mở chi tiết phim → bấm \"Xem sau\" để thêm vào đây",
                                color = Muted.copy(alpha = 0.6f),
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 140.dp),
                        contentPadding = PaddingValues(start = 48.dp, end = 48.dp, top = 8.dp, bottom = 48.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(watchlist, key = { it.id }) { movie ->
                            MovieCard(movie = movie, onClick = { vm.openDetail(movie) })
                        }
                    }
                }
            }
        }
    }
}
