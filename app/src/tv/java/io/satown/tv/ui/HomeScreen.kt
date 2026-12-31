package io.satown.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.runtime.CompositionLocalProvider
import io.satown.tv.ui.components.FocusMemory
import io.satown.tv.ui.components.LocalFocusMemory
import androidx.compose.ui.focus.focusProperties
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import io.satown.tv.data.Movie
import io.satown.tv.ui.components.CategoryPills
import io.satown.tv.ui.components.ContentRowView
import io.satown.tv.data.RowKind
import io.satown.tv.ui.components.FeaturedHero
import io.satown.tv.ui.components.SatownLoadingScreen
import io.satown.tv.ui.components.TopNav
import io.satown.tv.ui.theme.Accent
import io.satown.tv.ui.theme.AccentGradient
import io.satown.tv.ui.theme.AccentPurple
import io.satown.tv.ui.theme.GlassBorder
import io.satown.tv.ui.theme.GlassCard
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.TextPrimary

/**
 * Màn chi tiết là LỚP PHỦ trên trang chủ chứ không thay thế nó: đóng lại là về đúng chỗ, đúng thẻ vừa chọn.
 * Đây là nơi DUY NHẤT render hai màn chi tiết; phim lẻ nằm trên vì có thể mở từ "Có liên quan" của phim bộ.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun HomeScreen(vm: HomeViewModel, modifier: Modifier = Modifier) {
    val playUrl by vm.playUrl.collectAsState()
    val playLoading by vm.playLoading.collectAsState()
    val seriesMovie by vm.seriesMovie.collectAsState()
    val detailMovie by vm.detailMovie.collectAsState()

    if (playLoading) {
        SatownLoadingScreen()
        return
    }
    playUrl?.let {
        PlayerScreen(streamUrl = it, vm = vm, onBack = { vm.clearPlayUrl() })
        return
    }

    val detailOpen = seriesMovie != null || detailMovie != null
    val contentFocus = remember { FocusRequester() }
    val focusMemory = remember { FocusMemory() }
    var wasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(detailOpen) {
        // Đóng chi tiết → trả focus về thẻ đã bấm, không thì D-pad mất chỗ đứng
        if (wasOpen && !detailOpen) {
            // Thẻ cũ không còn trên màn (vd vừa thoát player) thì requestFocus ném lỗi → về chỗ mặc định
            runCatching { focusMemory.last!!.requestFocus() }.onFailure { runCatching { contentFocus.requestFocus() } }
        }
        wasOpen = detailOpen
    }
    Box(modifier.fillMaxSize()) {
        // Banner tự xin focus mỗi khi dựng lại (vd vừa thoát player) → chặn khi đang bị màn chi tiết phủ lên
        Box(
            Modifier.fillMaxSize()
                .focusProperties { enter = { if (detailOpen) FocusRequester.Cancel else FocusRequester.Default } }
                .focusGroup()
                .focusRequester(contentFocus).focusGroup(),
        ) { CompositionLocalProvider(LocalFocusMemory provides focusMemory) { HomeContent(vm) } }
        if (seriesMovie != null) SeriesBrowserScreen(vm = vm, onBack = { vm.closeSeries() })
        if (detailMovie != null) MovieDetailModal(vm = vm)
    }
}

@Composable
private fun HomeContent(vm: HomeViewModel, modifier: Modifier = Modifier) {
    val uiState by vm.uiState.collectAsState()
    val selectedContentType by vm.selectedContentType.collectAsState()
    val selectedGenre by vm.selectedGenre.collectAsState()
    val resumePrompt by vm.resumePrompt.collectAsState()
    val searchActive by vm.searchActive.collectAsState()
    val viewAllRow by vm.viewAllRow.collectAsState()
    val heroItems by vm.heroItems.collectAsState()
    val libraryOpen by vm.libraryOpen.collectAsState()
    val boxsetOpen by vm.boxsetOpen.collectAsState()
    val watchlistOpen by vm.watchlistOpen.collectAsState()

    if (searchActive) {
        SearchOverlay(vm = vm)
        return
    }

    if (watchlistOpen) {
        Box(Modifier.fillMaxSize()) {
            WatchlistScreen(vm = vm, onBack = { vm.closeWatchlist() })
        }
        return
    }

    if (viewAllRow != null) {
        Box(Modifier.fillMaxSize()) {
            AllMoviesScreen(
                row = viewAllRow!!,
                onMovieClick = { vm.openDetail(it) },
                onBack = { vm.closeViewAll() },
            )
        }
        return
    }

    val bgBrush = Brush.verticalGradient(listOf(Color(0xFF0D1124), Color(0xFF111B35)))

    Box(modifier = modifier.fillMaxSize().background(bgBrush)) {
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    colors = listOf(Color(0x403C2A66), Color.Transparent),
                    center = Offset(Float.MAX_VALUE, 0f), radius = 800f,
                ),
            ),
        )
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    colors = listOf(Color(0x3300508C), Color.Transparent),
                    center = Offset(0f, Float.MAX_VALUE), radius = 900f,
                ),
            ),
        )

        // Content chiếm full màn hình; TopNav overlay lên trên → hero "tràn" lên sau nav.
        var navHeightPx by remember { mutableStateOf(0) }
        val navHeightDp = with(LocalDensity.current) { navHeightPx.toDp() }
        // Hero tràn lên sau nav nên focus search dọc không tự tìm được nhau → redirect thủ công 2 chiều
        val navFirstFocus = remember { FocusRequester() }
        var showSubtitleSettings by remember { mutableStateOf(false) }
        val heroFocus = remember { FocusRequester() }

        Box(modifier = Modifier.fillMaxSize()) {
            when {
                // Library/BoxSet đẩy xuống dưới nav; Hero (Ready) mới tràn lên
                libraryOpen -> Box(Modifier.fillMaxSize().padding(top = navHeightDp)) {
                    LibraryScreen(vm = vm, onBack = { vm.closeLibrary() })
                }
                boxsetOpen -> Box(Modifier.fillMaxSize().padding(top = navHeightDp)) {
                    BoxSetScreen(vm = vm, onBack = { vm.closeBoxSet() })
                }
                uiState is HomeUiState.Loading -> SatownLoadingScreen()
                uiState is HomeUiState.Error -> Box(
                    Modifier.fillMaxSize(), contentAlignment = Alignment.Center,
                ) { Text((uiState as HomeUiState.Error).message, color = Color.White) }
                uiState is HomeUiState.Ready -> {
                    val state = uiState as HomeUiState.Ready
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 48.dp),
                    ) {
                        item {
                            FeaturedHero(
                                movies = heroItems.ifEmpty { listOfNotNull(state.featured) },
                                onPlay = { vm.openDetail(it) },
                                topInset = navHeightDp,
                                upFocus = navFirstFocus,
                                heroFocus = heroFocus,
                            )
                        }
                        item { Spacer(Modifier.height(20.dp)) }
                        item {
                            CategoryPills(
                                selectedGenre = selectedGenre,
                                onGenreSelected = { vm.selectGenre(it) },
                            )
                        }
                        item { Spacer(Modifier.height(20.dp)) }
                        items(state.rows, key = { it.title }) { row ->
                            ContentRowView(
                                row = row,
                                onMovieClick = { movie ->
                                    if (row.kind == RowKind.CONTINUE_WATCHING) {
                                        if (movie.type == "Series") vm.openSeries(movie)
                                        else vm.promptOrPlay(movie)
                                    } else {
                                        vm.openDetail(movie)
                                    }
                                },
                                onViewAll = { vm.openViewAll(row) },
                            )
                        }
                    }
                }
            }

            // Scrim tối phía sau nav để chữ/nút luôn đọc được và che nội dung cuộn lên phía dưới nav
            if (navHeightPx > 0) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(navHeightDp + 16.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0xE60D1124),
                                1f to Color.Transparent,
                            ),
                        ),
                )
            }

            // TopNav overlay — luôn hiển thị kể cả khi mở Library / BoxSet
            TopNav(
                selectedContentType = selectedContentType,
                libraryOpen = libraryOpen,
                boxsetOpen = boxsetOpen,
                onContentTypeSelected = { vm.closeLibrary(); vm.closeBoxSet(); vm.selectContentType(it) },
                onLibraryClick = { vm.closeBoxSet(); vm.openLibrary() },
                onBoxSetClick = { vm.closeLibrary(); vm.openBoxSet() },
                userName = vm.session.userName,
                onSearchClick = { vm.openSearch() },
                onWatchlistClick = { vm.openWatchlist() },
                onLogout = { vm.logout() },
                firstItemFocus = navFirstFocus,
                onSubtitleSettings = { showSubtitleSettings = true },
                // Chỉ redirect xuống hero khi hero đang hiển thị (không phải Library/BoxSet/Loading)
                downFocus = if (!libraryOpen && !boxsetOpen && uiState is HomeUiState.Ready) heroFocus else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .onSizeChanged { navHeightPx = it.height },
            )
        }


        if (showSubtitleSettings) {
            io.satown.tv.ui.components.SubtitleSettingsDialog(
                session = vm.session,
                onDismiss = { showSubtitleSettings = false },
            )
        }

        resumePrompt?.let { movie ->
            ResumePromptDialog(
                movie = movie,
                onResume = { vm.play(movie) },
                onRestart = { vm.play(movie, fromStart = true) },
                onDismiss = { vm.dismissResumePrompt() },
            )
        }
    }
}

private fun formatTicks(ticks: Long): String {
    val totalSec = ticks / 10_000_000L
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ResumePromptDialog(
    movie: Movie,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onDismiss: () -> Unit,
) {
    val resumeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { resumeFocus.requestFocus() } }
    Box(
        Modifier.fillMaxSize().background(Color(0xCC000000)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .width(460.dp)
                .background(Color(0xF2111827), RoundedCornerShape(20.dp))
                .padding(32.dp),
        ) {
            Text(movie.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            val pos = movie.playbackPositionTicks ?: 0L
            Text("Đang dừng ở ${formatTicks(pos)}", fontSize = 13.sp, color = Muted)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    onClick = onResume,
                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = AccentPurple,
                        focusedContainerColor = AccentPurple.copy(alpha = 0.85f),
                    ),
                    modifier = Modifier.focusRequester(resumeFocus),
                ) {
                    Box(Modifier.background(AccentGradient).padding(horizontal = 26.dp, vertical = 13.dp)) {
                        Text("▶  Xem tiếp", fontSize = 15.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    onClick = onRestart,
                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = GlassCard,
                        focusedContainerColor = GlassBorder,
                    ),
                ) {
                    Box(Modifier.padding(horizontal = 26.dp, vertical = 13.dp)) {
                        Text("Xem từ đầu", fontSize = 15.sp, color = Color.White)
                    }
                }
            }
            Text(
                "Nhấn Back để huỷ",
                fontSize = 11.sp, color = Muted,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
    // Back để đóng
    androidx.activity.compose.BackHandler(onBack = onDismiss)
}


