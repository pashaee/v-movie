package com.example.v_movie.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface CachedCatalogDao {

    @Query("SELECT * FROM cached_genres ORDER BY position ASC")
    suspend fun getGenres(): List<CachedGenreEntity>

    @Upsert
    suspend fun upsertGenres(genres: List<CachedGenreEntity>)

    @Query("DELETE FROM cached_genres")
    suspend fun clearGenres()

    @Query("SELECT * FROM cached_countries ORDER BY position ASC")
    suspend fun getCountries(): List<CachedCountryEntity>

    @Upsert
    suspend fun upsertCountries(countries: List<CachedCountryEntity>)

    @Query("DELETE FROM cached_countries")
    suspend fun clearCountries()

    @Query("SELECT updatedAt FROM cache_metadata WHERE `key` = :key")
    suspend fun getUpdatedAt(key: String): Long?

    @Upsert
    suspend fun upsertMetadata(metadata: CacheMetadataEntity)
}
