package com.mydiary.data.db

import androidx.room.Dao
import androidx.room.Delete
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

    @Delete
    suspend fun deleteDiary(diary: DiaryEntity)

    @Query("DELETE FROM diaries WHERE id = :diaryId")
    suspend fun deleteDiaryById(diaryId: Long)

    // ── Queries ─────────────────────────────────────────────

    @Transaction
    @Query("SELECT * FROM diaries ORDER BY date DESC, updatedAt DESC")
    fun getAllDiariesWithTags(): Flow<List<DiaryWithTags>>

    @Transaction
    @Query("SELECT * FROM diaries WHERE date = :date ORDER BY updatedAt DESC")
    fun getDiariesByDate(date: String): Flow<List<DiaryWithTags>>

    @Transaction
    @Query("SELECT * FROM diaries WHERE id = :id")
    suspend fun getDiaryWithTagsById(id: Long): DiaryWithTags?

    @Query("SELECT DISTINCT date FROM diaries")
    fun getAllDates(): Flow<List<String>>

    @Transaction
    @Query("""
        SELECT * FROM diaries
        WHERE title LIKE '%' || :keyword || '%'
           OR content LIKE '%' || :keyword || '%'
        ORDER BY date DESC, updatedAt DESC
    """)
    fun searchDiaries(keyword: String): Flow<List<DiaryWithTags>>

    @Transaction
    @Query("""
        SELECT * FROM diaries
        WHERE id IN (
            SELECT diaryId FROM diary_tags WHERE tagId = :tagId
        )
        ORDER BY date DESC, updatedAt DESC
    """)
    fun getDiariesByTag(tagId: Long): Flow<List<DiaryWithTags>>

    @Query("SELECT COUNT(*) FROM diaries")
    suspend fun getDiaryCount(): Int

    @Transaction
    @Query("SELECT * FROM diaries ORDER BY date DESC, updatedAt DESC")
    suspend fun getAllDiariesWithTagsOnce(): List<DiaryWithTags>

    @Transaction
    @Query("""
        SELECT * FROM diaries
        WHERE date >= :fromDate AND date <= :toDate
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
