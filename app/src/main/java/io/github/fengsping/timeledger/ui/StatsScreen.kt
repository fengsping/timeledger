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
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.fengsping.timeledger.LocalStrings
import io.github.fengsping.timeledger.OvertimeType
import io.github.fengsping.timeledger.OvertimeViewModel
import io.github.fengsping.timeledger.fmtNum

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

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 28.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScreenTitle(str.statsTitle, modifier = Modifier.weight(1f))
            CircleIconButton(Icons.Filled.ChevronLeft, str.prevMonth) { vm.statsPrevMonth() }
            Spacer(Modifier.width(8.dp))
            CircleIconButton(Icons.Filled.ChevronRight, str.nextMonth) { vm.statsNextMonth() }
        }

        Spacer(Modifier.height(10.dp))

        FilledTonalButton(
            onClick = { vm.statsThisMonth() },
            shape = CircleShape,
            modifier = Modifier.height(36.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
        ) {
            Icon(Icons.Filled.EventAvailable, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(str.backToThisMonth, style = MaterialTheme.typography.labelLarge)
        }

        Spacer(Modifier.height(14.dp))

        // 汇总
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(accentBrush())
                .padding(horizontal = 22.dp, vertical = 20.dp)
        ) {
            Column {
                Text(
                    str.statsMonthTitle(year, month),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        if (cfg.enablePayCalc) str.money(summary.totalPay) else hoursValue(summary.totalHours),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    if (!cfg.enablePayCalc) {
                        Text(
                            " " + str.unitHours,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroPill(str.workDays, "${summary.recordCount} ${str.unitDays}")
                    HeroPill(str.totalHours, "${hoursValue(summary.totalHours)} ${str.unitHours}")
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // 分类型构成
        SectionCard {
            Column(Modifier.padding(vertical = 6.dp)) {
                BreakdownRow(
                    type = OvertimeType.WEEKDAY,
                    label = str.typeWithMult(
                        str.typeLabel(OvertimeType.WEEKDAY),
                        fmtNum(cfg.multiplier(OvertimeType.WEEKDAY)),
                    ),
                    hours = summary.weekdayHours,
                    total = summary.totalHours,
                )
                BreakdownRow(
                    type = OvertimeType.WEEKEND,
                    label = str.typeWithMult(
                        str.typeLabel(OvertimeType.WEEKEND),
                        fmtNum(cfg.multiplier(OvertimeType.WEEKEND)),
                    ),
                    hours = summary.weekendHours,
                    total = summary.totalHours,
                )
                BreakdownRow(
                    type = OvertimeType.HOLIDAY,
                    label = str.typeWithMult(
                        str.typeLabel(OvertimeType.HOLIDAY),
                        fmtNum(cfg.multiplier(OvertimeType.HOLIDAY)),
                    ),
                    hours = summary.holidayHours,
                    total = summary.totalHours,
                )
                Text(
                    if (cfg.enablePayCalc) str.rateNote(cfg.hourlyRate) else str.payOffNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(str.dailyHours, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(10.dp))

        if (dayHours.isEmpty()) {
            SectionCard {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    IconBadge(Icons.Filled.Insights, size = 48.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        str.noRecordsStats,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            SectionCard {
                Column(
                    Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    dayHours.toSortedMap().forEach { (iso, h) ->
                        val d = iso.substring(8).toInt()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                str.dayOfMonth(d),
                                Modifier.width(46.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(14.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth((h / maxHours).toFloat().coerceIn(0f, 1f))
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(barBrush())
                                )
                            }
                            Text(
                                hoursValue(h),
                                Modifier.width(52.dp),
                                textAlign = TextAlign.End,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroPill(label: String, value: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.65f),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun BreakdownRow(
    type: OvertimeType,
    label: String,
    hours: Double,
    total: Double,
) {
    val color = typeColor(type)
    Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                hoursValue(hours) + " " + LocalStrings.current.unitHours,
                style = MaterialTheme.typography.labelLarge,
                color = color,
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(if (total > 0) (hours / total).toFloat().coerceIn(0f, 1f) else 0f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun barBrush(): Brush = Brush.horizontalGradient(
    listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
    )
)
