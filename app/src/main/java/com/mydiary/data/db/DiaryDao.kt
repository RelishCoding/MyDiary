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

    /**
     * 自动清理（P2-3）：彻底删除移入回收站时间早于 [cutoff] 的日记，返回实际删除的篇数。
     *
     * 只作用于回收站（`isDeleted = 1`），正常日记永远不会被这条 SQL 碰到；
     * `deletedAt IS NULL` 的行也跳过——软删除时总会写入时间戳，出现 NULL 只可能是异常数据，
     * 无法判断年龄的日记宁可留着也不能误删。
     */
    @Query("DELETE FROM diaries WHERE isDeleted = 1 AND deletedAt IS NOT NULL AND deletedAt < :cutoff")
    suspend fun deleteTrashedBefore(cutoff: Long): Int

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

    /**
     * 关键词搜索。`LIKE '%kw%'` 用不上索引，是全表扫描，所以调用方必须传 [limit]：
     * 不设上限的话，命中的实体（连同各自的标签关联）会全部读进内存。
     */
    @Transaction
    @Query("""
        SELECT * FROM diaries
        WHERE (title LIKE '%' || :keyword || '%'
           OR content LIKE '%' || :keyword || '%')
          AND isDeleted = 0
        ORDER BY date DESC, updatedAt DESC
        LIMIT :limit
    """)
    fun searchDiaries(keyword: String, limit: Int): Flow<List<DiaryWithTags>>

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

    // ── 统计聚合（P3-2）──────────────────────────────────────
    // 聚合都在 SQL 里做，界面层只负责排序与展示，不再把整表实体读进内存。
    // :fromDate / :toDate 传 null 表示该侧不设限，一条 SQL 同时覆盖「全部日记」与「日期区间」。

    @Query("""
        SELECT COUNT(*) FROM diaries
        WHERE isDeleted = 0
          AND (:fromDate IS NULL OR date >= :fromDate)
          AND (:toDate IS NULL OR date <= :toDate)
    """)
    suspend fun countDiariesInRange(fromDate: String?, toDate: String?): Int

    /**
     * 心情分布。取值先 TRIM 再聚合，空白心情（没选）直接过滤掉。
     *
     * TRIM 的字符集是 ASCII 空白（空格、Tab、换行、垂直制表、换页、回车），与 Kotlin 的
     * [String.trim] 相比不含全角空格等 Unicode 空白——心情值来自编辑页 chip 或导入的备份，
     * 实际只会出现普通空格，这个差异只在极端数据下才看得到。
     *
     * 不拿内置列表当白名单过滤：导入的备份可能带着列表之外的 emoji，
     * 用白名单会把这些日记直接漏掉，导致总数与各心情之和对不上。
     */
    @Query("""
        SELECT TRIM(mood, char(32) || char(9) || char(10) || char(11) || char(12) || char(13)) AS value,
               COUNT(*) AS count
        FROM diaries
        WHERE isDeleted = 0
          AND TRIM(mood, char(32) || char(9) || char(10) || char(11) || char(12) || char(13)) != ''
          AND (:fromDate IS NULL OR date >= :fromDate)
          AND (:toDate IS NULL OR date <= :toDate)
        GROUP BY value
    """)
    suspend fun countMoodsInRange(fromDate: String?, toDate: String?): List<FieldCountRow>

    /** 天气分布，口径与 [countMoodsInRange] 一致 */
    @Query("""
        SELECT TRIM(weather, char(32) || char(9) || char(10) || char(11) || char(12) || char(13)) AS value,
               COUNT(*) AS count
        FROM diaries
        WHERE isDeleted = 0
          AND TRIM(weather, char(32) || char(9) || char(10) || char(11) || char(12) || char(13)) != ''
          AND (:fromDate IS NULL OR date >= :fromDate)
          AND (:toDate IS NULL OR date <= :toDate)
        GROUP BY value
    """)
    suspend fun countWeathersInRange(fromDate: String?, toDate: String?): List<FieldCountRow>

    /**
     * 标签分布：一篇日记有多个标签时各计一次；同一标签在一篇里不会重复（关联表主键约束）。
     * 回收站里的日记不计入。
     */
    @Query("""
        SELECT t.id AS id, t.name AS name, t.color AS color, COUNT(*) AS count
        FROM tags AS t
        INNER JOIN diary_tags AS dt ON dt.tagId = t.id
        INNER JOIN diaries AS d ON d.id = dt.diaryId
        WHERE d.isDeleted = 0
          AND (:fromDate IS NULL OR d.date >= :fromDate)
          AND (:toDate IS NULL OR d.date <= :toDate)
        GROUP BY t.id, t.name, t.color
    """)
    suspend fun countTagsInRange(fromDate: String?, toDate: String?): List<TagCountRow>

    /**
     * 字数统计用的正文投影。
     *
     * 这一项没法下推：口径是「非空白字符数」且按 UTF-16 码元计（一个 emoji 算 2 个字），
     * 而 SQLite 的 length() 按码点计（一个 emoji 算 1 个），SQL 侧复现不了这个口径。
     * 所以退而求其次，只投影日期与正文两列，不 JOIN 标签、不构造 [DiaryWithTags]，
     * 省掉关联查询与实体组装的开销。
     */
    @Query("""
        SELECT date AS date, content AS content FROM diaries
        WHERE isDeleted = 0
          AND (:fromDate IS NULL OR date >= :fromDate)
          AND (:toDate IS NULL OR date <= :toDate)
    """)
    suspend fun loadContentsInRange(fromDate: String?, toDate: String?): List<DiaryContentRow>

    /** 连续写作与可选年份用：只取日期这一列，始终基于全部日记，不受日期范围筛选影响 */
    @Query("SELECT DISTINCT date FROM diaries WHERE isDeleted = 0")
    suspend fun distinctDiaryDates(): List<String>

    /** [yearPattern] 形如 `2026-%`，与 `date.startsWith("2026-")` 等价 */
    @Query("""
        SELECT date AS date, COUNT(*) AS count FROM diaries
        WHERE isDeleted = 0 AND date LIKE :yearPattern
        GROUP BY date
    """)
    suspend fun countByDateForYear(yearPattern: String): List<DateCountRow>
}
