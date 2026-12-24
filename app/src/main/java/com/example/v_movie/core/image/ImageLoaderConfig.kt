package com.example.v_movie.core.image

enum class ImagePixelFormat { ARGB_8888, RGB_565 }

/**
 * Coil tuning: low-RAM devices (including many Android TV boxes) get a smaller memory cache,
 * smaller disk cache, RGB_565 bitmaps (half the RAM per poster) and no crossfade animation.
 */
data class ImageLoaderConfig(
    val memoryCachePercent: Double,
    val diskCacheBytes: Long,
    val pixelFormat: ImagePixelFormat,
    val crossfade: Boolean,
)

fun imageLoaderConfig(lowRam: Boolean): ImageLoaderConfig = if (lowRam) {
    ImageLoaderConfig(
        memoryCachePercent = LOW_RAM_MEMORY_CACHE_PERCENT,
        diskCacheBytes = LOW_RAM_DISK_CACHE_BYTES,
        pixelFormat = ImagePixelFormat.RGB_565,
        crossfade = false,
    )
} else {
    ImageLoaderConfig(
        memoryCachePercent = DEFAULT_MEMORY_CACHE_PERCENT,
        diskCacheBytes = DEFAULT_DISK_CACHE_BYTES,
        pixelFormat = ImagePixelFormat.ARGB_8888,
        crossfade = true,
    )
}

const val DEFAULT_MEMORY_CACHE_PERCENT = 0.15
const val LOW_RAM_MEMORY_CACHE_PERCENT = 0.08
const val DEFAULT_DISK_CACHE_BYTES = 64L * 1024 * 1024
const val LOW_RAM_DISK_CACHE_BYTES = 48L * 1024 * 1024
