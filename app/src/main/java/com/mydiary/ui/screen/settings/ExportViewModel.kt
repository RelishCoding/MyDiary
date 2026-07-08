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

    fun export(uri: Uri, format: ExportFormat) {
        viewModelScope.launch {
            try {
                val diaries = repository.getAllDiariesOnce()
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
