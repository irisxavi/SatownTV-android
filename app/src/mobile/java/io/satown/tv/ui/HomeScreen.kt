package io.satown.tv.ui

import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import io.satown.tv.ui.components.FloatingNav
import io.satown.tv.ui.components.navSpace
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import android.os.Build
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.satown.tv.data.ContentRow
import io.satown.tv.data.ContentType
import io.satown.tv.data.Movie
import io.satown.tv.ui.components.CategoryPills
import io.satown.tv.ui.components.ContentRowView
import io.satown.tv.ui.components.FeaturedHero
import io.satown.tv.ui.components.SatownLoadingScreen
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import io.satown.tv.ui.theme.AccentBlue
import io.satown.tv.ui.theme.AccentGradient
import io.satown.tv.ui.theme.AccentPurple
import io.satown.tv.ui.theme.Bg
import io.satown.tv.ui.theme.GlassFill
import io.satown.tv.ui.theme.GlassFillSoft
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.NeonCyan
import io.satown.tv.ui.theme.TextPrimary
import io.satown.tv.ui.theme.liquidGlassActive
import io.satown.tv.data.RowKind

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: HomeViewModel, modifier: Modifier = Modifier) {
    val uiState by vm.uiState.collectAsState()
    val heroItems by vm.heroItems.collectAsState()
    val playUrl by vm.playUrl.collectAsState()
    val detailMovie by vm.detailMovie.collectAsState()
    val searchActive by vm.searchActive.collectAsState()
    val viewAllRow by vm.viewAllRow.collectAsState()
    val seriesMovie by vm.seriesMovie.collectAsState()
    val selectedContentType by vm.selectedContentType.collectAsState()
    val selectedGenre by vm.selectedGenre.collectAsState()
    val serverError by vm.serverError.collectAsState()
    val isRefreshing by vm.isRefreshing.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAccountSheet by remember { mutableStateOf(false) }

    // ── Full-screen overlays (priority order) ──────────────────
    if (playUrl != null) {
        PlayerScreen(streamUrl = playUrl!!, vm = vm, onBack = { vm.clearPlayUrl() })
        return
    }
    if (seriesMovie != null) {
        SeriesBrowserScreen(vm = vm, onBack = { vm.closeSeries() })
        return
    }
    if (searchActive) {
        SearchOverlay(vm = vm)
        if (detailMovie != null) MovieDetailModal(vm = vm)
        return
    }
    if (viewAllRow != null) {
        AllMoviesScreen(row = viewAllRow!!, onMovieClick = { vm.openDetail(it) }, onBack = { vm.closeViewAll() })
        if (detailMovie != null) MovieDetailModal(vm = vm)
        return
    }

    // ── Main scaffold ──────────────────────────────────────────
    val isDetailOpen = detailMovie != null
    Box(modifier = modifier.fillMaxSize().background(Bg)) {
        // Blur toàn bộ content phía sau khi modal mở (API 31+)
        val blurModifier = if (isDetailOpen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.fillMaxSize().graphicsLayer {
                renderEffect = BlurEffect(20f, 20f, TileMode.Clamp)
            }
        } else {
            Modifier.fillMaxSize()
        }
        Box(modifier = blurModifier) {
        // Top app bar overlay lên content → FeaturedHero tràn lên tận đỉnh. Đo cao để hero bù vào.
        val userName = vm.session.userName.ifBlank { "Người dùng" }
        val initials = userName.trim().split(" ")
            .take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
        var topBarHeightPx by remember { mutableStateOf(0) }
        val topBarHeightDp = with(LocalDensity.current) { topBarHeightPx.toDp() }
        // Chỉ tab Movies/Series mới cho hero tràn lên; các tab khác đẩy xuống dưới app bar
        val isHeroTab = selectedTab == 0 || selectedTab == 1

        // Content full-screen — app bar overlay lên trên (vẽ sau)
        val hazeState = remember { HazeState() }
        Box(modifier = Modifier.fillMaxSize().haze(hazeState, HazeDefaults.style(backgroundColor = Bg))) {
            when (selectedTab) {
                0, 1 -> {
                    val contentType = if (selectedTab == 0) ContentType.MOVIES else ContentType.SERIES
                    if (contentType != selectedContentType) vm.selectContentType(contentType)

                    val readyState = uiState as? HomeUiState.Ready
                    val rows: List<ContentRow> = readyState?.rows ?: emptyList()
                    val featured: Movie? = readyState?.featured
                    val errorMsg: String? = (uiState as? HomeUiState.Error)?.message

                    val heroList = heroItems.ifEmpty { listOfNotNull(featured) }
                    if (uiState is HomeUiState.Loading && rows.isEmpty()) {
                        SatownLoadingScreen()
                    } else {
                        val pullState = rememberPullToRefreshState()
                        PullToRefreshBox(
                            isRefreshing = isRefreshing,
                            onRefresh = { vm.refreshFromServer() }, // kéo xuống → load lại cache từ server
                            state = pullState,
                            modifier = Modifier.fillMaxSize(),
                            indicator = {
                                // Đẩy indicator xuống dưới app bar (content hero tràn lên tận đỉnh)
                                PullToRefreshDefaults.Indicator(
                                    state = pullState,
                                    isRefreshing = isRefreshing,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = topBarHeightDp + 8.dp),
                                )
                            },
                        ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            // Không có hero để tràn lên → chừa chỗ cho app bar để pills/rows không bị che
                            contentPadding = PaddingValues(
                                top = if (heroList.isEmpty()) topBarHeightDp else 0.dp,
                                bottom = navSpace() + 8.dp,
                            ),
                        ) {
                            item {
                                FeaturedHero(
                                    movies = heroList,
                                    onPlay = { movie ->
                                        if (movie.type == "Series") vm.openSeries(movie)
                                        else vm.openDetail(movie)
                                    },
                                    topInset = topBarHeightDp, // cao thêm để ảnh tràn lên sau app bar
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                            }
                            item {
                                CategoryPills(
                                    selectedGenre = selectedGenre,
                                    onGenreSelected = { vm.selectGenre(it) },
                                    modifier = Modifier.padding(vertical = 6.dp),
                                )
                            }
                            item { Spacer(Modifier.height(4.dp)) }
                            if (errorMsg != null) {
                                item {
                                    Text(errorMsg, color = Color(0xFFFF6B6B), fontSize = 12.sp, modifier = Modifier.padding(16.dp))
                                }
                            }
                            items(rows, key = { it.title }) { row ->
                                ContentRowView(
                                    row = row,
                                    onMovieClick = { movie ->
                                        if (row.kind == RowKind.CONTINUE_WATCHING) {
                                            if (movie.type == "Series") vm.openSeries(movie)
                                            else vm.promptOrPlay(movie)
                                        } else {
                                            if (movie.type == "Series") vm.openSeries(movie)
                                            else vm.openDetail(movie)
                                        }
                                    },
                                    onViewAll = { vm.openViewAll(row) },
                                )
                            }
                        }
                        } // end PullToRefreshBox
                    }
                }
                2 -> Box(Modifier.fillMaxSize().padding(top = topBarHeightDp)) { LibraryScreen(vm = vm, onBack = { selectedTab = 0 }) }
                3 -> Box(Modifier.fillMaxSize().padding(top = topBarHeightDp)) { BoxSetScreen(vm = vm, onBack = { selectedTab = 0 }) }
            }
        }

        // Scrim tối sau app bar (chỉ khi hero tràn lên) để chữ/nút user luôn đọc được
        if (isHeroTab && topBarHeightPx > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(topBarHeightDp + 12.dp)
                    .background(Brush.verticalGradient(listOf(Bg.copy(alpha = 0.9f), Color.Transparent))),
            )
        }

        // Top app bar overlay — user pill vẽ trên cùng nên luôn chạm được
        TopAppBar(
            title = {
                Text("SatownTV", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
            },
            actions = {
                Row(
                    modifier = Modifier
                        .padding(end = 12.dp)
                        .clip(RoundedCornerShape(50.dp))
                        .background(Color(0xFF1A2340))
                        .clickable { showAccountSheet = true }
                        .padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier.size(34.dp).clip(CircleShape).background(AccentGradient),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(initials, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Text(userName, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Icon(Icons.Default.KeyboardArrowDown, null, tint = Muted, modifier = Modifier.size(16.dp))
                }
            },
            // Trong suốt khi hero tràn lên; nền Bg cho các tab khác
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = if (isHeroTab) Color.Transparent else Bg,
            ),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onSizeChanged { topBarHeightPx = it.height } // đo cả status bar + app bar (đặt trước padding)
                .statusBarsPadding(),
        )

        // Banner cảnh báo khi mất kết nối server (vẫn còn cache để xem) — bấm để thử lại
        if (serverError != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topBarHeightDp + 4.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF3A1D22))
                    .border(BorderStroke(1.dp, Color(0x66FF6B6B)), RoundedCornerShape(10.dp))
                    .clickable { vm.refreshFromServer() }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("⚠", fontSize = 14.sp)
                Text(
                    serverError ?: "",
                    color = Color(0xFFFFB4B4),
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                )
                Text("Thử lại", color = NeonCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Thanh điều hướng nổi, kính mờ (Haze) — nội dung phía dưới chạy xuyên qua thanh
        FloatingNav(
            selectedTab = selectedTab,
            onTab = { selectedTab = it },
            onSearch = { vm.openSearch() },
            haze = hazeState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
        } // end blurModifier Box

        // Detail modal — render ngoài blur box để không bị blur.
        // Khi AccountSheet đang mở thì để AccountSheet tự render bản của nó (nằm trên), tránh 2 sheet.
        if (isDetailOpen && !showAccountSheet) {
            MovieDetailModal(vm = vm)
        }
    }

    // Account sheet
    if (showAccountSheet) {
        AccountSheet(vm = vm, onDismiss = { showAccountSheet = false })
    }

    // Popup "Xem tiếp / Xem từ đầu" cho phim đang xem (che thời gian warm sub)
    val resumePrompt by vm.resumePrompt.collectAsState()
    resumePrompt?.let { movie ->
        ResumePromptSheet(
            movie = movie,
            onResume = { vm.play(movie) },
            onRestart = { vm.play(movie, fromStart = true) },
            onDismiss = { vm.dismissResumePrompt() },
        )
    }
}

private fun formatResumeTicks(ticks: Long): String {
    val totalSec = ticks / 10_000_000L
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

@Composable
private fun ResumePromptSheet(
    movie: Movie,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xCC000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .padding(28.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xF2111827))
                .clickable(enabled = false) {}
                .padding(28.dp),
        ) {
            Text(movie.title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text("Đang dừng ở ${formatResumeTicks(movie.playbackPositionTicks ?: 0L)}", fontSize = 13.sp, color = Muted)
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AccentGradient)
                    .clickable(onClick = onResume)
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("▶  Xem tiếp", fontSize = 15.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(GlassFill)
                    .clickable(onClick = onRestart)
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Xem từ đầu", fontSize = 15.sp, color = TextPrimary)
            }
        }
    }
}


