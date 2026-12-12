package com.mydiary.data.db

import androidx.room.migration.Migration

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
 * 当前 version = 1，尚无历史版本需要迁移，所以 [ALL] 为空。
 * 后续示例：
 *
 * ```
 * val MIGRATION_1_2 = object : Migration(1, 2) {
 *     override fun migrate(db: SupportSQLiteDatabase) {
 *         db.execSQL("ALTER TABLE diaries ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
 *     }
 * }
 * ```
 */
object Migrations {

    val ALL: Array<Migration> = arrayOf(
        // MIGRATION_1_2,
    )
}
