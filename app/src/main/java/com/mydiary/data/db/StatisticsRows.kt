package com.mydiary.data.db

/**
 * 统计聚合查询的返回行。
 *
 * P3-2 之前统计页是「读全表实体 → 在内存里数」，数据量上来后内存与 CPU 成本线性增长。
 * 现在聚合（GROUP BY / COUNT / TRIM / DISTINCT）都下推到 SQL，这里是各条聚合查询的轻量投影，
 * 不再携带标题、标签关联等用不到的字段。
 */

/** 按取值（心情 / 天气）聚合的篇数。取值已在 SQL 里 TRIM 过，空白取值不会出现在结果里 */
data class FieldCountRow(
    val value: String,
    val count: Int
)

/** 按标签聚合的篇数，携带名称与颜色供界面直接渲染色块 */
data class TagCountRow(
    val id: Long,
    val name: String,
    val color: String,
    val count: Int
)

/** 按日期聚合的篇数，热力图据此着色 */
data class DateCountRow(
    val date: String,
    val count: Int
)

/** 字数统计用的最小投影：只取日期与正文，不带标题、不 JOIN 标签 */
data class DiaryContentRow(
    val date: String,
    val content: String
)
