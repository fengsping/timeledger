package io.github.fengsping.timeledger.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fengsping.timeledger.AppLang
import io.github.fengsping.timeledger.LocalStrings
import io.github.fengsping.timeledger.OvertimeViewModel
import io.github.fengsping.timeledger.RateConfig
import io.github.fengsping.timeledger.Strings
import io.github.fengsping.timeledger.fmtNum

private enum class SettingsPage { MAIN, WAGE, ABOUT }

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
        SettingsPage.ABOUT -> AboutPage(onBack = { page = SettingsPage.MAIN })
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

    val wageSummary = when {
        !cfg.enablePayCalc -> str.wageSumOff
        cfg.hourlyRate <= 0 -> str.wageSumNoRate
        else -> str.wageSumRate(cfg.hourlyRate, cfg.useMultiplier)
    }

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

            // 语言选择
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(vertical = 8.dp)) {
                    Text(
                        str.language,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                    LangRow(str.langSystem, lang == AppLang.SYSTEM) { vm.setLang(AppLang.SYSTEM) }
                    LangRow(str.langChinese, lang == AppLang.ZH) { vm.setLang(AppLang.ZH) }
                    LangRow(str.langEnglish, lang == AppLang.EN) { vm.setLang(AppLang.EN) }
                }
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
private fun LangRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        RadioButton(selected = selected, onClick = onClick)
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
private fun AboutPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val str: Strings = LocalStrings.current
    val version = appVersion()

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
