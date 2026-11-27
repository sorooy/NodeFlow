package com.nodeflow.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * 已保存文件列表页骨架：占位。
 * 列表展示与打开/重命名/导出/删除在「私有文件列表管理」任务中接入 storage/ 模块。
 */
@Composable
fun SavedListScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = "已保存文件列表（骨架占位）",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
