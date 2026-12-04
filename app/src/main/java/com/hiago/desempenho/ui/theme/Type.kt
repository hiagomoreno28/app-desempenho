package com.hiago.desempenho.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** "tnum": números com largura fixa, para os valores não "dançarem" ao mudar. */
private const val TNUM = "tnum"

private fun style(size: Int, weight: Int, line: Int, spacing: Float = 0f) = TextStyle(
    fontFamily = FontFamily.Default, // Roboto, a fonte do sistema
    fontSize = size.sp,
    fontWeight = FontWeight(weight),
    lineHeight = line.sp,
    letterSpacing = spacing.sp,
    fontFeatureSettings = TNUM,
)

/**
 * Escala do plano de design:
 * Display 40/600 (pontuação no anel), Título de tela 22/600, Título de seção 14/600 maiúsculas,
 * Corpo 16/500 (nome do item), Apoio 13/400, Valor 16/600 tabular.
 */
val AppTypography = Typography(
    displayLarge = style(48, 600, 56),
    displayMedium = style(44, 600, 52),
    displaySmall = style(40, 600, 48),
    headlineLarge = style(28, 600, 36),
    headlineMedium = style(24, 600, 32),
    headlineSmall = style(22, 600, 28),
    titleLarge = style(22, 600, 28),
    titleMedium = style(16, 600, 22),
    titleSmall = style(14, 600, 20, 0.6f),
    bodyLarge = style(16, 500, 22),
    bodyMedium = style(14, 400, 20),
    bodySmall = style(13, 400, 18),
    labelLarge = style(16, 600, 20),
    labelMedium = style(13, 500, 16),
    labelSmall = style(11, 500, 14, 0.4f),
)

/** Valor de contador e chip: 16 sp, 600, tabular. */
val ValueStyle = style(16, 600, 20)
