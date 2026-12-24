package io.satown.tv

import android.app.Application
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import okhttp3.OkHttpClient

class SatownApp : Application() {

    override fun onCreate() {
        super.onCreate()

        // api_key đã được bake vào từng image URL trong JellyfinRepository.toMovie()
        // nên Coil chỉ cần OkHttpClient chuẩn, không cần interceptor auth
        val imageLoader = ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(256L * 1024 * 1024)
                    .build()
            }
            .okHttpClient { io.satown.tv.data.SatownHttp.base }
            .crossfade(true)
            .build()

        Coil.setImageLoader(imageLoader)
    }
}
