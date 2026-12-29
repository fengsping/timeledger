package io.github.fengsping.timeledger.ui

import android.Manifest
import android.os.Build
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fengsping.timeledger.AppLang
import io.github.fengsping.timeledger.LocalStrings
import io.github.fengsping.timeledger.OvertimeRecord
import io.github.fengsping.timeledger.OvertimeType
import io.github.fengsping.timeledger.OvertimeViewModel
import io.github.fengsping.timeledger.RateConfig
import io.github.fengsping.timeledger.Reminder
import io.github.fengsping.timeledger.Strings
import io.github.fengsping.timeledger.UpdateState
import io.github.fengsping.timeledger.fmtNum
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private enum class SettingsPage { MAIN, WAGE, ABOUT }

private const val REPO_URL = "https://github.com/fengsping/timeledger"
private const val RELEASES_URL = "https://github.com/fengsping/timeledger/releases"

private fun backupJson(records: List<OvertimeRecord>, settings: RateConfig): String {
    val arr = JSONArray()
    for (r in records) {
        arr.put(
            JSONObject().apply {
                put("id", r.id)
                put("date", r.date)
                put("start", r.startMinute)
                put("end", r.endMinute)
                put("type", r.type.name)
                put("note", r.note)
                put("duration", r.durationMinute ?: JSONObject.NULL)
            }
        )
    }
    val cfg = JSONObject().apply {
        put("enablePayCalc", settings.enablePayCalc)
        put("useMultiplier", settings.useMultiplier)
        put("hourlyRate", settings.hourlyRate)
        put("multWeekday", settings.weekdayMultiplier)
        put("multWeekend", settings.weekendMultiplier)
        put("multHoliday", settings.holidayMultiplier)
    }
    return JSONObject().apply {
        put("app", "timeledger")
        put("version", 1)
        put("settings", cfg)
        put("records", arr)
    }.toString()
}

private fun parseBackup(body: String): Pair<List<OvertimeRecord>, RateConfig?> {
    val root = JSONObject(body)
    val arr = if (root.has("records")) root.getJSONArray("records") else JSONArray(body)
    val list = mutableListOf<OvertimeRecord>()
    for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        list.add(
            OvertimeRecord(
                id = o.optString("id", UUID.randomUUID().toString()),
                date = o.getString("date"),
                startMinute = o.getInt("start"),
                endMinute = o.getInt("end"),
                type = OvertimeType.fromName(o.optString("type", "WEEKDAY")),
                note = o.optString("note", ""),
                durationMinute = if (o.has("duration") && !o.isNull("duration")) o.getInt("duration") else null,
            )
        )
    }
    require(list.isNotEmpty()) { "empty backup" }
    val cfg = if (root.has("settings")) {
        val o = root.getJSONObject("settings")
        RateConfig(
            enablePayCalc = o.optBoolean("enablePayCalc", true),
            useMultiplier = o.optBoolean("useMultiplier", true),
            hourlyRate = o.optDouble("hourlyRate", 0.0),
            weekdayMultiplier = o.optDouble("multWeekday", 1.5),
            weekendMultiplier = o.optDouble("multWeekend", 2.0),
            holidayMultiplier = o.optDouble("multHoliday", 3.0),
        )
    } else null
    return list to cfg
}

private fun backupFileName(): String {
    val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.getDefault()).format(Date())
    return "timeledger-backup-$stamp.json"
}

@Composable
fun SettingsScreen(vm: OvertimeViewModel) {
    var page by remember { mutableStateOf(SettingsPage.MAIN) }
    BackHandler(enabled = page != SettingsPage.MAIN) { page = SettingsPage.MAIN }

    when (page) {
        SettingsPage.MAIN -> SettingsMain(
            vm = vm,
            onOpenWage = { page = SettingsPage.WAGE },
            onOpenAbout = { page = SettingsPage.ABOUT },
        )

        SettingsPage.WAGE -> WageSettingsPage(vm = vm, onBack = { page = SettingsPage.MAIN })
        SettingsPage.ABOUT -> AboutPage(vm = vm, onBack = { page = SettingsPage.MAIN })
    }
}

/** 子页面顶部：圆形返回按钮 + 大标题 */
@Composable
private fun SubPageHeader(title: String, onBack: () -> Unit) {
    val str = LocalStrings.current
    CircleIconButton(
        icon = Icons.AutoMirrored.Filled.ArrowBack,
        contentDescription = str.back,
        onClick = onBack,
    )
    Spacer(Modifier.height(16.dp))
    Text(title, style = MaterialTheme.typography.displaySmall)
    Spacer(Modifier.height(16.dp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsMain(
    vm: OvertimeViewModel,
    onOpenWage: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val cfg by vm.settings.collectAsState()
    val lang by vm.lang.collectAsState()
    val str = LocalStrings.current
    val version = appVersion()
    val context = LocalContext.current

    var backupMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val reminderCfg by vm.reminder.collectAsState()
    var showTimePicker by remember { mutableStateOf(false) }
    var notifAllowed by remember { mutableStateOf(Reminder.hasPermission(context)) }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifAllowed = granted
        if (granted) vm.updateReminder(vm.reminder.value)
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val json = backupJson(vm.records.value, vm.settings.value)
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter().use { it?.write(json) }
                }.isSuccess
            }
            backupMsg = if (ok) str.exportDone else str.importFailed
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val body = context.contentResolver.openInputStream(uri)?.bufferedReader().use { it?.readText() } ?: ""
                    parseBackup(body)
                }
            }
            result.onSuccess { (records, cfgIn) ->
                vm.importRecords(records)
                if (cfgIn != null) vm.updateSettings(cfgIn)
                backupMsg = str.importDone.format(records.size)
            }.onFailure { backupMsg = str.importFailed }
        }
    }

    val wageSummary = when {
        !cfg.enablePayCalc -> str.wageSumOff
        cfg.hourlyRate <= 0 -> str.wageSumNoRate
        else -> str.wageSumRate(cfg.hourlyRate, cfg.useMultiplier)
    }

    val langOptions = listOf(
        AppLang.SYSTEM to str.langSystem,
        AppLang.ZH to str.langChinese,
        AppLang.EN to str.langEnglish,
        AppLang.RU to str.langRussian,
    )
    var langExpanded by remember { mutableStateOf(false) }
    val selectedLabel = langOptions.firstOrNull { it.first == lang }?.second ?: str.langSystem

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(str.settingsTitle, style = MaterialTheme.typography.displaySmall)

        SectionCard {
            ActionRow(
                icon = Icons.Filled.Payments,
                title = str.wageSettings,
                subtitle = wageSummary,
                onClick = onOpenWage,
            )
        }

        // 功能设置：每日记录提醒
        SectionCard {
            Column(Modifier.padding(vertical = 12.dp)) {
                Text(
                    str.featureSettings,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconBadge(Icons.Filled.NotificationsActive, size = 42.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(
                        Modifier
                            .weight(1f)
                            .pointerInput(Unit) { detectTapGestures(onLongPress = { vm.testReminder() }) }
                    ) {
                        Text(str.reminderTitle, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (reminderCfg.enabled) str.reminderSubAt(reminderCfg.timeText())
                            else str.reminderOff,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = reminderCfg.enabled,
                        onCheckedChange = { on ->
                            vm.updateReminder(reminderCfg.copy(enabled = on))
                            if (on && !Reminder.hasPermission(context)) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            if (on) Reminder.requestBatteryExempt(context)
                        },
                    )
                }
                if (reminderCfg.enabled) {
                    InsetDivider(startIndent = 0.dp)
                    ActionRow(
                        icon = Icons.Filled.Schedule,
                        title = str.reminderTime,
                        subtitle = reminderCfg.timeText(),
                        iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = { showTimePicker = true },
                    )
                    if (!notifAllowed) {
                        Text(
                            str.reminderPermission,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                        )
                        TextButton(
                            onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier.padding(horizontal = 10.dp),
                        ) { Text(str.reminderPermissionAction) }
                    }
                    if (!Reminder.isBatteryExempt(context)) {
                        Text(
                            str.reminderBattery,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                        )
                        TextButton(
                            onClick = { Reminder.requestBatteryExempt(context) },
                            modifier = Modifier.padding(horizontal = 10.dp),
                        ) { Text(str.reminderPermissionAction) }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        !Reminder.canExactAlarm(context)
                    ) {
                        Text(
                            str.reminderExactAlarm,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                        )
                        TextButton(
                            onClick = { Reminder.openExactAlarmSettings(context) },
                            modifier = Modifier.padding(horizontal = 10.dp),
                        ) { Text(str.reminderPermissionAction) }
                    }
                    val nextAt by vm.reminderNext.collectAsState()
                    val lastAt by vm.reminderLastFire.collectAsState()
                    val fmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
                    Text(
                        str.reminderNextLabel + "：" + if (nextAt > 0) fmt.format(Date(nextAt)) else str.reminderNever,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
                    )
                    Text(
                        str.reminderLastLabel + "：" + if (lastAt > 0) fmt.format(Date(lastAt)) else str.reminderNever,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
                    )
                    Text(
                        str.reminderTip,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    )
                }
            }
        }

        // 语言选择（折叠下拉）
        SectionCard {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                ExposedDropdownMenuBox(
                    expanded = langExpanded,
                    onExpandedChange = { langExpanded = it },
                ) {
                    TextField(
                        value = selectedLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(str.language) },
                        leadingIcon = { Icon(Icons.Filled.Translate, contentDescription = null) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = langExpanded) },
                        shape = RoundedCornerShape(18.dp),
                        colors = TextFieldDefaults.colors(
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = langExpanded,
                        onDismissRequest = { langExpanded = false },
                    ) {
                        langOptions.forEach { (l, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = { vm.setLang(l); langExpanded = false },
                            )
                        }
                    }
                }
            }
        }

        // 数据备份
        SectionCard {
            ActionRow(
                icon = Icons.Filled.FileUpload,
                title = str.exportData,
                subtitle = str.exportSubtitle,
                iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                showArrow = false,
            ) { exportLauncher.launch(backupFileName()) }
            InsetDivider()
            ActionRow(
                icon = Icons.Filled.FileDownload,
                title = str.importData,
                subtitle = str.importSubtitle,
                iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                showArrow = false,
            ) { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
        }

        backupMsg?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 4.dp),
            )
        }

        SectionCard {
            ActionRow(
                icon = Icons.Filled.Info,
                title = str.aboutApp,
                subtitle = if (version.isBlank()) str.acknowledgements
                else str.versionPrefix + version + " · " + str.acknowledgements,
                onClick = onOpenAbout,
                iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }

        Text(
            str.licenseNotice,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            textAlign = TextAlign.Center,
        )
    }

    if (showTimePicker) {
        val pickerState = rememberTimePickerState(
            initialHour = reminderCfg.hour,
            initialMinute = reminderCfg.minute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            shape = RoundedCornerShape(30.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(str.reminderTime, style = MaterialTheme.typography.titleLarge) },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                Button(
                    onClick = {
                        vm.updateReminder(
                            reminderCfg.copy(hour = pickerState.hour, minute = pickerState.minute)
                        )
                        showTimePicker = false
                    },
                    shape = CircleShape,
                ) { Text(str.save) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text(str.cancel) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WageSettingsPage(vm: OvertimeViewModel, onBack: () -> Unit) {
    val cfg by vm.settings.collectAsState()
    val str = LocalStrings.current

    var enableCalc by remember(cfg.enablePayCalc) { mutableStateOf(cfg.enablePayCalc) }
    var useMult by remember(cfg.useMultiplier) { mutableStateOf(cfg.useMultiplier) }
    var rateText by remember(cfg.hourlyRate) { mutableStateOf(if (cfg.hourlyRate > 0) fmtNum(cfg.hourlyRate) else "") }
    var multWeekdayText by remember(cfg.weekdayMultiplier) { mutableStateOf(fmtNum(cfg.weekdayMultiplier)) }
    var multWeekendText by remember(cfg.weekendMultiplier) { mutableStateOf(fmtNum(cfg.weekendMultiplier)) }
    var multHolidayText by remember(cfg.holidayMultiplier) { mutableStateOf(fmtNum(cfg.holidayMultiplier)) }
    var saved by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SubPageHeader(str.wageSettings, onBack)

        SectionCard {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(Icons.Filled.Payments, size = 42.dp)
                Spacer(Modifier.width(14.dp))
                Text(
                    str.calcWage,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = enableCalc, onCheckedChange = { enableCalc = it })
            }
        }

        if (enableCalc) {
            SectionCard {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it },
                        label = { Text(str.hourlyRateLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = fieldColors(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            str.useMultiplierLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(checked = useMult, onCheckedChange = { useMult = it })
                    }
                    if (useMult) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = multWeekdayText,
                                onValueChange = { multWeekdayText = it },
                                label = { Text(str.multWeekdayLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.weight(1f),
                                colors = fieldColors(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            )
                            OutlinedTextField(
                                value = multWeekendText,
                                onValueChange = { multWeekendText = it },
                                label = { Text(str.multWeekendLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.weight(1f),
                                colors = fieldColors(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            )
                            OutlinedTextField(
                                value = multHolidayText,
                                onValueChange = { multHolidayText = it },
                                label = { Text(str.multHolidayLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.weight(1f),
                                colors = fieldColors(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            )
                        }
                    }
                }
            }
        }

        PillButton(text = str.save, onClick = {
            val rate = rateText.toDoubleOrNull() ?: 0.0
            val mw = multWeekdayText.toDoubleOrNull()
            val me = multWeekendText.toDoubleOrNull()
            val mh = multHolidayText.toDoubleOrNull()
            when {
                enableCalc && rate <= 0 ->
                    hint = str.errNeedRate

                enableCalc && useMult && (mw == null || mw <= 0 || me == null || me <= 0 || mh == null || mh <= 0) ->
                    hint = str.errMultiplierPositive

                else -> {
                    vm.updateSettings(
                        RateConfig(
                            enablePayCalc = enableCalc,
                            useMultiplier = useMult,
                            hourlyRate = rate,
                            weekdayMultiplier = mw ?: 1.5,
                            weekendMultiplier = me ?: 2.0,
                            holidayMultiplier = mh ?: 3.0,
                        )
                    )
                    saved = true
                    hint = null
                }
            }
        })

        if (saved) {
            Text(
                str.saved,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
        hint?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
)

private data class OssRepo(
    val name: String,
    val usageZh: String,
    val usageEn: String,
    val url: String,
)

private val ossRepos = listOf(
    OssRepo(
        name = "androidx/androidx",
        usageZh = "Jetpack Compose、Material 3、Lifecycle、DataStore、Activity",
        usageEn = "Jetpack Compose, Material 3, Lifecycle, DataStore, Activity",
        url = "https://github.com/androidx/androidx",
    ),
    OssRepo(
        name = "JetBrains/kotlin",
        usageZh = "Kotlin 语言与标准库",
        usageEn = "Kotlin language and standard library",
        url = "https://github.com/JetBrains/kotlin",
    ),
    OssRepo(
        name = "Kotlin/kotlinx.coroutines",
        usageZh = "协程与异步任务",
        usageEn = "Coroutines and async tasks",
        url = "https://github.com/Kotlin/kotlinx.coroutines",
    ),
    OssRepo(
        name = "gradle/gradle",
        usageZh = "构建工具",
        usageEn = "Build tool",
        url = "https://github.com/gradle/gradle",
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AboutPage(vm: OvertimeViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val str: Strings = LocalStrings.current
    val version = appVersion()
    val updateState by vm.updateState.collectAsState()

    val updateSubtitle = when (val s = updateState) {
        UpdateState.Idle -> str.checkUpdateSubtitle
        UpdateState.Checking -> str.updateChecking
        is UpdateState.UpToDate -> str.updateUpToDate.format(s.latest)
        is UpdateState.Newer -> str.updateNewer.format(s.latest)
        UpdateState.Failed -> str.updateFailed
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SubPageHeader(str.aboutApp, onBack)

        // 应用标识
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Filled.CalendarMonth, size = 64.dp)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(str.appName, style = MaterialTheme.typography.headlineSmall)
                if (version.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Text(
                            str.versionPrefix + version,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        SectionCard {
            ActionRow(
                icon = Icons.Filled.Code,
                title = str.sourceCode,
                subtitle = str.sourceCodeSubtitle,
            ) {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(REPO_URL))) }
            }
            InsetDivider()
            ActionRow(
                icon = Icons.Filled.SystemUpdate,
                title = str.checkUpdate,
                subtitle = updateSubtitle,
            ) {
                when (updateState) {
                    is UpdateState.Newer, is UpdateState.UpToDate ->
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES_URL))) }
                    else -> vm.checkUpdate()
                }
            }
            InsetDivider()
            ActionRow(
                icon = Icons.Filled.Star,
                title = str.starTitle,
                subtitle = str.starSubtitle,
            ) {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(REPO_URL))) }
            }
        }

        SectionCard {
            Column(
                Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(str.aiNotice, style = MaterialTheme.typography.bodyMedium)
                Text(
                    str.licenseNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SectionCard {
            Column(Modifier.padding(vertical = 6.dp)) {
                Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                    Text(str.acknowledgements, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        str.ackDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ossRepos.forEach { repo ->
                    InsetDivider(startIndent = 18.dp)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(repo.url)))
                                }
                            }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Text(repo.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (str.langKey == "zh") repo.usageZh else repo.usageEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            repo.url.removePrefix("https://"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun appVersion(): String {
    val context = LocalContext.current
    return remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }
}
