package com.nodeflow.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nodeflow.app.model.DiagramTemplates
import com.nodeflow.app.ui.AppLang
import com.nodeflow.app.ui.S

/**
 * 模板选择弹窗（V2）：空白画布 / 基础流程 / 审批流，一键载入为未保存草稿。
 * isDirty 时的未保存确认由调用方编排（MainActivity pendingAction）。
 */
@Composable
fun TemplateDialog(
    onSelect: (DiagramTemplates.Kind) -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(S.templateTitle) },
        text = {
            Column(modifier = Modifier) {
                DiagramTemplates.all().forEach { template ->
                    val label = when (template.kind) {
                        DiagramTemplates.Kind.BLANK -> S.tplBlank
                        DiagramTemplates.Kind.BASIC -> S.tplBasic
                        DiagramTemplates.Kind.APPROVAL -> S.tplApproval
                    }
                    TextButton(onClick = { onSelect(template.kind) }) { Text(label) }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onCancel) { Text(S.cancel) }
        },
    )
}
