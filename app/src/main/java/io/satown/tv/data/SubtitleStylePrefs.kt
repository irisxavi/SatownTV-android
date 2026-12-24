// Media3 phơi phần lớn API dưới @UnstableApi; khai opt-in ở cấp FILE để lint không
// báo UnsafeOptInUsageError trên từng lời gọi (59 lỗi trước đây chỉ do thiếu dòng này).
@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package io.satown.tv.data

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import androidx.media3.ui.CaptionStyleCompat

/**
 * Cài đặt hiển thị phụ đề (dùng chung TV + Mobile) — persist trong SharedPreferences.
 * Player đọc khi mở (remember) → đổi setting áp dụng cho lần phát kế tiếp.
 */
class SubtitleStylePrefs(context: Context) {
    private val prefs = context.getSharedPreferences("satown_subtitle_style", Context.MODE_PRIVATE)

    /** Hệ số cỡ chữ: 0.8 / 1.0 / 1.3 / 1.6 */
    var sizeScale: Float
        get() = prefs.getFloat("size", 1.0f)
        set(v) = prefs.edit().putFloat("size", v).apply()

    /** white / yellow / cyan / green */
    var colorName: String
        get() = prefs.getString("color", "white") ?: "white"
        set(v) = prefs.edit().putString("color", v).apply()

    /** Nền đen mờ sau chữ */
    var background: Boolean
        get() = prefs.getBoolean("background", true)
        set(v) = prefs.edit().putBoolean("background", v).apply()

    /** none / shadow / outline */
    var edge: String
        get() = prefs.getString("edge", "shadow") ?: "shadow"
        set(v) = prefs.edit().putString("edge", v).apply()

    /** sans / serif / mono */
    var font: String
        get() = prefs.getString("font", "sans") ?: "sans"
        set(v) = prefs.edit().putString("font", v).apply()

    init {
        // Dọn ô offset CHUNG của bản cũ: hồi đó chỉnh cho một phim là áp cho MỌI phim, trong khi
        // lệch sub là chuyện của riêng từng bản sub rời. Giờ lưu theo từng phim (xem bên dưới).
        if (prefs.contains("timing_offset")) prefs.edit().remove("timing_offset").apply()
    }

    /**
     * Bù thời gian sub (ms) của RIÊNG một phim. + = sub hiện TRỄ hơn.
     *
     * Cố ý KHÔNG dùng chung một giá trị cho cả app: phần lớn phim có sub khớp sẵn, chỉ vài bản sub
     * tải rời mới lệch. Dùng chung thì chỉnh cho một phim là làm lệch tất cả những phim đang đúng.
     */
    fun timingOffsetFor(itemId: String): Long =
        if (itemId.isBlank()) 0L else prefs.getLong(offsetKey(itemId), 0L)

    /** Lưu offset cho một phim; đưa về 0 thì xoá hẳn khỏi bộ nhớ. */
    fun setTimingOffset(itemId: String, offsetMs: Long) {
        if (itemId.isBlank()) return
        val current = offsetIds()
        val next = nextOffsetIds(current, itemId, keep = offsetMs != 0L, cap = MAX_TIMING_OFFSETS)
        prefs.edit().apply {
            if (offsetMs == 0L) remove(offsetKey(itemId)) else putLong(offsetKey(itemId), offsetMs)
            // Phim bị đẩy ra khỏi danh sách (quá trần) thì xoá luôn giá trị, không để rác
            (current - next.toSet()).forEach { remove(offsetKey(it)) }
            putString("timing_offset_ids", next.joinToString(","))
        }.apply()
    }

    private fun offsetKey(itemId: String) = "timing_offset_$itemId"

    private fun offsetIds(): List<String> =
        prefs.getString("timing_offset_ids", "").orEmpty()
            .split(",").filter { it.isNotBlank() }

    fun textColor(): Int = when (colorName) {
        "yellow" -> Color.parseColor("#FFE082")
        "cyan" -> Color.parseColor("#80DEEA")
        "green" -> Color.parseColor("#A5D6A7")
        else -> Color.WHITE
    }

    fun toCaptionStyle(): CaptionStyleCompat = CaptionStyleCompat(
        textColor(),
        if (background) 0xAA000000.toInt() else Color.TRANSPARENT,
        Color.TRANSPARENT, // window color
        when (edge) {
            "outline" -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
            "none" -> CaptionStyleCompat.EDGE_TYPE_NONE
            else -> CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
        },
        Color.BLACK,
        when (font) {
            "serif" -> Typeface.SERIF
            "mono" -> Typeface.MONOSPACE
            else -> Typeface.SANS_SERIF
        },
    )

    companion object {
        // (giá trị, nhãn) — dùng chung cho UI cycle 2 flavor
        val SIZE_OPTIONS = listOf(0.8f to "Nhỏ", 1.0f to "Vừa", 1.3f to "Lớn", 1.6f to "Rất lớn")
        val COLOR_OPTIONS = listOf("white" to "Trắng", "yellow" to "Vàng", "cyan" to "Xanh cyan", "green" to "Xanh lá")
        val EDGE_OPTIONS = listOf("shadow" to "Đổ bóng", "outline" to "Viền", "none" to "Không")
        val FONT_OPTIONS = listOf("sans" to "Sans", "serif" to "Serif", "mono" to "Mono")
        val LANG_OPTIONS = listOf("vi" to "Tiếng Việt", "en" to "Tiếng Anh", "auto" to "Theo server", "off" to "Tắt")

        /** Giá trị kế tiếp trong danh sách (cycle khi bấm). */
        fun <T> next(options: List<Pair<T, String>>, current: T): T {
            val i = options.indexOfFirst { it.first == current }
            return options[(i + 1).mod(options.size)].first
        }

        fun <T> label(options: List<Pair<T, String>>, current: T): String =
            options.firstOrNull { it.first == current }?.second ?: options.first().second
    }
}

/** Trần số phim được nhớ offset — đủ dùng mà không để prefs phình vô hạn. */
const val MAX_TIMING_OFFSETS = 300

/**
 * Danh sách id phim có offset riêng sau khi chỉnh `itemId`. Id vừa đụng tới nằm CUỐI, nên khi vượt
 * `cap` thì phim lâu không đụng tới (đầu danh sách) bị loại trước. `keep = false` (offset về 0) thì
 * bỏ hẳn id khỏi danh sách.
 */
fun nextOffsetIds(current: List<String>, id: String, keep: Boolean, cap: Int): List<String> {
    val without = current.filter { it != id }
    return if (!keep) without else (without + id).takeLast(cap)
}
