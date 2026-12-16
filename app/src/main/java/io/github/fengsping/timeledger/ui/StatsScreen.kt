package io.github.fengsping.timeledger.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.fengsping.timeledger.LocalStrings
import io.github.fengsping.timeledger.OvertimeType
import io.github.fengsping.timeledger.OvertimeViewModel
import io.github.fengsping.timeledger.fmtNum
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(vm: OvertimeViewModel) {
    val year by vm.statsYear.collectAsState()
    val month by vm.statsMonth.collectAsState()
    val records by vm.records.collectAsState()
    val cfg by vm.settings.collectAsState()
    val str = LocalStrings.current

    val summary = remember(year, month, records, cfg) { vm.monthSummary(year, month) }
    val dayHours = remember(year, month, records) { vm.dayHours(year, month) }
    val maxHours = remember(dayHours) { (dayHours.values.maxOrNull() ?: 0.0).coerceAtLeast(1.0) }

    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text(str.statsTitle) }) },
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 月份切换卡片
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
                shape = RoundedCornerShape(16.dp),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { vm.statsPrevMonth() }) {
                        Icon(
                            Icons.Filled.ChevronLeft, str.prevMonth,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Column(
                        Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            str.statsMonthTitle(year, month),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                        )
                        TextButton(onClick = { vm.statsThisMonth() }) {
                            Text(
                                str.backToThisMonth,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    IconButton(onClick = { vm.statsNextMonth() }) {
                        Icon(
                            Icons.Filled.ChevronRight, str.nextMonth,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            // 月度汇总
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatRow(str.workDays, "${summary.recordCount} " + if (str.langKey == "zh") "天" else "d")
                    StatRow(str.totalHours, str.hours(summary.totalHours))
                    HorizontalDivider()
                    StatRow(
                        str.typeWithMult(
                            str.typeLabel(OvertimeType.WEEKDAY),
                            fmtNum(cfg.multiplier(OvertimeType.WEEKDAY)),
                        ),
                        str.hours(summary.weekdayHours),
                    )
                    StatRow(
                        str.typeWithMult(
                            str.typeLabel(OvertimeType.WEEKEND),
                            fmtNum(cfg.multiplier(OvertimeType.WEEKEND)),
                        ),
                        str.hours(summary.weekendHours),
                    )
                    StatRow(
                        str.typeWithMult(
                            str.typeLabel(OvertimeType.HOLIDAY),
                            fmtNum(cfg.multiplier(OvertimeType.HOLIDAY)),
                        ),
                        str.hours(summary.holidayHours),
                    )
                    if (cfg.enablePayCalc) {
                        HorizontalDivider()
                        StatRow(str.estWage, str.money(summary.totalPay))
                        Text(
                            str.rateNote(cfg.hourlyRate),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            str.payOffNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Text(str.dailyHours, style = MaterialTheme.typography.titleMedium)
            if (dayHours.isEmpty()) {
                Text(
                    str.noRecordsStats,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Card {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        dayHours.toSortedMap().forEach { (iso, h) ->
                            val d = iso.substring(8).toInt()
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    str.dayOfMonth(d),
                                    Modifier.width(48.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .height(18.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth((h / maxHours).toFloat())
                                            .fillMaxHeight()
                                            .background(barColor(h))
                                    )
                                }
                                Text(
                                    String.format(Locale.getDefault(), "%.1fh", h),
                                    Modifier.width(56.dp),
                                    textAlign = TextAlign.End,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun StatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
    }
}

private fun barColor(hours: Double): Color =
    if (hours >= 8.0) Color(0xFFD32F2F) else Color(0xFF1E6FD9)
