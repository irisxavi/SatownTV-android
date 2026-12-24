package io.satown.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import io.satown.tv.ui.components.ChevronLeftIcon
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import kotlinx.coroutines.delay
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import io.satown.tv.data.ContentRow
import io.satown.tv.ui.components.MovieCard
import io.satown.tv.ui.theme.GlassCard
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.TextPrimary

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun AllMoviesScreen(
    row: ContentRow,
    onMovieClick: (io.satown.tv.data.Movie) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    // Màn này mở ra khi nút vừa bấm BIẾN MẤT (chip diễn viên đóng theo cửa sổ chi tiết) → không còn
    // gì giữ focus, D-pad chết hẳn (đo trên Beam: bấm phải, màn hình không đổi một byte). Nên tự
    // đặt focus vào ô đầu. runCatching: requester chưa gắn node thì chỉ bỏ qua, không crash
    // (xem CLAUDE.md, bẫy FocusRequester is not initialized).
    val firstItemFocus = remember { FocusRequester() }
    LaunchedEffect(row) {
        delay(100)
        runCatching { firstItemFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D1124)),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 48.dp, vertical = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    onClick = onBack,
                    shape = ClickableSurfaceDefaults.shape(CircleShape),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = GlassCard,
                        focusedContainerColor = Color(0xFF2A3060),
                    ),
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        ChevronLeftIcon(modifier = Modifier.size(18.dp), color = TextPrimary)
                    }
                }
                Text(
                    text = row.title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                )
                Text(
                    text = "${row.items.size} phim",
                    fontSize = 14.sp,
                    color = Muted,
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(6),
                contentPadding = PaddingValues(start = 48.dp, end = 48.dp, top = 8.dp, bottom = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(row.items, key = { _, it -> it.id }) { index, movie ->
                    MovieCard(
                        movie = movie,
                        onClick = { onMovieClick(movie) },
                        modifier = if (index == 0) Modifier.focusRequester(firstItemFocus) else Modifier,
                    )
                }
            }
        }
    }
}
