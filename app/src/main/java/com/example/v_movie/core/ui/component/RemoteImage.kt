package com.example.v_movie.core.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import com.example.v_movie.core.di.AppNetworkEntryPoint
import com.example.v_movie.core.network.ApiHosts
import com.example.v_movie.core.network.HostHealth
import com.example.v_movie.core.network.ImageUrlFallback
import dagger.hilt.android.EntryPointAccessors
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Coil image with host fallback and a shared host-health cooldown.
 *
 * One request per URL: the shared OkHttp client already retries a dropped GET once
 * (`RetryInterceptor`), so the old "every URL twice" chain only doubled the traffic. When an API
 * host is cooling down (it just failed for another poster or channel logo) the other API hosts
 * are tried first, and every outcome is reported to the shared [HostHealth] so the whole grid
 * avoids a dead server. When nothing is left, [fallback] (the poster initial letter) is shown.
 */
@Composable
fun RemoteImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    fallback: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    val health = remember(context) {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            AppNetworkEntryPoint::class.java,
        ).hostHealth()
    }
    val chain = remember(url, health) {
        if (url.isNullOrBlank()) emptyList() else candidateChain(url, health)
    }
    var attempt by remember(url) { mutableIntStateOf(0) }
    var failed by remember(url) { mutableStateOf(false) }

    if (chain.isEmpty() || failed) {
        fallback()
        return
    }

    val currentUrl = chain.getOrNull(attempt) ?: chain.last()
    AsyncImage(
        model = currentUrl,
        contentDescription = contentDescription,
        contentScale = contentScale,
        alignment = alignment,
        onSuccess = { health.markHealthy(hostOf(currentUrl)) },
        onError = {
            health.markFailed(hostOf(currentUrl))
            if (attempt < chain.lastIndex) {
                attempt += 1
            } else {
                failed = true
            }
        },
        modifier = modifier,
    )
}

/** One URL per attempt; a host that is cooling down is offered last, the healthy ones first. */
private fun candidateChain(url: String, health: HostHealth): List<String> {
    val fallbacks = ImageUrlFallback.candidates(url, ApiHosts.hosts, health)
    val host = hostOf(url)
    return if (host.isNotEmpty() && health.isCoolingDown(host)) {
        fallbacks + url
    } else {
        listOf(url) + fallbacks
    }
}

private fun hostOf(url: String): String = url.toHttpUrlOrNull()?.host.orEmpty()
