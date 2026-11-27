package com.nodeflow.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.ImageBitmap
import com.nodeflow.app.canvas.DiagramExportRenderer
import com.nodeflow.app.model.SavedFileItem
import com.nodeflow.app.state.EditorController
import com.nodeflow.app.state.RenameResult
import com.nodeflow.app.storage.PngExportWriter
import com.nodeflow.app.ui.components.DeleteConfirmDialog
import com.nodeflow.app.ui.components.RenameDialog
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 导出 PNG 规格（架构 §7）：48dp 留白、最长边 ≤ 2048px */
private const val EXPORT_MAX_PX = 2048
private const val EXPORT_MARGIN_DP = 48f

/**
 * 已保存文件列表页（PRD §4）：
 * 列表展示与缩略图预览；支持打开（整行点击）、重命名、导出 PNG（SAF）、删除与取消。
 */
@Composable
fun SavedListScreen(
    controller: EditorController,
    onOpenDiagram: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = NodeFlowThemeDefaults.colors

    var items by remember { mutableStateOf<List<SavedFileItem>?>(null) } // null = 加载中
    var thumbnails by remember { mutableStateOf<Map<String, ImageBitmap>>(emptyMap()) }
    var renameTarget by remember { mutableStateOf<SavedFileItem?>(null) }
    var deleteTarget by remember { mutableStateOf<SavedFileItem?>(null) }
    var exportTarget by remember { mutableStateOf<SavedFileItem?>(null) }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    suspend fun refresh() {
        val list = controller.list()
        items = list
        thumbnails = list.mapNotNull { item ->
            controller.loadThumbnail(item.id)?.let { item.id to it }
        }.toMap()
    }

    LaunchedEffect(Unit) { refresh() }

    // SAF 导出：系统「保存到设备」对话框，零权限（架构 §7）
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png"),
    ) { uri ->
        val target = exportTarget
        exportTarget = null
        if (uri != null && target != null) {
            scope.launch {
                val diagram = withContext(Dispatchers.IO) { controller.readDiagram(target.id) }
                val bitmap = diagram?.let {
                    DiagramExportRenderer.render(
                        diagram = it,
                        colors = colors,
                        background = colors.canvasBackground,
                        maxLongestPx = EXPORT_MAX_PX,
                        marginWorldDp = EXPORT_MARGIN_DP,
                    )
                }
                when {
                    diagram == null -> toast("图档读取失败")
                    bitmap == null -> toast("画布为空，暂无可导出内容")
                    else -> PngExportWriter.write(context, uri, bitmap)
                        .onSuccess { toast("已导出 PNG") }
                        .onFailure { toast("导出失败：${it.message}") }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "已保存的流程图",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when (val current = items) {
            null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("正在加载…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> if (current.isEmpty()) {
                // 空列表状态（PRD 非功能：空文件列表需清晰提示）
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "暂无已保存的流程图",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "在编辑器中绘制后，点击标题旁的待保存点即可保存",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 16.dp,
                        vertical = 8.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(current, key = { it.id }) { item ->
                        SavedFileRow(
                            item = item,
                            thumbnail = thumbnails[item.id],
                            onOpen = {
                                scope.launch {
                                    val ok = controller.load(item)
                                    if (ok) {
                                        toast("已打开「${item.name}」")
                                        onOpenDiagram()
                                    } else {
                                        toast("打开失败：图档缺失或已损坏")
                                    }
                                }
                            },
                            onRename = { renameTarget = item },
                            onExport = {
                                exportTarget = item
                                exportLauncher.launch("${item.name}.png")
                            },
                            onDelete = { deleteTarget = item },
                        )
                    }
                }
            }
            }
        }

        // 底部轻提示：版本与离线存储说明（原「更多」页内容收编，PRD §2）
        Text(
            text = "NodeFlow v0.1.0 · 离线应用：图表保存在应用私有目录，无需网络与登录",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }

    // ---- 重命名 ----
    renameTarget?.let { target ->
        RenameDialog(
            initialName = target.name,
            onConfirm = { name ->
                renameTarget = null
                scope.launch {
                    when (controller.rename(target, name)) {
                        RenameResult.SUCCESS -> {
                            toast("已重命名为「$name」")
                            refresh()
                        }
                        RenameResult.DUPLICATE -> toast("已存在同名文件，请换个名称")
                        RenameResult.FAILURE -> toast("重命名失败，请重试")
                    }
                }
            },
            onCancel = { renameTarget = null },
        )
    }

    // ---- 删除（二次确认）----
    deleteTarget?.let { target ->
        DeleteConfirmDialog(
            fileName = target.name,
            onConfirm = {
                deleteTarget = null
                scope.launch {
                    if (controller.delete(target)) {
                        toast("已删除「${target.name}」")
                        refresh()
                    } else {
                        toast("删除失败，请重试")
                    }
                }
            },
            onCancel = { deleteTarget = null },
        )
    }
}

@Composable
private fun SavedFileRow(
    item: SavedFileItem,
    thumbnail: ImageBitmap?,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val timeText = remember(item.updatedAt) {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(item.updatedAt))
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 缩略图预览；缺失时占位
            if (thumbnail != null) {
                androidx.compose.foundation.Image(
                    bitmap = thumbnail,
                    contentDescription = item.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(width = 96.dp, height = 64.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(NodeFlowThemeDefaults.colors.canvasBackground),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(width = 96.dp, height = 64.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("无预览", style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Text(
                    text = "更新于 $timeText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "更多操作")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("打开") },
                        onClick = { menuOpen = false; onOpen() },
                    )
                    DropdownMenuItem(
                        text = { Text("重命名") },
                        onClick = { menuOpen = false; onRename() },
                    )
                    DropdownMenuItem(
                        text = { Text("导出 PNG") },
                        onClick = { menuOpen = false; onExport() },
                    )
                    DropdownMenuItem(
                        text = { Text("删除") },
                        onClick = { menuOpen = false; onDelete() },
                    )
                }
            }
        }
    }
}
