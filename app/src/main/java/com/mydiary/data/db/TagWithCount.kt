package com.mydiary.data.db

/**
 * 标签及其关联的日记篇数（不含回收站），`TagDao.getTagsWithDiaryCount` 的返回行。
 *
 * 标签页每个条目都要显示篇数，P3-3 之前是每个 item 单独查一次 count（N+1 次查询），
 * 现在用一条 JOIN 聚合一次拿全。
 */
data class TagWithCount(
    val id: Long,
    val name: String,
    val color: String,
    val diaryCount: Int
)
