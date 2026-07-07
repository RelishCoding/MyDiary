package com.mydiary.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        DiaryEntity::class,
        TagEntity::class,
        DiaryTagCrossRef::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MyDiaryDatabase : RoomDatabase() {
    abstract fun diaryDao(): DiaryDao
    abstract fun tagDao(): TagDao

    companion object {
        const val DATABASE_NAME = "mydiary.db"
    }
}
