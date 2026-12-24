package io.satown.tv.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import io.satown.tv.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/** Phần có I/O của cập nhật: hỏi GitHub, tải APK, mở trình cài đặt hệ thống. */
object AppUpdater {

    private val client by lazy {
        SatownHttp.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    /** Null = không có bản mới HOẶC lỗi mạng/parse (cố ý nuốt: kiểm bản mới không được làm phiền app). */
    suspend fun check(): UpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url(UPDATE_API_URL)
                .header("Accept", "application/vnd.github+json").build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val info = parseLatestRelease(resp.body?.string().orEmpty(), BuildConfig.FLAVOR)
                info?.takeIf { isNewerVersion(it.versionCode, BuildConfig.VERSION_CODE) }
            }
        }.getOrNull()
    }

    /** Tải về cache/updates/update.apk; [onProgress] 0f..1f (bỏ qua nếu server không báo kích thước). */
    suspend fun download(context: Context, info: UpdateInfo, onProgress: (Float) -> Unit): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val out = File(dir, "update.apk")
            val tmp = File(dir, "update.apk.part")
            tmp.delete()
            val req = Request.Builder().url(info.apkUrl).build()
            client.newBuilder().readTimeout(60, TimeUnit.SECONDS).build().newCall(req).execute().use { resp ->
                check(resp.isSuccessful) { "HTTP ${resp.code}" }
                val body = checkNotNull(resp.body) { "Không có dữ liệu" }
                val total = if (info.sizeBytes > 0) info.sizeBytes else body.contentLength()
                var done = 0L
                body.byteStream().use { input ->
                    tmp.outputStream().use { output ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            output.write(buf, 0, n)
                            done += n
                            if (total > 0) onProgress((done.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
                // Tải cụt mà không lỗi (server ngắt giữa chừng) → APK hỏng, trình cài đặt báo "không phân tích được gói".
                check(total <= 0 || done == total) { "Tải chưa đủ ($done/$total)" }
            }
            out.delete()
            check(tmp.renameTo(out)) { "Không lưu được file" }
            out
        }

    enum class InstallResult { STARTED, NEEDS_PERMISSION, FAILED }

    /**
     * Mở trình cài đặt hệ thống. Android 8+ cần user bật "cài từ nguồn này" cho app một lần — chưa bật thì
     * mở trang cài đặt đó và trả [InstallResult.NEEDS_PERMISSION] để UI nhắc bấm lại.
     */
    fun install(context: Context, apk: File): InstallResult {
        val pm = context.packageManager
        if (Build.VERSION.SDK_INT >= 26 && !pm.canRequestPackageInstalls()) {
            val ok = runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }.isSuccess
            return if (ok) InstallResult.NEEDS_PERMISSION else InstallResult.FAILED
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
            context.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            InstallResult.STARTED
        }.getOrDefault(InstallResult.FAILED)
    }
}
