package io.satown.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import io.satown.tv.ui.components.MovieCard
import io.satown.tv.ui.theme.AccentBlue
import io.satown.tv.ui.theme.AccentPurple
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.TextPrimary

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun SearchOverlay(vm: HomeViewModel) {
    val query by vm.searchQuery.collectAsState()
    val results by vm.searchResults.collectAsState()

    val searchFocus = remember { FocusRequester() }
    val resultsFocus = remember { FocusRequester() }

    BackHandler { vm.closeSearch() }
    LaunchedEffect(Unit) { runCatching { searchFocus.requestFocus() } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xEE0D1124)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 80.dp, vertical = 60.dp),
        ) {
            Text("Tìm kiếm", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.height(24.dp))

            val accentGradient = Brush.linearGradient(listOf(AccentPurple, AccentBlue))

            // Search field — pressing Down moves focus to results
            BasicTextField(
                value = query,
                onValueChange = { vm.onSearchQueryChange(it) },
                singleLine = true,
                textStyle = TextStyle(color = TextPrimary, fontSize = 20.sp),
                cursorBrush = SolidColor(AccentPurple),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    if (results.isNotEmpty()) runCatching { resultsFocus.requestFocus() }
                }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(searchFocus)
                    .onPreviewKeyEvent { event ->
                        if (event.key == Key.DirectionDown && event.type == KeyEventType.KeyDown && results.isNotEmpty()) {
                            runCatching { resultsFocus.requestFocus() }
                            true
                        } else false
                    }
                    .background(Color(0xFF0D1527), RoundedCornerShape(12.dp))
                    .border(1.5.dp, accentGradient, RoundedCornerShape(12.dp))
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text("Tìm phim, series...", color = Muted, fontSize = 20.sp)
                    }
                    inner()
                },
            )

            Spacer(Modifier.height(32.dp))

            when {
                results.isNotEmpty() -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(bottom = 16.dp),
                    ) {
                        Text("${results.size} kết quả", fontSize = 14.sp, color = Muted)
                        Text("↓ D-pad xuống để chọn", fontSize = 12.sp, color = Muted.copy(alpha = 0.5f))
                    }
                    LazyRow(
                        contentPadding = PaddingValues(end = 48.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        // focusRestorer + focusRequester on the row so D-pad Down lands here
                        modifier = Modifier
                            .focusRequester(resultsFocus)
                            .focusRestorer()
                            .onPreviewKeyEvent { event ->
                                // D-pad Up from results → back to search field
                                if (event.key == Key.DirectionUp && event.type == KeyEventType.KeyDown) {
                                    runCatching { searchFocus.requestFocus() }
                                    true
                                } else false
                            },
                    ) {
                        items(results, key = { it.id }) { movie ->
                            MovieCard(movie = movie, onClick = { vm.play(movie) })
                        }
                    }
                }
                query.length >= 2 -> {
                    Text("Không tìm thấy kết quả", color = Muted, fontSize = 16.sp)
                }
                else -> {
                    Text("Nhập ít nhất 2 ký tự để tìm kiếm", color = Muted.copy(alpha = 0.6f), fontSize = 14.sp)
                }
            }
        }
    }
}
