package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode

@Immutable
data class SudokuBoardColors(
    val boardSurface: Color,
    val cellSelected: Color,
    val cellPeer: Color,
    val cellSameDigit: Color,
    val cellConflict: Color,
    val cellHintTarget: Color,
    val cellHintRelated: Color,
    val cellHintEliminate: Color,
    val cellCompletedWave: Color,
    val gridThin: Color,
    val gridThick: Color,
    val givenText: Color,
    val userText: Color,
    val conflictText: Color,
    val hintText: Color,
    val noteText: Color,
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val accentAmber: Color,
    val accentAmberContainer: Color,
    val onAccentAmberContainer: Color,
    val isDark: Boolean,
)

private val LightBoardColors = SudokuBoardColors(
    boardSurface = LightBoardSurface,
    cellSelected = LightCellSelected,
    cellPeer = LightCellPeer,
    cellSameDigit = LightCellSameDigit,
    cellConflict = LightCellConflict,
    cellHintTarget = LightCellHintTarget,
    cellHintRelated = LightCellHintRelated,
    cellHintEliminate = LightCellHintEliminate,
    cellCompletedWave = LightCellCompletedWave,
    gridThin = LightGridThin,
    gridThick = LightGridThick,
    givenText = SumiText,
    userText = IndigoInk,
    conflictText = VermilionInk,
    hintText = OchreSeal,
    noteText = LightNoteText,
    success = JadeInk,
    successContainer = JadeWash,
    onSuccessContainer = JadeOnWash,
    accentAmber = OchreSeal,
    accentAmberContainer = OchreWash,
    onAccentAmberContainer = OchreOnWash,
    isDark = false,
)

private val DarkBoardColors = SudokuBoardColors(
    boardSurface = DarkBoardSurface,
    cellSelected = DarkCellSelected,
    cellPeer = DarkCellPeer,
    cellSameDigit = DarkCellSameDigit,
    cellConflict = DarkCellConflict,
    cellHintTarget = DarkCellHintTarget,
    cellHintRelated = DarkCellHintRelated,
    cellHintEliminate = DarkCellHintEliminate,
    cellCompletedWave = DarkCellCompletedWave,
    gridThin = DarkGridThin,
    gridThick = DarkGridThick,
    givenText = BoneText,
    userText = MoonlitCobalt,
    conflictText = CoralVermilion,
    hintText = LanternAmber,
    noteText = DarkNoteText,
    success = CeladonJade,
    successContainer = CeladonContainer,
    onSuccessContainer = CeladonOnContainer,
    accentAmber = LanternAmber,
    accentAmberContainer = LanternContainer,
    onAccentAmberContainer = LanternOnContainer,
    isDark = true,
)

val LocalSudokuColors = staticCompositionLocalOf { LightBoardColors }

private val KansoLightColorScheme = lightColorScheme(
    primary = IndigoInk,
    onPrimary = Color.White,
    primaryContainer = IndigoWash,
    onPrimaryContainer = IndigoOnWash,
    secondary = OchreSeal,
    onSecondary = Color.White,
    secondaryContainer = OchreWash,
    onSecondaryContainer = OchreOnWash,
    tertiary = JadeInk,
    onTertiary = Color.White,
    tertiaryContainer = JadeWash,
    onTertiaryContainer = JadeOnWash,
    error = VermilionInk,
    onError = Color.White,
    errorContainer = VermilionWash,
    onErrorContainer = VermilionOnWash,
    background = WashiBackground,
    onBackground = SumiText,
    surface = WashiSurface,
    onSurface = SumiText,
    surfaceVariant = WashiSurfaceContainer,
    onSurfaceVariant = SumiMuted,
    surfaceContainerLowest = WashiSurface,
    surfaceContainerLow = WashiSurfaceLow,
    surfaceContainer = WashiSurfaceContainer,
    surfaceContainerHigh = WashiSurfaceHigh,
    surfaceContainerHighest = WashiSurfaceHighest,
    outline = WashiOutline,
    outlineVariant = WashiOutlineVariant,
)

private val KansoDarkColorScheme = darkColorScheme(
    primary = MoonlitCobalt,
    onPrimary = MoonlitOnCobalt,
    primaryContainer = MoonlitContainer,
    onPrimaryContainer = MoonlitOnContainer,
    secondary = LanternAmber,
    onSecondary = LanternOnAmber,
    secondaryContainer = LanternContainer,
    onSecondaryContainer = LanternOnContainer,
    tertiary = CeladonJade,
    onTertiary = CeladonOnJade,
    tertiaryContainer = CeladonContainer,
    onTertiaryContainer = CeladonOnContainer,
    error = CoralVermilion,
    onError = CoralOnVermilion,
    errorContainer = CoralContainer,
    onErrorContainer = CoralOnContainer,
    background = SumiBackground,
    onBackground = BoneText,
    surface = SumiSurface,
    onSurface = BoneText,
    surfaceVariant = SumiSurfaceContainer,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = SumiBackground,
    surfaceContainerLow = SumiSurfaceLow,
    surfaceContainer = SumiSurfaceContainer,
    surfaceContainerHigh = SumiSurfaceHigh,
    surfaceContainerHighest = SumiSurfaceHighest,
    outline = SumiOutline,
    outlineVariant = SumiOutlineVariant,
)

val KansoShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun resolveDarkTheme(themeMode: ThemeMode): Boolean = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun KansoSudokuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) KansoDarkColorScheme else KansoLightColorScheme
    val boardColors = if (darkTheme) DarkBoardColors else LightBoardColors

    CompositionLocalProvider(LocalSudokuColors provides boardColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KansoTypography,
            shapes = KansoShapes,
            content = content,
        )
    }
}
