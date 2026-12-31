package io.satown.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import io.satown.tv.data.DetailExtras
import io.satown.tv.data.Movie
import io.satown.tv.ui.components.DetailPage
import io.satown.tv.ui.components.GlassPill
import io.satown.tv.ui.components.HeaderBody
import io.satown.tv.ui.components.HeaderLine
import io.satown.tv.ui.components.MetaRow
import io.satown.tv.ui.components.PlayPill
import io.satown.tv.ui.components.TitleLogo
import io.satown.tv.ui.components.commonSections
import io.satown.tv.ui.components.openExternal

/** Chi tiết phim lẻ, toàn màn hình. CHỈ HomeScreen render màn này. Phim bộ: [SeriesBrowserScreen]. */
@Composable
fun MovieDetailModal(vm: HomeViewModel) {
    val movie = vm.detailMovie.collectAsState().value ?: return
    key(movie.id) { MovieDetail(vm, movie) } // đổi phim → cuộn về đầu, focus lại nút phát
}

@Composable
private fun MovieDetail(vm: HomeViewModel, movie: Movie) {
    val extras = vm.detailExtras.collectAsState().value[movie.id] ?: DetailExtras()
    val watchlist by vm.watchlist.collectAsState()
    val inWatchlist = movie.isFavorite || watchlist.any { it.id == movie.id }
    val playFocus = remember { FocusRequester() }
    val context = LocalContext.current

    BackHandler { vm.closeDetail() }
    LaunchedEffect(Unit) { runCatching { playFocus.requestFocus() } }

    DetailPage(
        item = movie,
        headerFraction = 0.86f,
        header = {
            TitleLogo(movie)
            Spacer(Modifier.height(12.dp))
            if (movie.genres.isNotEmpty()) {
                HeaderLine(movie.genres.take(3).joinToString(" · "))
                Spacer(Modifier.height(8.dp))
            }
            if (movie.description.isNotBlank()) {
                HeaderBody(AnnotatedString(movie.description))
                Spacer(Modifier.height(8.dp))
            }
            MetaRow(
                listOfNotNull(movie.year?.toString(), movie.runtimeMinutes?.let(::durationLabel), movie.rating),
                extras.mediaInfo,
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PlayPill(
                    playLabel(movie, isEpisode = false), movie.progress.takeIf { movie.inProgress },
                    onClick = { vm.play(movie) }, modifier = Modifier.focusRequester(playFocus),
                )
                if (movie.inProgress) GlassPill("Từ đầu", onClick = { vm.play(movie, fromStart = true) })
                WatchPills(vm, movie, inWatchlist)
            }
        },
        sections = {
            commonSections(
                movie, extras, extras.mediaInfo,
                onVideo = { v -> v.item?.let { vm.play(it, keepDetail = true) } ?: v.url?.let { openExternal(context, it) } },
                onMovie = { vm.openDetail(it) },
                onPerson = { vm.openPerson(it) },
            )
        },
    )
}

@Composable
fun WatchPills(vm: HomeViewModel, item: Movie, inWatchlist: Boolean) {
    GlassPill(if (inWatchlist) "✓ Xem sau" else "+ Xem sau", onClick = { vm.toggleWatchlist(item) }, active = inWatchlist)
    GlassPill(if (item.isPlayed) "✓ Đã xem" else "Đánh dấu đã xem", onClick = { vm.togglePlayed(item) }, active = item.isPlayed)
}
