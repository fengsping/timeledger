package io.github.fengsping.timeledger.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.fengsping.timeledger.DateUtil
import io.github.fengsping.timeledger.LocalStrings
import io.github.fengsping.timeledger.OvertimeRecord
import io.github.fengsping.timeledger.OvertimeType
import io.github.fengsping.timeledger.OvertimeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(vm: OvertimeViewModel) {
    val year by vm.year.collectAsState()
    val month by vm.month.collectAsState()
    val records by vm.records.collectAsState()
    val cfg by vm.settings.collectAsState()
    val str = LocalStrings.current
    var detailDate by remember { mutableStateOf<String?>(null) }

    val todayIso = remember { DateUtil.isoOf(DateUtil.today()) }
    val days = DateUtil.monthLength(year, month)
    val offset = DateUtil.firstOffset(year, month)
    val cells = (offset + days + 6) / 7 * 7
    val byDate = remember(records) { records.groupBy { it.date } }

    val monthHours = remember(year, month, records) {
        val prefix = String.format("%04d-%02d", year, month)
        records.filter { it.date.startsWith(prefix) }.sumOf { it.hours() }
    }
    val monthPay = remember(year, month, records, cfg) {
        val prefix = String.format("%04d-%02d", year, month)
        records.filter { it.date.startsWith(prefix) }.sumOf { it.pay(cfg) }
    }

    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text(str.appName) }) },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { vm.goPrevMonth() }) {
                    Icon(Icons.Filled.ChevronLeft, str.prevMonth)
                }
                Text(
                    str.monthTitle(year, month),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { vm.goNextMonth() }) {
                    Icon(Icons.Filled.ChevronRight, str.nextMonth)
                }
            }
            TextButton(
                onClick = { vm.goToday() },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) { Text(str.backToToday) }

            // 本月汇总卡片
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
                shape = RoundedCornerShape(16.dp),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            str.monthWorked,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            str.hours(monthHours),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (cfg.enablePayCalc) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                str.estWage,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                str.money(monthPay),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                for (w in 0..6) {
                    Text(
                        str.weekdayHeader(w),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                for (row in 0 until cells / 7) {
                    Row(Modifier.fillMaxWidth()) {
                        for (col in 0 until 7) {
                            val idx = row * 7 + col
                            val day = idx - offset + 1
                            val enabled = day in 1..days
                            val iso = if (enabled) DateUtil.isoOf(year, month, day) else null
                            DayCell(
                                enabled = enabled,
                                day = day,
                                year = year,
                                month = month,
                                isToday = iso == todayIso,
                                records = if (iso != null) byDate[iso] ?: emptyList() else emptyList(),
                                modifier = Modifier.weight(1f),
                                onClick = { if (iso != null) detailDate = iso },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                LegendDot(Color(0xFF1E6FD9), str.typeLabel(OvertimeType.WEEKDAY))
                LegendDot(Color(0xFFF57C00), str.typeLabel(OvertimeType.WEEKEND))
                LegendDot(Color(0xFFD32F2F), str.typeLabel(OvertimeType.HOLIDAY))
            }
        }
    }

    detailDate?.let { iso ->
        DayDetailDialog(
            iso = iso,
            records = byDate[iso] ?: emptyList(),
            vm = vm,
            onDismiss = { detailDate = null },
        )
    }
}

@Composable
fun LegendDot(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun DayCell(
    enabled: Boolean,
    day: Int,
    year: Int,
    month: Int,
    isToday: Boolean,
    records: List<OvertimeRecord>,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val dateColor = when {
        !enabled -> Color.Transparent
        DateUtil.autoType(year, month, day) == OvertimeType.HOLIDAY -> Color(0xFFD32F2F)
        DateUtil.isWeekend(year, month, day) -> Color(0xFFE5764A)
        else -> MaterialTheme.colorScheme.onSurface
    }
    Column(
        modifier = modifier
            .padding(2.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (enabled) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$day",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isToday || records.isNotEmpty()) FontWeight.Bold else FontWeight.Normal,
                    color = if (isToday) MaterialTheme.colorScheme.onPrimary else dateColor,
                )
            }
            Spacer(Modifier.height(2.dp))
            Row(
                Modifier.height(8.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                records.distinctBy { it.type }.take(3).forEach { r ->
                    Box(
                        Modifier
                            .size(6.dp)
                            .background(dotColor(r.type), CircleShape)
                    )
                }
            }
        } else {
            Spacer(Modifier.height(44.dp))
        }
    }
}

fun dotColor(type: OvertimeType): Color = when (type) {
    OvertimeType.WEEKDAY -> Color(0xFF1E6FD9)
    OvertimeType.WEEKEND -> Color(0xFFF57C00)
    OvertimeType.HOLIDAY -> Color(0xFFD32F2F)
}
