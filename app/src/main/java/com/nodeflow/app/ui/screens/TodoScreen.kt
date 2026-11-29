package com.nodeflow.app.ui.screens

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nodeflow.app.R
import com.nodeflow.app.model.TodoDraft
import com.nodeflow.app.model.TodoItem
import com.nodeflow.app.state.TodoController
import com.nodeflow.app.state.TodoSortMode
import com.nodeflow.app.ui.S
import com.nodeflow.app.ui.components.TodoEditDialog
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults
import com.nodeflow.app.util.DeadlineInfo
import com.nodeflow.app.util.DeadlineStatus
import com.nodeflow.app.util.TodoDeadline

/**
 * 任务待办页（结构化升级）：一级卡片聚焦「目标 + 期限倒计时」+ 紧凑摘要；
 * 展开区支持计划步骤勾选 / 内联删除 / 内联添加与方法预览；编辑入口弹完整表单
 * （目标 / 期限快捷档位+自定义 / 计划排序 / 方法）。全部走主题 Token 与双语。
 */
@Composable
fun TodoScreen(controller: TodoController) {
    var quickTitle by remember { mutableStateOf("") }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var editorInitial by remember { mutableStateOf<TodoItem?>(null) }
    var editorOpen by remember { mutableStateOf(false) }

    fun submitQuick() {
        if (controller.add(TodoDraft(quickTitle, null, emptyList(), null))) {
            quickTitle = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = S.todoTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = {
                editorInitial = null
                editorOpen = true
            }) { Text(S.todoEditTitle(create = true)) }
        }
        // 排序条：默认（创建顺序）/ 按期限倒计时（短 → 长，逾期最前、无期限最后）
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = S.todoSortLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SortChip(S.todoSortDefault, controller.sortMode == TodoSortMode.CREATED) {
                controller.updateSortMode(TodoSortMode.CREATED)
            }
            SortChip(S.todoSortDeadline, controller.sortMode == TodoSortMode.DEADLINE) {
                controller.updateSortMode(TodoSortMode.DEADLINE)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = quickTitle,
                onValueChange = { quickTitle = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text(S.todoGoal) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submitQuick() }),
            )
            Spacer(Modifier.size(10.dp))
            Button(onClick = { submitQuick() }, enabled = quickTitle.isNotBlank()) {
                Text(S.todoAdd)
            }
        }
        Spacer(Modifier.height(10.dp))

        if (controller.items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 80.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = S.todoEmpty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(controller.sortedItems, key = { it.id }) { item ->
                    TodoCard(
                        item = item,
                        expanded = expandedId == item.id,
                        onToggleDone = { controller.toggle(item.id) },
                        onExpand = { expandedId = if (expandedId == item.id) null else item.id },
                        onEdit = {
                            editorInitial = item
                            editorOpen = true
                        },
                        onToggleStep = { stepId -> controller.toggleStep(item.id, stepId) },
                        onDeleteStep = { stepId -> controller.deleteStep(item.id, stepId) },
                        onAddStep = { text -> controller.addStep(item.id, text) },
                    )
                }
            }
        }
    }

    if (editorOpen) {
        TodoEditDialog(
            initial = editorInitial,
            onDismiss = { editorOpen = false },
            onSave = { draft ->
                val initial = editorInitial
                if (initial == null) {
                    controller.add(draft)
                } else {
                    controller.update(initial.id, draft)
                }
                editorOpen = false
            },
        )
    }
}

/** 一级待办卡片：目标 + 期限倒计时 + 摘要（计划进度 / 方法标识）+ 展开箭头；展开区为步骤与方法 */
@Composable
private fun TodoCard(
    item: TodoItem,
    expanded: Boolean,
    onToggleDone: () -> Unit,
    onExpand: () -> Unit,
    onEdit: () -> Unit,
    onToggleStep: (String) -> Unit,
    onDeleteStep: (String) -> Unit,
    onAddStep: (String) -> Unit,
) {
    val colors = NodeFlowThemeDefaults.colors
    var newStep by remember(item.id) { mutableStateOf("") }
    val deadline = TodoDeadline.compute(item.deadlineEpochDay)
    val stepsDone = item.planSteps.count { it.isDone }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = item.done, onCheckedChange = { onToggleDone() })
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (item.done) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        textDecoration = if (item.done) TextDecoration.LineThrough else null,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (deadline.status != DeadlineStatus.NONE || item.planSteps.isNotEmpty() || item.method != null) {
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (deadline.status != DeadlineStatus.NONE) {
                                DeadlineBadge(deadline)
                            }
                            if (item.planSteps.isNotEmpty()) {
                                Text(
                                    text = S.todoPlanProgress(stepsDone, item.planSteps.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (item.method != null) {
                                Text(
                                    text = S.todoMethod,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.danger.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }
                IconButton(onClick = onExpand, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.rotate(if (expanded) 180f else 0f),
                    )
                }
            }

            if (expanded) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Column(modifier = Modifier.padding(horizontal = 8.dp)) {
                    item.planSteps.forEach { step ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = step.isDone,
                                onCheckedChange = { onToggleStep(step.id) },
                            )
                            Text(
                                text = step.text,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (step.isDone) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                textDecoration = if (step.isDone) TextDecoration.LineThrough else null,
                            )
                            IconButton(onClick = { onDeleteStep(step.id) }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_nf_delete),
                                    contentDescription = S.todoDelete,
                                    tint = colors.danger,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newStep,
                            onValueChange = { newStep = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            placeholder = { Text(S.todoStepHint) },
                            textStyle = MaterialTheme.typography.bodySmall,
                        )
                        TextButton(
                            onClick = {
                                onAddStep(newStep)
                                newStep = ""
                            },
                            enabled = newStep.isNotBlank(),
                        ) { Text(S.todoAddStep, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                    item.method?.let { method ->
                        Text(
                            text = S.todoMethod,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        Text(
                            text = method,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onEdit) { Text(S.todoEdit) }
                    }
                }
            }
        }
    }
}

/** 期限徽章：yyyy-MM-dd + 倒计时状态（配色随状态与主题） */@Composable
private fun DeadlineBadge(deadline: DeadlineInfo) {
    val (container, content) = when (deadline.status) {
        DeadlineStatus.OVERDUE -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        DeadlineStatus.TODAY -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        DeadlineStatus.SOON -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    val daysText = when (deadline.status) {
        DeadlineStatus.OVERDUE -> S.todoOverdue(-deadline.daysRemaining)
        DeadlineStatus.TODAY -> S.todoDueToday
        else -> S.todoDaysLeft(deadline.daysRemaining)
    }
    Surface(shape = RoundedCornerShape(8.dp), color = container) {
        Text(
            text = "${deadline.dateText} · $daysText",
            style = MaterialTheme.typography.labelSmall,
            color = content,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

/** 排序选项胶囊（选中态走 primaryContainer，主题 Token 全适配） */
@Composable
private fun SortChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}
