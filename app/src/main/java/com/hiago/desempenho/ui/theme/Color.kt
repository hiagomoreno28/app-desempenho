package com.hiago.desempenho.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** Cores do sistema visual (plano de design, "Sistema visual › Cores"). */
internal object Tokens {
    // Neutros grafite (redesign dez/2026, guia unslop): superfícies quietas, a cor fica no conteúdo.
    val BgLight = Color(0xFFF6F6F4)
    val BgDark = Color(0xFF141415)
    val SurfaceLight = Color(0xFFFFFFFF)
    val SurfaceDark = Color(0xFF19191B)
    val RaisedLight = Color(0xFFEFEFEC)
    val RaisedDark = Color(0xFF232325)
    val OutlineLight = Color(0xFFE4E4E0)
    val OutlineDark = Color(0xFF2A2A2D)
    val TextLight = Color(0xFF171717)
    val TextDark = Color(0xFFEDEDED)
    val Text2Light = Color(0xFF525252)
    val Text2Dark = Color(0xFFA1A1A6)
    val Text3Light = Color(0xFF6B6B6B)
    val Text3Dark = Color(0xFF8B8B91)
    // Destaque verde-jade
    val PrimaryLight = Color(0xFF1F7A63)
    val PrimaryDark = Color(0xFF5EC4A6)
    val BetterLight = Color(0xFF16A34A)
    val BetterDark = Color(0xFF4CC38A)
    val WorseLight = Color(0xFFDC2626)
    val WorseDark = Color(0xFFE5484D)
    val WarnLight = Color(0xFFB45309)
    val WarnDark = Color(0xFFE0A050)
}

/** As 8 cores de área. O índice é o que vai para o banco de dados. */
object AreaPalette {
    val names = listOf("Musgo", "Azul", "Lavanda", "Telha", "Rosa", "Laranja", "Ocre", "Pedra")
    val tones = listOf(
        // tons mais sóbrios; o índice continua o mesmo que vai para o banco
        Color(0xFF6E9A45), Color(0xFF4F6DB3), Color(0xFF8A72C2), Color(0xFFC0533A),
        Color(0xFFB85A86), Color(0xFFD9774A), Color(0xFFB08A2A), Color(0xFF8C8478),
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
    /** Texto apagado: metadados, contagens e ícones discretos. */
    val textMuted: Color,
    /** Fio de 1 dp entre superfícies (texto a 8%). */
    val hairline: Color,
    /** Superfície elevada: controles, linha ativa, campos. */
    val raised: Color,
) {
    fun area(index: Int) = AreaPalette.tone(index, dark)
    fun areaContainer(index: Int) = AreaPalette.container(index, dark)
}

internal val LightExtra = ExtraColors(
    dark = false, better = Tokens.BetterLight, worse = Tokens.WorseLight, warn = Tokens.WarnLight,
    track = Tokens.OutlineLight, textSecondary = Tokens.Text2Light,
    textMuted = Tokens.Text3Light, hairline = Color(0x14171717), raised = Tokens.RaisedLight,
)
internal val DarkExtra = ExtraColors(
    dark = true, better = Tokens.BetterDark, worse = Tokens.WorseDark, warn = Tokens.WarnDark,
    track = Tokens.OutlineDark, textSecondary = Tokens.Text2Dark,
    textMuted = Tokens.Text3Dark, hairline = Color(0x14EDEDED), raised = Tokens.RaisedDark,
)

internal val LocalExtraColors = staticCompositionLocalOf { LightExtra }
