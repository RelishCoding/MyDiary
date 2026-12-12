package com.mydiary.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DiaryDao {

    // ── Diary CRUD ──────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDiary(diary: DiaryEntity): Long

    @Update
    suspend fun updateDiary(diary: DiaryEntity)

    // ── 回收站（软删除）──────────────────────────────────────

    @Query("UPDATE diaries SET isDeleted = 1, deletedAt = :deletedAt WHERE id = :diaryId AND isDeleted = 0")
    suspend fun softDeleteDiary(diaryId: Long, deletedAt: Long)

    @Query("UPDATE diaries SET isDeleted = 0, deletedAt = NULL WHERE id = :diaryId AND isDeleted = 1")
    suspend fun restoreDiary(diaryId: Long)

    // 彻底删除只对回收站中的日记生效，避免误删正常数据
    @Query("DELETE FROM diaries WHERE id = :diaryId AND isDeleted = 1")
    suspend fun deleteTrashedDiary(diaryId: Long)

    @Query("DELETE FROM diaries WHERE isDeleted = 1")
    suspend fun emptyTrash()

    @Transaction
    @Query("SELECT * FROM diaries WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    fun getTrashedDiariesWithTags(): Flow<List<DiaryWithTags>>

    @Query("SELECT COUNT(*) FROM diaries WHERE isDeleted = 1")
    fun getTrashedCount(): Flow<Int>

    // ── Queries（以下均不含回收站中的日记）───────────────────

    @Transaction
    @Query("SELECT * FROM diaries WHERE isDeleted = 0 ORDER BY date DESC, updatedAt DESC")
    fun getAllDiariesWithTags(): Flow<List<DiaryWithTags>>

    @Transaction
    @Query("SELECT * FROM diaries WHERE date = :date AND isDeleted = 0 ORDER BY updatedAt DESC")
    fun getDiariesByDate(date: String): Flow<List<DiaryWithTags>>

    @Transaction
    @Query("SELECT * FROM diaries WHERE id = :id AND isDeleted = 0")
    suspend fun getDiaryWithTagsById(id: Long): DiaryWithTags?

    @Query("SELECT DISTINCT date FROM diaries WHERE isDeleted = 0")
    fun getAllDates(): Flow<List<String>>

    @Transaction
    @Query("""
        SELECT * FROM diaries
        WHERE (title LIKE '%' || :keyword || '%'
           OR content LIKE '%' || :keyword || '%')
          AND isDeleted = 0
        ORDER BY date DESC, updatedAt DESC
    """)
    fun searchDiaries(keyword: String): Flow<List<DiaryWithTags>>

    @Transaction
    @Query("""
        SELECT * FROM diaries
        WHERE isDeleted = 0
          AND id IN (
            SELECT diaryId FROM diary_tags WHERE tagId = :tagId
          )
        ORDER BY date DESC, updatedAt DESC
    """)
    fun getDiariesByTag(tagId: Long): Flow<List<DiaryWithTags>>

    @Query("SELECT COUNT(*) FROM diaries WHERE isDeleted = 0")
    suspend fun getDiaryCount(): Int

    @Transaction
    @Query("SELECT * FROM diaries WHERE isDeleted = 0 ORDER BY date DESC, updatedAt DESC")
    suspend fun getAllDiariesWithTagsOnce(): List<DiaryWithTags>

    @Transaction
    @Query("""
        SELECT * FROM diaries
        WHERE date >= :fromDate AND date <= :toDate AND isDeleted = 0
        ORDER BY date DESC, updatedAt DESC
    """)
    suspend fun getDiariesByDateRange(fromDate: String, toDate: String): List<DiaryWithTags>

    @Query("""
        SELECT EXISTS(
            SELECT 1 FROM diaries
            WHERE date = :date
              AND title = :title
              AND content = :content
              AND mood = :mood
              AND weather = :weather
              AND isDeleted = 0
            LIMIT 1
        )
    """)
    suspend fun hasExactDiary(
        date: String,
        title: String,
        content: String,
        mood: String,
        weather: String
    ): Boolean
}
