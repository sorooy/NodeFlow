package com.nodeflow.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nodeflow.app.R
import com.nodeflow.app.model.PlanStep
import com.nodeflow.app.model.TodoDraft
import com.nodeflow.app.model.TodoItem
import com.nodeflow.app.ui.S
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults
import com.nodeflow.app.util.TodoDeadline
import java.time.LocalDate
import java.util.UUID

/** 期限快捷档位 */
private enum class DeadlinePreset { NONE, TODAY, PLUS7, PLUS30, CUSTOM }

/**
 * 待办完整编辑弹窗（新建/编辑复用）：目标（必填）、期限（快捷档位 + 自定义 yyyy-MM-dd + 清除）、
 * 计划步骤（增删改 + ↑↓ 排序）、方法（多行）。保存时汇总为 TodoDraft。
 */
@Composable
fun TodoEditDialog(
    initial: TodoItem?,
    onDismiss: () -> Unit,
    onSave: (TodoDraft) -> Unit,
) {
    val colors = NodeFlowThemeDefaults.colors
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var method by remember { mutableStateOf(initial?.method ?: "") }
    var steps by remember { mutableStateOf(initial?.planSteps ?: emptyList()) }
    var newStepText by remember { mutableStateOf("") }

    val today = remember { LocalDate.now() }
    // 初始期限 → 档位探测（今天 / +7 / +30 / 自定义）
    val initialPreset = remember(initial) {
        val day = initial?.deadlineEpochDay
        when {
            day == null -> DeadlinePreset.NONE
            day == today.toEpochDay() -> DeadlinePreset.TODAY
            day == today.plusDays(7).toEpochDay() -> DeadlinePreset.PLUS7
            day == today.plusDays(30).toEpochDay() -> DeadlinePreset.PLUS30
            else -> DeadlinePreset.CUSTOM
        }
    }
    var preset by remember { mutableStateOf(initialPreset) }
    var customDate by remember {
        mutableStateOf(
            initial?.deadlineEpochDay?.let { LocalDate.ofEpochDay(it).toString() } ?: "",
        )
    }

    val customInvalid = preset == DeadlinePreset.CUSTOM &&
        customDate.isNotBlank() && TodoDeadline.parseDate(customDate) == null
    val resolvedDeadline: Long? = when (preset) {
        DeadlinePreset.NONE -> null
        DeadlinePreset.TODAY -> today.toEpochDay()
        DeadlinePreset.PLUS7 -> today.plusDays(7).toEpochDay()
        DeadlinePreset.PLUS30 -> today.plusDays(30).toEpochDay()
        DeadlinePreset.CUSTOM -> TodoDeadline.parseDate(customDate)?.toEpochDay()
    }
    val canSave = title.isNotBlank() && !customInvalid &&
        (preset != DeadlinePreset.CUSTOM || resolvedDeadline != null)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(S.todoEditTitle(create = initial == null)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(S.todoGoalLabel) },
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = S.todoDeadline,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PresetChip(S.todoNoDeadline, preset == DeadlinePreset.NONE) { preset = DeadlinePreset.NONE }
                    PresetChip(S.todoToday, preset == DeadlinePreset.TODAY) { preset = DeadlinePreset.TODAY }
                    PresetChip(S.todoIn7, preset == DeadlinePreset.PLUS7) { preset = DeadlinePreset.PLUS7 }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PresetChip(S.todoIn30, preset == DeadlinePreset.PLUS30) { preset = DeadlinePreset.PLUS30 }
                    PresetChip(S.todoCustom, preset == DeadlinePreset.CUSTOM) { preset = DeadlinePreset.CUSTOM }
                }
                if (preset == DeadlinePreset.CUSTOM) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = customDate,
                        onValueChange = { customDate = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = customInvalid,
                        label = { Text(S.todoDateHint) },
                        supportingText = if (customInvalid) {
                            { Text(S.todoDateInvalid) }
                        } else {
                            null
                        },
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = S.todoPlanSection,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = S.todoPlanSectionProgress(
                            steps.count { it.isDone },
                            steps.size,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))
                steps.forEachIndexed { index, step ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = step.text,
                            onValueChange = { text ->
                                steps = steps.map {
                                    if (it.id == step.id) it.copy(text = text) else it
                                }
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall,
                        )
                        TextButton(
                            onClick = { steps = move(steps, index, index - 1) },
                            enabled = index > 0,
                            modifier = Modifier.width(34.dp),
                        ) { Text("↑") }
                        TextButton(
                            onClick = { steps = move(steps, index, index + 1) },
                            enabled = index < steps.lastIndex,
                            modifier = Modifier.width(34.dp),
                        ) { Text("↓") }
                        IconButton(onClick = { steps = steps.filterNot { it.id == step.id } }) {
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
                        value = newStepText,
                        onValueChange = { newStepText = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text(S.todoStepHint) },
                        textStyle = MaterialTheme.typography.bodySmall,
                    )
                    TextButton(
                        onClick = {
                            val text = newStepText.trim()
                            if (text.isNotEmpty()) {
                                steps = steps + PlanStep(UUID.randomUUID().toString(), text, false)
                                newStepText = ""
                            }
                        },
                        enabled = newStepText.isNotBlank(),
                    ) { Text(S.todoAddStep, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = S.todoMethodSection,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = method,
                    onValueChange = { method = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 5,
                    placeholder = { Text(S.todoMethodHint) },
                    textStyle = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        TodoDraft(
                            title = title.trim(),
                            deadlineEpochDay = resolvedDeadline,
                            planSteps = steps
                                .map { it.copy(text = it.text.trim()) }
                                .filter { it.text.isNotBlank() },
                            method = method.trim().takeIf { it.isNotBlank() },
                        ),
                    )
                },
                enabled = canSave,
            ) { Text(S.ok) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(S.cancel) }
        },
    )
}

/** 期限快捷档位小胶囊 */
@Composable
private fun PresetChip(label: String, selected: Boolean, onClick: () -> Unit) {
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
            .padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

private fun move(steps: List<PlanStep>, from: Int, to: Int): List<PlanStep> {
    if (from !in steps.indices || to !in steps.indices) return steps
    val mutable = steps.toMutableList()
    val step = mutable.removeAt(from)
    mutable.add(to, step)
    return mutable
}
