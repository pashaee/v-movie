package com.example.v_movie.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * Placeholder contract for the future authentication phase.
 * Kept in the domain layer so login can be added later without touching the architecture.
 */
interface AuthRepository {

    val isLoggedIn: Flow<Boolean>

    suspend fun login(username: String, password: String): Result<Unit>

    suspend fun logout()
}
