package com.photobooth.app.di

import android.content.Context
import androidx.room.Room
import com.photobooth.app.data.db.*
import com.photobooth.app.data.repository.MediaRepository
import com.photobooth.app.data.repository.SessionRepository
import com.photobooth.app.data.repository.TemplateRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "photobooth.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
            .build()

    @Provides fun provideMediaItemDao(db: AppDatabase): MediaItemDao = db.mediaItemDao()
    @Provides fun providePhotoTemplateDao(db: AppDatabase): PhotoTemplateDao = db.photoTemplateDao()
    @Provides fun provideBoothSessionDao(db: AppDatabase): BoothSessionDao = db.boothSessionDao()
}
