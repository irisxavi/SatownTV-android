package io.satown.tv.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.satown.tv.BuildConfig
import io.satown.tv.data.AppUpdater
import io.satown.tv.data.UpdateInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed interface UpdateUi {
    data object None : UpdateUi
    data class Available(val info: UpdateInfo) : UpdateUi
    data class Downloading(val info: UpdateInfo, val progress: Float) : UpdateUi
    /** [needsPermission]: vừa mở trang "cài từ nguồn này" — user bật xong thì bấm lại. */
    data class Failed(val info: UpdateInfo, val message: String, val needsPermission: Boolean = false) : UpdateUi
}

/**
 * Tự kiểm bản mới MỖI LẦN mở app (khi ViewModel được tạo). Chỉ HỎI tự động; tải + cài luôn do user bấm
 * ("không auto-apply"). Bản debug bỏ qua: khác khoá ký với bản release nên cài đè sẽ luôn lỗi.
 */
class UpdateViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableStateFlow<UpdateUi>(UpdateUi.None)
    val state: StateFlow<UpdateUi> = _state

    init {
        if (!BuildConfig.DEBUG) viewModelScope.launch {
            AppUpdater.check()?.let { _state.value = UpdateUi.Available(it) }
        }
    }

    fun dismiss() { _state.value = UpdateUi.None }

    fun start() {
        val info = when (val s = _state.value) {
            is UpdateUi.Available -> s.info
            is UpdateUi.Failed -> s.info
            else -> return
        }
        val ctx = getApplication<Application>()
        _state.value = UpdateUi.Downloading(info, 0f)
        viewModelScope.launch {
            val apk = runCatching {
                AppUpdater.download(ctx, info) { p ->
                    // chỉ ghi khi vẫn đang tải (tránh đè trạng thái Failed/None đến muộn)
                    _state.value.let { if (it is UpdateUi.Downloading) _state.value = it.copy(progress = p) }
                }
            }.getOrElse {
                _state.value = UpdateUi.Failed(info, it.message ?: "Tải thất bại")
                return@launch
            }
            _state.value = when (AppUpdater.install(ctx, apk)) {
                AppUpdater.InstallResult.STARTED -> UpdateUi.None
                AppUpdater.InstallResult.NEEDS_PERMISSION ->
                    UpdateUi.Failed(info, "Hãy bật \"Cho phép từ nguồn này\" cho SatownTV rồi bấm Cập nhật lại.", true)
                AppUpdater.InstallResult.FAILED ->
                    UpdateUi.Failed(info, "Không mở được trình cài đặt.")
            }
        }
    }
}
