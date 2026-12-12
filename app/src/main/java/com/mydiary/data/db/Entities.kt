package com.mydiary.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "diaries")
data class DiaryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String = "",
    val content: String = "",
    val date: String,          // yyyy-MM-dd — the diary date (not necessarily creation date)
    val mood: String = "",     // mood emoji or key
    val weather: String = "",  // weather emoji or key
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    // defaultValue 必须与 MIGRATION_1_2 中的 DEFAULT 0 保持一致，否则升级时 schema 校验会失败
    @ColumnInfo(defaultValue = "0")
    val isDeleted: Boolean = false,   // 软删除标记：true 表示已移入回收站
    val deletedAt: Long? = null       // 移入回收站的时间戳，未删除为 null
)

@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val color: String = "#8E6CFF"
)

@Entity(
    tableName = "diary_tags",
    primaryKeys = ["diaryId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = DiaryEntity::class,
            parentColumns = ["id"],
            childColumns = ["diaryId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tagId")]
)
data class DiaryTagCrossRef(
    val diaryId: Long,
    val tagId: Long
)
