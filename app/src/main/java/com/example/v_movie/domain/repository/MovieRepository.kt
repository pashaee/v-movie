package com.example.v_movie.domain.repository

import com.example.v_movie.domain.model.CatalogPage
import com.example.v_movie.domain.model.CatalogQuery
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.Country
import com.example.v_movie.domain.model.Genre
import com.example.v_movie.domain.model.MediaDetail
import com.example.v_movie.domain.model.Movie
import com.example.v_movie.domain.model.Season

/**
 * Single entry point for catalog data. Implementations live in the data layer
 * and hide server failover, caching and DTO mapping from the UI.
 */
interface MovieRepository {

    /**
     * Remote-first page load; falls back to the Room cache when the network fails.
     */
    suspend fun getCatalogPage(query: CatalogQuery): Result<CatalogPage>

    /**
     * Cache-only read used to paint the UI immediately on weak connections.
     */
    suspend fun getCachedCatalogPage(query: CatalogQuery): List<Movie>

    /**
     * Full metadata (description + playable sources) of an item previously seen in a catalog page.
     * The API exposes no single-item endpoint, so this is served from the local media cache.
     */
    suspend fun getMediaDetail(id: Int, type: CatalogType): MediaDetail?

    suspend fun getGenres(forceRefresh: Boolean = false): Result<List<Genre>>

    suspend fun getCountries(forceRefresh: Boolean = false): Result<List<Country>>

    suspend fun search(query: String): Result<List<Movie>>

    suspend fun getSeasons(serieId: Int, forceRefresh: Boolean = false): Result<List<Season>>
}

