package io.satown.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.satown.tv.data.DetailExtras
import io.satown.tv.data.jellyfin.MediaStream
import io.satown.tv.ui.components.ActionRow
import io.satown.tv.ui.components.DetailPage
import io.satown.tv.ui.components.ExpandableText
import io.satown.tv.ui.components.MenuOption
import io.satown.tv.ui.components.MetaRow
import io.satown.tv.ui.components.PillSelect
import io.satown.tv.ui.components.PlayPill
import io.satown.tv.ui.components.RoundAction
import io.satown.tv.ui.components.TitleLogo
import io.satown.tv.ui.components.commonSections
import io.satown.tv.ui.components.openExternal
import io.satown.tv.ui.theme.TextSecondary

/** Chi tiết phim lẻ, toàn màn hình. CHỈ HomeScreen render màn này. Phim bộ: [SeriesBrowserScreen]. */
@Composable
fun MovieDetailModal(vm: HomeViewModel) {
    val movie = vm.detailMovie.collectAsState().value ?: return
    // Đổi phim (bấm "Có liên quan") → dựng lại từ đầu: cuộn về đỉnh, bỏ track đã chọn của phim trước
    key(movie.id) { MovieDetail(vm, movie) }
}

@Composable
private fun MovieDetail(vm: HomeViewModel, movie: io.satown.tv.data.Movie) {
    val extras = vm.detailExtras.collectAsState().value[movie.id] ?: DetailExtras()
    val watchlist by vm.watchlist.collectAsState()
    val inWatchlist = movie.isFavorite || watchlist.any { it.id == movie.id }
    var audio by remember { mutableStateOf<MediaStream?>(null) }
    var sub by remember { mutableStateOf<MediaStream?>(null) }
    val context = LocalContext.current

    fun play(fromStart: Boolean = false) =
        vm.play(movie, preSelectedAudioIndex = audio?.index, preSelectedSubIndex = sub?.index, fromStart = fromStart)

    BackHandler { vm.closeDetail() }

    DetailPage(
        item = movie,
        onBack = { vm.closeDetail() },
        header = { layout ->
            TitleLogo(movie)
            Spacer(Modifier.height(10.dp))
            if (movie.genres.isNotEmpty()) {
                Text(movie.genres.take(3).joinToString(" · "), fontSize = 14.sp, color = TextSecondary)
                Spacer(Modifier.height(8.dp))
            }
            if (movie.description.isNotBlank()) {
                ExpandableText(AnnotatedString(movie.description))
                Spacer(Modifier.height(8.dp))
            }
            MetaRow(
                listOfNotNull(movie.year?.toString(), movie.runtimeMinutes?.let(::durationLabel), movie.rating),
                extras.mediaInfo,
            )
            Spacer(Modifier.height(16.dp))
            ActionRow {
                PlayPill(playLabel(movie, isEpisode = false), movie.progress.takeIf { movie.inProgress }, layout, onClick = { play() })
                if (movie.inProgress) RoundAction(Icons.Default.Replay, "Xem từ đầu", onClick = { play(fromStart = true) })
                RoundAction(
                    if (inWatchlist) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    if (inWatchlist) "Bỏ khỏi Xem sau" else "Thêm vào Xem sau",
                    onClick = { vm.toggleWatchlist(movie) },
                    active = inWatchlist,
                )
                RoundAction(
                    Icons.Default.Check,
                    if (movie.isPlayed) "Đánh dấu chưa xem" else "Đánh dấu đã xem",
                    onClick = { vm.togglePlayed(movie) },
                    active = movie.isPlayed,
                )
                DownloadAction(vm, movie) {
                    vm.downloadMovie(movie, audioLanguage = audio?.language, subStreamIndex = sub?.index)
                }
            }
            if (extras.audioTracks.isNotEmpty() || extras.subtitleTracks.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                ActionRow {
                    if (extras.audioTracks.isNotEmpty()) {
                        PillSelect(
                            "Tiếng: ${audio?.trackLabel() ?: "Mặc định"}",
                            listOf(MenuOption("Mặc định", audio == null) { audio = null }) +
                                extras.audioTracks.map { t -> MenuOption(t.trackLabel(), audio?.index == t.index) { audio = t } },
                        )
                    }
                    if (extras.subtitleTracks.isNotEmpty()) {
                        val off = MediaStream(index = -1, type = "Subtitle", displayTitle = "Tắt")
                        PillSelect(
                            "Phụ đề: ${sub?.trackLabel() ?: "Mặc định"}",
                            listOf(MenuOption("Mặc định", sub == null) { sub = null }) +
                                (listOf(off) + extras.subtitleTracks).map { t ->
                                    MenuOption(t.trackLabel(), sub?.index == t.index) { sub = t }
                                },
                        )
                    }
                }
            }
        },
        sections = { layout ->
            commonSections(
                layout, movie, extras, extras.mediaInfo,
                onVideo = { v -> v.item?.let { vm.play(it, keepDetail = true) } ?: v.url?.let { openExternal(context, it) } },
                onMovie = { vm.openDetail(it) },
                onPerson = { vm.openPerson(it) },
            )
        },
    )
}

private fun MediaStream.trackLabel() = displayTitle ?: language?.uppercase() ?: "Track $index"

@Composable
private fun DownloadAction(vm: HomeViewModel, movie: io.satown.tv.data.Movie, onDownload: () -> Unit) {
    val repo = vm.downloadRepo ?: return
    repo.downloads.collectAsState().value // đọc để nút đổi trạng thái khi hàng đợi thay đổi
    val progress by repo.progress.collectAsState()
    val downloaded = repo.isDownloaded(movie.id)
    val queued = repo.isQueued(movie.id)
    RoundAction(
        if (downloaded) Icons.Default.Delete else Icons.Default.Download,
        if (downloaded) "Xoá bản tải" else if (queued) "Đang tải" else "Tải về",
        onClick = { if (downloaded) vm.deleteDownload(movie.id) else onDownload() },
        active = downloaded,
        enabled = !queued,
        text = if (queued) progress[movie.id]?.percent?.takeIf { it >= 0 }?.let { "$it%" } ?: "…" else null,
    )
}
