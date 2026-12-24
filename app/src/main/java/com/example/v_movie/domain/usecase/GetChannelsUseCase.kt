package com.example.v_movie.domain.usecase

import com.example.v_movie.domain.model.ChannelList
import com.example.v_movie.domain.model.TvCategory
import com.example.v_movie.domain.repository.TvRepository
import javax.inject.Inject

class GetChannelsUseCase @Inject constructor(
    private val repository: TvRepository,
) {

    suspend operator fun invoke(
        category: TvCategory,
        forceRefresh: Boolean = false,
    ): Result<ChannelList> = repository.getChannels(category, forceRefresh)
}
