package com.timetrace.feature.note

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatColorFill
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.FormatStrikethrough
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ShortText
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import com.timetrace.core.ui.theme.LocalMotion
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.timetrace.core.ui.theme.BackdropState
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
internal fun NoteKeyboardToolbar(
    value: TextFieldValue,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onEdit: ((TextFieldValue) -> TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    liveBackdrop: BackdropState? = null
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        if (!expanded) NoteEditorCapsule(liveBackdrop = liveBackdrop) {
            IconButton(onClick = { onExpandedChange(true) }) {
                Icon(Icons.Outlined.Edit, contentDescription = "展开正文工具")
            }
        } else NoteEditorCapsule(Modifier.widthIn(max = 288.dp), liveBackdrop = liveBackdrop) {
            val selected = !value.selection.collapsed
            val motion = LocalMotion.current
            val iconAlpha = remember(selected, motion.reduced) { Animatable(if (motion.reduced) 1f else 0f) }
            LaunchedEffect(iconAlpha) { iconAlpha.animateTo(1f, motion.tween(120)) }
            val incomingIcon = Modifier.graphicsLayer { alpha = iconAlpha.value }
            Row(Modifier.fillMaxWidth()) {
                val slot = Modifier.weight(1f)
                ToolButton(slot, Icons.Outlined.Close, "收起正文工具") { onExpandedChange(false) }
                ToolButton(slot, Icons.Outlined.TextFields, "文字样式", enabled = false) {}
                ToolButton(slot, Icons.Outlined.FormatColorFill, "高亮", enabled = false) {}
                if (value.selection.collapsed) {
                    NoteOverflowMenu(
                        modifier = slot, triggerIconModifier = incomingIcon, description = "列表", triggerIcon = Icons.Outlined.FormatListBulleted,
                        preserveIme = true, aboveAnchor = true, enabled = value.composition == null,
                        items = listOf(
                            NoteMenuItem("勾选清单", Icons.Outlined.CheckBox) {
                                onEdit { it.changeNoteList(NoteListKind.CHECKLIST) }
                            },
                            NoteMenuItem("无序列表", Icons.Outlined.FormatListBulleted) {
                                onEdit { it.changeNoteList(NoteListKind.BULLET) }
                            },
                            NoteMenuItem("有序列表", Icons.Outlined.FormatListNumbered) {
                                onEdit { it.changeNoteList(NoteListKind.NUMBERED) }
                            }
                        )
                    )
                    NoteOverflowMenu(
                        modifier = slot, triggerIconModifier = incomingIcon, description = "插入", triggerIcon = Icons.Outlined.Add,
                        preserveIme = true, aboveAnchor = true, enabled = value.composition == null,
                        items = listOf(
                            NoteMenuItem("插入日期", Icons.Outlined.Add) {
                                onEdit { it.insertNoteText(LocalDate.now().toString()) }
                            },
                            NoteMenuItem("插入时间", Icons.Outlined.Schedule) {
                                onEdit { it.insertNoteText(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))) }
                            }
                        )
                    )
                } else {
                    ToolButton(slot, Icons.Outlined.FormatBold, "加粗", enabled = false, iconModifier = incomingIcon) {}
                    ToolButton(slot, Icons.Outlined.FormatStrikethrough, "删除线", enabled = false, iconModifier = incomingIcon) {}
                }
                NoteOverflowMenu(
                    modifier = slot, description = "更多正文工具", preserveIme = true, aboveAnchor = true,
                    enabled = value.composition == null,
                    items = buildList {
                        if (value.canToggleChecklist()) add(NoteMenuItem("切换当前勾选", Icons.Outlined.CheckBox) {
                            onEdit { it.toggleChecklist() }
                        })
                        if (!value.selection.collapsed) {
                            add(NoteMenuItem("勾选清单", Icons.Outlined.CheckBox) {
                                onEdit { it.changeNoteList(NoteListKind.CHECKLIST) }
                            })
                            add(NoteMenuItem("无序列表", Icons.Outlined.FormatListBulleted) {
                                onEdit { it.changeNoteList(NoteListKind.BULLET) }
                            })
                            add(NoteMenuItem("有序列表", Icons.Outlined.FormatListNumbered) {
                                onEdit { it.changeNoteList(NoteListKind.NUMBERED) }
                            })
                        }
                        add(NoteMenuItem("取消列表", Icons.Outlined.ShortText) {
                            onEdit { it.changeNoteList(null) }
                        })
                    }
                )
            }
        }
    }
}

@Composable
private fun ToolButton(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    iconModifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        IconButton(enabled = enabled, onClick = onClick) {
            Icon(icon, contentDescription = label, modifier = iconModifier)
        }
    }
}
