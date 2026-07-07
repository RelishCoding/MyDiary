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

    @Query("SELECT * FROM tags WHERE id = :id")
    suspend fun getTagById(id: Long): TagEntity?

    // ── Diary-Tag relations ────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDiaryTag(crossRef: DiaryTagCrossRef)

    @Query("DELETE FROM diary_tags WHERE diaryId = :diaryId")
    suspend fun deleteDiaryTagsForDiary(diaryId: Long)

    @Query("DELETE FROM diary_tags WHERE diaryId = :diaryId AND tagId = :tagId")
    suspend fun deleteDiaryTag(diaryId: Long, tagId: Long)

    @Query("SELECT COUNT(*) FROM diary_tags WHERE tagId = :tagId")
    suspend fun getDiaryCountForTag(tagId: Long): Int
}
