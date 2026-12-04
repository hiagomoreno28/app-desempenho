package com.hiago.desempenho.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** Cores do sistema visual (plano de design, "Sistema visual › Cores"). */
internal object Tokens {
    val BgLight = Color(0xFFF6F7F9)
    val BgDark = Color(0xFF0F1113)
    val SurfaceLight = Color(0xFFFFFFFF)
    val SurfaceDark = Color(0xFF1A1D21)
    val OutlineLight = Color(0xFFE2E5EA)
    val OutlineDark = Color(0xFF2C3036)
    val TextLight = Color(0xFF15181C)
    val TextDark = Color(0xFFECEEF1)
    val Text2Light = Color(0xFF5C636E)
    val Text2Dark = Color(0xFFA3AAB4)
    val PrimaryLight = Color(0xFF3F5BD9)
    val PrimaryDark = Color(0xFFA8B6FF)
    val BetterLight = Color(0xFF1F8A5B)
    val BetterDark = Color(0xFF5FD39A)
    val WorseLight = Color(0xFFC7372F)
    val WorseDark = Color(0xFFFF8A80)
    val WarnLight = Color(0xFFE8833A)
    val WarnDark = Color(0xFFF2A36B)
}

/** As 8 cores de área. O índice é o que vai para o banco de dados. */
object AreaPalette {
    val names = listOf("Verde", "Azul", "Roxo", "Vermelho", "Rosa", "Laranja", "Amarelo", "Ciano")
    val tones = listOf(
        Color(0xFF2E9E6A), Color(0xFF3B7BE0), Color(0xFF8A5CD6), Color(0xFFE0483E),
        Color(0xFFD9527F), Color(0xFFE8833A), Color(0xFFC9971A), Color(0xFF1E9BB0),
    )
    val size get() = tones.size

    /** No escuro o mesmo tom fica 15% mais claro. */
    fun tone(index: Int, dark: Boolean): Color {
        val c = tones[Math.floorMod(index, tones.size)]
        return if (dark) lerp(c, Color.White, 0.15f) else c
    }

    /** Versão clara para o fundo dos ícones. */
    fun container(index: Int, dark: Boolean): Color =
        tone(index, dark).copy(alpha = if (dark) 0.22f else 0.14f)
}

/** Cores além do esquema do Material 3. Pegue com `DesempenhoTheme.colors`. */
@Immutable
data class ExtraColors(
    val dark: Boolean,
    val better: Color,
    val worse: Color,
    val warn: Color,
    val track: Color,
    val textSecondary: Color,
) {
    fun area(index: Int) = AreaPalette.tone(index, dark)
    fun areaContainer(index: Int) = AreaPalette.container(index, dark)
}

internal val LightExtra = ExtraColors(
    dark = false, better = Tokens.BetterLight, worse = Tokens.WorseLight, warn = Tokens.WarnLight,
    track = Tokens.OutlineLight, textSecondary = Tokens.Text2Light,
)
internal val DarkExtra = ExtraColors(
    dark = true, better = Tokens.BetterDark, worse = Tokens.WorseDark, warn = Tokens.WarnDark,
    track = Tokens.OutlineDark, textSecondary = Tokens.Text2Dark,
)

internal val LocalExtraColors = staticCompositionLocalOf { LightExtra }
