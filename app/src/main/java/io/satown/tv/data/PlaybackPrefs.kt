package io.satown.tv.data

import android.content.Context

/**
 * Cài đặt phát (dùng chung TV + Mobile) — persist trong SharedPreferences.
 * Player đọc khi dựng → đổi setting áp dụng cho lần phát kế tiếp.
 */
class PlaybackPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("satown_playback", Context.MODE_PRIVATE)

    /**
     * true = KHÔNG bitstream AC3/E-AC3/DTS ra HDMI; để thiết bị giải mã thành PCM.
     * Vì sao có: khi passthrough, box không giải mã nên hệ thống không chỉnh được volume
     * ("volume passthrough not supported" trên FPT Play Box) — phải chỉnh bằng remote TV/soundbar.
     * Đổi lại mất âm thanh vòm Dolby thật. Mặc định false = giữ hành vi cũ.
     * Bật cờ này còn khiến `canDirectPlay` loại AC3/E-AC3 → server transcode sang AAC, vì box
     * (FPT Play Box S) có bộ giải mã DD+ bị tắt nên chỉ tắt passthrough là ra im lặng.
     */
    var disablePassthrough: Boolean
        get() = prefs.getBoolean("disable_passthrough", false)
        set(v) = prefs.edit().putBoolean("disable_passthrough", v).apply()
}
