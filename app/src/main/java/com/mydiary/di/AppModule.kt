package com.mydiary.di

import android.content.Context
import androidx.room.Room
import com.mydiary.data.db.DiaryDao
import com.mydiary.data.db.Migrations
import com.mydiary.data.db.MyDiaryDatabase
import com.mydiary.data.db.TagDao
import com.mydiary.data.repository.DiaryRepository
import com.mydiary.data.settings.SettingsDataStore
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
    fun provideDatabase(@ApplicationContext context: Context): MyDiaryDatabase {
        return Room.databaseBuilder(
            context,
            MyDiaryDatabase::class.java,
            MyDiaryDatabase.DATABASE_NAME
        )
            // 显式注册迁移脚本；故意不加 fallbackToDestructiveMigration，避免丢数据
            .addMigrations(*Migrations.ALL)
            .build()
    }

    @Provides
    fun provideDiaryDao(db: MyDiaryDatabase): DiaryDao = db.diaryDao()

    @Provides
    fun provideTagDao(db: MyDiaryDatabase): TagDao = db.tagDao()

    @Provides
    @Singleton
    fun provideDiaryRepository(
        diaryDao: DiaryDao,
        tagDao: TagDao
    ): DiaryRepository = DiaryRepository(diaryDao, tagDao)

    @Provides
    @Singleton
    fun provideSettingsDataStore(@ApplicationContext context: Context): SettingsDataStore {
        return SettingsDataStore(context)
    }
}
