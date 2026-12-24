package io.satown.tv.data

import android.content.Context
import android.os.Environment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit

enum class DownloadStatus { QUEUED, DOWNLOADING, PAUSED, COMPLETED, FAILED }

@kotlinx.serialization.Serializable
data class DownloadedMovie(
    val id: String,
    val title: String,
    val posterUrl: String,
    val runtimeMinutes: Int?,
    val downloadId: Long = 0L, // legacy (DownloadManager) — giữ để decode entry cũ
    val filePath: String,
    val subtitlePath: String? = null,
    val status: String = "COMPLETED",
    val downloadedAtMs: Long = System.currentTimeMillis(),
    // v2: OkHttp downloader tự quản — cần URL để resume qua HTTP Range
    val url: String = "",
    val totalBytes: Long = -1L,
    // Ngôn ngữ audio user chọn trên detail — dùng để pre-select khi phát offline
    val audioLanguage: String? = null,
)

data class DownloadProgress(
    val movieId: String,
    val downloadId: Long,
    val status: DownloadStatus,
    val percent: Int,           // 0–100, -1 = unknown
)

/**
 * Downloader tự quản bằng OkHttp + HTTP Range:
 * - Pause: hủy job, GIỮ file .part → Resume: request `Range: bytes=<đã tải>-`, nối tiếp.
 * - Rớt mạng: tự retry (tối đa 5 lần, backoff 3s) tiếp từ byte đang dở — không mất download.
 * - App bị kill giữa chừng: entry đang tải chuyển PAUSED khi mở lại, bấm resume chạy tiếp.
 * (DownloadManager hệ thống cũ không có API pause/resume và hay mất track download.)
 */
class DownloadRepository private constructor(private val context: Context) {

    companion object {
        @Volatile private var instance: DownloadRepository? = null

        /**
         * MỘT bản duy nhất cho cả process. Trước đây MainActivity `DownloadRepository(...)` mỗi lần
         * khởi tạo, mà `init` đánh dấu mọi tải đang chạy thành PAUSED ("job chết cùng process"). Thoát
         * app rồi mở lại khi process còn sống thì bản mới ghi đè trạng thái của bản cũ ĐANG tải thật,
         * và hai bản cùng ghi vào một SharedPreferences. Với singleton, `init` chỉ chạy đúng lúc process
         * mới sinh ra — tức là lúc job thật sự đã chết.
         */
        fun get(context: Context): DownloadRepository =
            instance ?: synchronized(this) {
                instance ?: DownloadRepository(context.applicationContext).also { instance = it }
            }
    }

    private val prefs = context.getSharedPreferences("satown_downloads", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Số job đang chạy. DownloadService (mobile) theo dõi để lên/xuống foreground đúng lúc: có tải thì
    // phải là foreground service, nếu không Android cắt mạng ngay khi màn hình tắt.
    private val _activeCount = MutableStateFlow(0)
    val activeCount: StateFlow<Int> = _activeCount.asStateFlow()
    private val http = SatownHttp.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS) // giữa 2 gói tin, không phải toàn file
        .build()

    private val _downloads = MutableStateFlow<List<DownloadedMovie>>(emptyList())
    val downloads: StateFlow<List<DownloadedMovie>> = _downloads.asStateFlow()

    // movieId → progress
    private val _progress = MutableStateFlow<Map<String, DownloadProgress>>(emptyMap())
    val progress: StateFlow<Map<String, DownloadProgress>> = _progress.asStateFlow()

    // ConcurrentHashMap: bị sửa từ CẢ luồng UI (enqueue/pause/resume/delete) LẪN Dispatchers.IO
    // (finalize chạy cuối runDownload). HashMap thường ở đây có thể hỏng cấu trúc nội bộ.
    private val jobs = java.util.concurrent.ConcurrentHashMap<String, Job>()

    init {
        reload()
        // Job chết cùng process — entry đang tải từ phiên trước chuyển PAUSED để user resume
        val stale = _downloads.value.any { it.status == "QUEUED" || it.status == "DOWNLOADING" }
        if (stale) {
            val updated = _downloads.updateAndGet { list ->
                list.map {
                    when {
                        it.status != "QUEUED" && it.status != "DOWNLOADING" -> it
                        it.url.isBlank() -> it.copy(status = "FAILED") // entry đời cũ, không resume được
                        else -> it.copy(status = "PAUSED")
                    }
                }
            }
            save(updated)
        }
    }

    private fun reload() {
        val raw = prefs.getString("list", null) ?: return
        _downloads.value = runCatching {
            json.decodeFromString<List<DownloadedMovie>>(raw)
                // Entry tải dở từ bản cũ còn URL `api_key=` — Jellyfin 12 từ chối khi resume
                .map { it.copy(url = modernizeAuthUrl(it.url)) }
        }.getOrDefault(emptyList())
    }

    /** Ghi đúng snapshot vừa cập nhật — KHÔNG đọc lại `_downloads.value` (có thể đã bị job khác đổi). */
    private fun save(list: List<DownloadedMovie>) {
        prefs.edit().putString("list", json.encodeToString(list)).apply()
    }

    /**
     * Read-modify-write NGUYÊN TỬ. Trước đây là `_downloads.value = _downloads.value.map{...}`,
     * mà `update()` được gọi từ runDownload() trên Dispatchers.IO — tải 2 phim song song thì
     * bản ghi của phim này đè mất thay đổi của phim kia (entry kẹt "DOWNLOADING" dù đã xong).
     */
    private fun update(movieId: String, transform: (DownloadedMovie) -> DownloadedMovie) {
        val updated = _downloads.updateAndGet { list ->
            list.map { if (it.id == movieId) transform(it) else it }
        }
        save(updated)
    }

    private fun setProgress(movieId: String, status: DownloadStatus, percent: Int) {
        _progress.update { it + (movieId to DownloadProgress(movieId, 0L, status, percent)) }
    }

    fun isDownloaded(movieId: String): Boolean =
        _downloads.value.find { it.id == movieId }?.status == "COMPLETED"

    fun isQueued(movieId: String): Boolean {
        val s = _downloads.value.find { it.id == movieId }?.status ?: return false
        return s == "QUEUED" || s == "DOWNLOADING" || s == "PAUSED"
    }

    fun getEntry(movieId: String): DownloadedMovie? = _downloads.value.find { it.id == movieId }

    /**
     * Thư mục tải về: app-private trên external storage — KHÔNG cần quyền ở BẤT KỲ phiên bản nào.
     *
     * Trước đây dùng `Environment.getExternalStoragePublicDirectory(DIRECTORY_DOWNLOADS)/SatownJelly`.
     * API đó deprecated từ API 29, mà manifest chỉ xin WRITE_EXTERNAL_STORAGE tới
     * `maxSdkVersion="28"` và không có `requestLegacyExternalStorage` → trên Android 10 app không
     * có quyền ghi vào đó (scoped storage) nên tải về là hỏng.
     *
     * Đánh đổi: file không còn hiện trong app Files và sẽ bị xóa khi gỡ app.
     * Entry CŨ không ảnh hưởng — chúng lưu `filePath` tuyệt đối nên vẫn phát/xóa được như thường.
     */
    private val downloadDir: File
        get() = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir

    fun enqueue(
        movie: Movie,
        serverUrl: String,
        token: String,
        subtitleUrl: String? = null,
        audioLanguage: String? = null,
    ) {
        // Xóa entry cũ (failed/incomplete) nếu có
        delete(movie.id)

        val fileName = "${movie.title.replace(Regex("[^a-zA-Z0-9_\\- ]"), "").trim()}_${movie.id.take(8)}.mp4"
        val dir = downloadDir
        val filePath = File(dir, fileName).absolutePath
        val url = "$serverUrl/Items/${movie.id}/Download?ApiKey=$token"

        // Subtitle: file nhỏ, tải luôn một phát
        val subtitleFilePath = if (subtitleUrl != null) {
            val subFile = File(dir, "${movie.id}.srt")
            scope.launch {
                runCatching {
                    http.newCall(Request.Builder().url(subtitleUrl).build()).execute().use { resp ->
                        // PHẢI kiểm HTTP: trước đây ghi body xuống file bất kể mã trả về, nên khi server
                        // lỗi (vd track PGS không convert được sang SRT) một trang lỗi bị lưu thành .srt
                        // — không rỗng, qua được mọi kiểm tra, mà không có cue nào.
                        if (!resp.isSuccessful) throw java.io.IOException("HTTP ${resp.code}")
                        val body = resp.body ?: throw java.io.IOException("Empty body")
                        subFile.parentFile?.mkdirs()
                        body.byteStream().use { input -> subFile.outputStream().use { out -> input.copyTo(out) } }
                    }
                }.onFailure {
                    // Không để file dở/hỏng lại: lúc phát offline chỉ cần File.exists() là tin được
                    runCatching { subFile.delete() }
                }
            }
            subFile.absolutePath
        } else null

        val updated = _downloads.updateAndGet {
            it + DownloadedMovie(
                id = movie.id,
                title = movie.title,
                posterUrl = movie.posterUrl,
                runtimeMinutes = movie.runtimeMinutes,
                filePath = filePath,
                subtitlePath = subtitleFilePath,
                status = "QUEUED",
                url = url,
                audioLanguage = audioLanguage,
            )
        }
        save(updated)
        startJob(movie.id)
    }

    fun pause(movieId: String) {
        jobs.remove(movieId)?.cancel()
        val entry = getEntry(movieId) ?: return
        if (entry.status == "QUEUED" || entry.status == "DOWNLOADING") {
            update(movieId) { it.copy(status = "PAUSED") }
            setProgress(movieId, DownloadStatus.PAUSED, percentFor(entry))
        }
    }

    /** [serverUrl]/[token] của phiên HIỆN TẠI: token lúc bấm tải có thể đã bị huỷ khi đăng xuất. */
    fun resume(movieId: String, serverUrl: String, token: String) {
        val entry = getEntry(movieId) ?: return
        if (entry.status != "PAUSED" && entry.status != "FAILED") return
        if (entry.url.isBlank()) return // entry đời DownloadManager — không resume được
        update(movieId) { it.copy(status = "QUEUED", url = withFreshToken(it.url, serverUrl, token)) }
        setProgress(movieId, DownloadStatus.QUEUED, percentFor(entry))
        startJob(movieId)
    }

    private fun percentFor(entry: DownloadedMovie): Int {
        if (entry.totalBytes <= 0) return -1
        val part = File(entry.filePath + ".part").length()
        return ((part * 100) / entry.totalBytes).toInt().coerceIn(0, 100)
    }

    private fun startJob(movieId: String) {
        jobs.remove(movieId)?.cancel()
        val job = scope.launch { runDownload(movieId) }
        jobs[movieId] = job
        job.invokeOnCompletion { refreshActive() } // xong / lỗi / pause / delete đều đi qua đây
        refreshActive()
    }

    private fun refreshActive() {
        _activeCount.value = jobs.values.count { it.isActive }
    }

    private suspend fun runDownload(movieId: String) {
        val maxAttempts = 5
        var attempt = 0
        var outageSinceMs = 0L // 0 = mạng đang ổn; khác 0 = thời điểm bắt đầu mất mạng liên tục
        while (attempt < maxAttempts) {
            val entry = getEntry(movieId) ?: return
            val partFile = File(entry.filePath + ".part")
            try {
                partFile.parentFile?.mkdirs()
                val existing = partFile.length()
                val reqBuilder = Request.Builder().url(entry.url)
                if (existing > 0) reqBuilder.header("Range", "bytes=$existing-")

                http.newCall(reqBuilder.build()).execute().use { resp ->
                    when {
                        resp.code == 416 && existing > 0 -> {
                            // Range vượt quá size — file đã tải đủ từ trước
                            finalize(movieId, partFile)
                            return
                        }
                        resp.code == 206 -> Unit // resume — nối tiếp vào part
                        resp.isSuccessful -> if (existing > 0) partFile.delete() // server không hỗ trợ Range → tải lại từ đầu
                        else -> throw HttpStatusException(resp.code)
                    }

                    val body = resp.body ?: throw java.io.IOException("Empty body")
                    val startAt = if (resp.code == 206) existing else 0L
                    val total = if (body.contentLength() > 0) startAt + body.contentLength() else -1L
                    if (total > 0 && entry.totalBytes != total) update(movieId) { it.copy(totalBytes = total) }
                    update(movieId) { it.copy(status = "DOWNLOADING") }

                    RandomAccessFile(partFile, "rw").use { out ->
                        out.seek(startAt)
                        val buf = ByteArray(64 * 1024)
                        var written = startAt
                        var lastUiUpdate = 0L
                        body.byteStream().use { input ->
                            while (true) {
                                val n = input.read(buf)
                                if (n == -1) break
                                out.write(buf, 0, n)
                                written += n
                                // Byte đang chảy = mạng sống và server ổn → xoá mọi dấu vết lỗi trước đó.
                                // Không reset thì tải 5GB qua mạng chập chờn sẽ cạn 5 lần thử dù mỗi lần
                                // đều tải thêm được hàng trăm MB.
                                if (outageSinceMs != 0L || attempt != 0) { outageSinceMs = 0L; attempt = 0 }
                                val now = System.currentTimeMillis()
                                if (now - lastUiUpdate >= 400) {
                                    lastUiUpdate = now
                                    val pct = if (total > 0) ((written * 100) / total).toInt() else -1
                                    setProgress(movieId, DownloadStatus.DOWNLOADING, pct)
                                }
                            }
                        }
                        // Kiểm tra đủ size (nếu biết total) trước khi chốt
                        if (total > 0 && written < total) throw java.io.IOException("Truncated: $written/$total")
                    }
                }
                finalize(movieId, partFile)
                return
            } catch (e: CancellationException) {
                throw e // pause/delete — giữ nguyên .part để resume
            } catch (e: Exception) {
                android.util.Log.w(
                    "Download",
                    "lỗi lần ${attempt + 1}/$maxAttempts, ${entry.title.take(12)}, part=${partFile.length()}, " +
                        "${e.javaClass.simpleName}: ${e.message}",
                )
                if (isNetworkError(e)) {
                    // MẤT MẠNG KHÔNG ĐỐT LẦN THỬ. Khoá màn hình/chuyển app thì Android cắt mạng của app nền:
                    // đo trên máy thật là SocketException rồi UnknownHostException liên tục, hết 5 lần thử
                    // (3–12s mỗi lần) trong ~30s → "Tải thất bại". Giờ chờ mạng quay lại, tối đa
                    // MAX_OUTAGE_MS, rồi mới bỏ cuộc. File .part vẫn giữ nên resume tiếp được.
                    val now = System.currentTimeMillis()
                    if (outageSinceMs == 0L) outageSinceMs = now
                    if (now - outageSinceMs > MAX_OUTAGE_MS) {
                        update(movieId) { it.copy(status = "FAILED") }
                        setProgress(movieId, DownloadStatus.FAILED, percentFor(entry))
                        return
                    }
                    setProgress(movieId, DownloadStatus.QUEUED, percentFor(entry))
                    delay(OUTAGE_POLL_MS)
                    continue
                }
                attempt++
                if (attempt >= maxAttempts) {
                    update(movieId) { it.copy(status = "FAILED") }
                    setProgress(movieId, DownloadStatus.FAILED, percentFor(entry))
                    return
                }
                setProgress(movieId, DownloadStatus.QUEUED, percentFor(entry))
                delay(3_000L * attempt) // backoff rồi resume từ byte đang dở
            }
        }
    }

    private fun finalize(movieId: String, partFile: File) {
        val entry = getEntry(movieId) ?: return
        val finalFile = File(entry.filePath)
        if (!partFile.renameTo(finalFile)) {
            // renameTo fail (khác volume?) — copy thủ công
            runCatching {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }
        }
        update(movieId) { it.copy(status = "COMPLETED") }
        _progress.update { it - movieId }
        jobs.remove(movieId)
    }

    fun delete(movieId: String) {
        jobs.remove(movieId)?.cancel()
        val item = _downloads.value.find { it.id == movieId } ?: return
        runCatching { File(item.filePath).delete() }
        runCatching { File(item.filePath + ".part").delete() }
        runCatching { item.subtitlePath?.let { File(it).delete() } }
        val updated = _downloads.updateAndGet { list -> list.filter { it.id != movieId } }
        _progress.update { it - movieId }
        save(updated)
    }
}

/** Server trả mã lỗi HTTP — KHÁC lỗi mạng: phải đếm lần thử, không chờ mạng vô ích. */
class HttpStatusException(val code: Int) : java.io.IOException("HTTP $code")

/**
 * Lỗi do mất/chập chờn mạng (DNS, connection abort, timeout, cụt giữa chừng…) — chờ mạng quay lại là
 * hết. Mọi IOException KHÔNG phải mã trạng thái HTTP đều coi là lỗi mạng, kể cả "Truncated".
 */
fun isNetworkError(e: Exception): Boolean = e is java.io.IOException && e !is HttpStatusException

/** Chờ mạng tối đa bao lâu trước khi bỏ cuộc. Đủ cho màn hình khoá cả buổi tối. */
private const val MAX_OUTAGE_MS = 30 * 60 * 1000L
/** Chu kỳ thử lại khi đang mất mạng. */
private const val OUTAGE_POLL_MS = 5_000L
