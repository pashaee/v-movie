package com.example.v_movie.core.device

import com.example.v_movie.BuildConfig
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Test

class TelegramChannelTest {

    @Test
    fun `telegram channel points to the Vmoviee account`() {
        val url = BuildConfig.TELEGRAM_CHANNEL_URL.toHttpUrl()

        assertEquals("https://t.me/Vmoviee", BuildConfig.TELEGRAM_CHANNEL_URL)
        assertEquals("https", url.scheme)
        assertEquals("t.me", url.host)
        assertEquals("/Vmoviee", url.encodedPath)
    }
}
