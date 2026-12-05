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

    /** Já passou pelo primeiro uso. */
    private val _onboarded = MutableStateFlow(sp.getBoolean("primeiro_uso_ok", false))
    val onboarded: StateFlow<Boolean> = _onboarded.asStateFlow()

    fun setOnboarded() {
        sp.edit().putBoolean("primeiro_uso_ok", true).apply()
        _onboarded.value = true
    }

    /** Dia (epochDay) do último backup salvo; null = nunca. */
    private val _lastBackup = MutableStateFlow(sp.getLong("ultimo_backup", -1L).takeIf { it >= 0 })
    val lastBackup: StateFlow<Long?> = _lastBackup.asStateFlow()

    fun setLastBackup(day: Long) {
        sp.edit().putLong("ultimo_backup", day).apply()
        _lastBackup.value = day
    }

    /** Metas do mês no Dinheiro: fração da renda a poupar, valor de aporte e limite de parcelados sobre a renda. */
    data class MoneyGoals(val save: Double? = null, val invest: Double? = null, val installments: Double? = null)

    private fun optD(key: String): Double? = if (sp.contains(key)) sp.getFloat(key, 0f).toDouble() else null

    private val _moneyGoals = MutableStateFlow(MoneyGoals(optD("meta_poupar"), optD("meta_aporte"), optD("meta_parcelados")))
    val moneyGoals: StateFlow<MoneyGoals> = _moneyGoals.asStateFlow()

    fun setMoneyGoals(g: MoneyGoals) {
        sp.edit().apply {
            listOf("meta_poupar" to g.save, "meta_aporte" to g.invest, "meta_parcelados" to g.installments).forEach { (k, v) ->
                if (v == null) remove(k) else putFloat(k, v.toFloat())
            }
        }.apply()
        _moneyGoals.value = g
    }

    fun setTheme(mode: ThemeMode) {
        sp.edit().putString("tema", mode.name).apply()
        _theme.value = mode
    }
}
