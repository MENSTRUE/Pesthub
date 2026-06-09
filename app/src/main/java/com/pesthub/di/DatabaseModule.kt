package com.pesthub.di

import android.content.Context
import androidx.room.Room
import com.pesthub.data.repository.PestHubDatabase
import com.pesthub.data.repository.PestRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): PestHubDatabase =
        Room.databaseBuilder(
            context,
            PestHubDatabase::class.java,
            PestHubDatabase.DATABASE_NAME
        )
            .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
            .build()

    @Provides
    @Singleton
    fun providePestRepository(
        @ApplicationContext context: Context,
        db: PestHubDatabase
    ): PestRepository = PestRepository(context, db)
}