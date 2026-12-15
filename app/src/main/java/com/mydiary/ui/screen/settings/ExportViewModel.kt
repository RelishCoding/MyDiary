package com.mydiary.ui.screen.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mydiary.data.repository.DiaryRepository
import com.mydiary.data.settings.SettingsDataStore
import com.mydiary.ui.theme.ThemeColor
import com.mydiary.ui.theme.exportAccentHex
import com.mydiary.util.ExportFormat
import com.mydiary.util.ExportUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

sealed class ExportResult {
    data class Success(val message: String) : ExportResult()
    data class Error(val message: String) : ExportResult()
    data object Cancelled : ExportResult()
    data object Idle : ExportResult()
}

/** 导出进度；null 表示当前没有导出任务。total 为 0 时界面显示不确定进度条 */
data class ExportProgress(
    val stage: String,
    val done: Int = 0,
    val total: Int = 0
)

@HiltViewModel
class ExportViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: DiaryRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _exportResult = MutableStateFlow<ExportResult>(ExportResult.Idle)
    val exportResult: StateFlow<ExportResult> = _exportResult.asStateFlow()

    private val _progress = MutableStateFlow<ExportProgress?>(null)
    val progress: StateFlow<ExportProgress?> = _progress.asStateFlow()

    // 导出日期范围（null 表示不限）
    private val _fromDate = MutableStateFlow<String?>(null)
    val fromDate: StateFlow<String?> = _fromDate.asStateFlow()

    private val _toDate = MutableStateFlow<String?>(null)
    val toDate: StateFlow<String?> = _toDate.asStateFlow()

    /**
     * 全部日记的日期（去重），生成文件名时用来推断起止日期。
     *
     * 走 Room 的 Flow：新建、删除、从回收站恢复后文件名里的日期跟着更新，
     * 不用再靠导入成功后手动刷新。这里必须用 Eagerly——[generateFileName] 是同步读 `.value`，
     * 没有订阅者时 Lazily 不会启动上游，日期会一直是空的。
     */
    val allDates: StateFlow<List<String>> = repository.getAllDates()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private var exportJob: Job? = null
    private var lastProgressAt = 0L

    fun setFromDate(date: String?) { _fromDate.value = date }
    fun setToDate(date: String?) { _toDate.value = date }
    fun clearDateRange() {
        _fromDate.value = null
        _toDate.value = null
    }

    /**
     * 根据当前日期范围生成文件名。
     * 未选起始/截止时，从实际日记数据中取最早/最晚日期填充。
     */
    fun generateFileName(format: ExportFormat): String {
        return ExportUtils.generateFileName(format, allDates.value, _fromDate.value, _toDate.value)
    }

    fun export(uri: Uri, format: ExportFormat) {
        // 已有任务在跑时忽略重复触发（连点、SAF 回调重复都会走到这里）
        if (exportJob?.isActive == true) return

        exportJob = viewModelScope.launch {
            try {
                publishProgress("正在读取日记", 0, 0, force = true)
                val from = _fromDate.value
                val to = _toDate.value
                val diaries = if (from == null && to == null) {
                    repository.getAllDiariesOnce()
                } else {
                    val fromStr = from ?: "0000-01-01"
                    val toStr = to ?: "9999-12-31"
                    repository.getDiariesByDateRange(fromStr, toStr)
                }

                publishProgress("正在生成文档", 0, diaries.size, force = true)
                // Word 的日期标题色跟随当前主题配色（P4-6）；只在导出开始时读一次，中途换主题不影响本次
                val accentColor = exportAccentHex(
                    ThemeColor.fromValue(settingsDataStore.themeColor.first())
                )
                withContext(Dispatchers.IO) {
                    ExportUtils.exportToUri(
                        context = context,
                        uri = uri,
                        format = format,
                        diaries = diaries,
                        accentColor = accentColor,
                        onProgress = { done, total -> publishProgress("正在生成文档", done, total) },
                        // PDF 写文件阶段没有逐篇进度，单独换一段文案，避免进度条停在 100% 干等
                        onStage = { stage -> publishProgress(stage, diaries.size, diaries.size, force = true) }
                    )
                }
                _exportResult.value = ExportResult.Success("成功导出 ${diaries.size} 篇日记")
            } catch (e: CancellationException) {
                // 取消要单独接住：它继承自 Exception，被下面的兜底分支吞掉后会误报成导出失败
                _exportResult.value = ExportResult.Cancelled
                throw e
            } catch (e: Exception) {
                _exportResult.value = ExportResult.Error("导出失败: ${e.message}")
            } finally {
                _progress.value = null
                lastProgressAt = 0L
            }
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
    }

    fun clearResult() {
        _exportResult.value = ExportResult.Idle
    }

    private fun publishProgress(stage: String, done: Int, total: Int, force: Boolean = false) {
        val now = System.currentTimeMillis()
        // 进度回调每篇触发一次，节流到约 10 次/秒，避免频繁重组反过来拖慢导出
        if (!force && done < total && now - lastProgressAt < PROGRESS_INTERVAL_MS) return
        lastProgressAt = now
        _progress.value = ExportProgress(stage, done, total)
    }

    private companion object {
        const val PROGRESS_INTERVAL_MS = 100L
    }
}
