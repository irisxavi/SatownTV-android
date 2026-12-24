package io.satown.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.satown.tv.ui.components.bringIntoViewOnChildFocus
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import io.satown.tv.data.Movie
import io.satown.tv.ui.theme.AccentBlue
import io.satown.tv.ui.theme.CardDark
import io.satown.tv.ui.theme.GlassCard
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.TextPrimary

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun BoxSetScreen(vm: HomeViewModel, onBack: () -> Unit) {
    val items by vm.boxsetItems.collectAsState()
    val loading by vm.boxsetLoading.collectAsState()
    val selected by vm.selectedBoxSet.collectAsState()
    val children by vm.boxsetChildren.collectAsState()
    val childrenLoading by vm.boxsetChildrenLoading.collectAsState()
    val detailMovie by vm.detailMovie.collectAsState()

    BackHandler {
        when {
            detailMovie != null -> vm.closeDetail()
            selected != null -> vm.closeBoxSetDetail()
            else -> onBack()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFF0D1124)),
    ) {
        if (selected != null) {
            // Detail view: selected collection's children
            CollectionDetailView(
                collection = selected!!,
                children = children,
                loading = childrenLoading,
                onBack = { vm.closeBoxSetDetail() },
                onMovieClick = { vm.openDetail(it) },
            )
        } else {
            // Grid of all boxsets
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 48.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        "Bộ sưu tập",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    if (items.isNotEmpty()) Text("${items.size} bộ", fontSize = 13.sp, color = Muted)
                }

                if (loading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Đang tải…", color = Muted, fontSize = 16.sp)
                    }
                } else if (items.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Không có bộ sưu tập", color = Muted, fontSize = 16.sp)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        contentPadding = PaddingValues(start = 48.dp, end = 48.dp, top = 8.dp, bottom = 48.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(items, key = { it.id }) { boxset ->
                            BoxSetCard(boxset = boxset, onClick = { vm.openBoxSetDetail(boxset) })
                        }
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
private fun CollectionDetailView(
    collection: Movie,
    children: List<Movie>,
    loading: Boolean,
    onBack: () -> Unit,
    onMovieClick: (Movie) -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        // Left: collection info
        Column(
            modifier = Modifier
                .width(280.dp)
                .fillMaxHeight()
                .background(Color(0xFF111827))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                onClick = onBack,
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = GlassCard,
                    focusedContainerColor = AccentBlue,
                ),
                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(8.dp)),
            ) {
                Text(
                    "‹  Quay lại",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            Spacer(Modifier.height(8.dp))

            // Poster
            AsyncImage(
                model = collection.posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(12.dp)),
            )

            Text(
                collection.title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
            )
            if (children.isNotEmpty()) {
                Text("${children.size} phim", fontSize = 13.sp, color = Muted)
            }
            if (collection.description.isNotBlank()) {
                Text(
                    collection.description,
                    fontSize = 12.sp,
                    color = Muted,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Right: children grid
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(top = 20.dp, end = 32.dp, bottom = 20.dp),
        ) {
            Text(
                "Nội dung",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.padding(bottom = 12.dp),
            )

            if (loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Đang tải…", color = Muted)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    contentPadding = PaddingValues(bottom = 48.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(children, key = { it.id }) { movie ->
                        io.satown.tv.ui.components.MovieCard(
                            movie = movie,
                            onClick = { onMovieClick(movie) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun BoxSetCard(boxset: Movie, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewOnChildFocus()
            .onFocusChanged { focused = it.isFocused || it.hasFocus },
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f),
            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = CardDark,
                focusedContainerColor = CardDark,
            ),
            border = ClickableSurfaceDefaults.border(
                focusedBorder = Border(
                    border = androidx.compose.foundation.BorderStroke(2.dp, AccentBlue),
                    shape = RoundedCornerShape(12.dp),
                ),
            ),
        ) {
            Box {
                AsyncImage(
                    model = boxset.posterUrl,
                    contentDescription = boxset.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                // Gradient overlay at bottom for title readability
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .align(Alignment.BottomStart)
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))),
                        ),
                )
                if (focused) {
                    Box(modifier = Modifier.matchParentSize().background(Color(0x22FFFFFF)))
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = boxset.title,
            fontSize = 12.sp,
            fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = if (focused) TextPrimary else Muted,
        )
    }
}
