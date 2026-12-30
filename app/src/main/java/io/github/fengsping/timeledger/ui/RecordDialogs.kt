package io.github.fengsping.timeledger.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fengsping.timeledger.DateUtil
import io.github.fengsping.timeledger.LocalStrings
import io.github.fengsping.timeledger.OvertimeRecord
import io.github.fengsping.timeledger.OvertimeType
import io.github.fengsping.timeledger.OvertimeViewModel
import io.github.fengsping.timeledger.RateConfig
import io.github.fengsping.timeledger.Strings
import io.github.fengsping.timeledger.fmtNum
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

/** 某一天的记录列表弹窗：可查看/编辑/删除，或新增 */
@Composable
fun DayDetailDialog(
    iso: String,
    records: List<OvertimeRecord>,
    vm: OvertimeViewModel,
    onDismiss: () -> Unit,
) {
    val cfg by vm.settings.collectAsState()
    val str = LocalStrings.current
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<OvertimeRecord?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column {
                Text(str.prettyDate(iso), style = MaterialTheme.typography.titleLarge)
                if (records.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        str.hours(records.sumOf { it.hours() }),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        text = {
            if (records.isEmpty()) {
                if (iso.endsWith("-01-01")) {
                    // 元旦：空记录时给一句祝福
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFFFFE7BD),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text("🎊", style = MaterialTheme.typography.headlineMedium)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                str.newYearTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF7A4A00),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                str.newYearWish,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF9A6B1E),
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                str.noRecords,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFA98A57),
                            )
                        }
                    }
                } else {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            str.noRecords,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                Column(
                    Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    records.forEach { r ->
                        RecordRow(r, cfg) { editing = r }
                    }
                }
            }
        },
        confirmButton = {
            // 一天只允许一条记录：已有记录时只能编辑，不再提供新增
            if (records.isEmpty()) {
                FilledTonalButton(
                    onClick = { showForm = true },
                    shape = CircleShape,
                ) { Text(str.addRecordAction) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(str.close) }
        },
    )

    if (showForm || editing != null) {
        RecordFormDialog(
            dateIso = iso,
            initial = editing,
            cfg = cfg,
            onDismiss = { showForm = false; editing = null },
            onSave = { r ->
                if (editing != null) vm.updateRecord(r) else vm.addRecord(r)
                showForm = false
                editing = null
            },
            onDelete = {
                editing?.let { vm.deleteRecord(it.id) }
                showForm = false
                editing = null
            },
        )
    }
}

/** 单条记录：圆角色块 + 色点 + 时长/工资 */
@Composable
fun RecordRow(r: OvertimeRecord, cfg: RateConfig, onClick: () -> Unit) {
    val str = LocalStrings.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(typeColor(r.type))
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (r.durationMinute != null) str.hours(r.hours()) else r.timeRange(),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    buildString {
                        append(str.typeLabel(r.type))
                        if (r.note.isNotBlank()) {
                            append(" · ")
                            append(r.note)
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                if (cfg.enablePayCalc) {
                    Text(
                        str.money(r.pay(cfg)),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else if (r.durationMinute == null) {
                    Text(
                        str.hours(r.hours()),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** 新增 / 编辑单条记录的表单：开始/结束时间 或 工作时长，二者可都填但需一致 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordFormDialog(
    dateIso: String,
    initial: OvertimeRecord?,
    cfg: RateConfig,
    onDismiss: () -> Unit,
    onSave: (OvertimeRecord) -> Unit,
    onDelete: () -> Unit,
) {
    val str: Strings = LocalStrings.current
    val ymd = DateUtil.parseIso(dateIso)
    val autoType = DateUtil.autoType(ymd[0], ymd[1], ymd[2])
    var type by remember { mutableStateOf(initial?.type ?: autoType) }
    val isDurationMode = initial?.durationMinute != null
    var startText by remember {
        mutableStateOf(
            if (isDurationMode) ""
            else initial?.let { OvertimeRecord.fmt(it.startMinute) } ?: "18:00"
        )
    }
    var endText by remember {
        mutableStateOf(
            if (isDurationMode) ""
            else initial?.let { OvertimeRecord.fmt(it.endMinute) } ?: "21:00"
        )
    }
    var durationText by remember {
        mutableStateOf(initial?.durationMinute?.let { fmtNum(it / 60.0) } ?: "")
    }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    // 填写时长时自动清空开始/结束时间（仅由空变非空时触发，之后可再手动填回）
    fun onDurationChange(new: String) {
        val wasEmpty = durationText.isBlank()
        durationText = new
        if (new.isNotBlank() && wasEmpty) {
            startText = ""
            endText = ""
        }
    }

    val s = parseTime(startText)
    val e = parseTime(endText)
    val durMin = durationText.toDoubleOrNull()?.let { (it * 60).roundToInt() }
    val previewHours: Double? = when {
        durMin != null -> durMin / 60.0
        s != null && e != null && e > s -> (e - s) / 60.0
        else -> null
    }

    fun buildRecord(st: Int, en: Int, dur: Int?): OvertimeRecord =
        OvertimeRecord(
            id = initial?.id ?: UUID.randomUUID().toString(),
            date = dateIso,
            startMinute = st,
            endMinute = en,
            type = type,
            note = note.trim(),
            durationMinute = dur,
        )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                if (initial == null) str.addRecordTitle else str.editRecordTitle,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (dateIso.endsWith("-01-01")) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFFFE7BD),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            str.newYearFormTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF7A4A00),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
                if (initial == null) {
                    Text(
                        str.autoTypeHint(str.typeLabel(autoType)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    OvertimeType.entries.forEachIndexed { i, t ->
                        SegmentedButton(
                            selected = type == t,
                            onClick = { type = t },
                            shape = SegmentedButtonDefaults.itemShape(index = i, count = OvertimeType.entries.size),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = typeColor(t).copy(alpha = 0.16f),
                                activeContentColor = typeColor(t),
                                activeBorderColor = typeColor(t),
                            ),
                        ) {
                            Text(str.typeLabel(t), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startText,
                        onValueChange = { startText = it },
                        label = { Text(str.startLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.weight(1f),
                        colors = dialogFieldColors(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    OutlinedTextField(
                        value = endText,
                        onValueChange = { endText = it },
                        label = { Text(str.endLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.weight(1f),
                        colors = dialogFieldColors(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { onDurationChange(it) },
                    label = { Text(str.durationLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = dialogFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(str.noteLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = dialogFieldColors(),
                )
                if (previewHours != null) {
                    val mult = fmtNum(cfg.multiplier(type))
                    val pay = if (cfg.enablePayCalc) previewHours * cfg.hourlyRate * cfg.multiplier(type) else null
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    ) {
                        Text(
                            str.preview(previewHours, pay, if (cfg.enablePayCalc) mult else null),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val st = parseTime(startText)
                    val en = parseTime(endText)
                    val dur = durationText.toDoubleOrNull()?.let { (it * 60).roundToInt() }
                    error = null
                    if (dur == null) {
                        if (st == null || en == null) {
                            error = if (st == null && en == null) str.errNeedTimeOrDuration else str.errTimePair
                        } else {
                            if (en <= st) error = str.errEndAfterStart
                            else onSave(buildRecord(st, en, null))
                        }
                    } else if (dur <= 0) {
                        error = str.errDurationPositive
                    } else if (dur > 24 * 60) {
                        error = str.errDurationTooLong
                    } else if (st == null && en == null) {
                        onSave(buildRecord(0, 0, dur))
                    } else if (st != null && en == null) {
                        val en2 = st + dur
                        if (en2 > 24 * 60) {
                            error = str.errGuessEndOverflow
                        } else {
                            onSave(buildRecord(st, en2, null))
                        }
                    } else if (st == null && en != null) {
                        val st2 = en - dur
                        if (st2 < 0) {
                            error = str.errGuessStartOverflow
                        } else {
                            onSave(buildRecord(st2, en, null))
                        }
                    } else if (st != null && en != null) {
                        if (en <= st) {
                            error = str.errEndAfterStart
                        } else {
                            val diff = en - st
                            if (abs(diff - dur) > 6) {
                                error = str.errMismatch(fmtNum((dur / 60.0)), fmtNum((diff / 60.0)))
                            } else {
                                onSave(buildRecord(st, en, null))
                            }
                        }
                    }
                },
                shape = CircleShape,
            ) { Text(str.save) }
        },
        dismissButton = {
            Row {
                if (initial != null) {
                    TextButton(onClick = onDelete) {
                        Text(str.delete, color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text(str.cancel) }
            }
        },
    )
}

@Composable
private fun dialogFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
)

private fun parseTime(s: String): Int? {
    val m = Regex("""^(\d{1,2}):(\d{1,2})$""").find(s.trim()) ?: return null
    val h = m.groupValues[1].toInt()
    val mi = m.groupValues[2].toInt()
    if (h > 23 || mi > 59) return null
    return h * 60 + mi
}
