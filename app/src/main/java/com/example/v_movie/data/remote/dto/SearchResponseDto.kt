package com.example.v_movie.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * Response of `search/{query}/{key}/`: an object with `posters` (movies and series mixed,
 * distinguished by [MovieDto.type]) and `channels` (IPTV results, unused for now).
 */
@Serializable
data class SearchResponseDto(
    val posters: List<MovieDto> = emptyList(),
    val channels: List<SearchChannelDto> = emptyList(),
)
