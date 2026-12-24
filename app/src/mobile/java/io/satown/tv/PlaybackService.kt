@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package io.satown.tv

import android.content.Intent
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/**
 * Vỏ service để hệ thống có chỗ treo media notification + nhận nút tai nghe/bluetooth.
 *
 * QUYẾT ĐỊNH KIẾN TRÚC — service KHÔNG sở hữu player:
 * Cách chuẩn sách vở của Media3 là để service tạo và giữ ExoPlayer, UI nói chuyện qua
 * `MediaController`. Ở dự án này làm vậy nghĩa là viết lại toàn bộ phần render subtitle
 * (`SubtitleView`/`onCues`), chọn text track theo `Format.id`, và `setVideoTextureView` để đi
 * qua controller — đúng vùng code mà mục "Bẫy đã gặp" trong CLAUDE.md ghi nhận đã vỡ nhiều lần.
 *
 * Nên ở đây `PlayerScreen` vẫn tạo và sở hữu cả ExoPlayer LẪN [MediaSession], service chỉ đọc
 * session ra từ [SessionHolder]. Đổi lại:
 *   · vòng đời session do Composable quản → release ĐÚNG THỨ TỰ (session trước, player sau).
 *     Nếu để service tự release trong onDestroy thì nó chạy BẤT ĐỒNG BỘ sau `stopService()`,
 *     có thể rơi vào sau `player.release()` → session ôm player đã chết → crash.
 *   · KHÔNG phát nền được sau khi màn hình player bị đóng. Đây là giới hạn có ý thức, đổi lấy
 *     việc không phải đụng vào phần dễ vỡ nhất. Muốn phát nền thật thì phải chuyển hẳn sang
 *     kiến trúc service-sở-hữu-player.
 */
class PlaybackService : MediaSessionService() {

    /** Nơi PlayerScreen gửi session vào; null khi không có gì đang phát. */
    object SessionHolder {
        @Volatile var session: MediaSession? = null
    }

    /**
     * BẮT BUỘC phải `addSession` ở đây.
     *
     * `onGetSession` CHỈ được gọi khi có `MediaController` kết nối vào — mà kiến trúc này không
     * có controller nào (Composable giữ player trực tiếp). Nếu chỉ dựa vào `onGetSession` thì
     * service không bao giờ biết tới session, `MediaNotificationManager` không có gì để theo dõi
     * → KHÔNG có notification, `startForegroundCount` mãi bằng 0. Đã đo trên máy thật.
     */
    override fun onCreate() {
        super.onCreate()
        SessionHolder.session?.let { addSession(it) }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        SessionHolder.session

    /**
     * User vuốt app khỏi recents. Vì player sống theo process, giữ notification lại chỉ tạo ra
     * một cái điều khiển trỏ vào hư không → dừng hẳn service.
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        stopSelf()
    }
}
