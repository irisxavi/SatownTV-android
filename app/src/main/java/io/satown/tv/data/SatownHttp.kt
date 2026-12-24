package io.satown.tv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * OkHttpClient NỀN dùng chung cho toàn app.
 *
 * Trước đây app dựng SÁU client độc lập (Jellyfin service, Jellyseerr service, DownloadRepository,
 * Coil, TV player, mobile player). Mỗi OkHttpClient mang connection pool + Dispatcher (thread pool)
 * RIÊNG — lãng phí thật sự trên TV box heap ~256MB, và mỗi cái lại giữ socket riêng tới cùng một
 * server. Dùng `SatownHttp.newBuilder()` để kế thừa pool/dispatcher chung rồi chỉnh timeout,
 * interceptor theo nhu cầu; KHÔNG dựng `OkHttpClient.Builder()` mới.
 */
object SatownHttp {

    /** Giữ pool + dispatcher; mọi client dẫn xuất chia sẻ chúng qua [newBuilder]. */
    val base: OkHttpClient by lazy { OkHttpClient.Builder().build() }

    fun newBuilder(): OkHttpClient.Builder = base.newBuilder()

    /** Client cho các lần tải file text ngắn (phụ đề) — timeout chặt để không treo vô hạn. */
    private val textClient: OkHttpClient by lazy {
        newBuilder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Tải nội dung text (dùng cho SRT).
     *
     * Thay cho `java.net.URL(url).readText()`: cách cũ KHÔNG có timeout nào cả, nên một kết nối
     * treo là giữ luôn thread IO vô thời hạn (bọc `withTimeoutOrNull` bên ngoài cũng không cứu
     * được — hủy coroutine không ngắt nổi blocking socket read). Ngoài ra nó không dùng chung
     * connection pool nên mỗi lần tải sub là bắt tay TCP/TLS lại từ đầu.
     *
     * BẪY: [url] có thể là `file://` — sub đã warm về cache local (MetadataCache.cacheSubtitle)
     * được side-load dưới dạng file URI. OkHttp KHÔNG hiểu scheme `file:`, nên phải đọc thẳng
     * bằng File. Bỏ nhánh này là chế độ offset thủ công mất sub với mọi phim đã warm.
     */
    suspend fun fetchText(url: String): String = withContext(Dispatchers.IO) {
        if (url.startsWith("file://")) {
            File(android.net.Uri.parse(url).path!!).readText()
        } else {
            textClient.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                if (!resp.isSuccessful) throw java.io.IOException("HTTP ${resp.code}")
                resp.body?.string() ?: throw java.io.IOException("Empty body")
            }
        }
    }
}
