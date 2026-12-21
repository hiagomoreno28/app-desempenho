package com.hiago.desempenho

import android.content.Context
import com.hiago.desempenho.data.BackupSettings
import com.hiago.desempenho.data.BodyGoals
import com.hiago.desempenho.data.BodyReminders
import com.hiago.desempenho.data.ReadingGoals
import com.hiago.desempenho.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Preferências simples (tema etc.), guardadas em SharedPreferences. */
class Prefs(private val context: Context) {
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

    /** Leitura › Estante mostra as lombadas numa estante (false = lista com capa). */
    private val _shelfSpines = MutableStateFlow(sp.getBoolean("estante_lombadas", true))
    val shelfSpines: StateFlow<Boolean> = _shelfSpines.asStateFlow()

    fun setShelfSpines(v: Boolean) {
        sp.edit().putBoolean("estante_lombadas", v).apply()
        _shelfSpines.value = v
    }

    /** Hoje mostra só o que falta (esconde frase, feitos, o que não é para hoje e gastos). */
    private val _onlyMissing = MutableStateFlow(sp.getBoolean("so_o_que_falta", false))
    val onlyMissing: StateFlow<Boolean> = _onlyMissing.asStateFlow()

    fun setOnlyMissing(v: Boolean) {
        sp.edit().putBoolean("so_o_que_falta", v).apply()
        _onlyMissing.value = v
    }

    /** De onde vem a frase do dia: estoicas, destaques dos livros ou os dois alternando. */
    private val _quoteMix = MutableStateFlow(
        runCatching { com.hiago.desempenho.data.DailyQuote.Mix.valueOf(sp.getString("frase_mistura", null) ?: "Both") }
            .getOrDefault(com.hiago.desempenho.data.DailyQuote.Mix.Both),
    )
    val quoteMix: StateFlow<com.hiago.desempenho.data.DailyQuote.Mix> = _quoteMix.asStateFlow()

    fun setQuoteMix(v: com.hiago.desempenho.data.DailyQuote.Mix) {
        sp.edit().putString("frase_mistura", v.name).apply()
        _quoteMix.value = v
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

    /** Horário em que a pessoa acorda e dorme (minutos do dia): próxima ação, rotina e silêncio dos lembretes. */
    private val _routine = MutableStateFlow(sp.getInt("acorda", 6 * 60 + 30) to sp.getInt("dorme", 23 * 60))
    val routine: StateFlow<Pair<Int, Int>> = _routine.asStateFlow()

    fun setRoutine(wake: Int, sleep: Int) {
        sp.edit().putInt("acorda", wake).putInt("dorme", sleep).apply()
        _routine.value = wake to sleep
    }

    /** Não avisar entre a hora de dormir e a de acordar. */
    private val _quiet = MutableStateFlow(sp.getBoolean("silencio", true))
    val quiet: StateFlow<Boolean> = _quiet.asStateFlow()
    fun setQuiet(v: Boolean) { sp.edit().putBoolean("silencio", v).apply(); _quiet.value = v }

    /** Avisar das assinaturas que vão renovar. */
    private val _subsReminder = MutableStateFlow(sp.getBoolean("lembrete_assinaturas", true))
    val subsReminder: StateFlow<Boolean> = _subsReminder.asStateFlow()
    fun setSubsReminder(v: Boolean) { sp.edit().putBoolean("lembrete_assinaturas", v).apply(); _subsReminder.value = v }

    /** Avisos do Dinheiro: contas fixas (2 dias antes e no dia) e categoria que passou do orçamento. */
    private val _moneyAlerts = MutableStateFlow(sp.getBoolean("avisos_dinheiro", true))
    val moneyAlerts: StateFlow<Boolean> = _moneyAlerts.asStateFlow()
    fun setMoneyAlerts(v: Boolean) { sp.edit().putBoolean("avisos_dinheiro", v).apply(); _moneyAlerts.value = v }

    /** Categorias já avisadas no mês ("202612:1,4"), para não repetir o aviso de orçamento. */
    fun budgetWarned(month: Int): Set<Long> {
        val raw = sp.getString("orcamento_avisado", "") ?: ""
        if (!raw.startsWith("$month:")) return emptySet()
        return raw.substringAfter(':').split(',').mapNotNull { it.toLongOrNull() }.toSet()
    }

    fun setBudgetWarned(month: Int, ids: Set<Long>) {
        sp.edit().putString("orcamento_avisado", "$month:" + ids.joinToString(",")).apply()
    }

    /** Cartão "Primeiros passos" em Hoje: só para quem acabou de passar pelo primeiro uso, até fechar ou concluir. */
    private val _firstSteps = MutableStateFlow(sp.getBoolean("primeiros_passos", false))
    val firstSteps: StateFlow<Boolean> = _firstSteps.asStateFlow()
    fun setFirstSteps(v: Boolean) { sp.edit().putBoolean("primeiros_passos", v).apply(); _firstSteps.value = v }

    /** Aba Progresso já foi aberta (um dos primeiros passos). */
    private val _sawProgress = MutableStateFlow(sp.getBoolean("viu_progresso", false))
    val sawProgress: StateFlow<Boolean> = _sawProgress.asStateFlow()
    fun setSawProgress() { if (!_sawProgress.value) { sp.edit().putBoolean("viu_progresso", true).apply(); _sawProgress.value = true } }

    /** Dica da tela Hoje que aparece agora (0, 1, 2); -1 = já viu todas. Começa em -1 para quem já usava o app. */
    private val _tip = MutableStateFlow(sp.getInt("dica", -1))
    val tip: StateFlow<Int> = _tip.asStateFlow()
    fun setTip(v: Int) { sp.edit().putInt("dica", v).apply(); _tip.value = v }

    /** As caixinhas padrão já foram criadas uma vez (não recria se a pessoa apagar todas). */
    val accountsSeeded: Boolean get() = sp.getBoolean("caixinhas_ok", false)
    fun setAccountsSeeded() { sp.edit().putBoolean("caixinhas_ok", true).apply() }

    /** Data de nascimento (epochDay) para o memento mori; só sai do celular no backup. null = não informada. */
    private val _birth = MutableStateFlow(sp.getLong("nascimento", Long.MIN_VALUE).takeIf { it != Long.MIN_VALUE })
    val birth: StateFlow<Long?> = _birth.asStateFlow()

    fun setBirth(day: Long?) {
        sp.edit().apply { if (day == null) remove("nascimento") else putLong("nascimento", day) }.apply()
        _birth.value = day
    }

    /** Dia (epochDay) do último backup salvo; null = nunca. */
    private val _lastBackup = MutableStateFlow(sp.getLong("ultimo_backup", -1L).takeIf { it >= 0 })
    val lastBackup: StateFlow<Long?> = _lastBackup.asStateFlow()

    fun setLastBackup(day: Long) {
        sp.edit().putLong("ultimo_backup", day).apply()
        _lastBackup.value = day
    }

    /** Arquivo (uri) onde o backup é salvo sozinho todo dia; null = desligado. */
    private val _autoBackup = MutableStateFlow(sp.getString("backup_auto", null))
    val autoBackup: StateFlow<String?> = _autoBackup.asStateFlow()
    fun setAutoBackup(uri: String?) { sp.edit().putString("backup_auto", uri).apply(); _autoBackup.value = uri }

    /** O último backup automático não conseguiu salvar. */
    private val _autoBackupFailed = MutableStateFlow(sp.getBoolean("backup_auto_falhou", false))
    val autoBackupFailed: StateFlow<Boolean> = _autoBackupFailed.asStateFlow()
    fun setAutoBackupFailed(v: Boolean) { sp.edit().putBoolean("backup_auto_falhou", v).apply(); _autoBackupFailed.value = v }

    /** As fotos de progresso vão no backup (desligado até a pessoa pedir). */
    private val _backupPhotos = MutableStateFlow(sp.getBoolean("backup_fotos", false))
    val backupPhotos: StateFlow<Boolean> = _backupPhotos.asStateFlow()
    fun setBackupPhotos(v: Boolean) { sp.edit().putBoolean("backup_fotos", v).apply(); _backupPhotos.value = v }

    /** Ajustes que vão no backup, com as chaves de [BackupSettings]. */
    fun exportSettings(): Map<String, Any> =
        sp.all.mapNotNull { (k, v) -> if (v != null && BackupSettings.accepts(k)) k to v else null }.toMap()

    /**
     * Troca os ajustes pelos do backup. Com null (backup antigo), só limpa as escolhas de item, que
     * apontariam para o item errado.
     */
    fun importSettings(settings: Map<String, Any>?) {
        sp.edit().apply {
            sp.all.keys.filter { if (settings == null) BackupSettings.isItemChoice(it) else BackupSettings.accepts(it) }.forEach { remove(it) }
            settings?.forEach { (k, v) ->
                when (v) {
                    is String -> putString(k, v)
                    is Boolean -> putBoolean(k, v)
                    is Int -> putInt(k, v)
                    is Long -> putLong(k, v)
                    is Float -> putFloat(k, v)
                }
            }
        }.apply()
        val saved = Prefs(context)
        _theme.value = saved.theme.value
        _accent.value = saved.accent.value
        _groupByArea.value = saved.groupByArea.value
        _shelfSpines.value = saved.shelfSpines.value
        _onlyMissing.value = saved.onlyMissing.value
        _quoteMix.value = saved.quoteMix.value
        _routine.value = saved.routine.value
        _quiet.value = saved.quiet.value
        _subsReminder.value = saved.subsReminder.value
        _moneyAlerts.value = saved.moneyAlerts.value
        _birth.value = saved.birth.value
        _moneyGoals.value = saved.moneyGoals.value
        _dailyReminders.value = saved.dailyReminders.value
        _bodyReminders.value = saved.bodyReminders.value
        _bodyOnToday.value = saved.bodyOnToday.value
    }

    /** Metas do mês no Dinheiro: fração da renda a poupar, valor de aporte e limite de parcelados sobre a renda. */
    data class MoneyGoals(
        val save: Double? = null,
        val invest: Double? = null,
        val installments: Double? = null,
        /** Renda mensal esperada (R$): base das metas enquanto a renda do mês não foi lançada. */
        val income: Double? = null,
    )

    private fun optD(key: String): Double? = if (sp.contains(key)) sp.getFloat(key, 0f).toDouble() else null

    private val _moneyGoals = MutableStateFlow(MoneyGoals(optD("meta_poupar"), optD("meta_aporte"), optD("meta_parcelados"), optD("renda_mensal")))
    val moneyGoals: StateFlow<MoneyGoals> = _moneyGoals.asStateFlow()

    fun setMoneyGoals(g: MoneyGoals) {
        sp.edit().apply {
            listOf("meta_poupar" to g.save, "meta_aporte" to g.invest, "meta_parcelados" to g.installments, "renda_mensal" to g.income).forEach { (k, v) ->
                if (v == null) remove(k) else putFloat(k, v.toFloat())
            }
        }.apply()
        _moneyGoals.value = g
    }

    /** Última leitura do Forja: hora (epoch ms) e início do último treino lido; null = Forja não encontrado. */
    data class ForjaStatus(val readAt: Long, val lastWorkout: Long?)

    /** Por que a última leitura do Forja falhou (null = deu certo ou Forja não instalado). */
    private val _forjaError = MutableStateFlow<String?>(null)
    val forjaError: StateFlow<String?> = _forjaError.asStateFlow()
    fun setForjaError(reason: String?) { _forjaError.value = reason }

    private val _forja = MutableStateFlow(
        sp.getLong("forja_lido", -1L).takeIf { it >= 0 }?.let { ForjaStatus(it, sp.getLong("forja_treino", -1L).takeIf { t -> t >= 0 }) },
    )
    val forja: StateFlow<ForjaStatus?> = _forja.asStateFlow()

    fun setForja(status: ForjaStatus?) {
        sp.edit().apply {
            if (status == null) {
                remove("forja_lido"); remove("forja_treino")
            } else {
                putLong("forja_lido", status.readAt)
                if (status.lastWorkout != null) putLong("forja_treino", status.lastWorkout) else remove("forja_treino")
            }
        }.apply()
        _forja.value = status
    }

    // ---------- leitura ----------

    private val _readingGoals = MutableStateFlow(
        ReadingGoals().let { d ->
            ReadingGoals(
                sp.getInt("leitura_meta_dia", d.dailyMinutes),
                sp.getInt("leitura_meta_semana", d.weeklyMinutes),
                sp.getInt("leitura_meta_ano", d.yearBooks),
            )
        },
    )
    val readingGoals: StateFlow<ReadingGoals> = _readingGoals.asStateFlow()

    fun setReadingGoals(g: ReadingGoals) {
        sp.edit().putInt("leitura_meta_dia", g.dailyMinutes).putInt("leitura_meta_semana", g.weeklyMinutes)
            .putInt("leitura_meta_ano", g.yearBooks).apply()
        _readingGoals.value = g
    }

    /**
     * Cronômetro de leitura em andamento. Fica salvo para continuar contando mesmo se o app
     * fechar: [runningSince] é a hora (epoch ms) em que voltou a contar (null = pausado) e
     * [accumulatedMs] o tempo contado antes disso.
     */
    data class ReadingTimer(
        val bookId: Long?,
        val startedAt: Long,
        val accumulatedMs: Long = 0,
        val runningSince: Long? = startedAt,
        val startPage: Int? = null,
    ) {
        fun elapsedMs(now: Long): Long = accumulatedMs + (runningSince?.let { (now - it).coerceAtLeast(0) } ?: 0)
        val running: Boolean get() = runningSince != null
    }

    private val _readingTimer = MutableStateFlow(
        sp.getLong("leitura_timer_inicio", -1L).takeIf { it >= 0 }?.let { start ->
            ReadingTimer(
                bookId = sp.getLong("leitura_timer_livro", -1L).takeIf { it > 0 },
                startedAt = start,
                accumulatedMs = sp.getLong("leitura_timer_acumulado", 0L),
                runningSince = sp.getLong("leitura_timer_desde", -1L).takeIf { it >= 0 },
                startPage = sp.getInt("leitura_timer_pagina", -1).takeIf { it >= 0 },
            )
        },
    )
    val readingTimer: StateFlow<ReadingTimer?> = _readingTimer.asStateFlow()

    fun setReadingTimer(t: ReadingTimer?) {
        val keys = listOf("leitura_timer_inicio", "leitura_timer_livro", "leitura_timer_acumulado", "leitura_timer_desde", "leitura_timer_pagina")
        sp.edit().apply {
            keys.forEach { remove(it) }
            if (t != null) {
                putLong("leitura_timer_inicio", t.startedAt)
                t.bookId?.let { putLong("leitura_timer_livro", it) }
                putLong("leitura_timer_acumulado", t.accumulatedMs)
                t.runningSince?.let { putLong("leitura_timer_desde", it) }
                t.startPage?.let { putInt("leitura_timer_pagina", it) }
            }
        }.apply()
        _readingTimer.value = t
    }

    // ---------- pomodoro ----------

    /**
     * Pomodoro em andamento (sobrevive ao app fechado). Contando: termina em [startedAt] + [minutes].
     * Pausado: [pausedLeftMs] guarda o que faltava.
     */
    data class FocusTimer(
        val startedAt: Long,
        val minutes: Int,
        val areaId: Long? = null,
        val taskId: Long? = null,
        val pausedLeftMs: Long? = null,
        val isBreak: Boolean = false,
        /** Item da área que recebe os minutos no fim (ex.: Estudo, em h). */
        val itemId: Long? = null,
    ) {
        val endsAt: Long get() = startedAt + minutes * 60_000L
        fun leftMs(now: Long): Long = pausedLeftMs ?: (endsAt - now).coerceAtLeast(0)
        val running: Boolean get() = pausedLeftMs == null
    }

    private val _focusTimer = MutableStateFlow(
        sp.getLong("foco_inicio", -1L).takeIf { it >= 0 }?.let { start ->
            FocusTimer(
                startedAt = start,
                minutes = sp.getInt("foco_minutos", 25),
                areaId = sp.getLong("foco_area", -1L).takeIf { it > 0 },
                taskId = sp.getLong("foco_tarefa", -1L).takeIf { it > 0 },
                pausedLeftMs = sp.getLong("foco_pausa", -1L).takeIf { it >= 0 },
                isBreak = sp.getBoolean("foco_intervalo", false),
                itemId = sp.getLong("foco_item", -1L).takeIf { it > 0 },
            )
        },
    )
    val focusTimer: StateFlow<FocusTimer?> = _focusTimer.asStateFlow()

    fun setFocusTimer(t: FocusTimer?) {
        sp.edit().apply {
            listOf("foco_inicio", "foco_minutos", "foco_area", "foco_tarefa", "foco_pausa", "foco_intervalo", "foco_item").forEach { remove(it) }
            if (t != null) {
                putLong("foco_inicio", t.startedAt)
                putInt("foco_minutos", t.minutes)
                t.areaId?.let { putLong("foco_area", it) }
                t.taskId?.let { putLong("foco_tarefa", it) }
                t.pausedLeftMs?.let { putLong("foco_pausa", it) }
                putBoolean("foco_intervalo", t.isBreak)
                t.itemId?.let { putLong("foco_item", it) }
            }
        }.apply()
        _focusTimer.value = t
    }

    /** Item escolhido para contar o foco de cada área (0 = não contar; null = nunca escolheu). */
    fun focusItemChoice(areaId: Long): Long? = sp.getLong("foco_item_area_$areaId", -1L).takeIf { it >= 0 }
    fun setFocusItemChoice(areaId: Long, itemId: Long?) { sp.edit().putLong("foco_item_area_$areaId", itemId ?: 0L).apply() }

    /** Item onde a respiração ou a leitura contam no dia (0 = não contar; null = nunca escolheu). */
    fun countItemChoice(kind: com.hiago.desempenho.data.Counting.Kind): Long? = sp.getLong("conta_${kind.key}", -1L).takeIf { it >= 0 }
    fun setCountItemChoice(kind: com.hiago.desempenho.data.Counting.Kind, itemId: Long?) { sp.edit().putLong("conta_${kind.key}", itemId ?: 0L).apply() }

    /** Lembretes de hábitos da manhã, hábitos pendentes e leitura. */
    private val _dailyReminders = MutableStateFlow(
        com.hiago.desempenho.data.DailyReminders().let { d ->
            com.hiago.desempenho.data.DailyReminders(
                habits = sp.getBoolean("lembrete_habitos", d.habits),
                habitsAt = sp.getInt("lembrete_habitos_hora", d.habitsAt),
                reading = sp.getBoolean("lembrete_leitura", d.reading),
                readingAt = sp.getInt("lembrete_leitura_hora", d.readingAt),
                morning = sp.getBoolean("lembrete_manha", d.morning),
                morningAt = sp.getInt("lembrete_manha_hora", d.morningAt),
            )
        },
    )
    val dailyReminders: StateFlow<com.hiago.desempenho.data.DailyReminders> = _dailyReminders.asStateFlow()

    fun setDailyReminders(r: com.hiago.desempenho.data.DailyReminders) {
        sp.edit().putBoolean("lembrete_habitos", r.habits).putInt("lembrete_habitos_hora", r.habitsAt)
            .putBoolean("lembrete_leitura", r.reading).putInt("lembrete_leitura_hora", r.readingAt)
            .putBoolean("lembrete_manha", r.morning).putInt("lembrete_manha_hora", r.morningAt).apply()
        _dailyReminders.value = r
    }

    /** Duração preferida do foco e da pausa (min). */
    val focusMinutes: Int get() = sp.getInt("foco_padrao", 25)
    val breakMinutes: Int get() = sp.getInt("pausa_padrao", 5)
    fun setFocusDefaults(focus: Int, pause: Int) { sp.edit().putInt("foco_padrao", focus).putInt("pausa_padrao", pause).apply() }

    // ---------- corpo ----------

    private val _bodyGoals = MutableStateFlow(
        BodyGoals().let { d ->
            BodyGoals(
                sp.getInt("corpo_meta_agua", d.waterMl),
                sp.getInt("corpo_copo", d.cupMl),
                sp.getInt("corpo_meta_sono", d.sleepMinutes),
                sp.getInt("corpo_meta_jejum", d.fastHours),
            )
        },
    )
    val bodyGoals: StateFlow<BodyGoals> = _bodyGoals.asStateFlow()

    fun setBodyGoals(g: BodyGoals) {
        sp.edit().putInt("corpo_meta_agua", g.waterMl).putInt("corpo_copo", g.cupMl)
            .putInt("corpo_meta_sono", g.sleepMinutes).putInt("corpo_meta_jejum", g.fastHours).apply()
        _bodyGoals.value = g
    }

    private val _bodyReminders = MutableStateFlow(
        BodyReminders().let { d ->
            BodyReminders(
                water = sp.getBoolean("lembrete_agua", d.water),
                waterEvery = sp.getInt("lembrete_agua_cada", d.waterEvery),
                waterFrom = sp.getInt("lembrete_agua_de", d.waterFrom),
                waterTo = sp.getInt("lembrete_agua_ate", d.waterTo),
                sleep = sp.getBoolean("lembrete_sono", d.sleep),
                sleepAt = sp.getInt("lembrete_sono_hora", d.sleepAt),
                fastEnd = sp.getBoolean("lembrete_jejum", d.fastEnd),
            )
        },
    )
    val bodyReminders: StateFlow<BodyReminders> = _bodyReminders.asStateFlow()

    fun setBodyReminders(r: BodyReminders) {
        sp.edit().putBoolean("lembrete_agua", r.water).putInt("lembrete_agua_cada", r.waterEvery)
            .putInt("lembrete_agua_de", r.waterFrom).putInt("lembrete_agua_ate", r.waterTo)
            .putBoolean("lembrete_sono", r.sleep).putInt("lembrete_sono_hora", r.sleepAt)
            .putBoolean("lembrete_jejum", r.fastEnd).apply()
        _bodyReminders.value = r
    }

    /** Cartão do Corpo (água, sono e jejum) aparece em Hoje. */
    /** A dica "arraste para marcar" em Hoje já foi vista. */
    private val _swipeHintSeen = MutableStateFlow(sp.getBoolean("dica_arrastar_ok", false))
    val swipeHintSeen: StateFlow<Boolean> = _swipeHintSeen.asStateFlow()

    fun setSwipeHintSeen() {
        sp.edit().putBoolean("dica_arrastar_ok", true).apply()
        _swipeHintSeen.value = true
    }

    private val _bodyOnToday = MutableStateFlow(sp.getBoolean("corpo_em_hoje", true))
    val bodyOnToday: StateFlow<Boolean> = _bodyOnToday.asStateFlow()

    fun setBodyOnToday(v: Boolean) {
        sp.edit().putBoolean("corpo_em_hoje", v).apply()
        _bodyOnToday.value = v
    }

    /** Cor de destaque escolhida em Ajustes › Aparência. */
    private val _accent = MutableStateFlow(
        runCatching { com.hiago.desempenho.ui.theme.Accent.valueOf(sp.getString("destaque", null) ?: "Jade") }
            .getOrDefault(com.hiago.desempenho.ui.theme.Accent.Jade),
    )
    val accent: StateFlow<com.hiago.desempenho.ui.theme.Accent> = _accent.asStateFlow()

    fun setAccent(v: com.hiago.desempenho.ui.theme.Accent) {
        sp.edit().putString("destaque", v.name).apply()
        _accent.value = v
    }

    /** Bloqueio: hash do PIN com sal ("sal:hash"); null = desligado. Não vai para o backup. */
    private val _lockHash = MutableStateFlow(sp.getString("bloqueio_pin", null))
    val lockHash: StateFlow<String?> = _lockHash.asStateFlow()

    fun setLockPin(hash: String?, length: Int) {
        sp.edit().apply {
            if (hash == null) remove("bloqueio_pin").remove("bloqueio_tam") else putString("bloqueio_pin", hash).putInt("bloqueio_tam", length)
            putInt("bloqueio_erros", 0)
        }.apply()
        _lockHash.value = hash
    }

    /** Quantos números tem o PIN (a tela confere sozinha ao chegar nele). */
    fun lockLength(): Int = sp.getInt("bloqueio_tam", 4)

    /** Também aceita a digital (ou rosto) cadastrada no celular. */
    private val _lockBiometric = MutableStateFlow(sp.getBoolean("bloqueio_digital", true))
    val lockBiometric: StateFlow<Boolean> = _lockBiometric.asStateFlow()

    fun setLockBiometric(v: Boolean) {
        sp.edit().putBoolean("bloqueio_digital", v).apply()
        _lockBiometric.value = v
    }

    /** Erros seguidos de PIN e quando foi o último (para a espera crescente). */
    fun lockFailures(): Pair<Int, Long> = sp.getInt("bloqueio_erros", 0) to sp.getLong("bloqueio_erro_em", 0)
    fun setLockFailures(count: Int, at: Long) { sp.edit().putInt("bloqueio_erros", count).putLong("bloqueio_erro_em", at).apply() }

    fun setTheme(mode: ThemeMode) {
        sp.edit().putString("tema", mode.name).apply()
        _theme.value = mode
    }
}
