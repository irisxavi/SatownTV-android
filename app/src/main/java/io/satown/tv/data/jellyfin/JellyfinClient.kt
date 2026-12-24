package io.satown.tv.data.jellyfin

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

fun buildJellyfinService(serverUrl: String, deviceId: String): JellyfinService {
    val base = if (serverUrl.endsWith("/")) serverUrl else "$serverUrl/"
    val client = io.satown.tv.data.SatownHttp.newBuilder()
        // Fail nhanh khi server down thay vì chờ 10s mặc định → banner mất kết nối hiện sớm
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            // Service khai token qua @Header("X-Emby-Token") (tiện cho từng hàm), còn server chỉ nhận
            // `Authorization: MediaBrowser … Token=` → gộp ở MỘT chỗ này, xem jellyfinAuthHeader.
            val request = chain.request()
            chain.proceed(
                request.newBuilder()
                    .removeHeader("X-Emby-Token")
                    .header("Authorization", io.satown.tv.data.jellyfinAuthHeader(deviceId, request.header("X-Emby-Token")))
                    .build()
            )
        }
        .apply {
            // CHỈ log ở debug — URL chứa ApiKey (token), log ở release là rò rỉ credential ra logcat
            if (io.satown.tv.BuildConfig.DEBUG) {
                addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            }
        }
        .build()
    return Retrofit.Builder()
        .baseUrl(base)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(JellyfinService::class.java)
}
