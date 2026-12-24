package com.example.v_movie.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Version 3 adds the detail/seasons cache and the library tables (favorites + watch progress).
 * Version 4 adds the live TV channel cache.
 * Version 5 adds the country names to the media cache and partitions the channel cache per
 * TV category (the category id is part of the primary key).
 * Migrations are provided explicitly in [DatabaseMigrations].
 */
@Database(
    entities = [
        CachedMovieEntity::class,
        CachedGenreEntity::class,
        CachedCountryEntity::class,
        CacheMetadataEntity::class,
        CachedMediaEntity::class,
        CachedSeasonsEntity::class,
        FavoriteEntity::class,
        WatchProgressEntity::class,
        CachedChannelEntity::class,
    ],
    version = 5,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun cachedMovieDao(): CachedMovieDao

    abstract fun cachedCatalogDao(): CachedCatalogDao

    abstract fun cachedMediaDao(): CachedMediaDao

    abstract fun libraryDao(): LibraryDao

    abstract fun cachedChannelDao(): CachedChannelDao
}

