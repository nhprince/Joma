package com.drdisagree.teledrive.presentation.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.drdisagree.teledrive.domain.model.ThemeColor
import com.drdisagree.teledrive.domain.model.ThemeStyle
import com.materialkolor.rememberDynamicColorScheme

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TeleDriveTheme(
    darkTheme: Boolean = systemDarkTheme(),
    themeColor: ThemeColor? = null,
    themeStyle: ThemeStyle = ThemeStyle.VIBRANT,
    pureBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val useSystem = themeColor == ThemeColor.AUTO
    val effectiveColor = themeColor ?: ThemeColor.YELLOW
    val baseScheme = (if (useSystem) platformColorScheme(darkTheme) else null)
        ?: rememberDynamicColorScheme(
            seedColor = effectiveColor.seedColor,
            isDark = darkTheme,
            style = themeStyle.paletteStyle
        )
    val themedScheme = if (effectiveColor == ThemeColor.YELLOW && !useSystem) {
        baseScheme.toNotebookPalette(darkTheme)
    } else {
        baseScheme
    }
    val colorScheme = if (darkTheme && pureBlack) themedScheme.toPureBlack() else themedScheme

    PlatformThemeSideEffects(darkTheme)

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = TeleDriveTypography,
        shapes = TeleDriveShapes,
        content = content
    )
}

/**
 * Refined warm notebook-paper surfaces inspired by classic khata ledger stationery:
 * soft cream paper & dark charcoal ink in light mode, warm dark ink & amber accents in dark mode.
 */
private fun ColorScheme.toNotebookPalette(darkTheme: Boolean): ColorScheme =
    if (darkTheme) {
        copy(
            background = Color(0xFF17140E),
            surface = Color(0xFF17140E),
            surfaceDim = Color(0xFF14110C),
            surfaceBright = Color(0xFF3E382C),
            surfaceContainerLowest = Color(0xFF110F0A),
            surfaceContainerLow = Color(0xFF1F1B14),
            surfaceContainer = Color(0xFF242017),
            surfaceContainerHigh = Color(0xFF2E291F),
            surfaceContainerHighest = Color(0xFF393327),
            onBackground = Color(0xFFECE5D3),
            onSurface = Color(0xFFECE5D3),
            onSurfaceVariant = Color(0xFFD0C6AF),
            outlineVariant = Color(0xFF463F30)
        )
    } else {
        copy(
            background = Color(0xFFFCF8EC),
            surface = Color(0xFFFCF8EC),
            surfaceDim = Color(0xFFE5DEC8),
            surfaceBright = Color(0xFFFFFDF6),
            surfaceContainerLowest = Color(0xFFFFFDF6),
            surfaceContainerLow = Color(0xFFF7F1E1),
            surfaceContainer = Color(0xFFF1E9D5),
            surfaceContainerHigh = Color(0xFFEAE0C8),
            surfaceContainerHighest = Color(0xFFE3D7BC),
            onBackground = Color(0xFF1E1A11),
            onSurface = Color(0xFF1E1A11),
            onSurfaceVariant = Color(0xFF4D4635),
            outlineVariant = Color(0xFFD9CEB2)
        )
    }
