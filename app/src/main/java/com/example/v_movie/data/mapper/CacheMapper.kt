package com.example.v_movie.data.mapper

import com.example.v_movie.data.local.CachedMovieEntity
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.Movie

private const val GENRE_SEPARATOR = "|"

fun Movie.toEntity(cacheKey: String, position: Int): CachedMovieEntity = CachedMovieEntity(
    cacheId = "$cacheKey-$id",
    cacheKey = cacheKey,
    position = position,
    id = id,
    title = title,
    posterUrl = posterUrl,
    coverUrl = coverUrl,
    year = year,
    imdb = imdb,
    genres = genres.joinToString(GENRE_SEPARATOR),
    streamUrl = streamUrl,
    type = type.apiValue,
)

fun CachedMovieEntity.toDomain(): Movie = Movie(
    id = id,
    title = title,
    posterUrl = posterUrl,
    coverUrl = coverUrl,
    year = year,
    imdb = imdb,
    genres = if (genres.isBlank()) emptyList() else genres.split(GENRE_SEPARATOR),
    streamUrl = streamUrl,
    type = CatalogType.fromApi(type),
)
