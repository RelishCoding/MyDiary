package com.mydiary.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        DiaryEntity::class,
        TagEntity::class,
        DiaryTagCrossRef::class
    ],
    version = 2,
    // schema 会导出到 app/schemas 并随代码提交，用于比对表结构变更与编写迁移脚本
    exportSchema = true
)
abstract class MyDiaryDatabase : RoomDatabase() {
    abstract fun diaryDao(): DiaryDao
    abstract fun tagDao(): TagDao

    companion object {
        const val DATABASE_NAME = "mydiary.db"
    }
}
