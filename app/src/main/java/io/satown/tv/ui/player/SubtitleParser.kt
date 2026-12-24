package io.satown.tv.ui.player

/**
 * Parse + khớp SRT — DÙNG CHUNG cho cả hai flavor.
 *
 * Trước đây `SubCue`/`parseSrt`/`parseSrtTime` được chép nguyên si vào cả
 * `tv/PlayerScreen.kt` lẫn `mobile/PlayerScreen.kt`. Đây là phần logic mà CLAUDE.md đã tốn nhiều
 * công dò (giữ thẻ <i>/<b>, strip tag khác), để hai bản là sớm muộn cũng lệch nhau.
 */
data class SubCue(val startMs: Long, val endMs: Long, val text: String)

fun parseSrt(raw: String): List<SubCue> {
    val blocks = raw.trim().split(Regex("\r?\n\r?\n"))
    return blocks.mapNotNull { block ->
        val lines = block.trim().lines()
        val timeLine = lines.firstOrNull { "-->" in it } ?: return@mapNotNull null
        val parts = timeLine.split("-->")
        if (parts.size < 2) return@mapNotNull null
        val start = parseSrtTime(parts[0].trim())
        val end = parseSrtTime(parts[1].trim().substringBefore(" "))
        val textStart = lines.indexOfFirst { "-->" in it } + 1
        // Giữ <i>/<b> để render nghiêng/đậm qua HtmlCompat; strip tag khác (<font>, <u>…)
        val text = lines.drop(textStart).joinToString("\n")
            .replace(Regex("<(?!/?[ib]>)[^>]+>"), "").trim()
        if (text.isEmpty()) null else SubCue(start, end, text)
    }
}

private fun parseSrtTime(t: String): Long {
    return try {
        val clean = t.replace(",", ".").replace(" ", "")
        val parts = clean.split(":")
        when (parts.size) {
            3 -> parts[0].toLong() * 3_600_000 + parts[1].toLong() * 60_000 + (parts[2].toDouble() * 1000).toLong()
            2 -> parts[0].toLong() * 60_000 + (parts[1].toDouble() * 1000).toLong()
            else -> 0L
        }
    } catch (e: Exception) { 0L }
}

/** Cue đang hiệu lực tại [positionMs] (đã trừ timing offset), "" nếu không có. */
fun cueTextAt(cues: List<SubCue>, positionMs: Long): String =
    cues.firstOrNull { positionMs in it.startMs..it.endMs }?.text ?: ""

/** "1:02:03" / "12:34" — định dạng thời lượng cho seekbar. */
fun fmtMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val s = ms / 1000
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}
