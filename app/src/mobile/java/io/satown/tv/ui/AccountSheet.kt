package io.satown.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.satown.tv.data.SubtitleStylePrefs
import io.satown.tv.ui.components.MovieCard
import io.satown.tv.ui.theme.AccentBlue
import io.satown.tv.ui.theme.AccentPurple
import io.satown.tv.ui.theme.GlassCard
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.TextPrimary
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSheet(vm: HomeViewModel, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val session = vm.session
    val userName = session.userName.ifBlank { "Người dùng" }
    val serverUrl = session.serverUrl.removePrefix("https://").removePrefix("http://")

    val watchlist by vm.watchlist.collectAsState()
    val watchlistLoading by vm.watchlistLoading.collectAsState()
    val detailMovie by vm.detailMovie.collectAsState()
    val cacheLastUpdatedMs by vm.cacheLastUpdatedMs.collectAsState()
    val isRefreshing by vm.isRefreshing.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }

    // Load watchlist when sheet opens
    LaunchedEffect(Unit) { vm.loadWatchlist() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF111827),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(36.dp, 4.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2A3060)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            // Avatar + info
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Box(
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(GlassCard),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.AccountCircle, null, tint = AccentPurple, modifier = Modifier.size(40.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    Text(userName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("Jellyfin · $serverUrl", fontSize = 12.sp, color = Muted)
                }
            }

            Spacer(Modifier.height(4.dp))
            HorizontalDivider(color = Color(0xFF1E2A45))

            // Tabs: Tài khoản | Xem sau
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color(0xFF111827),
                contentColor = TextPrimary,
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Tài khoản", fontSize = 13.sp) },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Bookmark, null, modifier = Modifier.size(14.dp))
                            Text("Xem sau", fontSize = 13.sp)
                            if (watchlist.isNotEmpty()) {
                                Box(
                                    modifier = Modifier.size(18.dp).clip(CircleShape).background(AccentBlue),
                                    contentAlignment = Alignment.Center,
                                ) { Text("${watchlist.size}", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold) }
                            }
                        }
                    },
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Yêu cầu", fontSize = 13.sp) },
                )
                if (vm.downloadRepo != null) {
                    Tab(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        text = { Text("Tải về", fontSize = 13.sp) },
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    // Account tab
                    // CUỘN ĐƯỢC — trước đây là Column thường nên màn thấp hơn (đo trên Pixel Fold màn ngoài,
                    // 2092px so với 2316px của Samsung Fold) bị CẮT phần dưới cùng: mất dòng version, và màn
                    // thấp hơn nữa thì mất cả nút Đăng xuất mà không có cách nào kéo xuống. weight(fill = false)
                    // để nội dung ngắn vẫn ôm vừa, chỉ khi dài hơn khung mới cuộn.
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp)
                            .padding(top = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Server info row
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF1A2340)).padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Server", fontSize = 11.sp, color = Muted)
                                Text(serverUrl, fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                            }
                        }

                        // Cache status + refresh
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF1A2340)).padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Dữ liệu phim", fontSize = 11.sp, color = Muted)
                                val label = when {
                                    isRefreshing -> "Đang cập nhật…"
                                    cacheLastUpdatedMs == 0L -> "Chưa có cache"
                                    else -> {
                                        val fmt = SimpleDateFormat("HH:mm  dd/MM/yyyy", Locale.getDefault())
                                        "Cập nhật lúc ${fmt.format(Date(cacheLastUpdatedMs))}"
                                    }
                                }
                                Text(label, fontSize = 13.sp, color = if (isRefreshing) AccentBlue else TextPrimary, fontWeight = FontWeight.Medium)
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (isRefreshing) Color(0xFF1E2A45) else AccentBlue.copy(alpha = 0.15f))
                                    .then(
                                        if (!isRefreshing) Modifier.clickable { vm.refreshFromServer() }
                                        else Modifier
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Làm mới",
                                    tint = if (isRefreshing) Muted else AccentBlue,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        // ── Cài đặt phụ đề ──────────────────────────
                        val ctx = LocalContext.current
                        val subPrefs = remember { SubtitleStylePrefs(ctx) }
                        var subSize by remember { mutableStateOf(subPrefs.sizeScale) }
                        var subColor by remember { mutableStateOf(subPrefs.colorName) }
                        var subBg by remember { mutableStateOf(subPrefs.background) }
                        var subEdge by remember { mutableStateOf(subPrefs.edge) }
                        var subFont by remember { mutableStateOf(subPrefs.font) }
                        var subLang by remember { mutableStateOf(vm.session.preferredSubtitleLanguage) }
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF1A2340)).padding(vertical = 8.dp),
                        ) {
                            Text(
                                "Phụ đề (áp dụng cho lần phát kế tiếp)",
                                fontSize = 11.sp, color = Muted,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            )
                            SubtitleSettingRow("Ngôn ngữ mặc định", SubtitleStylePrefs.label(SubtitleStylePrefs.LANG_OPTIONS, subLang)) {
                                subLang = SubtitleStylePrefs.next(SubtitleStylePrefs.LANG_OPTIONS, subLang)
                                vm.session.preferredSubtitleLanguage = subLang
                            }
                            SubtitleSettingRow("Cỡ chữ", SubtitleStylePrefs.label(SubtitleStylePrefs.SIZE_OPTIONS, subSize)) {
                                subSize = SubtitleStylePrefs.next(SubtitleStylePrefs.SIZE_OPTIONS, subSize); subPrefs.sizeScale = subSize
                            }
                            SubtitleSettingRow("Màu chữ", SubtitleStylePrefs.label(SubtitleStylePrefs.COLOR_OPTIONS, subColor)) {
                                subColor = SubtitleStylePrefs.next(SubtitleStylePrefs.COLOR_OPTIONS, subColor); subPrefs.colorName = subColor
                            }
                            SubtitleSettingRow("Nền chữ", if (subBg) "Bật" else "Tắt") {
                                subBg = !subBg; subPrefs.background = subBg
                            }
                            SubtitleSettingRow("Viền / bóng", SubtitleStylePrefs.label(SubtitleStylePrefs.EDGE_OPTIONS, subEdge)) {
                                subEdge = SubtitleStylePrefs.next(SubtitleStylePrefs.EDGE_OPTIONS, subEdge); subPrefs.edge = subEdge
                            }
                            SubtitleSettingRow("Font", SubtitleStylePrefs.label(SubtitleStylePrefs.FONT_OPTIONS, subFont)) {
                                subFont = SubtitleStylePrefs.next(SubtitleStylePrefs.FONT_OPTIONS, subFont); subPrefs.font = subFont
                            }
                        }

                        Button(
                            onClick = {
                                scope.launch { sheetState.hide() }.invokeOnCompletion {
                                    onDismiss()
                                    vm.logout()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A1030)),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Filled.Logout, null, tint = Color(0xFFFF6B6B))
                                Text("Đăng xuất", fontSize = 15.sp, color = Color(0xFFFF6B6B), fontWeight = FontWeight.SemiBold)
                            }
                        }

                        // Phiên bản + mã commit: để biết máy này đang chạy bản nào
                        Text(
                            io.satown.tv.appVersionLabel(),
                            fontSize = 11.sp,
                            color = Muted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        )
                    }
                }
                1 -> {
                    // Watchlist tab
                    if (watchlistLoading) {
                        Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                            Text("Đang tải…", color = Muted, fontSize = 14.sp)
                        }
                    } else if (watchlist.isEmpty()) {
                        Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Bookmark, null, tint = Muted, modifier = Modifier.size(40.dp))
                                Text("Chưa có phim nào trong danh sách", color = Muted, fontSize = 13.sp)
                                Text("Nhấn 🔖 Xem sau khi xem chi tiết phim", color = Muted.copy(alpha = 0.6f), fontSize = 11.sp)
                            }
                        }
                    } else {
                        Column {
                            Text(
                                "${watchlist.size} phim",
                                fontSize = 11.sp, color = Muted,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 100.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(watchlist, key = { it.id }) { movie ->
                                    MovieCard(movie = movie, onClick = { vm.openDetail(movie) })
                                }
                            }
                        }
                    }
                }
                2 -> Box(Modifier.fillMaxWidth().height(560.dp)) { RequestScreen(vm = vm) }
                3 -> if (vm.downloadRepo != null) {
                    Box(Modifier.fillMaxWidth().height(560.dp)) { DownloadsScreen(vm = vm) }
                }
            }
        }
    }

    // Show detail modal on top of account sheet if user taps a watchlist item
    if (detailMovie != null) {
        MovieDetailModal(vm = vm)
    }
}

@Composable
private fun SubtitleSettingRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 13.sp, color = TextPrimary)
        Text(value, fontSize = 13.sp, color = AccentBlue, fontWeight = FontWeight.SemiBold)
    }
}
