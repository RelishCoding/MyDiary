package com.mydiary.ui.components

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import com.mydiary.util.DateUtils
import java.time.Instant
import java.time.ZoneId

/**
 * 带「确定 / 取消」的日期选择弹窗，回调统一给 yyyy-MM-dd 字符串。
 *
 * 编辑器、设置、统计三处原本各写一遍同样的 `DatePickerDialog` + millis 转日期的样板
 * （P4-4 抽到这里）。
 *
 * 点「确定」：选中了日期就先回调 [onConfirm]，随后一律回调 [onDismiss] 关闭弹窗；
 * 点「取消」或点弹窗外只回调 [onDismiss]。
 *
 * @param initialDate 打开时预选的日期（yyyy-MM-dd）；null 或非法值时默认选中今天
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerSheet(
    initialDate: String? = null,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDate
            ?.let { runCatching { DateUtils.parseDate(it) }.getOrNull() }
            ?.atStartOfDay(ZoneId.systemDefault())
            ?.toInstant()
            ?.toEpochMilli()
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                        onConfirm(DateUtils.formatDate(date))
                    }
                    onDismiss()
                }
            ) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}
