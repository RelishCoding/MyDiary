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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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
    data object Cancelled : ImportResult()
    data object Idle : ImportResult()
}

/** 导入进度；null 表示当前没有导入任务。total 为 0 时界面显示不确定进度条 */
data class ImportProgress(
    val stage: String,
    val done: Int = 0,
    val total: Int = 0
)

@HiltViewModel
class ImportViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: DiaryRepository
) : ViewModel() {

    private val _importResult = MutableStateFlow<ImportResult>(ImportResult.Idle)
    val importResult: StateFlow<ImportResult> = _importResult.asStateFlow()

    private val _progress = MutableStateFlow<ImportProgress?>(null)
    val progress: StateFlow<ImportProgress?> = _progress.asStateFlow()

    private var importJob: Job? = null
    private var lastProgressAt = 0L

    fun importBackup(uri: Uri) {
        // 已有任务在跑时忽略重复触发
        if (importJob?.isActive == true) return

        importJob = viewModelScope.launch {
            try {
                val summary = withContext(Dispatchers.IO) {
                    publishProgress("正在读取备份文件", 0, 0, force = true)
                    val content = ImportUtils.readTextFromUri(context, uri)

                    publishProgress("正在解析备份", 0, 0, force = true)
                    val drafts = ImportUtils.parseBackup(content)

                    publishProgress("正在写入日记", 0, drafts.size, force = true)

                    // 整批写入放进同一个事务：中途失败或被取消都整体回滚，不会留下「日记无标签」这类半成品
                    repository.runInTransaction {
                        val tagCache = mutableMapOf<String, TagEntity>()
                        var importedCount = 0
                        var skippedCount = 0

                        drafts.forEachIndexed { index, draft ->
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
                            } else {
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

                            // 进度只是内存状态，不写库，放事务里更新没有问题
                            publishProgress("正在写入日记", index + 1, drafts.size)
                        }

                        Pair(importedCount, skippedCount)
                    }
                }

                _importResult.value = ImportResult.Success(
                    message = "导入完成：新增 ${summary.first} 篇，跳过 ${summary.second} 篇",
                    importedCount = summary.first,
                    skippedCount = summary.second
                )
            } catch (e: CancellationException) {
                // 取消要单独接住：它继承自 Exception，被下面的兜底分支吞掉后会误报成导入失败
                _importResult.value = ImportResult.Cancelled
                throw e
            } catch (e: IllegalArgumentException) {
                _importResult.value = ImportResult.Error(e.message ?: "导入失败，请检查备份文件")
            } catch (e: Exception) {
                _importResult.value = ImportResult.Error(
                    "导入失败：发生了未预期的问题，本次导入已整体回滚，未写入任何日记。请确认所选文件是本 APP 导出的 JSON 备份"
                )
            } finally {
                _progress.value = null
                lastProgressAt = 0L
            }
        }
    }

    fun cancelImport() {
        importJob?.cancel()
    }

    fun clearResult() {
        _importResult.value = ImportResult.Idle
    }

    private fun publishProgress(stage: String, done: Int, total: Int, force: Boolean = false) {
        val now = System.currentTimeMillis()
        // 进度回调每篇触发一次，节流到约 10 次/秒，避免频繁重组反过来拖慢导入
        if (!force && done < total && now - lastProgressAt < PROGRESS_INTERVAL_MS) return
        lastProgressAt = now
        _progress.value = ImportProgress(stage, done, total)
    }

    private companion object {
        const val PROGRESS_INTERVAL_MS = 100L
    }
}
