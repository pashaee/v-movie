package com.example.v_movie.core.di

import android.content.Context
import androidx.room.Room
import com.example.v_movie.data.local.AppDatabase
import com.example.v_movie.data.local.CachedCatalogDao
import com.example.v_movie.data.local.CachedChannelDao
import com.example.v_movie.data.local.CachedMediaDao
import com.example.v_movie.data.local.CachedMovieDao
import com.example.v_movie.data.local.LibraryDao
import com.example.v_movie.data.local.MIGRATION_2_3
import com.example.v_movie.data.local.MIGRATION_3_4
import com.example.v_movie.data.local.MIGRATION_4_5
import com.example.v_movie.data.local.MIGRATION_5_6
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private const val DATABASE_NAME = "vmovie.db"

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, DATABASE_NAME)
            .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
            // Only a downgrade (installing an older build) may drop data. A missing upgrade
            // migration must fail loudly instead of silently wiping the user's favorites and
            // watch progress, which live in this database next to the disposable catalog cache.
            .fallbackToDestructiveMigrationOnDowngrade(true)
            .build()

    @Provides
    @Singleton
    fun provideCachedMovieDao(database: AppDatabase): CachedMovieDao = database.cachedMovieDao()

    @Provides
    @Singleton
    fun provideCachedCatalogDao(database: AppDatabase): CachedCatalogDao = database.cachedCatalogDao()

    @Provides
    @Singleton
    fun provideCachedMediaDao(database: AppDatabase): CachedMediaDao = database.cachedMediaDao()

    @Provides
    @Singleton
    fun provideLibraryDao(database: AppDatabase): LibraryDao = database.libraryDao()

    @Provides
    @Singleton
    fun provideCachedChannelDao(database: AppDatabase): CachedChannelDao = database.cachedChannelDao()
}
