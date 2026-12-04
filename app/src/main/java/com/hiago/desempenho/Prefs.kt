package com.hiago.desempenho

import android.content.Context
import com.hiago.desempenho.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Preferências simples (tema etc.), guardadas em SharedPreferences. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("ajustes", Context.MODE_PRIVATE)

    private val _theme = MutableStateFlow(
        runCatching { ThemeMode.valueOf(sp.getString("tema", null) ?: "System") }.getOrDefault(ThemeMode.System),
    )
    val theme: StateFlow<ThemeMode> = _theme.asStateFlow()

    /** Hoje agrupado por área em vez de período do dia. */
    private val _groupByArea = MutableStateFlow(sp.getBoolean("hoje_por_area", false))
    val groupByArea: StateFlow<Boolean> = _groupByArea.asStateFlow()

    fun setGroupByArea(v: Boolean) {
        sp.edit().putBoolean("hoje_por_area", v).apply()
        _groupByArea.value = v
    }

    /** Último período escolhido em cada tela (7, 30, 90 ou 365 dias). */
    fun period(screen: String): Int = sp.getInt("periodo_$screen", 30)
    fun setPeriod(screen: String, days: Int) { sp.edit().putInt("periodo_$screen", days).apply() }

    fun setTheme(mode: ThemeMode) {
        sp.edit().putString("tema", mode.name).apply()
        _theme.value = mode
    }
}
