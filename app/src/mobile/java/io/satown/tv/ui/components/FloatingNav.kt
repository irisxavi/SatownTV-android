package io.satown.tv.ui.components

import android.content.res.Configuration
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeChild
import io.satown.tv.ui.theme.Bg
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.NeonCyan
import io.satown.tv.ui.theme.TextPrimary

private class NavTab(val name: String, val on: ImageVector, val off: ImageVector)

// Thứ tự khớp `when (selectedTab)` 0–3 trong HomeScreen.
private val TABS = listOf(
    NavTab("Phim lẻ", Icons.Filled.Movie, Icons.Outlined.Movie),
    NavTab("Phim bộ", Icons.Filled.Tv, Icons.Outlined.Tv),
    NavTab("Thư viện", Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary),
    NavTab("Sưu tập", Icons.Filled.CollectionsBookmark, Icons.Outlined.CollectionsBookmark),
)

private class NavSize(val bar: Dp, val item: Dp, val icon: Dp, val bottom: Dp, val top: Dp)

@Composable
private fun navSize(): NavSize =
    if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) NavSize(48.dp, 40.dp, 22.dp, 6.dp, 2.dp)
    else NavSize(64.dp, 48.dp, 26.dp, 12.dp, 4.dp)

/** Khoảng trống nội dung cuộn phải chừa ở đáy để phần cuối không nằm dưới thanh. */
@Composable
fun navSpace(): Dp {
    val n = navSize()
    return n.bar + n.bottom + n.top + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
}

/**
 * Thanh điều hướng nổi kiểu kính mờ: nội dung chạy phía dưới và bị làm mờ qua thanh (Haze).
 * KHÔNG dùng `neonGlow`/shadow ở đây — kính này CỐ Ý trong mờ, khác nền đục của các ô còn lại.
 * Nút Tìm kiếm là hành động, không phải tab: không có trạng thái chọn.
 */
@Composable
fun FloatingNav(
    selectedTab: Int,
    onTab: (Int) -> Unit,
    onSearch: () -> Unit,
    haze: HazeState,
    modifier: Modifier = Modifier,
) {
    val n = navSize()
    val wide = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    Box(
        modifier.fillMaxWidth().navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, bottom = n.bottom, top = n.top),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.then(if (wide) Modifier.widthIn(max = 420.dp) else Modifier)
                .fillMaxWidth().height(n.bar)
                .clip(CircleShape)
                .hazeChild(haze, CircleShape, HazeStyle(tint = Bg.copy(alpha = 0.6f), blurRadius = 24.dp, noiseFactor = 0.06f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                .padding(horizontal = 12.dp).selectableGroup(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TABS.forEachIndexed { i, t ->
                val on = selectedTab == i
                // Spring mềm: ô oval giãn/co từ từ, màu nền + màu icon chuyển dần thay vì nhảy cóc
                val w by animateDpAsState(
                    if (on) n.item * 3 / 2 else n.item,
                    spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow), label = "tabWidth",
                )
                val bg by animateColorAsState(
                    if (on) Color.White.copy(alpha = 0.12f) else Color.Transparent,
                    tween(320), label = "tabBg",
                )
                val tint by animateColorAsState(if (on) NeonCyan else Muted, tween(320), label = "tabTint")
                Box(
                    Modifier.size(width = w, height = n.item).clip(CircleShape)
                        .background(bg)
                        .selectable(on, role = Role.Tab) { onTab(i) }
                        .semantics { contentDescription = t.name },
                    contentAlignment = Alignment.Center,
                ) {
                    Crossfade(on, animationSpec = tween(220), label = "tabIcon") { sel ->
                        Icon(if (sel) t.on else t.off, null, Modifier.size(n.icon), tint = tint)
                    }
                }
            }
            Box(
                Modifier.size(n.item).clip(CircleShape).clickable(onClick = onSearch)
                    .semantics { contentDescription = "Tìm kiếm" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Search, null, Modifier.size(n.icon), tint = TextPrimary)
            }
        }
    }
}
