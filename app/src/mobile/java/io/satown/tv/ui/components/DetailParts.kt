package io.satown.tv.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import io.satown.tv.ui.theme.GlassBorder
import io.satown.tv.ui.theme.GlassFillStrong
import io.satown.tv.ui.theme.NeonCyan
import io.satown.tv.ui.theme.TextPrimary
import io.satown.tv.ui.theme.TextSecondary
import io.satown.tv.ui.timeLabel

// Các mảnh dùng chung của màn chi tiết phim lẻ (MovieDetailModal) và phim bộ (SeriesBrowserScreen).

/** Từ bề rộng này (Fold mở, máy tính bảng) ảnh nền hiện gần trọn khung ngang, thẻ to hơn. */
private val WIDE = 600.dp

/** Nền nút/nhãn đặt trên ảnh: trắng trong, đúng kiểu nút tròn của thiết kế mẫu. */
private val OnImageFill = Color.White.copy(alpha = 0.16f)

class DetailLayout(val wide: Boolean, val heroHeight: Dp) {
    val edge: Dp get() = if (wide) 24.dp else 16.dp
    val videoCard: Dp get() = if (wide) 290.dp else 260.dp
    val poster: Dp get() = if (wide) 140.dp else 112.dp
    val avatar: Dp get() = if (wide) 112.dp else 88.dp
}

/** Khung toàn màn hình: ảnh nền + [header] ở đầu, [sections] bên dưới, nút quay lại nổi phía trên. */
@Composable
fun DetailPage(
    item: Movie,
    onBack: () -> Unit,
    header: @Composable ColumnScope.(DetailLayout) -> Unit,
    sections: LazyListScope.(DetailLayout) -> Unit,
) {
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Bg)
            // Nuốt chạm: màn này vẽ đè lên trang chủ, Box chỉ có nền thì chạm lọt xuống dưới
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        val wide = maxWidth >= WIDE
        val layout = DetailLayout(
            wide = wide,
            heroHeight = if (wide) minOf(maxWidth * 0.62f, maxHeight * 0.62f).coerceAtLeast(320.dp)
            else minOf(maxWidth * 1.2f, maxHeight * 0.62f),
        )
        val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val state = rememberLazyListState()
        val scrolled by remember { derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 300 } }
        LazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = PaddingValues(bottom = bottom + 32.dp)) {
            item(key = "hero") { Hero(item, layout, header) }
            sections(layout)
        }
        // Cuộn xuống: nội dung tan dần sau thanh trạng thái và nút quay lại, không đè chữ lên nhau
        val veil by animateFloatAsState(if (scrolled) 1f else 0f, label = "veil")
        Box(
            Modifier.fillMaxWidth().graphicsLayer { alpha = veil }
                .background(Brush.verticalGradient(0f to Bg, 0.6f to Bg.copy(alpha = 0.92f), 1f to Color.Transparent))
                .statusBarsPadding().height(84.dp),
        )
        Box(
            Modifier
                .statusBarsPadding()
                .padding(start = layout.edge - 4.dp, top = 8.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.35f))
                .clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại", tint = Color.White) }
    }
}

@Composable
private fun Hero(item: Movie, layout: DetailLayout, header: @Composable ColumnScope.(DetailLayout) -> Unit) {
    Box(Modifier.fillMaxWidth().heightIn(min = layout.heroHeight), contentAlignment = Alignment.BottomStart) {
        Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(layout.heroHeight)) {
            AsyncImage(
                model = item.backdropUrl.ifBlank { item.posterUrl },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter, // giữ phần đầu ảnh, tránh crop "mất đầu"
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.35f),
                        0.2f to Color.Transparent,
                        0.4f to Color.Transparent,
                        0.72f to Bg.copy(alpha = 0.72f),
                        1f to Bg,
                    ),
                ),
            )
        }
        Column(
            Modifier
                .padding(start = layout.edge, end = layout.edge, top = layout.heroHeight * 0.44f)
                .widthIn(max = 520.dp),
        ) { header(layout) }
    }
}

/** Logo tên phim; server không có hoặc tải lỗi thì hiện chữ. */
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
            modifier = Modifier.height(84.dp).widthIn(max = 260.dp),
        )
    } else {
        Text(
            item.title,
            fontSize = 30.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Mô tả 2 dòng + nút THÊM (chỉ hiện khi chữ thật sự bị cắt). */
@Composable
fun ExpandableText(text: androidx.compose.ui.text.AnnotatedString) {
    var expanded by remember(text) { mutableStateOf(false) }
    var overflows by remember(text) { mutableStateOf(false) }
    Row(
        Modifier
            .animateContentSize()
            .clickable(enabled = overflows, interactionSource = null, indication = null) { expanded = !expanded },
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = TextSecondary,
            maxLines = if (expanded) Int.MAX_VALUE else 2,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow },
            modifier = Modifier.weight(1f, fill = false),
        )
        if (overflows && !expanded) {
            Text(
                "THÊM",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.clip(CircleShape).background(OnImageFill).padding(horizontal = 9.dp, vertical = 3.dp),
            )
        }
    }
}

/** "2023 · 49 phút · T18" + nhãn 4K / Dolby / CC. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MetaRow(parts: List<String>, info: MediaInfo?) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (parts.isNotEmpty()) {
            Text(parts.joinToString(" · "), fontSize = 14.sp, color = TextSecondary, modifier = Modifier.padding(end = 2.dp).align(Alignment.CenterVertically))
        }
        info?.badges?.forEach { Badge(it, filled = true, Modifier.align(Alignment.CenterVertically)) }
        info?.captionBadges?.forEach { Badge(it, filled = false, Modifier.align(Alignment.CenterVertically)) }
    }
}

@Composable
private fun Badge(text: String, filled: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(4.dp)
    Text(
        text,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Bold,
        color = TextPrimary,
        maxLines = 1,
        modifier = modifier
            .then(if (filled) Modifier.background(OnImageFill, shape) else Modifier.border(1.dp, TextSecondary, shape))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActionRow(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { content() }
}

/** Nút phát: viên thuốc trắng, có thanh tiến độ khi đang xem dở. Màn hẹp thì chiếm trọn hàng, nút tròn xuống dưới. */
@Composable
fun PlayPill(label: String, progress: Float?, layout: DetailLayout, onClick: () -> Unit, enabled: Boolean = true) {
    Row(
        Modifier
            .then(if (layout.wide) Modifier else Modifier.fillMaxWidth())
            .height(48.dp)
            .clip(CircleShape)
            .background(if (enabled) Color.White else Color.White.copy(alpha = 0.4f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(start = 16.dp, end = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        Icon(Icons.Default.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(26.dp))
        if (progress != null) ProgressLine(progress, Modifier.width(44.dp), 5.dp, Color.Black, Color.Black.copy(alpha = 0.18f))
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.Black, maxLines = 1)
    }
}

@Composable
private fun ProgressLine(progress: Float, modifier: Modifier, height: Dp, color: Color, track: Color) {
    Box(modifier.height(height).clip(CircleShape).background(track)) {
        Box(Modifier.fillMaxWidth(progress.coerceIn(0.04f, 1f)).height(height).clip(CircleShape).background(color))
    }
}

/** Nút tròn cạnh nút phát. [text] thay cho icon (vd "42%"). */
@Composable
fun RoundAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    active: Boolean = false,
    enabled: Boolean = true,
    text: String? = null,
) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(OnImageFill)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (text != null) Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = NeonCyan)
        else Icon(icon, null, tint = if (active) NeonCyan else Color.White, modifier = Modifier.size(22.dp))
    }
}

class MenuOption(val label: String, val selected: Boolean = false, val onClick: () -> Unit)

@Composable
private fun OptionMenu(expanded: Boolean, options: List<MenuOption>, onDismiss: () -> Unit) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, containerColor = GlassFillStrong) {
        options.forEach { o ->
            DropdownMenuItem(
                text = { Text(o.label, fontSize = 14.sp, color = if (o.selected) NeonCyan else Color.White) },
                trailingIcon = if (o.selected) ({ NeonCheck(size = 18.dp) }) else null,
                onClick = { onDismiss(); o.onClick() },
            )
        }
    }
}

/** Nút chọn dạng "Mùa 1 ⌄". */
@Composable
fun PillSelect(label: String, options: List<MenuOption>, modifier: Modifier = Modifier, large: Boolean = false) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(OnImageFill)
                .clickable(role = Role.DropdownList) { open = true }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                label,
                fontSize = if (large) 17.sp else 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = NeonCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 220.dp),
            )
            Icon(Icons.Default.KeyboardArrowDown, null, tint = NeonCyan, modifier = Modifier.size(if (large) 22.dp else 18.dp))
        }
        OptionMenu(open, options) { open = false }
    }
}

@Composable
fun SectionTitle(text: String, layout: DetailLayout) {
    Text(
        text,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        color = TextPrimary,
        modifier = Modifier.padding(start = layout.edge, end = layout.edge, top = 28.dp, bottom = 12.dp),
    )
}

/** Thẻ tập phim: ảnh ở trên tan dần vào nền mờ lấy từ chính ảnh đó. */
@Composable
fun EpisodeTile(episode: Movie, width: Dp, onClick: () -> Unit, menu: List<MenuOption>) {
    VideoTile(imageUrl = episode.backdropUrl, width = width, dimmed = episode.isPlayed, onClick = onClick) {
        episode.episodeNumber?.let {
            Text("TẬP $it", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
        }
        Text(
            episode.episodeName ?: episode.title,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            episode.description,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = TextSecondary,
            minLines = 3, // mọi thẻ trong hàng cao bằng nhau
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        TileFooter(
            label = if (episode.isPlayed) "Đã xem" else timeLabel(episode).orEmpty(),
            progress = episode.progress.takeIf { episode.inProgress },
            played = episode.isPlayed,
            menu = menu,
        )
    }
}

@Composable
private fun TileFooter(label: String, progress: Float?, played: Boolean = false, menu: List<MenuOption> = emptyList()) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (played) NeonCheck(size = 18.dp)
        else Icon(Icons.Default.PlayArrow, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
        if (progress != null) ProgressLine(progress, Modifier.width(36.dp), 4.dp, Color.White, Color.White.copy(alpha = 0.25f))
        Text(label, fontSize = 13.sp, color = TextSecondary, maxLines = 1, modifier = Modifier.weight(1f))
        if (menu.isNotEmpty()) {
            var open by remember { mutableStateOf(false) }
            Box {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).clickable(role = Role.Button) { open = true },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Default.MoreVert, "Tuỳ chọn", tint = Color.White, modifier = Modifier.size(20.dp)) }
                OptionMenu(open, menu) { open = false }
            }
        }
    }
}

@Composable
private fun VideoTile(
    imageUrl: String?,
    width: Dp,
    onClick: () -> Unit,
    dimmed: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val imageHeight = width * 9f / 16f
    Box(
        Modifier
            .width(width)
            .clip(RoundedCornerShape(16.dp))
            .background(CardDark)
            .clickable(onClick = onClick),
    ) {
        // Modifier.blur chỉ có tác dụng từ Android 12; máy cũ dùng nền CardDark
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AsyncImage(imageUrl, null, Modifier.matchParentSize().blur(28.dp), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Bg.copy(alpha = 0.6f)))
        }
        AsyncImage(
            model = imageUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = if (dimmed) 0.55f else 1f,
            modifier = Modifier
                .fillMaxWidth()
                .height(imageHeight)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(Brush.verticalGradient(0.55f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
                },
        )
        Column(
            Modifier.padding(start = 14.dp, end = 6.dp, top = imageHeight - 18.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            content = content,
        )
        Box(Modifier.matchParentSize().border(1.dp, GlassBorder, RoundedCornerShape(16.dp)))
    }
}

/** Trailer · Nội dung tặng thêm · Có liên quan · Diễn viên · Thông tin · Ngôn ngữ. Mục nào trống thì ẩn. */
fun LazyListScope.commonSections(
    layout: DetailLayout,
    item: Movie,
    extras: DetailExtras,
    info: MediaInfo?,
    onVideo: (ExtraVideo) -> Unit,
    onMovie: (Movie) -> Unit,
    onPerson: (CastMember) -> Unit,
) {
    videoSection("Trailer", extras.trailers, item, layout, onVideo)
    videoSection("Nội dung tặng thêm", extras.features, item, layout, onVideo)
    if (extras.similar.isNotEmpty()) item(key = "similar") {
        SectionTitle("Có liên quan", layout)
        DetailRow(layout) {
            items(extras.similar, key = { it.id }) {
                MovieCard(movie = it, onClick = { onMovie(it) }, modifier = Modifier.width(layout.poster))
            }
        }
    }
    // Chỉ người có >= 2 phim trong thư viện (xem castWithOtherFilms)
    if (extras.cast.isNotEmpty()) item(key = "cast") {
        SectionTitle("Diễn viên", layout)
        DetailRow(layout) {
            items(extras.cast, key = { it.id }) { CastChip(it, layout.avatar) { onPerson(it) } }
        }
    }
    item(key = "info") { InfoSection(layout, item, extras, info) }
}

private fun LazyListScope.videoSection(
    title: String,
    videos: List<ExtraVideo>,
    item: Movie,
    layout: DetailLayout,
    onVideo: (ExtraVideo) -> Unit,
) {
    if (videos.isEmpty()) return
    item(key = title) {
        SectionTitle(title, layout)
        DetailRow(layout) {
            items(videos) { v ->
                VideoTile(imageUrl = v.imageUrl ?: item.backdropUrl, width = layout.videoCard, onClick = { onVideo(v) }) {
                    Text(
                        v.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TileFooter(label = v.minutes?.let(::durationLabel) ?: if (v.url != null) "Mở bên ngoài" else "", progress = null)
                }
            }
        }
    }
}

@Composable
fun DetailRow(
    layout: DetailLayout,
    state: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    LazyRow(
        state = state,
        contentPadding = PaddingValues(horizontal = layout.edge),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun CastChip(member: CastMember, size: Dp, onClick: () -> Unit) {
    Column(
        Modifier.width(size + 8.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CastAvatar(member, size)
        Spacer(Modifier.height(8.dp))
        Text(member.name, fontSize = 13.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        member.role?.let { Text(it, fontSize = 12.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

/** Ảnh tròn; không có ảnh (đo: ~50% diễn viên) thì avatar chữ cái trên nền AccentGradient. */
@Composable
private fun CastAvatar(member: CastMember, size: Dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(AccentGradient),
        contentAlignment = Alignment.Center,
    ) {
        val initials = member.name.trim().split(" ").filter { it.isNotBlank() }
            .let { parts -> listOfNotNull(parts.firstOrNull(), parts.drop(1).lastOrNull()) }
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
        Text(initials, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
        if (member.imageUrl != null) {
            AsyncImage(member.imageUrl, member.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}

@Composable
private fun InfoSection(layout: DetailLayout, item: Movie, extras: DetailExtras, info: MediaInfo?) {
    val about = listOfNotNull(
        item.description.takeIf { it.isNotBlank() && item.type == "Series" }?.let { "Nội dung" to it },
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
    if (layout.wide) {
        Row {
            InfoBlock("Thông tin", about, layout, Modifier.weight(1f))
            InfoBlock("Ngôn ngữ và chất lượng", language, layout, Modifier.weight(1f))
        }
    } else {
        Column {
            InfoBlock("Thông tin", about, layout)
            InfoBlock("Ngôn ngữ và chất lượng", language, layout)
        }
    }
}

@Composable
private fun InfoBlock(title: String, rows: List<Pair<String, String>>, layout: DetailLayout, modifier: Modifier = Modifier) {
    Column(modifier) {
        if (rows.isEmpty()) return@Column
        SectionTitle(title, layout)
        rows.forEach { (label, value) ->
            Column(Modifier.padding(start = layout.edge, end = layout.edge, bottom = 12.dp)) {
                Text(label, fontSize = 13.sp, color = TextPrimary)
                Text(value, fontSize = 13.sp, lineHeight = 18.sp, color = TextSecondary)
            }
        }
    }
}

/** Trailer trên mạng mở bằng YouTube/trình duyệt. */
fun openExternal(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        .onFailure { Toast.makeText(context, "Không có ứng dụng nào mở được trailer này", Toast.LENGTH_SHORT).show() }
}
