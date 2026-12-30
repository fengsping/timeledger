package io.github.fengsping.timeledger

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import io.github.fengsping.timeledger.ui.CalendarScreen
import io.github.fengsping.timeledger.ui.IconBadge
import io.github.fengsping.timeledger.ui.SettingsScreen
import io.github.fengsping.timeledger.ui.StatsScreen
import io.github.fengsping.timeledger.ui.TimeLedgerTheme

enum class Tab(
    val icon: ImageVector,
    val outlined: ImageVector,
) {
    CALENDAR(Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    STATS(Icons.Filled.BarChart, Icons.Outlined.BarChart),
    SETTINGS(Icons.Filled.Settings, Icons.Outlined.Settings);

    fun label(s: Strings): String = when (this) {
        CALENDAR -> s.tabCalendar
        STATS -> s.tabStats
        SETTINGS -> s.tabSettings
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: OvertimeViewModel = viewModel()
            val lang by vm.lang.collectAsState()
            CompositionLocalProvider(LocalStrings provides stringsFor(lang)) {
                TimeLedgerTheme {
                    MainScaffold(vm)
                }
            }
        }
    }
}

@Composable
fun MainScaffold(vm: OvertimeViewModel) {
    var tab by remember { mutableStateOf(Tab.CALENDAR) }
    val str = LocalStrings.current
    val introLoaded by vm.introLoaded.collectAsState()
    val introShown by vm.introShown.collectAsState()

    // 打开应用就申请通知权限（Android 13+），记录提醒需要它
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var notifAsked by remember { mutableStateOf(false) }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    // 等界面 RESUMED 再弹权限框，组合阶段直接 launch 会被系统忽略
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !Reminder.hasPermission(context) && !notifAsked
            ) {
                notifAsked = true
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            // 每次回到前台重排一次，防止闹钟被系统清掉
            vm.resyncReminder()
            WidgetUpdater.refresh(context)
        }
    }

    if (introLoaded && !introShown) {
        IntroDialog(vm)
    }

    // 左右滑动切换三个页面，底栏与手势双向同步
    val pagerState = rememberPagerState(initialPage = tab.ordinal) { Tab.entries.size }
    val scope = rememberCoroutineScope()
    LaunchedEffect(pagerState.currentPage) { tab = Tab.entries[pagerState.currentPage] }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            FloatingNavBar(tab) { target ->
                tab = target
                scope.launch { pagerState.animateScrollToPage(target.ordinal) }
            }
        },
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) { page ->
            when (Tab.entries[page]) {
                Tab.CALENDAR -> CalendarScreen(vm)
                Tab.STATS -> StatsScreen(vm)
                Tab.SETTINGS -> SettingsScreen(vm)
            }
        }
    }
}

/** 悬浮胶囊底栏：选中项显示实心胶囊 */
@Composable
private fun FloatingNavBar(current: Tab, onSelect: (Tab) -> Unit) {
    val str = LocalStrings.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 10.dp),
        shape = RoundedCornerShape(30.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        shadowElevation = 10.dp,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Tab.entries.forEach { t ->
                NavItem(
                    tab = t,
                    label = t.label(str),
                    selected = current == t,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelect(t) },
                )
            }
        }
    }
}

@Composable
private fun NavItem(
    tab: Tab,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(220),
        label = "navBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "navFg",
    )
    Column(
        modifier
            .height(50.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable {
                if (!selected) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            if (selected) tab.icon else tab.outlined,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(21.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = fg,
            maxLines = 1,
        )
    }
}

/** 首次启动的使用声明：大圆角卡片式弹窗 */
@Composable
private fun IntroDialog(vm: OvertimeViewModel) {
    val str = LocalStrings.current
    val items = listOf(str.introPurpose, str.introLicense, str.introLocal, str.introDisclaimer)
    Dialog(onDismissRequest = { vm.markIntroSeen() }) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
        ) {
            Column(Modifier.padding(24.dp)) {
                IconBadge(
                    icon = Icons.Filled.CalendarMonth,
                    size = 56.dp,
                )
                Spacer(Modifier.height(16.dp))
                Text(str.introTitle, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(14.dp))
                items.forEach { line ->
                    Row(
                        Modifier.padding(vertical = 5.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            Modifier
                                .padding(top = 7.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            line,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { vm.markIntroSeen() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Text(
                        str.introAccept,
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
