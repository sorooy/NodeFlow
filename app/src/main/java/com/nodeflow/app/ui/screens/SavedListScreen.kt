package com.nodeflow.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.res.painterResource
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nodeflow.app.R
import com.nodeflow.app.model.SavedFileItem
import com.nodeflow.app.state.EditorController
import com.nodeflow.app.state.EditorState
import com.nodeflow.app.state.ExportResult
import com.nodeflow.app.state.RenameResult
import com.nodeflow.app.ui.AppLang
import com.nodeflow.app.ui.S
import com.nodeflow.app.ui.components.DeleteConfirmDialog
import com.nodeflow.app.ui.components.RenameDialog
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * 已保存文件列表页（PRD §4）：
 * 列表展示与缩略图预览；支持打开（整行点击）、重命名、导出 PNG、删除与取消；
 * 底部常驻轻提示（版本与离线存储说明，PRD §2）。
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
    var exportPngTarget by remember { mutableStateOf<SavedFileItem?>(null) }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    // 列表项导出 PNG（PRD §4）：SAF「保存到设备」，渲染/写入编排由 controller 封装（架构 §6）
    val exportPngLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png"),
    ) { uri ->
        val target = exportPngTarget
        exportPngTarget = null
        if (uri != null && target != null) {
            scope.launch {
                when (val result = controller.exportPng(context, uri, target.id)) {
                    ExportResult.Success -> toast(S.exportedPng)
                    ExportResult.Empty -> toast(S.exportEmpty)
                    is ExportResult.Failure -> toast(S.exportWriteFailed(result.reason))
                }
            }
        }
    }

    suspend fun refresh() {
        val list = controller.list()
        items = list
        thumbnails = list.mapNotNull { item ->
            controller.loadThumbnail(item.id)?.let { item.id to it }
        }.toMap()
    }

    LaunchedEffect(AppLang.current) { refresh() }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = S.listTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when (val current = items) {
                null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(S.listLoading, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> if (current.isEmpty()) {
                    // 空列表状态（PRD 非功能：空文件列表需清晰提示）
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = S.listEmpty,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = S.listEmptyHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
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
                                            toast(S.opened(item.name))
                                            onOpenDiagram()
                                        } else {
                                            toast(S.openFailed)
                                        }
                                    }
                                },
                                onRename = { renameTarget = item },
                                onExportPng = {
                                    exportPngTarget = item
                                    exportPngLauncher.launch("${item.name}.png")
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
            text = S.footer,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            toast(S.renamedTo(name))
                            refresh()
                        }
                        RenameResult.DUPLICATE -> toast(S.renameDuplicate)
                        RenameResult.FAILURE -> toast(S.renameFailed)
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
                        toast(S.deleted(target.name))
                        refresh()
                    } else {
                        toast(S.deleteFailed)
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
    onExportPng: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val timeText = remember(item.updatedAt, AppLang.current) {
        SimpleDateFormat(
            if (AppLang.current == AppLang.Lang.ZH) "yyyy-MM-dd HH:mm" else "MMM d, yyyy HH:mm",
            if (AppLang.current == AppLang.Lang.ZH) Locale.CHINA else Locale.ENGLISH,
        ).format(Date(item.updatedAt))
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
                Image(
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
                    Text(S.thumbNone, style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = S.updatedAt(timeText),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = null)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(S.menuOpen) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_nf_saved),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = { menuOpen = false; onOpen() },
                    )
                    DropdownMenuItem(
                        text = { Text(S.menuRename) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_nf_rename),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = { menuOpen = false; onRename() },
                    )
                    DropdownMenuItem(
                        text = { Text(S.menuExportPng) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_nf_export),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = { menuOpen = false; onExportPng() },
                    )
                    DropdownMenuItem(
                        text = { Text(S.menuDelete) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_nf_delete),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = { menuOpen = false; onDelete() },
                    )
                }
            }
        }
    }
}
