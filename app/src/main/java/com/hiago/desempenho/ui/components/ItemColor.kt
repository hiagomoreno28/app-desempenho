package com.hiago.desempenho.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.hiago.desempenho.data.HabitColors
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Cor de um item salva como ARGB: se for uma cor da paleta, usa o tom do tema atual (mais claro no escuro). */
@Composable
@ReadOnlyComposable
fun itemColor(argb: Long): Color {
    val i = HabitColors.indexOf(argb)
    return if (i >= 0) DesempenhoTheme.colors.area(i) else Color(argb.toInt())
}
