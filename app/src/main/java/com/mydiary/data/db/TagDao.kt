package com.mydiary.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTag(tag: TagEntity): Long

    @Update
    suspend fun updateTag(tag: TagEntity)

    @Delete
    suspend fun deleteTag(tag: TagEntity)

    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun getAllTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun getTagByName(name: String): TagEntity?

    /** 重名校验用：排除 [excludeId] 自身，编辑标签时改回原名不算冲突 */
    @Query("SELECT * FROM tags WHERE name = :name AND id != :excludeId LIMIT 1")
    suspend fun getTagByNameExcludingId(name: String, excludeId: Long): TagEntity?

    @Query("SELECT * FROM tags WHERE id = :id")
    suspend fun getTagById(id: Long): TagEntity?

    // ── Diary-Tag relations ────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDiaryTag(crossRef: DiaryTagCrossRef)

    @Query("DELETE FROM diary_tags WHERE diaryId = :diaryId")
    suspend fun deleteDiaryTagsForDiary(diaryId: Long)

    @Query("DELETE FROM diary_tags WHERE diaryId = :diaryId AND tagId = :tagId")
    suspend fun deleteDiaryTag(diaryId: Long, tagId: Long)

    // 只统计未删除日记，回收站里的不计入标签篇数
    @Query("""
        SELECT COUNT(*) FROM diary_tags AS dt
        INNER JOIN diaries AS d ON d.id = dt.diaryId
        WHERE dt.tagId = :tagId AND d.isDeleted = 0
    """)
    suspend fun getDiaryCountForTag(tagId: Long): Int
}
