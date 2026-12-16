package io.github.fengsping.timeledger

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.fengsping.timeledger.ui.CalendarScreen
import io.github.fengsping.timeledger.ui.SettingsScreen
import io.github.fengsping.timeledger.ui.StatsScreen

enum class Tab(val icon: ImageVector) {
    CALENDAR(Icons.Filled.CalendarMonth),
    STATS(Icons.Filled.BarChart),
    SETTINGS(Icons.Filled.Settings);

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
                AppTheme {
                    MainScaffold(vm)
                }
            }
        }
    }
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    MaterialTheme(
        colorScheme = if (dark) {
            darkColorScheme(primary = Color(0xFF7FB5F2))
        } else {
            lightColorScheme(
                primary = Color(0xFF1E6FD9),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFD9E8FB),
                onPrimaryContainer = Color(0xFF0C3C74),
                background = Color(0xFFF5F7FB),
                surface = Color(0xFFFFFFFF),
                surfaceVariant = Color(0xFFE8EEF6),
                onSurfaceVariant = Color(0xFF5A6675),
                outline = Color(0xFFB7C4D4),
            )
        },
        content = content,
    )
}

@Composable
fun MainScaffold(vm: OvertimeViewModel) {
    var tab by remember { mutableStateOf(Tab.CALENDAR) }
    val str = LocalStrings.current

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, contentDescription = t.label(str)) },
                        label = { Text(t.label(str)) },
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                Tab.CALENDAR -> CalendarScreen(vm)
                Tab.STATS -> StatsScreen(vm)
                Tab.SETTINGS -> SettingsScreen(vm)
            }
        }
    }
}
