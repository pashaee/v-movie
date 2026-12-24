package com.example.v_movie.data.remote

import com.example.v_movie.BuildConfig
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Verifies the real Retrofit/OkHttp URL construction: Persian queries and spaces
 * must reach `search/{query}/{key}/` properly URL-encoded.
 */
class SearchApiUrlEncodingTest {

    private val capturedUrls = mutableListOf<String>()

    private val json = Json { ignoreUnknownKeys = true }

    private val api: ApiService = Retrofit.Builder()
        .baseUrl("https://api.example.test/api/")
        .client(
            OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val request: Request = chain.request()
                    capturedUrls += request.url.toString()
                    Response.Builder()
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body("""{"posters":[]}""".toResponseBody("application/json".toMediaType()))
                        .build()
                }
                .build(),
        )
        .addConverterFactory(
            json.asConverterFactory("application/json".toMediaType()),
        )
        .build()
        .create(ApiService::class.java)

    @Test
    fun `persian query with spaces is url encoded in the search path`() = runTest {
        api.search("فیلم تست")

        val encoded = "%D9%81%DB%8C%D9%84%D9%85%20%D8%AA%D8%B3%D8%AA"
        assertEquals(
            "https://api.example.test/api/search/$encoded/${BuildConfig.API_KEY}/",
            capturedUrls.single(),
        )
    }

    @Test
    fun `english query with space is url encoded`() = runTest {
        api.search("the matrix")

        assertEquals(
            "https://api.example.test/api/search/the%20matrix/${BuildConfig.API_KEY}/",
            capturedUrls.single(),
        )
    }
}
