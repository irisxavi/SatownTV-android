package io.satown.tv.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.satown.tv.ui.components.MovieCard
import io.satown.tv.ui.theme.Bg
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.NeonCyan
import io.satown.tv.ui.theme.TextPrimary
import io.satown.tv.ui.theme.liquidGlass

@Composable
fun SearchOverlay(vm: HomeViewModel) {
    val query by vm.searchQuery.collectAsState()
    val results by vm.searchResults.collectAsState()
    val searchFocus = remember { FocusRequester() }

    BackHandler { vm.closeSearch() }
    LaunchedEffect(Unit) { runCatching { searchFocus.requestFocus() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        val fieldShape = RoundedCornerShape(14.dp)
        // Dùng BasicTextField (không trang trí) trong Box kính → không còn lớp nền đen mặc định của OutlinedTextField
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(fieldShape, glow = true, glowColor = NeonCyan)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = NeonCyan,
                modifier = Modifier
                    .padding(6.dp)
                    .size(24.dp)
                    .clickable { vm.closeSearch() },
            )
            Box(modifier = Modifier.weight(1f).padding(horizontal = 6.dp, vertical = 12.dp)) {
                if (query.isEmpty()) {
                    Text("Tìm phim, series...", color = Muted, fontSize = 15.sp)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { vm.onSearchQueryChange(it) },
                    singleLine = true,
                    textStyle = TextStyle(color = TextPrimary, fontSize = 15.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(NeonCyan),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier.fillMaxWidth().focusRequester(searchFocus),
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        when {
            results.isNotEmpty() -> {
                Text("${results.size} kết quả", fontSize = 13.sp, color = Muted, modifier = Modifier.padding(bottom = 12.dp))
                LazyRow(
                    contentPadding = PaddingValues(end = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(results, key = { it.id }) { movie ->
                        MovieCard(movie = movie, onClick = { if (movie.type == "Series") vm.openSeries(movie) else vm.openDetail(movie) }, modifier = Modifier.width(100.dp))
                    }
                }
            }
            query.length >= 2 -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Không tìm thấy kết quả", color = Muted, fontSize = 16.sp)
                }
            }
            else -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Nhập ít nhất 2 ký tự", color = Muted.copy(alpha = 0.6f), fontSize = 14.sp)
                }
            }
        }
    }
}

