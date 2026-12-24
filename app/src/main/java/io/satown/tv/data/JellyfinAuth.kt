package io.satown.tv.data

/**
 * Xác thực theo kiểu DUY NHẤT mà Jellyfin 12 còn nhận (server 10.x cũng nhận):
 * header `Authorization: MediaBrowser …` hoặc query `?ApiKey=`.
 *
 * Jellyfin 12 mặc định tắt legacy auth: `X-Emby-Authorization`, `X-Emby-Token` và `?api_key=` bị
 * LỜ ĐI — đăng nhập trả HTTP 400 (không đọc được client/DeviceId), request khác trả 401.
 * ĐỪNG quay lại ba kiểu đó.
 */
fun jellyfinAuthHeader(deviceId: String, token: String? = null): String =
    "MediaBrowser Client=\"SatownTV\", Device=\"Android\", DeviceId=\"$deviceId\", Version=\"1.0.0\"" +
        if (token.isNullOrEmpty()) "" else ", Token=\"$token\""

/** Đổi `api_key=` sang `ApiKey=` cho URL đã LƯU từ bản app cũ (entry tải về dở). */
fun modernizeAuthUrl(url: String): String =
    url.replace("?api_key=", "?ApiKey=").replace("&api_key=", "&ApiKey=")

private val API_KEY_PARAM = Regex("([?&]ApiKey=)[^&]*")

/** Thay token trong [url] bằng token hiện tại. URL của server KHÁC thì giữ nguyên — không gửi token nhầm nơi. */
fun withFreshToken(url: String, serverUrl: String, token: String): String =
    if (token.isBlank() || serverUrl.isBlank() || !url.startsWith("$serverUrl/")) url
    else API_KEY_PARAM.replace(url) { it.groupValues[1] + token }
