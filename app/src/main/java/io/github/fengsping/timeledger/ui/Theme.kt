package io.github.fengsping.timeledger.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.fengsping.timeledger.OvertimeType

private val LightColors = lightColorScheme(
    primary = Color(0xFF4A5AA8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE2E5F8),
    onPrimaryContainer = Color(0xFF141B47),
    secondary = Color(0xFF4A6B63),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3E8E2),
    onSecondaryContainer = Color(0xFF12241F),
    tertiary = Color(0xFF8A6430),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF3E5CE),
    onTertiaryContainer = Color(0xFF2A1D06),
    background = Color(0xFFF5F6FA),
    onBackground = Color(0xFF1B1D24),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1D24),
    surfaceVariant = Color(0xFFE4E6EF),
    onSurfaceVariant = Color(0xFF5A5F6E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFD),
    surfaceContainer = Color(0xFFF0F1F7),
    surfaceContainerHigh = Color(0xFFEAECF3),
    surfaceContainerHighest = Color(0xFFE3E6EF),
    outline = Color(0xFFB7BCC9),
    outlineVariant = Color(0xFFE0E3EC),
    error = Color(0xFFB8494F),
    onError = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB6BEE8),
    onPrimary = Color(0xFF1E2550),
    primaryContainer = Color(0xFF333C6E),
    onPrimaryContainer = Color(0xFFE2E5F8),
    secondary = Color(0xFFA9CFC5),
    onSecondary = Color(0xFF16332B),
    secondaryContainer = Color(0xFF2B4A42),
    onSecondaryContainer = Color(0xFFD3E8E2),
    tertiary = Color(0xFFDCC08A),
    onTertiary = Color(0xFF3A2C10),
    tertiaryContainer = Color(0xFF57441F),
    onTertiaryContainer = Color(0xFFF3E5CE),
    background = Color(0xFF0F1116),
    onBackground = Color(0xFFE4E6EE),
    surface = Color(0xFF16181F),
    onSurface = Color(0xFFE4E6EE),
    surfaceVariant = Color(0xFF2A2F3A),
    onSurfaceVariant = Color(0xFFADB2BF),
    surfaceContainerLowest = Color(0xFF0B0D12),
    surfaceContainerLow = Color(0xFF13151B),
    surfaceContainer = Color(0xFF1D2028),
    surfaceContainerHigh = Color(0xFF252933),
    surfaceContainerHighest = Color(0xFF2D323D),
    outline = Color(0xFF5A6070),
    outlineVariant = Color(0xFF303540),
    error = Color(0xFFE58D91),
    onError = Color(0xFF45090C),
)

private val AppTypography = Typography().let { base ->
    base.copy(
        displayMedium = base.displayMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-1).sp,
        ),
        displaySmall = base.displaySmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.6).sp,
        ),
        headlineMedium = base.headlineMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
        ),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

private val AppShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(26.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(32.dp),
)

@Composable
fun TimeLedgerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}

/** 工作日 / 休息日 / 节假日 的语义色，低饱和，明暗两套都可读 */
@Composable
fun typeColor(type: OvertimeType): Color {
    val dark = isSystemInDarkTheme()
    return when (type) {
        OvertimeType.WEEKDAY -> if (dark) Color(0xFF9AA8E0) else Color(0xFF4A5AA8)
        OvertimeType.WEEKEND -> if (dark) Color(0xFFD9A55C) else Color(0xFFB07B33)
        OvertimeType.HOLIDAY -> if (dark) Color(0xFFE08A8F) else Color(0xFFB8494F)
    }
}

/** 日历页汇总卡片：浅雾蓝 → 浅青，柔和对角渐变 */
@Composable
fun heroBrush(): Brush = if (isSystemInDarkTheme()) {
    Brush.linearGradient(listOf(Color(0xFF2C3358), Color(0xFF25423C)))
} else {
    Brush.linearGradient(listOf(Color(0xFFE3E6F8), Color(0xFFD9E9E4)))
}

/** 统计页汇总卡片：浅青 → 浅雾蓝 */
@Composable
fun accentBrush(): Brush = if (isSystemInDarkTheme()) {
    Brush.linearGradient(listOf(Color(0xFF23404A), Color(0xFF2C3358)))
} else {
    Brush.linearGradient(listOf(Color(0xFFDCEAF0), Color(0xFFE4E7F8)))
}
