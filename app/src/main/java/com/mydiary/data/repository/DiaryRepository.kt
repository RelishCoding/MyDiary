package com.mydiary.data.repository

import androidx.room.withTransaction
import com.mydiary.data.db.DateCountRow
import com.mydiary.data.db.DiaryContentRow
import com.mydiary.data.db.DiaryDao
import com.mydiary.data.db.DiaryEntity
import com.mydiary.data.db.DiaryTagCrossRef
import com.mydiary.data.db.DiaryWithTags
import com.mydiary.data.db.FieldCountRow
import com.mydiary.data.db.MyDiaryDatabase
import com.mydiary.data.db.TagCountRow
import com.mydiary.data.db.TagDao
import com.mydiary.data.db.TagEntity
import com.mydiary.data.db.TagWithCount
import kotlinx.coroutines.flow.Flow

class DiaryRepository(
    private val db: MyDiaryDatabase
) {
    // 事务必须作用在同一个数据库实例上，所以 DAO 直接从 db 取，而不是各自注入
    private val diaryDao: DiaryDao = db.diaryDao()
    private val tagDao: TagDao = db.tagDao()

    // ── Diary operations ───────────────────────────────────

    fun getAllDiaries(): Flow<List<DiaryWithTags>> =
        diaryDao.getAllDiariesWithTags()

    fun getDiariesByDate(date: String): Flow<List<DiaryWithTags>> =
        diaryDao.getDiariesByDate(date)

    suspend fun getDiaryById(id: Long): DiaryWithTags? =
        diaryDao.getDiaryWithTagsById(id)

    /** 关键词搜索。[limit] 是结果上限，`LIKE '%kw%'` 全表扫描后不要把命中项全读进内存 */
    fun searchDiaries(keyword: String, limit: Int): Flow<List<DiaryWithTags>> =
        diaryDao.searchDiaries(keyword, limit)

    fun getDiariesByTag(tagId: Long): Flow<List<DiaryWithTags>> =
        diaryDao.getDiariesByTag(tagId)

    fun getAllDates(): Flow<List<String>> =
        diaryDao.getAllDates()

    /**
     * 保存日记并重写它的标签关联。
     * 日记本体与关联表分属两个 DAO，必须放在同一事务里，否则中途失败会留下
     * 「日记已写入但标签丢失」的半成品。
     */
    suspend fun saveDiary(
        diary: DiaryEntity,
        tagIds: List<Long> = emptyList()
    ): Long = db.withTransaction { upsertDiary(diary, tagIds) }

    /**
     * 实际写入逻辑，自身不带事务，只允许在事务内调用（[saveDiary] / [runInTransaction]）。
     */
    private suspend fun upsertDiary(diary: DiaryEntity, tagIds: List<Long>): Long {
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

    /**
     * 在一个数据库事务中执行 [block]，中途抛异常会整体回滚。
     * 供批量写入（如导入备份）使用，保证「要么全部成功，要么什么都不写」。
     */
    suspend fun <T> runInTransaction(block: suspend () -> T): T = db.withTransaction { block() }

    // ── 回收站（软删除）──────────────────────────────────────

    /** 移入回收站：日记本体与标签关联都保留，可随时恢复 */
    suspend fun softDeleteDiary(id: Long) =
        diaryDao.softDeleteDiary(id, System.currentTimeMillis())

    suspend fun restoreDiary(id: Long) =
        diaryDao.restoreDiary(id)

    /** 彻底删除，仅对回收站中的日记生效 */
    suspend fun permanentlyDeleteDiary(id: Long) =
        diaryDao.deleteTrashedDiary(id)

    suspend fun emptyTrash() =
        diaryDao.emptyTrash()

    /**
     * 自动清理（P2-3）：彻底删除早于 [cutoff] 移入回收站的日记，返回删除篇数。
     * 阈值由调用方算（见 [com.mydiary.util.TrashCleanup]），这里只负责执行。
     */
    suspend fun purgeTrashBefore(cutoff: Long): Int =
        diaryDao.deleteTrashedBefore(cutoff)

    fun getTrashedDiaries(): Flow<List<DiaryWithTags>> =
        diaryDao.getTrashedDiariesWithTags()

    fun getTrashedCount(): Flow<Int> =
        diaryDao.getTrashedCount()

    suspend fun getDiaryCount(): Int =
        diaryDao.getDiaryCount()

    // ── Tag operations ─────────────────────────────────────

    fun getAllTags(): Flow<List<TagEntity>> =
        tagDao.getAllTags()

    suspend fun getTagByName(name: String): TagEntity? =
        tagDao.getTagByName(name)

    /**
     * 名称是否已被占用。新建标签时 [excludeId] 传 0（自增 id 从 1 开始，不会误伤），
     * 编辑标签时传自身 id，这样只改颜色不改名不会被判成重名。
     */
    suspend fun isTagNameTaken(name: String, excludeId: Long = 0L): Boolean =
        tagDao.getTagByNameExcludingId(name, excludeId) != null

    suspend fun insertTag(tag: TagEntity): Long =
        tagDao.insertTag(tag)

    suspend fun updateTag(tag: TagEntity) =
        tagDao.updateTag(tag)

    suspend fun deleteTag(tag: TagEntity) =
        tagDao.deleteTag(tag)

    /** 标签 + 各自的未删除日记篇数，单条 JOIN 聚合（P3-3，替代逐个标签查 count 的 N+1） */
    fun getTagsWithDiaryCount(): Flow<List<TagWithCount>> =
        tagDao.getTagsWithDiaryCount()

    suspend fun getTagById(id: Long): TagEntity? =
        tagDao.getTagById(id)

    // ── 统计聚合（P3-2）─────────────────────────────────────
    // 聚合在 SQL 里完成，统计页不再拉全表实体；日期范围传 null 表示该侧不设限。

    suspend fun countDiariesInRange(fromDate: String?, toDate: String?): Int =
        diaryDao.countDiariesInRange(fromDate, toDate)

    suspend fun countMoodsInRange(fromDate: String?, toDate: String?): List<FieldCountRow> =
        diaryDao.countMoodsInRange(fromDate, toDate)

    suspend fun countWeathersInRange(fromDate: String?, toDate: String?): List<FieldCountRow> =
        diaryDao.countWeathersInRange(fromDate, toDate)

    suspend fun countTagsInRange(fromDate: String?, toDate: String?): List<TagCountRow> =
        diaryDao.countTagsInRange(fromDate, toDate)

    /** 字数统计仍需读正文（口径按 UTF-16 码元计，SQL 侧复现不了），只投影日期与正文两列 */
    suspend fun loadContentsInRange(fromDate: String?, toDate: String?): List<DiaryContentRow> =
        diaryDao.loadContentsInRange(fromDate, toDate)

    /** 连续写作与可选年份用，始终基于全部日记，不受日期范围筛选影响 */
    suspend fun distinctDiaryDates(): List<String> =
        diaryDao.distinctDiaryDates()

    /** [yearPattern] 形如 `2026-%` */
    suspend fun countByDateForYear(yearPattern: String): List<DateCountRow> =
        diaryDao.countByDateForYear(yearPattern)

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
