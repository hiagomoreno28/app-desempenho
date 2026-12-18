package com.hiago.desempenho.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode(val label: String) { System("Sistema"), Light("Claro"), Dark("Escuro"), Black("Preto") }

/** Cor de destaque (botões, aba ativa, seleção). Jade é a do redesign; Azul era a original. */
enum class Accent(
    val label: String,
    val light: Color, val lightContainer: Color, val onLightContainer: Color,
    val dark: Color, val onDark: Color, val darkContainer: Color, val onDarkContainer: Color,
) {
    Jade("Jade", Tokens.PrimaryLight, Color(0xFFDCEFE8), Color(0xFF0B3B2F), Tokens.PrimaryDark, Color(0xFF0F2A22), Color(0xFF1E4A3E), Color(0xFFCDEFE3)),
    Azul("Azul", Color(0xFF3F5BD9), Color(0xFFE3E8FD), Color(0xFF0E2178), Color(0xFFA8B6FF), Color(0xFF0E1A5C), Color(0xFF2A3A8C), Color(0xFFDDE2FF)),
    Verde("Verde", Color(0xFF1F8A5B), Color(0xFFDDF3E7), Color(0xFF0B3D26), Color(0xFF5FD39A), Color(0xFF00391F), Color(0xFF1E5A3D), Color(0xFFD2F5E2)),
    Laranja("Laranja", Color(0xFFB85A1A), Color(0xFFFCE6D6), Color(0xFF5A2A06), Color(0xFFF2A36B), Color(0xFF4A2000), Color(0xFF6B3A14), Color(0xFFFFE2CC)),
    Rosa("Rosa", Color(0xFFB8407E), Color(0xFFF9E0EE), Color(0xFF5A1239), Color(0xFFE9A3C9), Color(0xFF4A0F30), Color(0xFF6B2450), Color(0xFFFFD9EE)),
    ;

    fun primary(dark: Boolean) = if (dark) this.dark else light
}

private fun androidx.compose.material3.ColorScheme.withAccent(a: Accent, dark: Boolean) =
    if (a == Accent.Jade) this else copy(
        primary = a.primary(dark),
        onPrimary = if (dark) a.onDark else Color.White,
        primaryContainer = if (dark) a.darkContainer else a.lightContainer,
        onPrimaryContainer = if (dark) a.onDarkContainer else a.onLightContainer,
        secondaryContainer = if (dark) a.darkContainer else a.lightContainer,
        onSecondaryContainer = if (dark) a.onDarkContainer else a.onLightContainer,
        inversePrimary = a.primary(!dark),
    )

private val LightScheme = lightColorScheme(
    primary = Tokens.PrimaryLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEFE8),
    onPrimaryContainer = Color(0xFF0B3B2F),
    secondaryContainer = Tokens.RaisedLight,
    onSecondaryContainer = Tokens.TextLight,
    tertiaryContainer = Color(0xFFDCEFE8),
    onTertiaryContainer = Color(0xFF0B3B2F),
    background = Tokens.BgLight,
    onBackground = Tokens.TextLight,
    surface = Tokens.BgLight,
    onSurface = Tokens.TextLight,
    surfaceVariant = Tokens.RaisedLight,
    onSurfaceVariant = Tokens.Text2Light,
    surfaceContainerLowest = Tokens.SurfaceLight,
    surfaceContainerLow = Tokens.SurfaceLight,
    surfaceContainer = Tokens.SurfaceLight,
    surfaceContainerHigh = Tokens.SurfaceLight,
    surfaceContainerHighest = Tokens.RaisedLight,
    outline = Tokens.OutlineLight,
    outlineVariant = Tokens.OutlineLight,
    error = Tokens.WorseLight,
    inverseSurface = Tokens.TextLight,
    inverseOnSurface = Tokens.TextDark,
    inversePrimary = Tokens.PrimaryDark,
)

private val DarkScheme = darkColorScheme(
    primary = Tokens.PrimaryDark,
    onPrimary = Color(0xFF0F2A22),
    primaryContainer = Color(0xFF1E4A3E),
    onPrimaryContainer = Color(0xFFCDEFE3),
    secondaryContainer = Tokens.RaisedDark,
    onSecondaryContainer = Tokens.TextDark,
    tertiaryContainer = Color(0xFF1E4A3E),
    onTertiaryContainer = Color(0xFFCDEFE3),
    background = Tokens.BgDark,
    onBackground = Tokens.TextDark,
    surface = Tokens.BgDark,
    onSurface = Tokens.TextDark,
    surfaceVariant = Tokens.RaisedDark,
    onSurfaceVariant = Tokens.Text2Dark,
    surfaceContainerLowest = Tokens.SurfaceDark,
    surfaceContainerLow = Tokens.SurfaceDark,
    surfaceContainer = Tokens.SurfaceDark,
    surfaceContainerHigh = Color(0xFF1E1E20),
    surfaceContainerHighest = Tokens.RaisedDark,
    outline = Tokens.OutlineDark,
    outlineVariant = Tokens.OutlineDark,
    error = Tokens.WorseDark,
    inverseSurface = Tokens.TextDark,
    inverseOnSurface = Tokens.TextLight,
    inversePrimary = Tokens.PrimaryLight,
)

/** Preto: o escuro com fundo totalmente preto (gasta menos bateria em telas OLED). */
private val BlackScheme = DarkScheme.copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0B0B0C),
    surfaceContainer = Color(0xFF121213),
)

/** Controles 10 dp, cartões 16 dp, folhas 20 dp no topo (guia unslop: nem tudo é pílula). */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

@Composable
fun DesempenhoTheme(mode: ThemeMode = ThemeMode.System, accent: Accent = Accent.Jade, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark, ThemeMode.Black -> true
    }
    CompositionLocalProvider(LocalExtraColors provides if (dark) DarkExtra else LightExtra) {
        MaterialTheme(
            colorScheme = when {
                mode == ThemeMode.Black -> BlackScheme
                dark -> DarkScheme
                else -> LightScheme
            }.withAccent(accent, dark),
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}

object DesempenhoTheme {
    val colors: ExtraColors
        @Composable @ReadOnlyComposable get() = LocalExtraColors.current
}

/** Espaçamentos (grade de 4 dp). */
object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val screen = 16.dp
    val row = 72.dp
    val touch = 48.dp
}
