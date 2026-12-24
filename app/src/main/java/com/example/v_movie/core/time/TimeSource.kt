package com.example.v_movie.core.time

/**
 * Injectable wall clock so TTL logic can be unit tested.
 */
fun interface TimeSource {

    fun now(): Long
}
