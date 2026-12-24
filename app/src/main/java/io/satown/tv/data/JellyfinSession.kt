package io.satown.tv.data

import android.content.Context
import java.util.UUID

private const val PREFS = "jellyfin_session"
private const val KEY_SERVER = "server_url"
private const val KEY_TOKEN = "token"
private const val KEY_USER_ID = "user_id"
private const val KEY_USER_NAME = "user_name"
private const val KEY_DEVICE_ID = "device_id"

class JellyfinSession(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Cài đặt phát dùng chung; để ở session vì repo (không có context) cần đọc khi chọn direct-play. */
    val playbackPrefs = PlaybackPrefs(context)

    /** Track âm thanh/phụ đề user chọn cho từng phim bộ; ở đây vì cùng lý do như trên. */
    val seriesTracks = SeriesTrackPrefs(context)

    var serverUrl: String
        get() = prefs.getString(KEY_SERVER, "") ?: ""
        set(v) = prefs.edit().putString(KEY_SERVER, v).apply()

    var token: String
        get() = prefs.getString(KEY_TOKEN, "") ?: ""
        set(v) = prefs.edit().putString(KEY_TOKEN, v).apply()

    var userId: String
        get() = prefs.getString(KEY_USER_ID, "") ?: ""
        set(v) = prefs.edit().putString(KEY_USER_ID, v).apply()

    var userName: String
        get() = prefs.getString(KEY_USER_NAME, "") ?: ""
        set(v) = prefs.edit().putString(KEY_USER_NAME, v).apply()

    // Unique per-installation ID — generated once, never changes unless app data is cleared
    val deviceId: String get() {
        val stored = prefs.getString(KEY_DEVICE_ID, null)
        if (stored != null) return stored
        val generated = UUID.randomUUID().toString().replace("-", "")
        prefs.edit().putString(KEY_DEVICE_ID, generated).apply()
        return generated
    }

    // Ngôn ngữ sub auto-chọn khi phát: "vi" / "en" / "auto" (theo server) / "off" (không tự chọn)
    var preferredSubtitleLanguage: String
        get() = prefs.getString("pref_sub_lang", "vi") ?: "vi"
        set(v) = prefs.edit().putString("pref_sub_lang", v).apply()

    val isLoggedIn get() = serverUrl.isNotBlank() && token.isNotBlank() && userId.isNotBlank()

    fun clear() = prefs.edit()
        .remove(KEY_SERVER).remove(KEY_TOKEN).remove(KEY_USER_ID).remove(KEY_USER_NAME)
        .apply() // intentionally keep KEY_DEVICE_ID so it survives logout/re-login
}
