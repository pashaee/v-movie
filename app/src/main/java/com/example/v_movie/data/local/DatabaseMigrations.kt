package com.example.v_movie.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Adds the v3 cache/library tables. Column definitions match the exported Room schema
 * (`app/schemas/com.example.v_movie.data.local.AppDatabase/3.json`).
 */
val MIGRATION_2_3: Migration = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE `cached_movies` ADD COLUMN `type` TEXT NOT NULL DEFAULT 'movie'",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `cached_media` (" +
                "`mediaKey` TEXT NOT NULL, `mediaId` INTEGER NOT NULL, `type` TEXT NOT NULL, " +
                "`title` TEXT NOT NULL, `description` TEXT, `year` INTEGER, `imdb` REAL, " +
                "`posterUrl` TEXT, `coverUrl` TEXT, `genres` TEXT NOT NULL, " +
                "`sourcesJson` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`mediaKey`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `cached_seasons` (" +
                "`serieId` INTEGER NOT NULL, `payloadJson` TEXT NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`serieId`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `favorites` (" +
                "`mediaKey` TEXT NOT NULL, `mediaId` INTEGER NOT NULL, `type` TEXT NOT NULL, " +
                "`title` TEXT NOT NULL, `posterUrl` TEXT, `year` INTEGER, `imdb` REAL, " +
                "`addedAt` INTEGER NOT NULL, PRIMARY KEY(`mediaKey`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `watch_progress` (" +
                "`contentKey` TEXT NOT NULL, `mediaId` INTEGER NOT NULL, `type` TEXT NOT NULL, " +
                "`title` TEXT NOT NULL, `streamUrl` TEXT NOT NULL, `episodeId` INTEGER, " +
                "`episodeTitle` TEXT, `positionMs` INTEGER NOT NULL, `durationMs` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`contentKey`))",
        )
    }
}

/**
 * Adds the live TV channel cache (playlist channels are cached here with a TTL).
 */
val MIGRATION_3_4: Migration = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `cached_channels` (" +
                "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `streamUrl` TEXT NOT NULL, " +
                "`group` TEXT, `logoUrl` TEXT, `language` TEXT, `country` TEXT, " +
                "`source` TEXT NOT NULL, `position` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
    }
}

/**
 * Version 5:
 * - `cached_media` gets the country names of the item (the detail header shows them),
 * - `cached_channels` is partitioned per TV category: the primary key becomes
 *   (`category`, `id`). The old single-playlist rows cannot be attributed to a category
 *   (and are a disposable cache), so the table is recreated empty and repopulated on the
 *   next load of each category.
 */
val MIGRATION_4_5: Migration = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE `cached_media` ADD COLUMN `countries` TEXT NOT NULL DEFAULT ''",
        )
        db.execSQL("DROP TABLE IF EXISTS `cached_channels`")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `cached_channels` (" +
                "`category` TEXT NOT NULL, `id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                "`streamUrl` TEXT NOT NULL, `group` TEXT, `logoUrl` TEXT, `language` TEXT, " +
                "`country` TEXT, `source` TEXT NOT NULL, `position` INTEGER NOT NULL, " +
                "PRIMARY KEY(`category`, `id`))",
        )
    }
}

/**
 * Version 6 indexes the cache tables that grow with usage:
 * - `cached_movies(cacheKey, position)` serves the page read and the page pruning,
 * - `cached_movies(id, type)` serves the title look-up that recovers a missing detail entry,
 * - `cached_media(updatedAt)` serves the LRU pruning of the detail cache,
 * - `cached_channels(category, position)` serves the ordered channel list of a category.
 * Only indexes are added, so `favorites` and `watch_progress` stay exactly as they are.
 * Index names follow Room's `index_<table>_<columns>` convention (see schemas/…/6.json).
 */
val MIGRATION_5_6: Migration = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_cached_movies_cacheKey_position` " +
                "ON `cached_movies` (`cacheKey`, `position`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_cached_movies_id_type` " +
                "ON `cached_movies` (`id`, `type`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_cached_media_updatedAt` " +
                "ON `cached_media` (`updatedAt`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_cached_channels_category_position` " +
                "ON `cached_channels` (`category`, `position`)",
        )
    }
}
