package io.satown.tv.data

import android.content.Context

/**
 * Cài đặt phát (dùng chung TV + Mobile) — persist trong SharedPreferences.
 * Player đọc khi dựng → đổi setting áp dụng cho lần phát kế tiếp.
 */
class PlaybackPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("satown_playback", Context.MODE_PRIVATE)

    /**
     * Cách xử lý âm thanh Dolby/DTS:
     * - PASSTHROUGH (mặc định): TV/soundbar nhận được thì gửi thẳng qua HDMI, không thì app tự giải mã.
     *   Khi gửi thẳng, hệ thống không chỉnh được volume ("volume passthrough not support").
     * - APP: luôn giải mã bằng FFmpeg trong app → PCM. Vẫn direct-play nên sub khớp.
     * - AAC: server chuyển mã sang AAC. Dự phòng cho máy yếu; thành HLS nên sub có thể lệch.
     */
    var surroundMode: SurroundMode
        get() = surroundModeOf(prefs.getString("surround_mode", null), prefs.getBoolean("disable_passthrough", false))
        set(v) = prefs.edit().putString("surround_mode", v.name).apply()
}

enum class SurroundMode(val label: String) {
    PASSTHROUGH("Gửi thẳng HDMI"),
    APP("App tự giải mã"),
    AAC("Server chuyển AAC");

    fun next(): SurroundMode = entries[(ordinal + 1) % entries.size]
}

/** Bản cũ chỉ có cờ bật/tắt `disable_passthrough`: ai đã bật (vì phim Dolby câm) thì sang APP. */
fun surroundModeOf(saved: String?, legacyDisablePassthrough: Boolean): SurroundMode =
    SurroundMode.entries.firstOrNull { it.name == saved }
        ?: if (legacyDisablePassthrough) SurroundMode.APP else SurroundMode.PASSTHROUGH
