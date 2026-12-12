package com.mydiary.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 数据库迁移脚本的唯一入口，迁移逻辑集中在这里，不要散落到别处。
 *
 * 变更约定（改表结构时必须同步完成以下四步，缺一不可）：
 * 1. 修改实体后，把 [MyDiaryDatabase] 的 version 加 1；
 * 2. 在本文件新增一个 Migration 常量（命名 MIGRATION_<旧版本>_<新版本>），写明逐条 SQL；
 * 3. 把新常量加入 [ALL]；
 * 4. 重新构建，提交 app/schemas 下新生成的 <新版本>.json。
 *
 * 禁止使用 fallbackToDestructiveMigration：宁可构建期报错，也不能静默清空用户的日记数据。
 *
 * 当前 version = 2，[ALL] 中已有 1 → 2 的迁移脚本。
 * 后续新增迁移的写法示例：
 *
 * ```
 * val MIGRATION_2_3 = object : Migration(2, 3) {
 *     override fun migrate(db: SupportSQLiteDatabase) {
 *         db.execSQL("ALTER TABLE diaries ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
 *     }
 * }
 * ```
 */
object Migrations {

    /**
     * 1 → 2：diaries 增加软删除字段，支撑回收站。
     * 存量数据 isDeleted 默认为 0，即全部视为未删除，不会丢任何一篇日记。
     */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE diaries ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE diaries ADD COLUMN deletedAt INTEGER")
        }
    }

    val ALL: Array<Migration> = arrayOf(
        MIGRATION_1_2
    )
}
