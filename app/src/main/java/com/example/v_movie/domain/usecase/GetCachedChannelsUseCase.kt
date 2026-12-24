package com.example.v_movie.domain.usecase

import com.example.v_movie.domain.model.Channel
import com.example.v_movie.domain.model.TvCategory
import com.example.v_movie.domain.repository.TvRepository
import javax.inject.Inject

/**
 * Cache-only read of one TV category so the channel grid is painted instantly on weak
 * connections.
 */
class GetCachedChannelsUseCase @Inject constructor(
    private val repository: TvRepository,
) {

    suspend operator fun invoke(category: TvCategory): List<Channel> =
        repository.getCachedChannels(category)
}
