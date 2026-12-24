package com.example.v_movie.domain.model

data class FavoriteMedia(
    val id: Int,
    val type: CatalogType,
    val title: String,
    val posterUrl: String?,
    val year: Int?,
    val imdb: Double?,
    val addedAt: Long,
) {
    val mediaKey: String get() = mediaKey(type, id)

    companion object {
        fun mediaKey(type: CatalogType, id: Int): String = "${type.apiValue}_$id"
    }
}
