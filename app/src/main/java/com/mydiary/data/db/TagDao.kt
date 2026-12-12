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

    /**
     * 标签 + 关联的未删除日记篇数，一条 JOIN 聚合搞定。
     *
     * P3-3 之前标签页是每个 item 单独查一次 count（N+1 次查询），现在是一条。
     *
     * `d.isDeleted = 0` 必须放在 LEFT JOIN 的 ON 条件里：放进 WHERE 会把没有关联日记的标签
     * 整行过滤掉，那些标签就消失了，而不是显示「0 篇日记」。回收站里的日记不计入篇数。
     * 排序与 [getAllTags] 保持一致（按名称升序）。
     */
    @Query("""
        SELECT t.id AS id, t.name AS name, t.color AS color, COUNT(d.id) AS diaryCount
        FROM tags AS t
        LEFT JOIN diary_tags AS dt ON dt.tagId = t.id
        LEFT JOIN diaries AS d ON d.id = dt.diaryId AND d.isDeleted = 0
        GROUP BY t.id, t.name, t.color
        ORDER BY t.name ASC
    """)
    fun getTagsWithDiaryCount(): Flow<List<TagWithCount>>
}
