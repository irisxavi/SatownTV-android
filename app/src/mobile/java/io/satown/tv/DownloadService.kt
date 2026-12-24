package io.satown.tv

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.satown.tv.data.DownloadRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * Foreground service giữ cho việc TẢI VỀ sống khi màn hình khoá / chuyển app.
 *
 * Vì sao cần: tải chạy như một coroutine thường trong process. Khoá màn hình là Android coi app là "nền"
 * và CẮT MẠNG của nó. Đo trên Samsung Fold: tải đứng sau ~15s, rồi `SocketException` (connection abort)
 * và `UnknownHostException` liên tục; 5 lần thử hết trong ~30s → "Tải thất bại". Foreground service là
 * cách chuẩn để việc đang chạy không bị coi là nền.
 *
 * Service KHÔNG sở hữu việc tải — `DownloadRepository` mới là chủ; service chỉ đứng cạnh để giữ process và
 * mạng, và tự dừng khi không còn job nào (`activeCount` về 0).
 *
 * Giữ thêm PARTIAL_WAKE_LOCK + WifiLock vì foreground service một mình không ngăn CPU/Wi-Fi ngủ khi tắt màn hình.
 */
class DownloadService : Service() {

    /** Nơi MainActivity đặt repo vào; service đọc ra. null = không có gì để theo dõi. */
    object Holder {
        @Volatile var repo: DownloadRepository? = null
    }

    private var scope: CoroutineScope? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val repo = Holder.repo
        // BẮT BUỘC gọi startForeground trong 5s kể từ startForegroundService, kể cả khi sắp tự dừng,
        // không thì ForegroundServiceDidNotStartInTimeException.
        ensureChannel()
        ServiceCompat.startForeground(
            this, NOTIF_ID, buildNotification(repo?.activeCount?.value ?: 0),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
        if (repo == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        acquireLocks()
        scope?.cancel()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main).also { sc ->
            sc.launch {
                repo.activeCount.collect { count ->
                    if (count <= 0) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    } else {
                        getSystemService(NotificationManager::class.java)
                            .notify(NOTIF_ID, buildNotification(count))
                    }
                }
            }
        }
        // Process chết thì tải cũng chết → entry về PAUSED, user resume. Không có gì để "sống lại" ở đây.
        return START_NOT_STICKY
    }

    /** Android 15 giới hạn dataSync 6 giờ/ngày; hết hạn mà không dừng thì app bị crash. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        stopSelf()
    }

    override fun onDestroy() {
        scope?.cancel()
        scope = null
        releaseLocks()
        super.onDestroy()
    }

    private fun acquireLocks() {
        if (wakeLock == null) {
            wakeLock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SatownTV:download")
                .apply { setReferenceCounted(false); acquire(MAX_HOLD_MS) } // trần an toàn, phòng quên nhả
        }
        if (wifiLock == null) {
            // runCatching: WIFI_MODE_FULL_HIGH_PERF bị deprecated từ API 34, máy mới có thể từ chối
            wifiLock = runCatching {
                val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
                @Suppress("DEPRECATION")
                val lock = wifi.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "SatownTV:download")
                lock.setReferenceCounted(false)
                lock.acquire()
                lock
            }.getOrNull()
        }
    }

    private fun releaseLocks() {
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        runCatching { if (wifiLock?.isHeld == true) wifiLock?.release() }
        wakeLock = null
        wifiLock = null
    }

    private fun ensureChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Tải phim về máy", NotificationManager.IMPORTANCE_LOW),
            )
        }
    }

    private fun buildNotification(count: Int): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(if (count > 1) "Đang tải $count phim" else "Đang tải phim")
            .setContentText("Giữ app chạy nền để tải không bị ngắt")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(open)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "downloads"
        private const val NOTIF_ID = 2
        private const val MAX_HOLD_MS = 6 * 60 * 60 * 1000L

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, DownloadService::class.java))
        }
    }
}
