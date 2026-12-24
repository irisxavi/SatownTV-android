package io.satown.tv.data

import android.content.Context
import io.satown.tv.data.jellyfin.MediaStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Nhớ track âm thanh/phụ đề user TỰ CHỌN cho từng phim bộ, để tập sau giữ nguyên.
 *
 * Lưu ngôn ngữ + tên hiển thị chứ KHÔNG lưu stream index: index đổi theo từng file, tập này "5" là
 * sub Việt, tập kia "5" là sub Nga.
 */
@Serializable
data class TrackKey(val language: String? = null, val title: String? = null)

@Serializable
data class SeriesTrackChoice(
    val audio: TrackKey? = null,
    val subtitle: TrackKey? = null,
    /** User đã TẮT phụ đề cho phim bộ này (khác với "chưa chọn gì" = subtitle null). */
    val subtitleOff: Boolean = false,
)

fun MediaStream.trackKey() = TrackKey(language?.lowercase(), displayTitle)

/**
 * Vị trí track khớp [key] trong [streams], -1 nếu không có. Khớp cả ngôn ngữ lẫn tên trước (phân biệt
 * hai track cùng tiếng), rồi mới tới riêng ngôn ngữ. Không khớp thì KHÔNG đoán — nơi gọi dùng mặc định.
 */
fun matchTrack(streams: List<MediaStream>, key: TrackKey): Int {
    val exact = streams.indexOfFirst { it.trackKey() == key }
    if (exact >= 0 || key.language == null) return exact
    return streams.indexOfFirst { it.language?.lowercase() == key.language }
}

class SeriesTrackPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("satown_series_tracks", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun get(seriesId: String?): SeriesTrackChoice? {
        if (seriesId.isNullOrBlank()) return null
        val raw = prefs.getString(KEY + seriesId, null) ?: return null
        return runCatching { json.decodeFromString<SeriesTrackChoice>(raw) }.getOrNull()
    }

    fun update(seriesId: String?, change: (SeriesTrackChoice) -> SeriesTrackChoice) {
        if (seriesId.isNullOrBlank()) return
        val current = prefs.getString(IDS, "").orEmpty().split(",").filter { it.isNotBlank() }
        val next = nextOffsetIds(current, seriesId, keep = true, cap = MAX_SERIES)
        prefs.edit().apply {
            putString(KEY + seriesId, json.encodeToString(SeriesTrackChoice.serializer(), change(get(seriesId) ?: SeriesTrackChoice())))
            (current - next.toSet()).forEach { remove(KEY + it) }
            putString(IDS, next.joinToString(","))
        }.apply()
    }

    private companion object {
        const val KEY = "series_"
        const val IDS = "ids"
        const val MAX_SERIES = 200
    }
}
