package com.example.v_movie.data.repository

import com.example.v_movie.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Empty implementation for phase 1. Real authentication will be plugged in later
 * without changing the domain contract.
 */
@Singleton
class AuthRepositoryImpl @Inject constructor() : AuthRepository {

    override val isLoggedIn: Flow<Boolean> = flowOf(false)

    override suspend fun login(username: String, password: String): Result<Unit> =
        Result.failure(NotImplementedError("Authentication is planned for a later phase"))

    override suspend fun logout() = Unit
}
