package com.nodeflow.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nodeflow.app.ui.S

/**
 * 导出 / 导入格式选择弹窗（V2）：
 * PNG / SVG / JSON 导出走 SAF「保存到设备」，导入 JSON 走 SAF「打开」；
 * 导入前若有未保存修改，由调用方先走未保存确认（MainActivity pendingAction）。
 */
@Composable
fun ExportDialog(
    onExportPng: () -> Unit,
    onExportSvg: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(S.exportTitle) },
        text = {
            Column(modifier = Modifier) {
                TextButton(onClick = onExportPng) { Text(S.exportPng) }
                TextButton(onClick = onExportSvg) { Text(S.exportSvg) }
                TextButton(onClick = onExportJson) { Text(S.exportJson) }
                TextButton(onClick = onImportJson) { Text(S.importJson) }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onCancel) { Text(S.cancel) }
        },
    )
}
