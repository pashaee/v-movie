package com.example.v_movie.data.local

import com.example.v_movie.domain.model.CatalogQuery
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.MovieSort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class CacheKeyFactoryTest {

    @Test
    fun `default query produces stable key`() {
        assertEquals("catalog_movie_g0_c0_created_p0", CacheKeyFactory.catalogKey(CatalogQuery()))
    }

    @Test
    fun `key encodes type genre country sort and page`() {
        val query = CatalogQuery(
            type = CatalogType.SERIES,
            genreId = 4,
            countryId = 12,
            sort = MovieSort.IMDB,
            page = 3,
        )
        assertEquals("catalog_serie_g4_c12_imdb_p3", CacheKeyFactory.catalogKey(query))
    }

    @Test
    fun `every filter dimension changes the key`() {
        val base = CatalogQuery()
        val baseKey = CacheKeyFactory.catalogKey(base)

        assertNotEquals(baseKey, CacheKeyFactory.catalogKey(base.copy(type = CatalogType.SERIES)))
        assertNotEquals(baseKey, CacheKeyFactory.catalogKey(base.copy(genreId = 7)))
        assertNotEquals(baseKey, CacheKeyFactory.catalogKey(base.copy(countryId = 3)))
        assertNotEquals(baseKey, CacheKeyFactory.catalogKey(base.copy(sort = MovieSort.YEAR)))
        assertNotEquals(baseKey, CacheKeyFactory.catalogKey(base.copy(page = 1)))
    }

    @Test
    fun `same query always maps to the same key`() {
        val query = CatalogQuery(genreId = 2, sort = MovieSort.IMDB, page = 5)
        assertEquals(CacheKeyFactory.catalogKey(query), CacheKeyFactory.catalogKey(query.copy()))
    }

    @Test
    fun `every tv category gets its own ttl metadata key`() {
        val keys = listOf("persian", "irib", "news", "movies", "sports", "music", "entertainment", "kids")
            .map { CacheKeyFactory.channelMetaKey(it) }

        assertEquals(8, keys.toSet().size)
        assertEquals("channels_m3u_persian", CacheKeyFactory.channelMetaKey("persian"))
    }
}
