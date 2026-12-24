package io.satown.tv.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

@Serializable
private data class CacheEnvelope(
    val savedAtMs: Long,
    val rows: Map<String, List<ContentRow>>,  // key = ContentType.name
    val heroItems: Map<String, List<Movie>>,
    val libraryMovies: List<Movie> = emptyList(),
    val librarySeries: List<Movie> = emptyList(),
    val boxsetItems: List<Movie> = emptyList(),
)

class MetadataCache(context: Context) {

    private val file = context.cacheDir.resolve("satown_metadata_v4.json")
    private val subDir = context.cacheDir.resolve("subs").apply { mkdirs() }

    /**
     * Tải SRT về file local (nếu chưa có) rồi trả file:// URI để side-load thẳng vào ExoPlayer —
     * sub sẵn ngay cùng video, không phải chờ ExoPlayer tải qua mạng. Dùng cho cả warm lẫn lúc phát.
     * Trả null nếu tải lỗi. Prune giữ tối đa ~40 file gần nhất để cacheDir không phình.
     */
    suspend fun cacheSubtitle(key: String, url: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val f = subDir.resolve("$key.srt")
            if (!f.exists() || f.length() == 0L) {
                // SatownHttp.fetchText có timeout (5s/15s) + dùng chung connection pool.
                // java.net.URL().readText() cũ KHÔNG có timeout nào → warm gặp server treo là
                // giữ thread IO vô thời hạn.
                f.writeText(SatownHttp.fetchText(url))
                pruneSubs()
            }
            android.net.Uri.fromFile(f).toString()
        }.getOrNull()
    }

    private fun pruneSubs() {
        val files = subDir.listFiles() ?: return
        if (files.size <= 40) return
        files.sortedBy { it.lastModified() }.dropLast(40).forEach { runCatching { it.delete() } }
    }

    data class Snapshot(
        val rows: Map<ContentType, List<ContentRow>>,
        val heroItems: Map<ContentType, List<Movie>>,
        val libraryMovies: List<Movie>,
        val librarySeries: List<Movie>,
        val boxsetItems: List<Movie>,
        val savedAtMs: Long,
    )

    suspend fun load(): Snapshot? = withContext(Dispatchers.IO) {
        runCatching {
            val text = file.readText()
            val env = json.decodeFromString<CacheEnvelope>(text)
            Snapshot(
                rows = env.rows.entries.associate { (k, v) -> ContentType.valueOf(k) to v },
                heroItems = env.heroItems.entries.associate { (k, v) -> ContentType.valueOf(k) to v },
                libraryMovies = env.libraryMovies,
                librarySeries = env.librarySeries,
                boxsetItems = env.boxsetItems,
                savedAtMs = env.savedAtMs,
            )
        }.getOrNull()
    }

    suspend fun save(
        rows: Map<ContentType, List<ContentRow>>,
        heroItems: Map<ContentType, List<Movie>>,
        libraryMovies: List<Movie>,
        librarySeries: List<Movie>,
        boxsetItems: List<Movie>,
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val env = CacheEnvelope(
                savedAtMs = System.currentTimeMillis(),
                rows = rows.entries.associate { (k, v) -> k.name to v },
                heroItems = heroItems.entries.associate { (k, v) -> k.name to v },
                libraryMovies = libraryMovies,
                librarySeries = librarySeries,
                boxsetItems = boxsetItems,
            )
            file.writeText(json.encodeToString(CacheEnvelope.serializer(), env))
        }
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        runCatching { file.delete() }
    }
}
