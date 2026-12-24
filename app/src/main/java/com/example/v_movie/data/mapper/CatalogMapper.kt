package com.example.v_movie.data.mapper

import com.example.v_movie.data.local.CachedCountryEntity
import com.example.v_movie.data.local.CachedGenreEntity
import com.example.v_movie.domain.model.Country
import com.example.v_movie.domain.model.Genre

fun Genre.toEntity(position: Int): CachedGenreEntity =
    CachedGenreEntity(id = id, title = title, position = position)

fun CachedGenreEntity.toDomain(): Genre = Genre(id = id, title = title)

fun Country.toEntity(position: Int): CachedCountryEntity =
    CachedCountryEntity(id = id, title = title, imageUrl = imageUrl, position = position)

fun CachedCountryEntity.toDomain(): Country =
    Country(id = id, title = title, imageUrl = imageUrl)
