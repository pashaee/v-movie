package com.example.v_movie.core.cache

import android.content.Context
import java.io.File

/**
 * Trims the app cache directory when the app starts: stale temp/partial files are removed and
 * the remaining ones are reduced to the size budget (oldest first). The Coil image cache keeps
 * its own LRU/disk bounds, so its folder is skipped here.
 */
object TempCacheCleaner {

    private val PROTECTED_DIRS = setOf("image_cache")

    fun clean(context: Context, limits: CacheLimits, now: Long = System.currentTimeMillis()) {
        runCatching {
            val root = context.cacheDir ?: return
            val files = root.walkTopDown()
                .onEnter { dir -> dir == root || dir.name !in PROTECTED_DIRS }
                .filter { file -> file.isFile }
                .toList()
            if (files.isEmpty()) return
            val entries = files.map { file ->
                TempFileEntry(
                    path = file.relativeTo(root).path,
                    sizeBytes = file.length(),
                    lastModifiedMs = file.lastModified(),
                )
            }
            CacheJanitor.selectForDeletion(entries, now, limits).forEach { path ->
                File(root, path).delete()
            }
        }
    }
}
