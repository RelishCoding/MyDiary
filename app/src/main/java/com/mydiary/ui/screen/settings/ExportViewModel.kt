package com.mydiary.ui.screen.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mydiary.data.repository.DiaryRepository
import com.mydiary.util.ExportFormat
import com.mydiary.util.ExportUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

sealed class ExportResult {
    data class Success(val message: String) : ExportResult()
    data class Error(val message: String) : ExportResult()
    data object Idle : ExportResult()
}

@HiltViewModel
class ExportViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: DiaryRepository
) : ViewModel() {

    private val _exportResult = MutableStateFlow<ExportResult>(ExportResult.Idle)
    val exportResult: StateFlow<ExportResult> = _exportResult.asStateFlow()

    // 导出日期范围（null 表示不限）
    private val _fromDate = MutableStateFlow<String?>(null)
    val fromDate: StateFlow<String?> = _fromDate.asStateFlow()

    private val _toDate = MutableStateFlow<String?>(null)
    val toDate: StateFlow<String?> = _toDate.asStateFlow()

    // 缓存全部日记，用于生成文件名时推断起止日期
    private val _allDiaries = MutableStateFlow<List<com.mydiary.data.db.DiaryWithTags>>(emptyList())
    val allDiaries: StateFlow<List<com.mydiary.data.db.DiaryWithTags>> = _allDiaries.asStateFlow()

    init {
        refreshDiaries()
    }

    fun refreshDiaries() {
        viewModelScope.launch {
            _allDiaries.value = repository.getAllDiariesOnce()
        }
    }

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
        return ExportUtils.generateFileName(format, _allDiaries.value, _fromDate.value, _toDate.value)
    }

    fun export(uri: Uri, format: ExportFormat) {
        viewModelScope.launch {
            try {
                val from = _fromDate.value
                val to = _toDate.value
                val diaries = if (from == null && to == null) {
                    repository.getAllDiariesOnce()
                } else {
                    val fromStr = from ?: "0000-01-01"
                    val toStr = to ?: "9999-12-31"
                    repository.getDiariesByDateRange(fromStr, toStr)
                }
                withContext(Dispatchers.IO) {
                    when (format) {
                        ExportFormat.TXT -> {
                            val content = ExportUtils.exportToTxt(diaries)
                            ExportUtils.writeToUri(context, uri, content)
                        }
                        ExportFormat.WORD -> {
                            val content = ExportUtils.exportToWord(diaries)
                            ExportUtils.writeToUri(context, uri, content)
                        }
                        ExportFormat.PDF -> {
                            ExportUtils.exportToPdf(diaries, context, uri)
                        }
                        ExportFormat.JSON -> {
                            val content = ExportUtils.exportToJson(diaries)
                            ExportUtils.writeToUri(context, uri, content)
                        }
                        ExportFormat.MARKDOWN -> {
                            val content = ExportUtils.exportToMarkdown(diaries)
                            ExportUtils.writeToUri(context, uri, content)
                        }
                    }
                }
                _exportResult.value = ExportResult.Success("成功导出 ${diaries.size} 篇日记")
            } catch (e: Exception) {
                _exportResult.value = ExportResult.Error("导出失败: ${e.message}")
            }
        }
    }

    fun clearResult() {
        _exportResult.value = ExportResult.Idle
    }
}
