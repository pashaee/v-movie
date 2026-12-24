package com.example.v_movie.core.device

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Opens an external link (e.g. the Telegram channel from the side drawer) safely:
 * a missing browser/Telegram app never crashes the app.
 */
fun openExternalLink(context: Context, url: String) {
    if (url.isBlank()) return
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
