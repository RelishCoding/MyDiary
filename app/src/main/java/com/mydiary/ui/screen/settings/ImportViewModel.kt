package com.mydiary.ui.screen.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mydiary.data.db.TagEntity
import com.mydiary.data.repository.DiaryRepository
import com.mydiary.util.ImportUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

sealed class ImportResult {
    data class Success(
        val message: String,
        val importedCount: Int,
        val skippedCount: Int
    ) : ImportResult()
    data class Error(val message: String) : ImportResult()
    data object Idle : ImportResult()
}

@HiltViewModel
class ImportViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: DiaryRepository
) : ViewModel() {

    private val _importResult = MutableStateFlow<ImportResult>(ImportResult.Idle)
    val importResult: StateFlow<ImportResult> = _importResult.asStateFlow()

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            try {
                val summary = withContext(Dispatchers.IO) {
                    val content = ImportUtils.readTextFromUri(context, uri)
                    val drafts = ImportUtils.parseBackup(content)

                    // 整批写入放进同一个事务：中途失败整体回滚，不会留下「日记无标签」这类半成品
                    repository.runInTransaction {
                        val tagCache = mutableMapOf<String, TagEntity>()
                        var importedCount = 0
                        var skippedCount = 0

                        drafts.forEach { draft ->
                            val diary = draft.diary
                            val isDuplicate = repository.hasExactDiary(
                                date = diary.date,
                                title = diary.title,
                                content = diary.content,
                                mood = diary.mood,
                                weather = diary.weather
                            )
                            if (isDuplicate) {
                                skippedCount++
                                return@forEach
                            }

                            val tagIds = draft.tags.map { tagDraft ->
                                val cached = tagCache[tagDraft.name]
                                if (cached != null) {
                                    cached.id
                                } else {
                                    val existing = repository.getTagByName(tagDraft.name)
                                    val resolved = existing ?: TagEntity(
                                        name = tagDraft.name,
                                        color = tagDraft.color
                                    ).let { newTag ->
                                        val newId = repository.insertTag(newTag)
                                        newTag.copy(id = newId)
                                    }
                                    tagCache[tagDraft.name] = resolved
                                    resolved.id
                                }
                            }

                            repository.saveDiary(
                                diary = diary.copy(id = 0),
                                tagIds = tagIds
                            )
                            importedCount++
                        }

                        Pair(importedCount, skippedCount)
                    }
                }

                _importResult.value = ImportResult.Success(
                    message = "导入完成：新增 ${summary.first} 篇，跳过 ${summary.second} 篇",
                    importedCount = summary.first,
                    skippedCount = summary.second
                )
            } catch (e: IllegalArgumentException) {
                _importResult.value = ImportResult.Error(e.message ?: "导入失败，请检查备份文件")
            } catch (e: Exception) {
                _importResult.value = ImportResult.Error(
                    "导入失败：发生了未预期的问题，本次导入已整体回滚，未写入任何日记。请确认所选文件是本 APP 导出的 JSON 备份"
                )
            }
        }
    }

    fun clearResult() {
        _importResult.value = ImportResult.Idle
    }
}
