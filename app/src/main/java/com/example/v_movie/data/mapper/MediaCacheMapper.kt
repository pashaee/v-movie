package com.example.v_movie.data.mapper

import com.example.v_movie.data.local.CachedMediaEntity
import com.example.v_movie.data.local.FavoriteEntity
import com.example.v_movie.data.local.WatchProgressEntity
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.FavoriteMedia
import com.example.v_movie.domain.model.MediaDetail
import com.example.v_movie.domain.model.MediaSource
import com.example.v_movie.domain.model.Season
import com.example.v_movie.domain.model.WatchProgress
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val GENRE_SEPARATOR = "|"

private val cacheJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

fun MediaDetail.mediaKey(): String = "${type.apiValue}_$id"

fun MediaDetail.toCacheEntity(updatedAt: Long): CachedMediaEntity = CachedMediaEntity(
    mediaKey = mediaKey(),
    mediaId = id,
    type = type.apiValue,
    title = title,
    description = description,
    year = year,
    imdb = imdb,
    posterUrl = posterUrl,
    coverUrl = coverUrl,
    genres = genres.joinToString(GENRE_SEPARATOR),
    sourcesJson = cacheJson.encodeToString(sources),
    updatedAt = updatedAt,
    countries = countries.joinToString(GENRE_SEPARATOR),
)

fun CachedMediaEntity.toDomain(): MediaDetail = MediaDetail(
    id = mediaId,
    type = CatalogType.fromApi(type),
    title = title,
    description = description,
    year = year,
    imdb = imdb,
    posterUrl = posterUrl,
    coverUrl = coverUrl,
    genres = if (genres.isBlank()) emptyList() else genres.split(GENRE_SEPARATOR),
    sources = runCatching { cacheJson.decodeFromString<List<MediaSource>>(sourcesJson) }
        .getOrDefault(emptyList()),
    countries = if (countries.isBlank()) emptyList() else countries.split(GENRE_SEPARATOR),
)

fun encodeSeasons(seasons: List<Season>): String = cacheJson.encodeToString(seasons)

fun decodeSeasons(payload: String): List<Season> =
    runCatching { cacheJson.decodeFromString<List<Season>>(payload) }.getOrDefault(emptyList())

fun MediaDetail.toFavoriteEntity(addedAt: Long): FavoriteEntity = FavoriteEntity(
    mediaKey = mediaKey(),
    mediaId = id,
    type = type.apiValue,
    title = title,
    posterUrl = posterUrl,
    year = year,
    imdb = imdb,
    addedAt = addedAt,
)

fun FavoriteEntity.toDomain(): FavoriteMedia = FavoriteMedia(
    id = mediaId,
    type = CatalogType.fromApi(type),
    title = title,
    posterUrl = posterUrl,
    year = year,
    imdb = imdb,
    addedAt = addedAt,
)

fun WatchProgress.toEntity(): WatchProgressEntity = WatchProgressEntity(
    contentKey = contentKey,
    mediaId = mediaId,
    type = type.apiValue,
    title = title,
    streamUrl = streamUrl,
    episodeId = episodeId,
    episodeTitle = episodeTitle,
    positionMs = positionMs,
    durationMs = durationMs,
    updatedAt = updatedAt,
)

fun WatchProgressEntity.toDomain(): WatchProgress = WatchProgress(
    contentKey = contentKey,
    mediaId = mediaId,
    type = CatalogType.fromApi(type),
    title = title,
    streamUrl = streamUrl,
    episodeId = episodeId,
    episodeTitle = episodeTitle,
    positionMs = positionMs,
    durationMs = durationMs,
    updatedAt = updatedAt,
)

