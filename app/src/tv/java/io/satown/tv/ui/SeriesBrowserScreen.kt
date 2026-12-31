package io.satown.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.satown.tv.data.DetailExtras
import io.satown.tv.data.Movie
import io.satown.tv.ui.components.DetailPage
import io.satown.tv.ui.components.EpisodeTile
import io.satown.tv.ui.components.GlassPill
import io.satown.tv.ui.components.HeaderBody
import io.satown.tv.ui.components.HeaderLine
import io.satown.tv.ui.components.MetaRow
import io.satown.tv.ui.components.PlayPill
import io.satown.tv.ui.components.RowSection
import io.satown.tv.ui.components.TitleLogo
import io.satown.tv.ui.components.commonSections
import io.satown.tv.ui.components.openExternal
import io.satown.tv.ui.theme.TextPrimary

/** Chi tiết phim bộ kèm danh sách tập. */
@Composable
fun SeriesBrowserScreen(vm: HomeViewModel, onBack: () -> Unit) {
    val series = vm.seriesMovie.collectAsState().value ?: return
    key(series.id) { SeriesDetail(vm, series, onBack) }
}

@Composable
private fun SeriesDetail(vm: HomeViewModel, series: Movie, onBack: () -> Unit) {
    val extras = vm.detailExtras.collectAsState().value[series.id] ?: DetailExtras()
    val episodes by vm.episodes.collectAsState()
    val watchlist by vm.watchlist.collectAsState()
    val inWatchlist = series.isFavorite || watchlist.any { it.id == series.id }
    val playFocus = remember { FocusRequester() }
    val context = LocalContext.current

    // Có lịch sử xem → nút phát trỏ tới tập nên xem tiếp; chưa xem gì (hoặc hết mùa) → tập đầu
    val resume = nextEpisodeToWatch(episodes)
    val target = resume ?: episodes.firstOrNull()

    BackHandler { onBack() }
    LaunchedEffect(Unit) {
        runCatching { playFocus.requestFocus() }
        // Vừa từ player về (màn này được dựng lại) → nạp lại để dấu "đã xem" theo kịp phiên vừa xem
        val season = vm.selectedSeasonId.value
        if (season != null && vm.episodes.value.isNotEmpty()) vm.refreshEpisodes(series.id, season)
    }

    DetailPage(
        item = series,
        headerFraction = 0.66f,
        header = {
            TitleLogo(series)
            Spacer(Modifier.height(10.dp))
            HeaderLine((listOf("Phim bộ") + series.genres.take(2)).joinToString(" · "))
            Spacer(Modifier.height(6.dp))
            // Đang theo dõi thì nói về tập sắp xem; chưa xem thì giới thiệu phim
            val showEpisode = resume != null && resume.description.isNotBlank()
            val body = if (showEpisode) resume!!.description else series.description
            if (body.isNotBlank()) {
                HeaderBody(
                    buildAnnotatedString {
                        if (showEpisode) withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = TextPrimary)) {
                            append(episodeHeading(resume!!)); append(": ")
                        }
                        append(body)
                    },
                )
                Spacer(Modifier.height(6.dp))
            }
            MetaRow(
                listOfNotNull(series.year?.toString(), target?.runtimeMinutes?.let(::durationLabel), series.rating),
                target?.mediaInfo,
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Luôn có mặt (kể cả lúc tập chưa tải xong) để focus ban đầu có chỗ đứng
                PlayPill(
                    label = target?.let { playLabel(it, isEpisode = true) } ?: "Phát",
                    progress = target?.progress?.takeIf { target.inProgress },
                    onClick = { target?.let { vm.play(it) } },
                    modifier = Modifier.focusRequester(playFocus),
                )
                if (resume != null && resume != episodes.first()) {
                    GlassPill("Từ đầu", onClick = { vm.play(episodes.first(), fromStart = true) })
                }
                WatchPills(vm, series, inWatchlist)
            }
        },
        sections = {
            seasonAndEpisodes(vm, series, episodes, target)
            commonSections(
                series, extras, target?.mediaInfo,
                onVideo = { v -> v.item?.let { vm.play(it, keepDetail = true) } ?: v.url?.let { openExternal(context, it) } },
                onMovie = { vm.openDetail(it) },
                onPerson = { vm.openPerson(it) },
            )
        },
    )
}

private fun androidx.compose.foundation.lazy.LazyListScope.seasonAndEpisodes(
    vm: HomeViewModel,
    series: Movie,
    episodes: List<Movie>,
    target: Movie?,
) {
    item(key = "seasons") {
        val seasons by vm.seasons.collectAsState()
        val selected by vm.selectedSeasonId.collectAsState()
        val selectedFocus = remember { FocusRequester() }
        if (seasons.isNotEmpty()) RowSection(title = null, fallbackFocus = selectedFocus, fallbackKey = selected) {
            items(seasons, key = { it.id }) { s ->
                GlassPill(
                    s.name,
                    onClick = { if (s.id != selected) vm.loadEpisodes(series.id, s.id) },
                    active = s.id == selected,
                    modifier = if (s.id == selected) Modifier.focusRequester(selectedFocus) else Modifier,
                )
            }
        }
    }
    item(key = "episodes") {
        val loading by vm.episodesLoading.collectAsState()
        val seasonId by vm.selectedSeasonId.collectAsState()
        val state = rememberLazyListState()
        val targetFocus = remember { FocusRequester() }
        // Đưa hàng thẻ tới tập sẽ xem; D-pad xuống lần đầu cũng rơi đúng tập đó
        LaunchedEffect(seasonId, target?.id) {
            if (target != null) state.scrollToItem(episodes.indexOfFirst { it.id == target.id }.coerceAtLeast(0))
        }
        if (episodes.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                HeaderLine(if (loading) "Đang tải…" else "Chưa có tập nào")
            }
        } else RowSection(title = null, state = state, fallbackFocus = targetFocus, fallbackKey = target?.id) {
            items(episodes, key = { it.id }) { ep ->
                EpisodeTile(
                    ep, onClick = { vm.play(ep) },
                    modifier = if (ep.id == target?.id) Modifier.focusRequester(targetFocus) else Modifier,
                )
            }
        }
    }
}
