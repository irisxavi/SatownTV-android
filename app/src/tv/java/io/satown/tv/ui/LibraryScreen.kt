package io.satown.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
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
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import io.satown.tv.data.Movie
import io.satown.tv.ui.components.MovieCard
import io.satown.tv.ui.theme.AccentBlue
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

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun LibraryScreen(vm: HomeViewModel, onBack: () -> Unit) {
    val movies by vm.libraryMovies.collectAsState()
    val series by vm.librarySeries.collectAsState()
    val loading by vm.libraryLoading.collectAsState()
    val detailMovie by vm.detailMovie.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var genreFilter by remember { mutableStateOf<String?>(null) }
    var decadeFilter by remember { mutableStateOf<String?>(null) }

    val tabs = listOf("Phim lẻ" to movies, "Phim bộ" to series)
    val rawList = tabs[selectedTab].second

    // Available genres from current tab
    val genres by remember(rawList) {
        derivedStateOf {
            rawList.flatMap { it.genres }.distinct().sorted()
        }
    }

    // Filtered list applying genre + decade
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

    BackHandler { onBack() }

    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFF0D1124)),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ── Header row ────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 48.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Text("Thư viện", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)

                // Tab pills
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(40.dp))
                        .background(GlassCard)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    tabs.forEachIndexed { index, (label, _) ->
                        Surface(
                            onClick = {
                                selectedTab = index
                                genreFilter = null
                                decadeFilter = null
                            },
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = if (selectedTab == index) Color.White else Color.Transparent,
                                focusedContainerColor = if (selectedTab == index) Color.White else Color(0xFF2A3060),
                            ),
                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(30.dp)),
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = if (selectedTab == index) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selectedTab == index) Color(0xFF0D1124) else Muted,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                val count = filteredList.size
                val total = rawList.size
                Text(
                    if (count == total) "$count mục" else "$count / $total",
                    fontSize = 13.sp,
                    color = Muted,
                )
            }

            // ── Filter row ────────────────────────────────────────
            if (!loading) {
                FilterRow(
                    genres = genres,
                    selectedGenre = genreFilter,
                    selectedDecade = decadeFilter,
                    onGenreClick = { g -> genreFilter = if (genreFilter == g) null else g },
                    onDecadeClick = { d -> decadeFilter = if (decadeFilter == d) null else d },
                )
                Spacer(Modifier.height(4.dp))
            }

            // ── Grid ──────────────────────────────────────────────
            if (loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Đang tải…", color = Muted, fontSize = 16.sp)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(6),
                    contentPadding = PaddingValues(start = 48.dp, end = 48.dp, top = 8.dp, bottom = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(filteredList, key = { it.id }) { movie ->
                        MovieCard(movie = movie, onClick = { vm.openDetail(movie) })
                    }
                }
            }
        }

        if (detailMovie != null) {
            MovieDetailModal(vm = vm)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun FilterRow(
    genres: List<String>,
    selectedGenre: String?,
    selectedDecade: String?,
    onGenreClick: (String) -> Unit,
    onDecadeClick: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 48.dp)) {
        // Decade filter
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Thập niên:", fontSize = 12.sp, color = Muted)
            DECADE_RANGES.forEach { (label, _) ->
                FilterChip(
                    label = label,
                    selected = selectedDecade == label,
                    onClick = { onDecadeClick(label) },
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Genre filter
        if (genres.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Thể loại:", fontSize = 12.sp, color = Muted)
                genres.forEach { genre ->
                    FilterChip(
                        label = genre,
                        selected = selectedGenre == genre,
                        onClick = { onGenreClick(genre) },
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(20.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) AccentBlue else GlassCard,
            focusedContainerColor = if (selected) AccentBlue else Color(0xFF2A3060),
        ),
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) Color.White else Muted,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}
