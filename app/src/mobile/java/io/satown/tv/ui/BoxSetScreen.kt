package io.satown.tv.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import io.satown.tv.data.Movie
import io.satown.tv.ui.theme.Bg
import io.satown.tv.ui.theme.CardDark
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.TextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoxSetScreen(vm: HomeViewModel, onBack: () -> Unit) {
    val items by vm.boxsetItems.collectAsState()
    val loading by vm.boxsetLoading.collectAsState()
    val selected by vm.selectedBoxSet.collectAsState()
    val children by vm.boxsetChildren.collectAsState()
    val childrenLoading by vm.boxsetChildrenLoading.collectAsState()

    // Load on first open
    LaunchedEffect(Unit) { vm.openBoxSet() }

    BackHandler(enabled = selected != null) { vm.closeBoxSetDetail() }

    Box(modifier = Modifier.fillMaxSize().background(Bg)) {
        if (selected != null) {
            // Collection detail
            CollectionDetailView(
                collection = selected!!,
                children = children,
                loading = childrenLoading,
                onBack = { vm.closeBoxSetDetail() },
                onMovieClick = { vm.openDetail(it) },
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                if (loading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Đang tải…", color = Muted, fontSize = 16.sp)
                    }
                } else if (items.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Không có bộ sưu tập", color = Muted, fontSize = 16.sp)
                    }
                } else {
                    Text(
                        "${items.size} bộ sưu tập",
                        fontSize = 11.sp, color = Muted,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 130.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(items, key = { it.id }) { boxset ->
                            BoxSetCard(boxset = boxset, onClick = { vm.openBoxSetDetail(boxset) })
                        }
                    }
                }
            }
        }

    }
}

@Composable
private fun BoxSetCard(boxset: Movie, onClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(10.dp))
                .background(CardDark),
        ) {
            AsyncImage(
                model = boxset.posterUrl,
                contentDescription = boxset.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .align(Alignment.BottomStart)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000)))),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = boxset.title,
            fontSize = 12.sp, fontWeight = FontWeight.Medium,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
            color = Muted,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CollectionDetailView(
    collection: Movie,
    children: List<Movie>,
    loading: Boolean,
    onBack: () -> Unit,
    onMovieClick: (Movie) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(collection.title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (children.isNotEmpty()) Text("${children.size} phim", fontSize = 11.sp, color = Muted)
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg),
        )
        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Đang tải…", color = Muted)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 100.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(children, key = { it.id }) { movie ->
                    io.satown.tv.ui.components.MovieCard(movie = movie, onClick = { onMovieClick(movie) })
                }
            }
        }
    }
}
