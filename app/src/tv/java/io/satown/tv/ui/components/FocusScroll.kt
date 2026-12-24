package io.satown.tv.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.launch

/**
 * Khi phần tử con nhận focus, cuộn cho TOÀN BỘ phần tử này (không chỉ con đang focus) hiện đủ.
 *
 * Vì sao cần: thẻ phim TV = `Surface` poster (nhận focus) + `Text` tên phim nằm NGOÀI Surface.
 * Lazy list trên TV chỉ cuộn vừa đủ để hiện node đang focus, tức là dừng khi đáy POSTER chạm đáy
 * màn hình — tên phim bên dưới và contentPadding đáy không bao giờ được cuộn tới. Đo trên Beam:
 * lưới đúng khít màn hình (top=231, bottom=1080) mà hàng cuối vẫn mất tên; thêm contentPadding
 * không giúp gì vì focus-scroll không bao giờ cuộn tới đó. Mobile không dính vì cuộn bằng tay.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.bringIntoViewOnChildFocus(): Modifier {
    val requester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    return this
        .bringIntoViewRequester(requester)
        .onFocusChanged { if (it.hasFocus) scope.launch { requester.bringIntoView() } }
}
