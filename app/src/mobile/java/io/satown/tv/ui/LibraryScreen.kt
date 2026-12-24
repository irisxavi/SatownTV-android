package io.satown.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.satown.tv.ui.components.MovieCard
import io.satown.tv.ui.theme.AccentBlue
import io.satown.tv.ui.theme.AccentPurple
import io.satown.tv.ui.theme.Bg
import io.satown.tv.ui.theme.GlassCard
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.TextPrimary

private val DECADE_RANGES = listOf(
    "2020s" to (2020..2099),
    "2010s" to (2010..2019),
    "2000s" to (2000..2009),
    "1990s" to (1990..1999),
    "Cũ hơn" to (0..1989),
)

@Composable
fun LibraryScreen(vm: HomeViewModel, onBack: () -> Unit) {
    val movies by vm.libraryMovies.collectAsState()
    val series by vm.librarySeries.collectAsState()
    val loading by vm.libraryLoading.collectAsState()

    // Trigger library load when this tab opens
    LaunchedEffect(Unit) { vm.openLibrary() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var genreFilter by remember { mutableStateOf<String?>(null) }
    var decadeFilter by remember { mutableStateOf<String?>(null) }

    val tabs = listOf("Phim lẻ" to movies, "Phim bộ" to series)
    val rawList = tabs[selectedTab].second

    val genres by remember(rawList) { derivedStateOf { rawList.flatMap { it.genres }.distinct().sorted() } }
    val filteredList by remember(rawList, genreFilter, decadeFilter) {
        derivedStateOf {
            rawList.filter { movie ->
                val genreOk = genreFilter == null || movie.genres.any { it.equals(genreFilter, true) }
                val decadeOk = decadeFilter == null || run {
                    val range = DECADE_RANGES.firstOrNull { it.first == decadeFilter }?.second
                    range == null || (movie.year != null && movie.year in range)
                }
                genreOk && decadeOk
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Bg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Tab row: Phim lẻ / Phim bộ
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Bg,
                contentColor = TextPrimary,
            ) {
                tabs.forEachIndexed { index, (label, _) ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index; genreFilter = null; decadeFilter = null },
                        text = { Text(label, color = if (selectedTab == index) TextPrimary else Muted) },
                    )
                }
            }

            if (!loading) {
                // Count
                val count = filteredList.size; val total = rawList.size
                Text(
                    if (count == total) "$count mục" else "$count / $total",
                    fontSize = 11.sp, color = Muted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )

                // Decade filter
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DECADE_RANGES.forEach { (label, _) ->
                        val selected = decadeFilter == label
                        Text(
                            label, fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) Color.White else Muted,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (selected) AccentBlue else GlassCard)
                                .clickable { decadeFilter = if (decadeFilter == label) null else label }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                // Genre filter
                if (genres.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        genres.forEach { genre ->
                            val selected = genreFilter == genre
                            Text(
                                genre, fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) Color.White else Muted,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (selected) AccentBlue else GlassCard)
                                    .clickable { genreFilter = if (genreFilter == genre) null else genre }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            if (loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Đang tải…", color = Muted, fontSize = 16.sp)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 100.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(filteredList, key = { it.id }) { movie ->
                        MovieCard(movie = movie, onClick = { vm.openDetail(movie) })
                    }
                }
            }
        }

    }
}
