package com.example.v_movie.domain.usecase

import com.example.v_movie.domain.model.Channel
import com.example.v_movie.domain.repository.TvRepository
import javax.inject.Inject

class SearchChannelsUseCase @Inject constructor(
    private val repository: TvRepository,
) {

    suspend operator fun invoke(query: String): Result<List<Channel>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return Result.success(emptyList())
        return repository.searchChannels(trimmed)
    }
}
