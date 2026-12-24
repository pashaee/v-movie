package com.example.v_movie.core.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.v_movie.core.network.ApiHosts
import com.example.v_movie.core.network.ImageUrlFallback

/** Each candidate URL is tried twice before moving on to the next host (light retry). */
private const val ATTEMPTS_PER_URL = 2

/**
 * Coil image with a light retry + host fallback: a transient failure retries the same URL once,
 * then the same path is tried on the remaining API hosts before giving up and showing [fallback]
 * (posters/channel logos fall back to their initial letter). The fallback chain is resolved
 * lazily on the UI thread only after an error, so it never blocks the main thread with network
 * work; the actual retries run on the shared OkHttp client with the cached DNS layer.
 */
@Composable
fun RemoteImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallback: @Composable () -> Unit = {},
) {
    val chain = remember(url) {
        if (url.isNullOrBlank()) {
            emptyList()
        } else {
            val candidates = listOf(url) + ImageUrlFallback.candidates(url, ApiHosts.hosts)
            candidates.flatMap { candidate -> List(ATTEMPTS_PER_URL) { candidate } }
        }
    }
    var attempt by remember(url) { mutableIntStateOf(0) }
    var failed by remember(url) { mutableStateOf(false) }

    if (chain.isEmpty() || failed) {
        fallback()
        return
    }

    AsyncImage(
        model = chain.getOrNull(attempt) ?: chain.last(),
        contentDescription = contentDescription,
        contentScale = contentScale,
        onError = {
            if (attempt < chain.lastIndex) {
                attempt += 1
            } else {
                failed = true
            }
        },
        modifier = modifier,
    )
}
