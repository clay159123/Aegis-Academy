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

private val LimestoneScheme = lightColorScheme(
    primary = AegisCrimson, onPrimary = Color(0xFFFFF8F6),
    primaryContainer = CrimsonContainer, onPrimaryContainer = CrimsonDeep,
    secondary = GraniteSlate, onSecondary = Color.White,
    secondaryContainer = SlateContainer, onSecondaryContainer = GraniteSlate,
    tertiary = Brass, onTertiary = Color.White,
    tertiaryContainer = BrassContainer, onTertiaryContainer = Color(0xFF4A3510),
    background = Limestone, onBackground = Ink,
    surface = Vellum, onSurface = Ink,
    surfaceVariant = Sandstone, onSurfaceVariant = InkSoft,
    surfaceContainerLowest = Vellum, surfaceContainerLow = Vellum,
    surfaceContainer = Sandstone, surfaceContainerHigh = SandstoneDeep, surfaceContainerHighest = SandstoneDeep,
    outline = CarvedLine, outlineVariant = CarvedLine.copy(alpha = 0.55f),
    error = CrimsonSignal, onError = Color.White
)

private val EveningSlateScheme = darkColorScheme(
    primary = CrimsonNight, onPrimary = Basalt,
    primaryContainer = CrimsonNightContainer, onPrimaryContainer = Color(0xFFFFDADC),
    secondary = Color(0xFFB4C0D3), onSecondary = Basalt,
    secondaryContainer = CharcoalHigh, onSecondaryContainer = ParchmentText,
    tertiary = BrassBright, onTertiary = Basalt,
    tertiaryContainer = Color(0xFF4A3A18), onTertiaryContainer = BrassContainer,
    background = Basalt, onBackground = ParchmentText,
    surface = SlateGranite, onSurface = ParchmentText,
    surfaceVariant = DeepCharcoal, onSurfaceVariant = ParchmentSoft,
    surfaceContainerLowest = Basalt, surfaceContainerLow = SlateGranite,
    surfaceContainer = DeepCharcoal, surfaceContainerHigh = CharcoalHigh, surfaceContainerHighest = CharcoalHigh,
    outline = NightLine, outlineVariant = NightLine.copy(alpha = 0.55f),
    error = CrimsonNight, onError = Basalt
)

/** Status and heritage colors that Material's scheme has no slot for. */
@Immutable
data class AcademyColors(
    val brass: Color,
    val brassBright: Color,
    val positive: Color,
    val warning: Color,
    val negative: Color,
    val crimson: Color,
    val stoneLine: Color
)

private val LightExtras = AcademyColors(Brass, BrassBright, LaurelOlive, AlertAmber, CrimsonSignal, AegisCrimson, CarvedLine)
private val DarkExtras = AcademyColors(BrassBright, BrassContainer, Color(0xFF7FC79A), Color(0xFFE6A04E), CrimsonNight, CrimsonNight, NightLine)

val LocalAcademyColors = staticCompositionLocalOf { LightExtras }

val AcademyShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun AegisAcademyTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAcademyColors provides if (darkTheme) DarkExtras else LightExtras) {
        MaterialTheme(
            colorScheme = if (darkTheme) EveningSlateScheme else LimestoneScheme,
            typography = AcademyTypography,
            shapes = AcademyShapes,
            content = content
        )
    }
}
