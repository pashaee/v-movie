package com.example.v_movie.data.mapper

import com.example.v_movie.data.local.CachedChannelEntity
import com.example.v_movie.data.remote.dto.SearchChannelDto
import com.example.v_movie.domain.model.Channel
import com.example.v_movie.domain.model.ChannelSource

fun Channel.toEntity(categoryId: String, position: Int): CachedChannelEntity = CachedChannelEntity(
    category = categoryId,
    id = id,
    name = name,
    streamUrl = streamUrl,
    group = group,
    logoUrl = logoUrl,
    language = language,
    country = country,
    source = source.apiValue,
    position = position,
)

fun CachedChannelEntity.toDomain(): Channel = Channel(
    id = id,
    name = name,
    streamUrl = streamUrl,
    group = group,
    logoUrl = logoUrl,
    language = language,
    country = country,
    source = ChannelSource.entries.firstOrNull { it.apiValue == source } ?: ChannelSource.M3U,
)

/**
 * Maps an API search channel. Entries without a name or stream URL are dropped.
 */
fun SearchChannelDto.toDomain(): Channel? {
    val displayName = (title ?: this.name)?.trim().orEmpty()
    val streamUrl = (url ?: stream)?.trim().orEmpty()
    if (displayName.isEmpty() || streamUrl.isEmpty()) return null

    return Channel(
        id = streamUrl,
        name = displayName,
        streamUrl = streamUrl,
        group = (group ?: category)?.takeIf { it.isNotBlank() },
        logoUrl = (logo ?: image)?.takeIf { it.isNotBlank() },
        language = language?.takeIf { it.isNotBlank() },
        country = country?.takeIf { it.isNotBlank() },
        source = ChannelSource.SEARCH,
    )
}
