package com.example.v_movie.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class MediaSource(
    val id: Int? = null,
    val quality: String? = null,
    val type: String? = null,
    val url: String = "",
) {
    val isPlayable: Boolean get() = url.isNotBlank()

    /** Label shown on source buttons; falls back to the file type when quality is missing. */
    val label: String get() = quality?.takeIf { it.isNotBlank() } ?: type.orEmpty()
}
