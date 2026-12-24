package com.example.v_movie.core.download

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment

/** Result of trying to start a media download. */
enum class DownloadResult { STARTED, UNSUPPORTED_URL, FAILED }

/**
 * Starts a system download (with the DownloadManager notification showing progress) for
 * direct media links. HLS playlists and invalid links are rejected before touching the
 * DownloadManager so the UI can show a clear message.
 */
class MediaDownloader(private val context: Context) {

    fun download(url: String?, title: String): DownloadResult {
        if (!DownloadRules.isDirectDownloadUrl(url)) return DownloadResult.UNSUPPORTED_URL
        val targetUrl = url ?: return DownloadResult.UNSUPPORTED_URL

        return runCatching {
            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                ?: return DownloadResult.FAILED
            val request = DownloadManager.Request(Uri.parse(targetUrl))
                .setTitle(title.ifBlank { DownloadRules.fileName(targetUrl) })
                .setDescription(title)
                .setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED,
                )
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
                .setDestinationInExternalFilesDir(
                    context,
                    Environment.DIRECTORY_DOWNLOADS,
                    DownloadRules.fileName(targetUrl),
                )
            manager.enqueue(request)
            DownloadResult.STARTED
        }.getOrDefault(DownloadResult.FAILED)
    }
}
