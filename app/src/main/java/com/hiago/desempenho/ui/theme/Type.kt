package com.hiago.desempenho.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.hiago.desempenho.R

/** Geist: a fonte da interface (licença OFL, arquivos em res/font). */
val GeistFamily = FontFamily(
    Font(R.font.geist_regular, FontWeight.Normal),
    Font(R.font.geist_medium, FontWeight.Medium),
    Font(R.font.geist_semibold, FontWeight.SemiBold),
)

/** Geist Mono: valores, contagens e datas curtas. */
val MonoFamily = FontFamily(
    Font(R.font.geist_mono_regular, FontWeight.Normal),
    Font(R.font.geist_mono_medium, FontWeight.Medium),
)

/** Newsreader: só nas frases estoicas e citações de livros. */
val SerifFamily = FontFamily(Font(R.font.newsreader_regular, FontWeight.Normal))

/** "tnum": números com largura fixa, para os valores não "dançarem" ao mudar. */
private const val TNUM = "tnum"

private fun style(size: Int, weight: Int, line: Int, spacing: Float = 0f, family: FontFamily = GeistFamily) = TextStyle(
    fontFamily = family,
    fontSize = size.sp,
    fontWeight = FontWeight(weight),
    lineHeight = line.sp,
    letterSpacing = spacing.sp,
    fontFeatureSettings = TNUM,
)

/**
 * Escala do redesign (dez/2026): pesos 400 e 500, hierarquia por tamanho e cor,
 * nada em maiúsculas. Números grandes com espaçamento levemente fechado.
 */
val AppTypography = Typography(
    displayLarge = style(56, 500, 60, -1.6f),
    displayMedium = style(48, 500, 52, -1.2f),
    displaySmall = style(40, 500, 44, -0.8f),
    headlineLarge = style(30, 500, 36, -0.3f),
    headlineMedium = style(26, 500, 32),
    headlineSmall = style(22, 500, 28),
    titleLarge = style(26, 500, 32),
    titleMedium = style(16, 500, 22),
    titleSmall = style(13, 500, 18),
    bodyLarge = style(15, 500, 20),
    bodyMedium = style(14, 400, 20),
    bodySmall = style(13, 400, 18),
    labelLarge = style(15, 500, 20),
    labelMedium = style(13, 500, 16),
    labelSmall = style(12, 400, 16),
)

/** Valor de contador e chip: mono 14 sp, tabular. */
val ValueStyle = style(14, 500, 20, family = MonoFamily)

/** Contagens e metadados discretos ("3 de 4", "8/8"). */
val MetaStyle = style(12, 400, 16, family = MonoFamily)
