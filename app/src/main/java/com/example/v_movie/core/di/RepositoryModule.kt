package com.example.v_movie.core.di

import com.example.v_movie.data.remote.M3uPlaylistProvider
import com.example.v_movie.data.remote.PlaylistProvider
import com.example.v_movie.data.repository.AuthRepositoryImpl
import com.example.v_movie.data.repository.LibraryRepositoryImpl
import com.example.v_movie.data.repository.MovieRepositoryImpl
import com.example.v_movie.data.repository.TvRepositoryImpl
import com.example.v_movie.domain.repository.AuthRepository
import com.example.v_movie.domain.repository.LibraryRepository
import com.example.v_movie.domain.repository.MovieRepository
import com.example.v_movie.domain.repository.TvRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindMovieRepository(impl: MovieRepositoryImpl): MovieRepository

    @Binds
    @Singleton
    abstract fun bindLibraryRepository(impl: LibraryRepositoryImpl): LibraryRepository

    @Binds
    @Singleton
    abstract fun bindTvRepository(impl: TvRepositoryImpl): TvRepository

    @Binds
    @Singleton
    abstract fun bindPlaylistProvider(impl: M3uPlaylistProvider): PlaylistProvider

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository
}
