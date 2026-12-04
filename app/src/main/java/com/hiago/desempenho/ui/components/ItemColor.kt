package com.hiago.desempenho.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.hiago.desempenho.data.Item
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Cor do item no tema atual (mais clara no escuro). */
@Composable
@ReadOnlyComposable
fun itemColor(item: Item): Color = DesempenhoTheme.colors.area(item.colorIndex)
