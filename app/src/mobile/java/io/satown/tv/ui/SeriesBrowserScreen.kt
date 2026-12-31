package io.satown.tv.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.satown.tv.data.DetailExtras
import io.satown.tv.data.Movie
import io.satown.tv.ui.components.ActionRow
import io.satown.tv.ui.components.DetailLayout
import io.satown.tv.ui.components.DetailPage
import io.satown.tv.ui.components.DetailRow
import io.satown.tv.ui.components.EpisodeTile
import io.satown.tv.ui.components.ExpandableText
import io.satown.tv.ui.components.MenuOption
import io.satown.tv.ui.components.MetaRow
import io.satown.tv.ui.components.PillSelect
import io.satown.tv.ui.components.PlayPill
import io.satown.tv.ui.components.RoundAction
import io.satown.tv.ui.components.TitleLogo
import io.satown.tv.ui.components.commonSections
import io.satown.tv.ui.components.openExternal
import io.satown.tv.ui.theme.TextPrimary
import io.satown.tv.ui.theme.TextSecondary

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
    val context = LocalContext.current

    // Có lịch sử xem → nút phát trỏ tới tập nên xem tiếp; chưa xem gì (hoặc hết mùa) → tập đầu
    val resume = nextEpisodeToWatch(episodes)
    val target = resume ?: episodes.firstOrNull()

    // Vừa từ player về (màn này được dựng lại) → nạp lại để dấu "đã xem" theo kịp phiên vừa xem
    LaunchedEffect(Unit) {
        val season = vm.selectedSeasonId.value
        if (season != null && vm.episodes.value.isNotEmpty()) vm.refreshEpisodes(series.id, season)
    }

    BackHandler { onBack() }

    DetailPage(
        item = series,
        onBack = onBack,
        header = { layout ->
            TitleLogo(series)
            Spacer(Modifier.height(10.dp))
            Text(
                (listOf("Phim bộ") + series.genres.take(2)).joinToString(" · "),
                fontSize = 14.sp, color = TextSecondary,
            )
            Spacer(Modifier.height(8.dp))
            // Đang theo dõi thì nói về tập sắp xem; chưa xem thì giới thiệu phim
            val showEpisode = resume != null && resume.description.isNotBlank()
            val body = if (showEpisode) resume!!.description else series.description
            if (body.isNotBlank()) {
                ExpandableText(
                    buildAnnotatedString {
                        if (showEpisode) withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = TextPrimary)) {
                            append(episodeHeading(resume!!)); append(": ")
                        }
                        append(body)
                    },
                )
                Spacer(Modifier.height(8.dp))
            }
            MetaRow(
                listOfNotNull(series.year?.toString(), target?.runtimeMinutes?.let(::durationLabel), series.rating),
                target?.mediaInfo,
            )
            Spacer(Modifier.height(16.dp))
            ActionRow {
                PlayPill(
                    label = target?.let { playLabel(it, isEpisode = true) } ?: "Phát",
                    progress = target?.progress?.takeIf { target.inProgress },
                    layout = layout,
                    onClick = { target?.let { vm.play(it) } },
                    enabled = target != null,
                )
                if (resume != null && resume != episodes.first()) {
                    RoundAction(Icons.Default.Replay, "Xem mùa này từ đầu", onClick = { vm.play(episodes.first(), fromStart = true) })
                }
                RoundAction(
                    if (inWatchlist) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    if (inWatchlist) "Bỏ khỏi Xem sau" else "Thêm vào Xem sau",
                    onClick = { vm.toggleWatchlist(series) },
                    active = inWatchlist,
                )
                RoundAction(
                    Icons.Default.Check,
                    if (series.isPlayed) "Đánh dấu chưa xem cả phim" else "Đánh dấu đã xem cả phim",
                    onClick = { vm.togglePlayed(series) },
                    active = series.isPlayed,
                )
                if (vm.downloadRepo != null) RoundAction(
                    Icons.Default.Download, "Tải cả phim bộ",
                    onClick = {
                        vm.downloadSeries { n ->
                            Toast.makeText(
                                context,
                                if (n > 0) "Đã thêm $n tập vào hàng đợi tải" else "Tất cả tập đã được tải",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                )
            }
        },
        sections = { layout ->
            item(key = "episodes") { EpisodeSection(vm, series, episodes, target, layout) }
            commonSections(
                layout, series, extras, target?.mediaInfo,
                onVideo = { v -> v.item?.let { vm.play(it, keepDetail = true) } ?: v.url?.let { openExternal(context, it) } },
                onMovie = { vm.openDetail(it) },
                onPerson = { vm.openPerson(it) },
            )
        },
    )
}

@Composable
private fun EpisodeSection(vm: HomeViewModel, series: Movie, episodes: List<Movie>, target: Movie?, layout: DetailLayout) {
    val seasons by vm.seasons.collectAsState()
    val seasonId by vm.selectedSeasonId.collectAsState()
    val loading by vm.episodesLoading.collectAsState()

    val season = seasons.firstOrNull { it.id == seasonId }
    if (season != null) {
        PillSelect(
            season.name,
            seasons.map { s -> MenuOption(s.name, s.id == seasonId) { if (s.id != seasonId) vm.loadEpisodes(series.id, s.id) } },
            modifier = Modifier.padding(start = layout.edge, top = 28.dp, bottom = 12.dp),
            large = true,
        )
    }
    if (episodes.isEmpty()) {
        Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
            Text(if (loading) "Đang tải…" else "Chưa có tập nào", color = TextSecondary)
        }
        return
    }
    val rowState = rememberLazyListState()
    // Đưa hàng thẻ tới tập sẽ xem mỗi khi mở mùa hoặc tập đó đổi
    LaunchedEffect(seasonId, target?.id) {
        rowState.scrollToItem(episodes.indexOfFirst { it.id == target?.id }.coerceAtLeast(0))
    }
    val downloads = vm.downloadRepo
    downloads?.downloads?.collectAsState()?.value // menu "Tải tập này" / "Xoá bản tải" theo trạng thái hiện tại
    DetailRow(layout, rowState) {
        items(episodes, key = { it.id }) { ep ->
            EpisodeTile(
                episode = ep,
                width = layout.videoCard,
                onClick = { vm.play(ep) },
                menu = buildList {
                    if (ep.inProgress) add(MenuOption("Xem từ đầu") { vm.play(ep, fromStart = true) })
                    add(MenuOption(if (ep.isPlayed) "Đánh dấu chưa xem" else "Đánh dấu đã xem") { vm.togglePlayed(ep) })
                    when {
                        downloads == null || downloads.isQueued(ep.id) -> Unit
                        downloads.isDownloaded(ep.id) -> add(MenuOption("Xoá bản tải") { vm.deleteDownload(ep.id) })
                        else -> add(MenuOption("Tải tập này") { vm.downloadMovie(ep) })
                    }
                },
            )
        }
    }
}
