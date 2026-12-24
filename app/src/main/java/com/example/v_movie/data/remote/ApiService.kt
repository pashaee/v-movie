package com.example.v_movie.data.remote

import com.example.v_movie.BuildConfig
import com.example.v_movie.data.remote.dto.CountryDto
import com.example.v_movie.data.remote.dto.GenreDto
import com.example.v_movie.data.remote.dto.MovieDto
import com.example.v_movie.data.remote.dto.SearchResponseDto
import com.example.v_movie.data.remote.dto.SeasonDto
import com.example.v_movie.data.remote.dto.SerieDto
import retrofit2.http.GET
import retrofit2.http.Path

/**
 * Public API surface. The API key is read from BuildConfig (never hardcoded here)
 * and every response is a plain JSON array.
 */
interface ApiService {

    @GET("movie/by/filtres/{genreId}/{sort}/{page}/{key}/")
    suspend fun getMovies(
        @Path("genreId") genreId: Int,
        @Path("sort") sort: String,
        @Path("page") page: Int,
        @Path("key") key: String = BuildConfig.API_KEY,
    ): List<MovieDto>

    @GET("serie/by/filtres/{genreId}/{sort}/{page}/{key}/")
    suspend fun getSeries(
        @Path("genreId") genreId: Int,
        @Path("sort") sort: String,
        @Path("page") page: Int,
        @Path("key") key: String = BuildConfig.API_KEY,
    ): List<SerieDto>

    @GET("poster/by/filtres/0/{countryId}/{sort}/{page}/{key}/")
    suspend fun getMoviesByCountry(
        @Path("countryId") countryId: Int,
        @Path("sort") sort: String,
        @Path("page") page: Int,
        @Path("key") key: String = BuildConfig.API_KEY,
    ): List<MovieDto>

    /**
     * Retrofit encodes the path segment, so Persian queries and spaces are URL-encoded automatically.
     * The response is an object (`posters` + `channels`), not a plain array.
     */
    @GET("search/{query}/{key}/")
    suspend fun search(
        @Path("query") query: String,
        @Path("key") key: String = BuildConfig.API_KEY,
    ): SearchResponseDto

    @GET("genre/all/{key}/")
    suspend fun getGenres(
        @Path("key") key: String = BuildConfig.API_KEY,
    ): List<GenreDto>

    @GET("country/all/{key}/")
    suspend fun getCountries(
        @Path("key") key: String = BuildConfig.API_KEY,
    ): List<CountryDto>

    @GET("season/by/serie/{serieId}/{key}/")
    suspend fun getSeasons(
        @Path("serieId") serieId: Int,
        @Path("key") key: String = BuildConfig.API_KEY,
    ): List<SeasonDto>
}
