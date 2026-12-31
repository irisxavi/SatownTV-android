package io.satown.tv.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import io.satown.tv.data.CastMember
import io.satown.tv.data.DetailExtras
import io.satown.tv.data.ExtraVideo
import io.satown.tv.data.MediaInfo
import io.satown.tv.data.Movie
import io.satown.tv.ui.durationLabel
import io.satown.tv.ui.inProgress
import io.satown.tv.ui.theme.AccentGradient
import io.satown.tv.ui.theme.Bg
import io.satown.tv.ui.theme.CardDark
import io.satown.tv.ui.theme.NeonCheck
import io.satown.tv.ui.theme.NeonCyan
import io.satown.tv.ui.theme.NeonPurple
import io.satown.tv.ui.theme.TextPrimary
import io.satown.tv.ui.theme.TextSecondary
import io.satown.tv.ui.timeLabel

// Các mảnh dùng chung của màn chi tiết phim lẻ (MovieDetailModal) và phim bộ (SeriesBrowserScreen).

private val EDGE = 48.dp
private val VIDEO_CARD = 230.dp
private val FocusBrush = Brush.linearGradient(listOf(NeonCyan, NeonPurple))
private val OnImageFill = Color.White.copy(alpha = 0.16f)

private val ARROWS = setOf(FocusDirection.Up, FocusDirection.Down, FocusDirection.Left, FocusDirection.Right)

/**
 * Khung toàn màn hình: ảnh nền đứng yên phía sau, [header] rồi tới [sections] cuộn phía trên.
 * Giữ focus ở trong: trang chủ vẫn nằm dưới lớp phủ này, không chặn thì D-pad đi lạc xuống đó.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DetailPage(
    item: Movie,
    headerFraction: Float,
    header: @Composable ColumnScope.() -> Unit,
    sections: LazyListScope.() -> Unit,
) {
    val state = rememberLazyListState()
    val scrolled by remember { derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 200 } }
    val veil by animateFloatAsState(if (scrolled) 0.82f else 0f, label = "veil")
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Bg)
            .focusProperties { exit = { if (it in ARROWS) FocusRequester.Cancel else FocusRequester.Default } }
            .focusGroup(),
    ) {
        AsyncImage(
            model = item.backdropUrl.ifBlank { item.posterUrl },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(0f to Bg.copy(alpha = 0.88f), 0.45f to Bg.copy(alpha = 0.4f), 0.75f to Color.Transparent))
                .background(Brush.verticalGradient(0.35f to Color.Transparent, 0.75f to Bg.copy(alpha = 0.85f), 1f to Bg))
                .drawBehind { drawRect(Bg, alpha = veil) },
        )
        val headerHeight = maxHeight * headerFraction
        LazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = PaddingValues(bottom = 40.dp)) {
            item(key = "header") {
                Column(
                    Modifier
                        .bringIntoViewOnChildFocus() // về nút phát là cuộn hẳn lên đầu, không kẹt nửa chừng
                        .heightIn(min = headerHeight)
                        .padding(start = EDGE, end = EDGE, top = 36.dp)
                        .widthIn(max = 560.dp),
                    verticalArrangement = Arrangement.Bottom,
                    content = header,
                )
            }
            sections()
        }
    }
}

/** Logo tên phim; server không có hoặc tải lỗi thì hiện chữ. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TitleLogo(item: Movie) {
    var failed by remember(item.logoUrl) { mutableStateOf(false) }
    if (item.logoUrl != null && !failed) {
        AsyncImage(
            model = item.logoUrl,
            contentDescription = item.title,
            contentScale = ContentScale.Fit,
            alignment = Alignment.BottomStart,
            onError = { failed = true },
            modifier = Modifier.height(88.dp).widthIn(max = 320.dp),
        )
    } else {
        Text(
            item.title,
            fontSize = 34.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HeaderLine(text: String) = Text(text, fontSize = 14.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)

/** Mô tả rút gọn; bản đầy đủ nằm ở mục Thông tin bên dưới. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HeaderBody(text: AnnotatedString) =
    Text(text, fontSize = 14.sp, lineHeight = 20.sp, color = TextSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun MetaRow(parts: List<String>, info: MediaInfo?) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (parts.isNotEmpty()) {
            Text(parts.joinToString(" · "), fontSize = 14.sp, color = TextSecondary, maxLines = 1, modifier = Modifier.padding(end = 4.dp))
        }
        info?.badges?.forEach { Badge(it, filled = true) }
        info?.captionBadges?.forEach { Badge(it, filled = false) }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun Badge(text: String, filled: Boolean) {
    val shape = RoundedCornerShape(4.dp)
    Text(
        text,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = TextPrimary,
        maxLines = 1,
        modifier = Modifier
            .then(if (filled) Modifier.background(OnImageFill, shape) else Modifier.border(1.dp, TextSecondary, shape))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/** Nút phát: viên thuốc trắng, có thanh tiến độ khi đang xem dở. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun PlayPill(label: String, progress: Float?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(CircleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.75f), contentColor = Color.Black,
            focusedContainerColor = Color.White, focusedContentColor = Color.Black,
            pressedContainerColor = Color.White, pressedContentColor = Color.Black,
        ),
        border = focusBorder(CircleShape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
        modifier = modifier,
    ) {
        Row(
            Modifier.height(44.dp).padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("▶", fontSize = 14.sp, color = Color.Black)
            if (progress != null) ProgressLine(progress, Modifier.width(48.dp), 5.dp, Color.Black, Color.Black.copy(alpha = 0.2f))
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.Black, maxLines = 1)
        }
    }
}

/** Viên thuốc kính: hành động phụ và nút chọn mùa. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun GlassPill(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, active: Boolean = false) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(CircleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = OnImageFill, focusedContainerColor = Color.White.copy(alpha = 0.3f),
            pressedContainerColor = Color.White.copy(alpha = 0.3f),
        ),
        border = focusBorder(CircleShape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
        modifier = modifier,
    ) {
        Box(Modifier.height(44.dp).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (active) NeonCyan else TextPrimary, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun focusBorder(shape: Shape) = ClickableSurfaceDefaults.border(
    border = Border.None,
    focusedBorder = Border(BorderStroke(2.5.dp, FocusBrush), shape = shape),
)

@Composable
private fun ProgressLine(progress: Float, modifier: Modifier, height: Dp, color: Color, track: Color) {
    Box(modifier.height(height).clip(CircleShape).background(track)) {
        Box(Modifier.fillMaxWidth(progress.coerceIn(0.04f, 1f)).height(height).clip(CircleShape).background(color))
    }
}

/** Tiêu đề + hàng thẻ. Focus vào thẻ nào cũng cuộn cho cả mục (gồm tiêu đề) hiện đủ. */
@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun RowSection(
    title: String?,
    state: LazyListState = rememberLazyListState(),
    fallbackFocus: FocusRequester? = null,
    fallbackKey: Any? = null,
    content: LazyListScope.() -> Unit,
) {
    Column(Modifier.bringIntoViewOnChildFocus().padding(top = 20.dp)) {
        if (title != null) {
            Text(
                title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary,
                modifier = Modifier.padding(start = EDGE, bottom = 10.dp),
            )
        }
        LazyRow(
            state = state,
            // Lề dọc: viền focus của thẻ không bị LazyRow cắt
            contentPadding = PaddingValues(horizontal = EDGE, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            // Chỉ trỏ tới thẻ dự phòng khi nó ĐANG được dựng: lazy row bỏ thẻ ngoài màn hình, requestFocus
            // vào requester chưa gắn là IllegalStateException → sập app
            modifier = Modifier.focusRestorer {
                fallbackFocus?.takeIf { state.layoutInfo.visibleItemsInfo.any { it.key == fallbackKey } } ?: FocusRequester.Default
            },
            content = content,
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun EpisodeTile(episode: Movie, onClick: () -> Unit, modifier: Modifier = Modifier) {
    VideoTile(episode.backdropUrl, onClick, modifier, dimmed = episode.isPlayed) {
        episode.episodeNumber?.let {
            Text("TẬP $it", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
        }
        Text(
            episode.episodeName ?: episode.title,
            fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Text(
            episode.description,
            fontSize = 11.sp, lineHeight = 15.sp, color = TextSecondary,
            minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        TileFooter(
            label = if (episode.isPlayed) "Đã xem" else timeLabel(episode).orEmpty(),
            progress = episode.progress.takeIf { episode.inProgress },
            played = episode.isPlayed,
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TileFooter(label: String, progress: Float?, played: Boolean = false) {
    Row(
        Modifier.padding(top = 4.dp).height(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (played) NeonCheck(fontSize = 13.sp) else Text("▶", fontSize = 9.sp, color = TextSecondary)
        if (progress != null) ProgressLine(progress, Modifier.width(32.dp), 4.dp, Color.White, Color.White.copy(alpha = 0.25f))
        Text(label, fontSize = 11.sp, color = TextSecondary, maxLines = 1)
    }
}

/** CẢ thẻ (ảnh + chữ) là một Surface nhận focus nên lazy list cuộn đủ cả phần chữ. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun VideoTile(
    imageUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    val imageHeight = VIDEO_CARD * 9f / 16f
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = CardDark, focusedContainerColor = CardDark, pressedContainerColor = CardDark,
        ),
        border = focusBorder(shape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
        modifier = modifier.width(VIDEO_CARD),
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = if (dimmed) 0.5f else 1f,
            modifier = Modifier.fillMaxWidth().height(imageHeight),
        )
        // Tan dần vào nền thẻ. Không làm mờ ảnh như bản mobile: Android 10/11 trên box và Beam không hỗ trợ
        Box(
            Modifier.fillMaxWidth().height(imageHeight)
                .background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to CardDark)),
        )
        Column(
            Modifier.padding(start = 12.dp, end = 12.dp, top = imageHeight - 14.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            content = content,
        )
    }
}

/** Trailer · Nội dung tặng thêm · Có liên quan · Diễn viên · Thông tin · Ngôn ngữ. Mục nào trống thì ẩn. */
fun LazyListScope.commonSections(
    item: Movie,
    extras: DetailExtras,
    info: MediaInfo?,
    onVideo: (ExtraVideo) -> Unit,
    onMovie: (Movie) -> Unit,
    onPerson: (CastMember) -> Unit,
) {
    videoSection("Trailer", extras.trailers, item, onVideo)
    videoSection("Nội dung tặng thêm", extras.features, item, onVideo)
    if (extras.similar.isNotEmpty()) item(key = "similar") {
        RowSection("Có liên quan") {
            items(extras.similar, key = { it.id }) {
                MovieCard(movie = it, onClick = { onMovie(it) }, modifier = Modifier.width(120.dp))
            }
        }
    }
    // Chỉ người có >= 2 phim trong thư viện (xem castWithOtherFilms)
    if (extras.cast.isNotEmpty()) item(key = "cast") {
        RowSection("Diễn viên") {
            items(extras.cast, key = { it.id }) { CastChip(it) { onPerson(it) } }
        }
    }
    item(key = "info") { InfoSection(item, extras, info) }
}

@OptIn(ExperimentalTvMaterial3Api::class)
private fun LazyListScope.videoSection(title: String, videos: List<ExtraVideo>, item: Movie, onVideo: (ExtraVideo) -> Unit) {
    if (videos.isEmpty()) return
    item(key = title) {
        RowSection(title) {
            items(videos) { v ->
                VideoTile(v.imageUrl ?: item.backdropUrl, onClick = { onVideo(v) }) {
                    Text(
                        v.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    TileFooter(label = v.minutes?.let(::durationLabel) ?: if (v.url != null) "Mở bên ngoài" else "", progress = null)
                }
            }
        }
    }
}

/**
 * Chip diễn viên. CẢ chip (ảnh + tên + vai) là MỘT Surface nhận focus — nếu để tên nằm ngoài
 * Surface như thẻ phim thì lazy list TV chỉ cuộn tới đáy ảnh, tên bị cắt (xem CLAUDE.md, mục lưới TV).
 * Viền gradient chỉ cho focus (commit 7f4e012).
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CastChip(member: CastMember, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(containerColor = Color.Transparent, focusedContainerColor = CardDark),
        border = focusBorder(shape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
        modifier = Modifier.width(112.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CastAvatar(member, 80.dp)
            Spacer(Modifier.height(8.dp))
            Text(member.name, fontSize = 13.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            member.role?.let { Text(it, fontSize = 11.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

/** Ảnh tròn; không có ảnh (đo: ~50% diễn viên) thì avatar chữ cái trên nền AccentGradient. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CastAvatar(member: CastMember, size: Dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(AccentGradient),
        contentAlignment = Alignment.Center,
    ) {
        val initials = member.name.trim().split(" ").filter { it.isNotBlank() }
            .let { parts -> listOfNotNull(parts.firstOrNull(), parts.drop(1).lastOrNull()) }
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
        Text(initials, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
        if (member.imageUrl != null) {
            AsyncImage(member.imageUrl, member.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}

@Composable
private fun InfoSection(item: Movie, extras: DetailExtras, info: MediaInfo?) {
    val about = listOfNotNull(
        item.description.takeIf { it.isNotBlank() }?.let { "Nội dung" to it },
        item.genres.takeIf { it.isNotEmpty() }?.let { "Thể loại" to it.joinToString(", ") },
        item.year?.let { "Năm phát hành" to "$it" },
        item.rating?.let { "Được xếp hạng" to it },
        item.communityRating?.let { "Điểm đánh giá" to "%.1f / 10".format(it) },
        extras.countries.takeIf { it.isNotEmpty() }?.let { "Nơi sản xuất" to it.joinToString(", ") },
        extras.studios.takeIf { it.isNotEmpty() }?.let { "Hãng phim" to it.joinToString(", ") },
    )
    val language = listOfNotNull(
        info?.audioTracks?.takeIf { it.isNotEmpty() }?.let { "Âm thanh" to it.joinToString(", ") },
        info?.subtitles?.takeIf { it.isNotEmpty() }?.let { "Phụ đề" to it.joinToString(", ") },
        info?.video?.let { "Hình ảnh" to it },
    )
    Row(
        Modifier.fillMaxWidth().padding(start = EDGE - 14.dp, end = EDGE - 14.dp, top = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        InfoBlock("Thông tin", about)
        InfoBlock("Ngôn ngữ và chất lượng", language)
    }
}

/** Nhận focus dù không bấm được gì: trên TV không focus tới thì không cuộn tới đọc được. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun RowScope.InfoBlock(title: String, rows: List<Pair<String, String>>) {
    if (rows.isEmpty()) return
    val shape = RoundedCornerShape(14.dp)
    Surface(
        onClick = {},
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent, focusedContainerColor = OnImageFill, pressedContainerColor = OnImageFill,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f, pressedScale = 1.0f),
        modifier = Modifier.weight(1f),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            rows.forEach { (label, value) ->
                Column {
                    Text(label, fontSize = 12.sp, color = TextPrimary)
                    Text(value, fontSize = 12.sp, lineHeight = 17.sp, color = TextSecondary)
                }
            }
        }
    }
}

/** Trailer trên mạng mở bằng YouTube/trình duyệt. */
fun openExternal(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        .onFailure { Toast.makeText(context, "Không có ứng dụng nào mở được trailer này", Toast.LENGTH_SHORT).show() }
}
