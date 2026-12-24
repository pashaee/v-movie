package com.example.v_movie.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * Channel entry of the API search response. Field names are kept tolerant because the
 * backend exposes channels only for some queries; blank entries are skipped by the mapper.
 */
@Serializable
data class SearchChannelDto(
    val id: Int? = null,
    val title: String? = null,
    val name: String? = null,
    val logo: String? = null,
    val image: String? = null,
    val url: String? = null,
    val stream: String? = null,
    val group: String? = null,
    val category: String? = null,
    val language: String? = null,
    val country: String? = null,
)
