package io.github.fengsping.timeledger.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fengsping.timeledger.AppLang
import io.github.fengsping.timeledger.LocalStrings
import io.github.fengsping.timeledger.OvertimeRecord
import io.github.fengsping.timeledger.OvertimeType
import io.github.fengsping.timeledger.OvertimeViewModel
import io.github.fengsping.timeledger.RateConfig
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

@Composable
private fun AboutAction(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = 12.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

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
            result.onSuccess { (records, cfg) ->
                vm.importRecords(records)
                if (cfg != null) vm.updateSettings(cfg)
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
    )
    var langExpanded by remember { mutableStateOf(false) }
    val selectedLabel = langOptions.firstOrNull { it.first == lang }?.second ?: str.langSystem

    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text(str.settingsTitle) }) },
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            MenuCard(
                title = str.wageSettings,
                subtitle = wageSummary,
                onClick = onOpenWage,
            )

            // 语言选择（折叠下拉）
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = langExpanded,
                        onExpandedChange = { langExpanded = it },
                    ) {
                        TextField(
                            value = selectedLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(str.language) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = langExpanded) },
                            colors = TextFieldDefaults.colors(
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                            ),
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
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
            Card(Modifier.fillMaxWidth()) {
                Column {
                    AboutAction(
                        icon = Icons.Filled.FileUpload,
                        title = str.exportData,
                        subtitle = str.exportSubtitle,
                    ) { exportLauncher.launch(backupFileName()) }
                    HorizontalDivider()
                    AboutAction(
                        icon = Icons.Filled.FileDownload,
                        title = str.importData,
                        subtitle = str.importSubtitle,
                    ) { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                }
            }
            backupMsg?.let {
                Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            }

            MenuCard(
                title = str.aboutApp,
                subtitle = if (version.isBlank()) str.acknowledgements
                else str.versionPrefix + version + " · " + str.acknowledgements,
                onClick = onOpenAbout,
            )
        }
    }
}

@Composable
private fun MenuCard(title: String, subtitle: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(str.wageSettings) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = str.back)
                    }
                },
            )
        },
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Card {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        str.calcWage,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = enableCalc, onCheckedChange = { enableCalc = it })
                }
            }

            if (enableCalc) {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = rateText,
                            onValueChange = { rateText = it },
                            label = { Text(str.hourlyRateLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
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
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                )
                                OutlinedTextField(
                                    value = multWeekendText,
                                    onValueChange = { multWeekendText = it },
                                    label = { Text(str.multWeekendLabel) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                )
                                OutlinedTextField(
                                    value = multHolidayText,
                                    onValueChange = { multHolidayText = it },
                                    label = { Text(str.multHolidayLabel) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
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
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(str.save) }

            if (saved) {
                Text(str.saved, color = MaterialTheme.colorScheme.primary)
            }
            hint?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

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

    val updateSubtitle = when (updateState) {
        UpdateState.Idle -> str.checkUpdateSubtitle
        UpdateState.Checking -> str.updateChecking
        is UpdateState.UpToDate -> str.updateUpToDate.format((updateState as UpdateState.UpToDate).latest)
        is UpdateState.Newer -> str.updateNewer.format((updateState as UpdateState.Newer).latest)
        UpdateState.Failed -> str.updateFailed
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(str.aboutApp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = str.back)
                    }
                },
            )
        },
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 12.dp),
                )
                Column {
                    Text(str.appName, style = MaterialTheme.typography.titleLarge)
                    Text(
                        if (version.isBlank()) "" else str.versionPrefix + version,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column {
                    AboutAction(
                        icon = Icons.Filled.Code,
                        title = str.sourceCode,
                        subtitle = str.sourceCodeSubtitle,
                    ) {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(REPO_URL))) }
                    }
                    HorizontalDivider()
                    AboutAction(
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
                    HorizontalDivider()
                    AboutAction(
                        icon = Icons.Filled.Star,
                        title = str.starTitle,
                        subtitle = str.starSubtitle,
                    ) {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(REPO_URL))) }
                    }
                }
            }

            HorizontalDivider()

            Text(str.aiNotice, style = MaterialTheme.typography.bodyMedium)
            Text(
                str.licenseNotice,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider()

            Text(str.acknowledgements, style = MaterialTheme.typography.titleMedium)
            Text(
                str.ackDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Card(Modifier.fillMaxWidth()) {
                Column {
                    ossRepos.forEachIndexed { i, repo ->
                        if (i > 0) HorizontalDivider()
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(repo.url)))
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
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
            Spacer(Modifier.height(16.dp))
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
