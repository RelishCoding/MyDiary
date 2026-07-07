package com.mydiary.data.db

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

/**
 * A diary entry with its associated tags loaded.
 */
data class DiaryWithTags(
    @Embedded val diary: DiaryEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = DiaryTagCrossRef::class,
            parentColumn = "diaryId",
            entityColumn = "tagId"
        )
    )
    val tags: List<TagEntity>
)
