package io.github.fengsping.timeledger.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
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
        title = { Text(str.prettyDate(iso)) },
        text = {
            Column(
                Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (records.isEmpty()) {
                    Text(
                        str.noRecords,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    records.forEach { r ->
                        RecordRow(r, cfg) { editing = r }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { showForm = true }) { Text(str.addRecordAction) }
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

@Composable
fun RecordRow(r: OvertimeRecord, cfg: RateConfig, onClick: () -> Unit) {
    val str = LocalStrings.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            val span = if (r.durationMinute != null) str.hours(r.hours()) else r.timeRange()
            Text("$span · ${str.typeLabel(r.type)}", style = MaterialTheme.typography.bodyMedium)
            if (r.note.isNotBlank()) {
                Text(
                    r.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (cfg.enablePayCalc) {
            Text(
                str.hours(r.hours()) + " · " + str.money(r.pay(cfg)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        } else {
            Text(
                str.hours(r.hours()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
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
        title = { Text(if (initial == null) str.addRecordTitle else str.editRecordTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    OutlinedTextField(
                        value = endText,
                        onValueChange = { endText = it },
                        label = { Text(str.endLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { onDurationChange(it) },
                    label = { Text(str.durationLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Text(
                    str.durationHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(str.noteLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (previewHours != null) {
                    val mult = fmtNum(cfg.multiplier(type))
                    val pay = if (cfg.enablePayCalc) previewHours * cfg.hourlyRate * cfg.multiplier(type) else null
                    Text(
                        str.preview(previewHours, pay, if (cfg.enablePayCalc) mult else null),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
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
                            error = str.errMismatch(fmtNum(dur / 60.0), fmtNum(diff / 60.0))
                        } else {
                            onSave(buildRecord(st, en, null))
                        }
                    }
                }
            }) { Text(str.save) }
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

private fun parseTime(s: String): Int? {
    val m = Regex("""^(\d{1,2}):(\d{1,2})$""").find(s.trim()) ?: return null
    val h = m.groupValues[1].toInt()
    val mi = m.groupValues[2].toInt()
    if (h > 23 || mi > 59) return null
    return h * 60 + mi
}
