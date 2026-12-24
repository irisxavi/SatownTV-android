package io.satown.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.tv.material3.Border
import io.satown.tv.ui.theme.NeonCyan
import io.satown.tv.ui.theme.NeonPurple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import io.satown.tv.data.ContentType
import io.satown.tv.ui.theme.AccentBlue
import io.satown.tv.ui.theme.AccentGradient
import io.satown.tv.ui.theme.AccentPurple
import io.satown.tv.ui.theme.GlassBorder
import io.satown.tv.ui.theme.GlassCard
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.TextPrimary

enum class NavDestination { MOVIES, SERIES, LIBRARY }

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TopNav(
    selectedContentType: ContentType,
    libraryOpen: Boolean = false,
    boxsetOpen: Boolean = false,
    onContentTypeSelected: (ContentType) -> Unit,
    onLibraryClick: () -> Unit = {},
    onBoxSetClick: () -> Unit = {},
    userName: String = "",
    onSearchClick: () -> Unit = {},
    onWatchlistClick: () -> Unit = {},
    onLogout: () -> Unit = {},
    modifier: Modifier = Modifier,
    firstItemFocus: FocusRequester? = null, // để hero bên dưới redirect D-pad "lên" vào đây
    onSubtitleSettings: () -> Unit = {},
    downFocus: FocusRequester? = null, // đích khi bấm D-pad "xuống" từ nav (về hero)
) {
    val accentGradient = Brush.linearGradient(listOf(AccentPurple, AccentBlue))
    val avatarNeonBorder = Brush.linearGradient(listOf(NeonCyan, NeonPurple))
    var profileOpen by remember { mutableStateOf(false) }
    // Mọi item trên nav bấm xuống đều về hero (hero tràn lên sau nav nên geometry không tự tìm được).
    // KHÔNG dùng `focusProperties { down = target }`: nó công bố đích ngay khi state là Ready,
    // trong khi node hero chỉ gắn vào sau đó vài trăm ms (đo được 372ms) — bấm D-pad nhanh rơi
    // trúng khe đó là Compose focusSearch ném IllegalStateException "FocusRequester is not
    // initialized" và app tự đóng. requestFocus() có bắt lỗi thì xấu nhất chỉ là phím không ăn.
    val downMod = downFocus?.let { target ->
        Modifier.onPreviewKeyEvent { event ->
            if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                runCatching { target.requestFocus() }.isSuccess
            } else false
        }
    } ?: Modifier

    val isHome = !libraryOpen && !boxsetOpen
    val navItems = listOf(
        Triple("Movies", isHome && selectedContentType == ContentType.MOVIES) { onContentTypeSelected(ContentType.MOVIES) },
        Triple("Series", isHome && selectedContentType == ContentType.SERIES) { onContentTypeSelected(ContentType.SERIES) },
        Triple("Thư viện", libraryOpen) { onLibraryClick() },
        Triple("Bộ sưu tập", boxsetOpen) { onBoxSetClick() },
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 48.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Brand
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.ExtraBold)) { append("SatownTV") }
                withStyle(SpanStyle(color = Muted, fontWeight = FontWeight.Normal)) { append(" × ") }
                withStyle(SpanStyle(brush = accentGradient, fontWeight = FontWeight.ExtraBold)) { append("Jellyfin") }
            },
            fontSize = 18.sp,
        )

        // Center nav pill — same style as mobile PillNav
        val pillShape = RoundedCornerShape(50.dp)
        val neonBorder = Brush.linearGradient(listOf(NeonCyan, NeonPurple))
        Row(
            modifier = Modifier
                .background(Color(0xFF111827), pillShape) // background theo shape, KHÔNG clip để glow pill tràn ra
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            navItems.forEachIndexed { index, (label, isSelected, onClick) ->
                // VIỀN GRADIENT = CON TRỎ FOCUS, chỉ một cái tại một thời điểm.
                // Tab đang chọn KHÔNG dùng viền gradient (trước đây dùng → 2 gradient cùng lúc,
                // không biết đâu là con trỏ): nó nhận diện bằng nền đặc + chữ đậm sáng.
                var pillFocused by remember { mutableStateOf(false) }
                Surface(
                    onClick = onClick,
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (isSelected) Color(0xFF1E2845) else Color.Transparent,
                        focusedContainerColor = Color(0xFF1E2845),
                    ),
                    shape = ClickableSurfaceDefaults.shape(pillShape),
                    border = ClickableSurfaceDefaults.border(
                        border = Border.None,
                        focusedBorder = Border(BorderStroke(1.5.dp, neonBorder), shape = pillShape),
                    ),
                    modifier = downMod
                        .then(if (pillFocused) Modifier.shadow(10.dp, pillShape, ambientColor = NeonPurple, spotColor = NeonCyan) else Modifier)
                        .onFocusChanged { pillFocused = it.isFocused }
                        .then(if (index == 0 && firstItemFocus != null) Modifier.focusRequester(firstItemFocus) else Modifier),
                ) {
                    Text(
                        text = label,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        // Con trỏ focus cũng phải sáng, không thì viền sáng mà chữ mờ hơn tab đang chọn
                        color = if (isSelected || pillFocused) TextPrimary else Muted,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 9.dp),
                    )
                }
            }

            // Search — liền trong pill, giống mobile
            Spacer(Modifier.width(4.dp))
            var searchFocused by remember { mutableStateOf(false) }
            Surface(
                onClick = onSearchClick,
                shape = ClickableSurfaceDefaults.shape(CircleShape),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                ),
                // Focus = viền gradient neon, giống pill nav
                border = ClickableSurfaceDefaults.border(
                    border = Border.None,
                    focusedBorder = Border(BorderStroke(1.5.dp, neonBorder), shape = CircleShape),
                ),
                modifier = downMod
                    .then(if (searchFocused) Modifier.shadow(10.dp, CircleShape, ambientColor = NeonPurple, spotColor = NeonCyan) else Modifier)
                    .onFocusChanged { searchFocused = it.isFocused }
                    .size(40.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(accentGradient),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("⌕", fontSize = 20.sp, color = Color.White)
                }
            }
            Spacer(Modifier.width(2.dp))
        }

        // Right: user avatar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Avatar + profile dropdown
            Box {
                var avatarFocused by remember { mutableStateOf(false) }
                Surface(
                    onClick = { profileOpen = !profileOpen },
                    shape = ClickableSurfaceDefaults.shape(CircleShape),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border.None,
                        focusedBorder = Border(BorderStroke(1.5.dp, avatarNeonBorder), shape = CircleShape),
                    ),
                    modifier = downMod
                        .then(if (avatarFocused) Modifier.shadow(10.dp, CircleShape, ambientColor = NeonPurple, spotColor = NeonCyan) else Modifier)
                        .onFocusChanged { avatarFocused = it.isFocused }
                        .size(40.dp),
                ) {
                    val initials = userName.trim().split(" ")
                        .take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
                        .ifBlank { "S" }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(AccentGradient),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = initials,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }

                if (profileOpen) {
                    Dialog(
                        onDismissRequest = { profileOpen = false },
                        properties = DialogProperties(usePlatformDefaultWidth = false),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopEnd,
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(top = 72.dp, end = 48.dp)
                                    .width(240.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF1A2040))
                                    .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                                    .padding(vertical = 8.dp),
                            ) {
                                Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                                    Text(userName.ifBlank { "User" }, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                    Text("Jellyfin account", fontSize = 12.sp, color = Muted)
                                }
                                Spacer(Modifier.fillMaxWidth().height(1.dp).background(GlassBorder))
                                ProfileMenuItem("🔖  Xem sau") { profileOpen = false; onWatchlistClick() }
                                Spacer(Modifier.fillMaxWidth().height(1.dp).background(GlassBorder))
                                ProfileMenuItem("💬  Cài đặt phụ đề") { profileOpen = false; onSubtitleSettings() }
                                Spacer(Modifier.fillMaxWidth().height(1.dp).background(GlassBorder))
                                ProfileMenuItem("Đăng xuất", color = AccentPurple) { profileOpen = false; onLogout() }
                                Spacer(Modifier.fillMaxWidth().height(1.dp).background(GlassBorder))
                                // Phiên bản + mã commit: để biết Beam đang chạy bản nào
                                Text(
                                    io.satown.tv.appVersionLabel(),
                                    fontSize = 11.sp,
                                    color = Muted,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ProfileMenuItem(label: String, color: Color = TextPrimary, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(0.dp)),
        colors = ClickableSurfaceDefaults.colors(containerColor = Color.Transparent, focusedContainerColor = GlassCard),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(label, fontSize = 14.sp, color = color, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
    }
}
