package com.mydiary.data.repository

import com.mydiary.data.db.DiaryDao
import com.mydiary.data.db.DiaryEntity
import com.mydiary.data.db.DiaryTagCrossRef
import com.mydiary.data.db.DiaryWithTags
import com.mydiary.data.db.TagDao
import com.mydiary.data.db.TagEntity
import kotlinx.coroutines.flow.Flow

class DiaryRepository(
    private val diaryDao: DiaryDao,
    private val tagDao: TagDao
) {
    // ── Diary operations ───────────────────────────────────

    fun getAllDiaries(): Flow<List<DiaryWithTags>> =
        diaryDao.getAllDiariesWithTags()

    fun getDiariesByDate(date: String): Flow<List<DiaryWithTags>> =
        diaryDao.getDiariesByDate(date)

    suspend fun getDiaryById(id: Long): DiaryWithTags? =
        diaryDao.getDiaryWithTagsById(id)

    fun searchDiaries(keyword: String): Flow<List<DiaryWithTags>> =
        diaryDao.searchDiaries(keyword)

    fun getDiariesByTag(tagId: Long): Flow<List<DiaryWithTags>> =
        diaryDao.getDiariesByTag(tagId)

    fun getAllDates(): Flow<List<String>> =
        diaryDao.getAllDates()

    suspend fun saveDiary(
        diary: DiaryEntity,
        tagIds: List<Long> = emptyList()
    ): Long {
        return if (diary.id == 0L) {
            val newId = diaryDao.insertDiary(diary)
            tagIds.forEach { tagId ->
                tagDao.insertDiaryTag(DiaryTagCrossRef(newId, tagId))
            }
            newId
        } else {
            diaryDao.updateDiary(diary.copy(updatedAt = System.currentTimeMillis()))
            tagDao.deleteDiaryTagsForDiary(diary.id)
            tagIds.forEach { tagId ->
                tagDao.insertDiaryTag(DiaryTagCrossRef(diary.id, tagId))
            }
            diary.id
        }
    }

    suspend fun deleteDiary(diary: DiaryEntity) =
        diaryDao.deleteDiary(diary)

    suspend fun deleteDiaryById(id: Long) =
        diaryDao.deleteDiaryById(id)

    suspend fun getDiaryCount(): Int =
        diaryDao.getDiaryCount()

    // ── Tag operations ─────────────────────────────────────

    fun getAllTags(): Flow<List<TagEntity>> =
        tagDao.getAllTags()

    suspend fun getTagByName(name: String): TagEntity? =
        tagDao.getTagByName(name)

    suspend fun insertTag(tag: TagEntity): Long =
        tagDao.insertTag(tag)

    suspend fun updateTag(tag: TagEntity) =
        tagDao.updateTag(tag)

    suspend fun deleteTag(tag: TagEntity) =
        tagDao.deleteTag(tag)

    suspend fun getDiaryCountForTag(tagId: Long): Int =
        tagDao.getDiaryCountForTag(tagId)

    suspend fun getTagById(id: Long): TagEntity? =
        tagDao.getTagById(id)

    // ── Export support ─────────────────────────────────────

    suspend fun getAllDiariesOnce(): List<DiaryWithTags> =
        diaryDao.getAllDiariesWithTagsOnce()

    suspend fun getDiariesByDateRange(fromDate: String, toDate: String): List<DiaryWithTags> =
        diaryDao.getDiariesByDateRange(fromDate, toDate)

    suspend fun hasExactDiary(
        date: String,
        title: String,
        content: String,
        mood: String,
        weather: String
    ): Boolean = diaryDao.hasExactDiary(date, title, content, mood, weather)
}
