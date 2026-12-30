package io.github.fengsping.timeledger.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 28.dp)
    ) {
        // 标题行 + 月份切换
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScreenTitle(
                title = str.monthTitle(year, month),
                eyebrow = str.appName,
                modifier = Modifier.weight(1f),
            )
            CircleIconButton(Icons.Filled.ChevronLeft, str.prevMonth) { vm.goPrevMonth() }
            Spacer(Modifier.width(8.dp))
            CircleIconButton(Icons.Filled.ChevronRight, str.nextMonth) { vm.goNextMonth() }
        }

        Spacer(Modifier.height(10.dp))

        FilledTonalButton(
            onClick = { vm.goToday() },
            shape = CircleShape,
            modifier = Modifier.height(36.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(str.backToToday, style = MaterialTheme.typography.labelLarge)
        }

        // 元旦当天：加一条节日彩带
        run {
            val cal = DateUtil.today()
            if (cal.get(java.util.Calendar.MONTH) == java.util.Calendar.JANUARY &&
                cal.get(java.util.Calendar.DAY_OF_MONTH) == 1
            ) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFFFE7BD),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("🎊", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                str.newYearTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFF7A4A00),
                            )
                            Text(
                                str.newYearShort,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF9A6B1E),
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // 月度汇总
        MonthHero(hours = monthHours, pay = monthPay.takeIf { cfg.enablePayCalc })

        Spacer(Modifier.height(16.dp))

        // 日历卡
        SectionCard {
            Column(Modifier.padding(horizontal = 10.dp, vertical = 14.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    for (w in 0..6) {
                        Text(
                            str.weekdayHeader(w),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (w == 0 || w == 6)
                                typeColor(OvertimeType.WEEKEND)
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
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
        }

        Spacer(Modifier.height(14.dp))

        Legend()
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

/** 顶部渐变汇总卡：大号小时数 + 工资胶囊 */
@Composable
private fun MonthHero(hours: Double, pay: Double?) {
    val str = LocalStrings.current
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(heroBrush())
            .padding(horizontal = 22.dp, vertical = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    str.monthWorked,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        hoursValue(hours),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        " " + str.unitHours,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }
            if (pay != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                ) {
                    Column(
                        Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            str.estWage,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.65f),
                        )
                        Text(
                            str.money(pay),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend() {
    val str = LocalStrings.current
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LegendPill(typeColor(OvertimeType.WEEKDAY), str.typeLabel(OvertimeType.WEEKDAY))
        LegendPill(typeColor(OvertimeType.WEEKEND), str.typeLabel(OvertimeType.WEEKEND))
        LegendPill(typeColor(OvertimeType.HOLIDAY), str.typeLabel(OvertimeType.HOLIDAY))
    }
}

@Composable
private fun DayCell(
    enabled: Boolean,
    day: Int,
    year: Int,
    month: Int,
    isToday: Boolean,
    records: List<OvertimeRecord>,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val hasRecords = records.isNotEmpty()
    val dateColor = when {
        DateUtil.autoType(year, month, day) == OvertimeType.HOLIDAY -> typeColor(OvertimeType.HOLIDAY)
        DateUtil.isWeekend(year, month, day) -> typeColor(OvertimeType.WEEKEND)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val bg = when {
        !enabled -> Color.Transparent
        isToday -> MaterialTheme.colorScheme.primary
        hasRecords -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        else -> Color.Transparent
    }
    Box(
        modifier = modifier
            .padding(2.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (enabled) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "$day",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isToday || hasRecords) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isToday) MaterialTheme.colorScheme.onPrimary else dateColor,
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    Modifier.height(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    records.distinctBy { it.type }.take(3).forEach { r ->
                        Box(
                            Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isToday) Color.White.copy(alpha = 0.9f) else typeColor(r.type)
                                )
                        )
                    }
                }
            }
        }
    }
}
