package com.example.v_movie.data.mapper

import com.example.v_movie.data.remote.dto.CountryDto
import com.example.v_movie.data.remote.dto.EpisodeDto
import com.example.v_movie.data.remote.dto.GenreDto
import com.example.v_movie.data.remote.dto.MovieDto
import com.example.v_movie.data.remote.dto.SeasonDto
import com.example.v_movie.data.remote.dto.SerieDto
import com.example.v_movie.data.remote.dto.SourceDto
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.Country
import com.example.v_movie.domain.model.Episode
import com.example.v_movie.domain.model.Genre
import com.example.v_movie.domain.model.MediaDetail
import com.example.v_movie.domain.model.MediaSource
import com.example.v_movie.domain.model.Movie
import com.example.v_movie.domain.model.Season

fun MovieDto.toDomain(): Movie = Movie(
    id = id,
    title = title,
    posterUrl = image,
    coverUrl = cover,
    year = year,
    imdb = imdb,
    genres = genres.map { it.title },
    streamUrl = sources.firstPlayableUrl(),
    type = CatalogType.fromApi(type),
)

fun SerieDto.toDomain(): Movie = Movie(
    id = id,
    title = title,
    posterUrl = image,
    coverUrl = cover,
    year = year,
    imdb = imdb,
    genres = genres.map { it.title },
    streamUrl = null,
    type = CatalogType.SERIES,
)

fun MovieDto.toDetail(): MediaDetail = MediaDetail(
    id = id,
    type = CatalogType.fromApi(type),
    title = title,
    description = description,
    year = year,
    imdb = imdb,
    posterUrl = image,
    coverUrl = cover,
    genres = genres.map { it.title },
    sources = sources.map { it.toDomain() },
    countries = country.map { it.title }.filter { it.isNotBlank() },
)

fun SerieDto.toDetail(): MediaDetail = MediaDetail(
    id = id,
    type = CatalogType.SERIES,
    title = title,
    description = description,
    year = year,
    imdb = imdb,
    posterUrl = image,
    coverUrl = cover,
    genres = genres.map { it.title },
    sources = emptyList(),
    countries = country.map { it.title }.filter { it.isNotBlank() },
)

fun SourceDto.toDomain(): MediaSource = MediaSource(
    id = id,
    quality = quality,
    type = type,
    url = url,
)

fun SeasonDto.toDomain(): Season = Season(
    id = id,
    title = title,
    episodes = episodes.map { it.toDomain() },
)

fun EpisodeDto.toDomain(): Episode = Episode(
    id = id,
    title = title,
    streamUrl = sources.firstPlayableUrl(),
)

fun GenreDto.toDomain(): Genre = Genre(id = id, title = title)

fun CountryDto.toDomain(): Country = Country(id = id, title = title, imageUrl = image)

private fun List<SourceDto>.firstPlayableUrl(): String? =
    firstOrNull { it.url.isNotBlank() }?.url
