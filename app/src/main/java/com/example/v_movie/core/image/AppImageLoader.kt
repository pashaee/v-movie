package com.example.v_movie.core.image

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import okhttp3.OkHttpClient

/**
 * Coil loader with bounded caches: 15% of RAM + 64 MB disk on normal devices, and a lighter
 * profile (8% RAM, 48 MB disk, RGB_565 bitmaps, no crossfade) on low-RAM devices such as
 * Android TV boxes to avoid OOM while scrolling posters and channel logos.
 *
 * When [httpClient] is provided (the app playlist/image client: DNS cache + light retry) it is
 * reused for every image request, so channel logos resolve through the same cached DNS layer.
 */
fun buildAppImageLoader(
    context: Context,
    httpClient: OkHttpClient? = null,
): ImageLoader {
    val config = imageLoaderConfig(isLowRamDevice(context))
    val builder = ImageLoader.Builder(context)
        .memoryCache {
            MemoryCache.Builder(context)
                .maxSizePercent(config.memoryCachePercent)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(context.cacheDir.resolve("image_cache"))
                .maxSizeBytes(config.diskCacheBytes)
                .build()
        }
        .bitmapConfig(config.pixelFormat.toBitmapConfig())
        .crossfade(config.crossfade)
    if (httpClient != null) {
        builder.okHttpClient(httpClient)
    }
    return builder.build()
}

private fun isLowRamDevice(context: Context): Boolean {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    return activityManager?.isLowRamDevice == true
}

private fun ImagePixelFormat.toBitmapConfig(): Bitmap.Config = when (this) {
    ImagePixelFormat.ARGB_8888 -> Bitmap.Config.ARGB_8888
    ImagePixelFormat.RGB_565 -> Bitmap.Config.RGB_565
}
