package com.hiago.desempenho

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.room.withTransaction
import com.hiago.desempenho.data.Body
import com.hiago.desempenho.data.Fast
import com.hiago.desempenho.data.Item
import com.hiago.desempenho.data.Logic
import com.hiago.desempenho.data.Nudges
import com.hiago.desempenho.data.Plan
import com.hiago.desempenho.data.QuickLog
import com.hiago.desempenho.data.Slots
import com.hiago.desempenho.data.WaterDay
import com.hiago.desempenho.data.record
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Lembretes locais (água, sono, jejum, pomodoro, assinaturas, hábitos e leitura), pelo AlarmManager sem horário exato:
 * o Android pode atrasar alguns minutos para poupar bateria, o que basta aqui. Cada lembrete
 * agenda o próximo quando dispara; o boot e a atualização do app reagendam tudo.
 */
object Reminders {
    private const val CHANNEL = "lembretes"
    const val WATER = "agua"
    const val SLEEP = "sono"
    const val FAST = "jejum"
    const val FOCUS = "foco"
    const val SUBS = "assinaturas"
    const val HABITS = "habitos"
    /** Aviso da antiga revisão da noite: existe só para cancelar o alarme de quem já o tinha ligado. */
    private const val REVIEW = "revisao"
    const val READING = "leitura"
    const val MORNING = "manha"
    const val SLOTS = "horarios"
    const val BILLS = "contas"
    const val BUDGET = "orcamento"
    const val BACKUP = "backup"
    private const val EXTRA_KIND = "tipo"
    private const val EXTRA_DAY = "dia"
    private const val EXTRA_ITEM = "item"
    private const val EXTRA_ITEMS = "itens"
    /** No toque da notificação: qual lembrete abriu o app (a tela certa sai daqui). */
    const val EXTRA_OPEN = "abrir"

    private fun codeOf(kind: String) = when (kind) { WATER -> 101; SLEEP -> 102; FOCUS -> 104; SUBS -> 105; HABITS -> 106; REVIEW -> 107; READING -> 108; MORNING -> 109; SLOTS -> 110; BILLS -> 111; BUDGET -> 112; BACKUP -> 113; else -> 103 }

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun pending(context: Context, kind: String): PendingIntent {
        val i = Intent(context, ReminderReceiver::class.java).putExtra(EXTRA_KIND, kind).setAction("lembrete.$kind")
        return PendingIntent.getBroadcast(context, codeOf(kind), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun at(context: Context, kind: String, time: LocalDateTime) {
        val ms = time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pending(context, kind))
    }

    private fun cancel(context: Context, kind: String) {
        context.getSystemService(AlarmManager::class.java)?.cancel(pending(context, kind))
    }

    /** Agenda (ou cancela) o lembrete de água conforme os ajustes. */
    fun scheduleWater(context: Context) {
        val r = (context.applicationContext as DesempenhoApp).prefs.bodyReminders.value
        if (!r.water) cancel(context, WATER) else at(context, WATER, Body.nextWater(LocalDateTime.now(), r.waterEvery, r.waterFrom, r.waterTo))
    }

    fun scheduleSleep(context: Context) {
        val r = (context.applicationContext as DesempenhoApp).prefs.bodyReminders.value
        if (!r.sleep) cancel(context, SLEEP) else at(context, SLEEP, Body.nextDaily(LocalDateTime.now(), r.sleepAt))
    }

    /** Avisa quando o jejum em andamento chegar na meta (null = nenhum jejum: cancela). */
    fun scheduleFast(context: Context, fast: Fast?) {
        val r = (context.applicationContext as DesempenhoApp).prefs.bodyReminders.value
        val end = fast?.takeIf { it.running && it.goalHours > 0 }?.let { it.startAt + it.goalMs }
        if (!r.fastEnd || end == null || end <= System.currentTimeMillis()) {
            cancel(context, FAST)
            return
        }
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, pending(context, FAST))
    }

    /** Avisa no fim do pomodoro (ou da pausa); null ou pausado = cancela. */
    fun scheduleFocus(context: Context, timer: Prefs.FocusTimer?) {
        if (timer == null || !timer.running || timer.endsAt <= System.currentTimeMillis()) {
            cancel(context, FOCUS)
            return
        }
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timer.endsAt, pending(context, FOCUS))
    }

    /** Todo dia às 9h: renovações de assinaturas, contas fixas que vencem e orçamento estourado. */
    fun scheduleSubscriptions(context: Context) {
        val dao = (context.applicationContext as DesempenhoApp).db.dao()
        CoroutineScope(Dispatchers.IO).launch {
            val prefs = (context.applicationContext as DesempenhoApp).prefs
            val subs = prefs.subsReminder.value && dao.allSubscriptionsOnce().any { it.active }
            if (!subs && !prefs.moneyAlerts.value) cancel(context, SUBS)
            else at(context, SUBS, Body.nextDaily(LocalDateTime.now(), 9 * 60))
        }
    }

    /** Hábitos da manhã, hábitos pendentes e leitura: um alarme por dia cada, no horário escolhido. */
    fun scheduleDaily(context: Context) {
        val r = (context.applicationContext as DesempenhoApp).prefs.dailyReminders.value
        val now = LocalDateTime.now()
        if (r.habits) at(context, HABITS, Body.nextDaily(now, r.habitsAt)) else cancel(context, HABITS)
        cancel(context, REVIEW)
        if (r.reading) at(context, READING, Body.nextDaily(now, r.readingAt)) else cancel(context, READING)
        if (r.morning) at(context, MORNING, Body.nextDaily(now, r.morningAt)) else cancel(context, MORNING)
    }

    /** Começo do próximo bloco de horário dos itens que pedem lembrete. */
    fun scheduleSlots(context: Context) {
        val dao = (context.applicationContext as DesempenhoApp).db.dao()
        CoroutineScope(Dispatchers.IO).launch {
            val now = LocalDateTime.now()
            val next = Slots.nextAlarm(dao.allItemsOnce(), now.hour * 60 + now.minute)
            if (next == null) {
                cancel(context, SLOTS)
            } else {
                val (offset, minute) = next
                at(context, SLOTS, now.toLocalDate().plusDays(offset.toLong()).atTime(minute / 60, minute % 60))
            }
        }
    }

    /** Reagenda tudo (boot, atualização do app, ajustes mudados). */
    fun rescheduleAll(context: Context) {
        scheduleWater(context)
        scheduleSleep(context)
        scheduleFocus(context, (context.applicationContext as DesempenhoApp).prefs.focusTimer.value)
        scheduleSubscriptions(context)
        scheduleDaily(context)
        scheduleSlots(context)
        val dao = (context.applicationContext as DesempenhoApp).db.dao()
        CoroutineScope(Dispatchers.IO).launch { scheduleFast(context, dao.runningFast()) }
    }

    private fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Lembretes", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Água, sono, jejum, hábitos e leitura"
                },
            )
        }
    }

    /** Lembrete de água, com o botão que soma um copo. [update] = refaz a notificação depois do botão. */
    suspend fun remindWater(context: Context, day: Long, update: Boolean = false) {
        val app = context.applicationContext as DesempenhoApp
        val goals = app.prefs.bodyGoals.value
        val drank = app.db.dao().waterOn(day)?.ml ?: 0
        // meta batida: não incomoda
        if (goals.waterMl in 1..drank) {
            if (update) dismiss(context, WATER)
            return
        }
        val text = when {
            goals.waterMl > 0 -> "${Body.water(drank)} de ${Body.water(goals.waterMl)} hoje."
            update -> "${Body.water(drank)} hoje."
            else -> "Um copo agora?"
        }
        val cup = action(context, "+1 copo (${Body.water(goals.cupMl)})", WATER, day)
        notify(context, WATER, "Hora de beber água 💧", text, listOf(cup), update)
    }

    /** Lembrete de itens que faltam, com um botão para registrar cada um (até 3). */
    fun remindItems(context: Context, kind: String, items: List<Item>, day: Long, update: Boolean = false) {
        if (items.isEmpty()) {
            if (update) dismiss(context, kind)
            return
        }
        val now = java.time.LocalTime.now().let { it.hour * 60 + it.minute }
        val title = when (kind) {
            MORNING -> "Bom dia ☀️ Hábitos da manhã"
            SLOTS -> if (items.size == 1) "Hora de ${items[0].name} ⏰" else "Hora de ${items.size} itens ⏰"
            else -> if (items.size == 1) "Falta 1 item hoje ✅" else "Faltam ${items.size} itens hoje ✅"
        }
        val text = if (kind != SLOTS) Nudges.names(items) else items.joinToString(" · ") { i ->
            i.name + (Slots.current(Slots.parse(i.slots), now)?.let { " até " + Slots.hhmm(it.end) } ?: "")
        }
        val ids = items.map { it.id }.toLongArray()
        val buttons = QuickLog.buttons(items).map { (i, label) -> action(context, label, kind, day, i.id, ids) }
        notify(context, kind, title, text, buttons, update)
    }

    private fun action(context: Context, label: String, kind: String, day: Long, item: Long = 0, items: LongArray = longArrayOf()): NotificationCompat.Action {
        // a action diferencia os botões: sem isso o Android usaria o mesmo PendingIntent para todos
        val i = Intent(context, QuickLogReceiver::class.java).setAction("registrar.$kind.$item")
            .putExtra(EXTRA_KIND, kind).putExtra(EXTRA_DAY, day).putExtra(EXTRA_ITEM, item).putExtra(EXTRA_ITEMS, items)
        val tap = PendingIntent.getBroadcast(context, 0, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Action.Builder(0, label, tap).build()
    }

    private fun dismiss(context: Context, kind: String) = NotificationManagerCompat.from(context).cancel(codeOf(kind))

    /** Registra o que o botão pede e atualiza a notificação com o que ainda falta. */
    internal suspend fun quickLog(context: Context, intent: Intent) {
        val app = context.applicationContext as DesempenhoApp
        val dao = app.db.dao()
        val kind = kindOf(intent) ?: return
        val day = intent.getLongExtra(EXTRA_DAY, -1L).takeIf { it >= 0 } ?: return
        if (kind == WATER) {
            // o copo é de agora, mesmo que a notificação tenha ficado de ontem
            val today = LocalDate.now().toEpochDay()
            app.db.withTransaction {
                val ml = (dao.waterOn(today)?.ml ?: 0) + app.prefs.bodyGoals.value.cupMl
                dao.upsertWater(WaterDay(today, ml.coerceAtMost(20_000)))
            }
            remindWater(context, today, update = true)
            return
        }
        val id = intent.getLongExtra(EXTRA_ITEM, 0)
        app.db.withTransaction {
            val item = dao.allItemsOnce().firstOrNull { it.id == id }
            val value = item?.let(QuickLog::value)
            // já registrado pelo app: não sobrescreve
            if (item != null && value != null && !Logic.isHandled(item, dao.entry(id, day))) dao.record(id, day, value, false)
        }
        val shown = intent.getLongArrayExtra(EXTRA_ITEMS)?.toSet().orEmpty()
        val left = Nudges.pendingHabits(dao.allItemsOnce(), dao.allEntriesOnce(), day).filter { it.id in shown }
        remindItems(context, kind, left, day, update = true)
        com.hiago.desempenho.widget.PlacarWidget.refresh(context)
    }

    fun notify(
        context: Context, kind: String, title: String, text: String,
        actions: List<NotificationCompat.Action> = emptyList(), update: Boolean = false,
    ) {
        if (!canNotify(context)) return
        // silêncio da noite (o fim do pomodoro avisa sempre: a pessoa está acordada usando)
        val prefs = (context.applicationContext as DesempenhoApp).prefs
        if (kind != FOCUS && !update && prefs.quiet.value) {
            val (wake, sleep) = prefs.routine.value
            val now = java.time.LocalTime.now()
            if (Nudges.quiet(now.hour * 60 + now.minute, sleep, wake)) return
        }
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, codeOf(kind),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(EXTRA_OPEN, kind),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setOnlyAlertOnce(update)
            .apply { actions.forEach { addAction(it) } }
            .build()
        try {
            NotificationManagerCompat.from(context).notify(codeOf(kind), n)
        } catch (_: SecurityException) {
            // permissão retirada nos ajustes do Android: segue sem avisar
        }
    }

    internal fun kindOf(intent: Intent): String? = intent.getStringExtra(EXTRA_KIND)
}

/** Contas fixas que vencem em 2 dias ou hoje e categorias que passaram do orçamento (uma vez por mês cada). */
internal suspend fun moneyAlerts(context: Context, app: DesempenhoApp, today: Long) {
    val dao = app.db.dao()
    val money = dao.allMoneyEntriesOnce()
    val bills = com.hiago.desempenho.data.MoneyAlerts.toRemind(
        com.hiago.desempenho.data.MoneyAlerts.bills(dao.allRecurringOnce(), money, today),
    )
    if (bills.isNotEmpty()) {
        Reminders.notify(
            context, Reminders.BILLS,
            if (bills.size == 1) "${bills[0].recurring.name} ${bills[0].whenText}" else "${bills.size} contas vencendo",
            bills.joinToString(" · ") { it.recurring.name + " " + String.format(java.util.Locale.forLanguageTag("pt-BR"), "R$ %.2f", it.recurring.amount) + " (" + it.whenText + ")" },
        )
    }
    val code = com.hiago.desempenho.data.Money.code(com.hiago.desempenho.data.Money.month(today))
    val warned = app.prefs.budgetWarned(code)
    val over = com.hiago.desempenho.data.MoneyAlerts.overBudget(dao.allMoneyCategoriesOnce(), money, today).filter { it.first.id !in warned }
    if (over.isNotEmpty()) {
        Reminders.notify(
            context, Reminders.BUDGET,
            if (over.size == 1) "${over[0].first.name} passou do orçamento" else "${over.size} categorias passaram do orçamento",
            over.joinToString(" · ") { it.first.name + " +" + String.format(java.util.Locale.forLanguageTag("pt-BR"), "R$ %.0f", it.second) },
        )
        app.prefs.setBudgetWarned(code, warned + over.map { it.first.id })
    }
}

/** Recebe os alarmes dos lembretes, o boot e a atualização do app. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> {
                Reminders.rescheduleAll(context)
                return
            }
        }
        val app = context.applicationContext as DesempenhoApp
        when (Reminders.kindOf(intent)) {
            Reminders.WATER -> {
                val result = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        Reminders.remindWater(context, LocalDate.now().toEpochDay())
                        Reminders.scheduleWater(context)
                    } finally {
                        result.finish()
                    }
                }
            }
            Reminders.HABITS, Reminders.READING, Reminders.MORNING -> {
                val kind = Reminders.kindOf(intent)!!
                val result = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val dao = app.db.dao()
                        val today = LocalDate.now().toEpochDay()
                        when (kind) {
                            Reminders.HABITS -> {
                                val pending = Nudges.pendingHabits(dao.allItemsOnce(), dao.allEntriesOnce(), today)
                                Reminders.remindItems(context, kind, pending, today)
                            }
                            Reminders.MORNING -> {
                                val pending = Nudges.morningItems(Nudges.pendingHabits(dao.allItemsOnce(), dao.allEntriesOnce(), today))
                                Reminders.remindItems(context, kind, pending, today)
                            }
                            else -> if (!Nudges.readToday(dao.allSessionsOnce(), today)) {
                                Reminders.notify(context, kind, "Hora de ler 📖", "Algumas páginas antes de dormir?")
                            }
                        }
                        Reminders.scheduleDaily(context)
                    } finally {
                        result.finish()
                    }
                }
            }
            Reminders.SLOTS -> {
                val result = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val dao = app.db.dao()
                        val today = LocalDate.now().toEpochDay()
                        val now = java.time.LocalTime.now()
                        val pending = Nudges.pendingHabits(dao.allItemsOnce(), dao.allEntriesOnce(), today)
                        val due = Slots.startingNow(pending, now.hour * 60 + now.minute)
                        Reminders.remindItems(context, Reminders.SLOTS, due, today)
                        Reminders.scheduleSlots(context)
                    } finally {
                        result.finish()
                    }
                }
            }
            Reminders.SLEEP -> {
                Reminders.notify(context, Reminders.SLEEP, "Hora de desacelerar 🌙", "Telas de lado: a noite de sono começa agora.")
                Reminders.scheduleSleep(context)
            }
            Reminders.SUBS -> {
                val result = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val today = LocalDate.now().toEpochDay()
                        if (app.prefs.moneyAlerts.value) moneyAlerts(context, app, today)
                        val soon = if (!app.prefs.subsReminder.value) emptyList() else Plan.renewingSoon(app.db.dao().allSubscriptionsOnce(), today)
                        if (soon.isNotEmpty()) {
                            val first = soon.first()
                            Reminders.notify(
                                context, Reminders.SUBS,
                                if (soon.size == 1) "${first.name} renova ${Plan.inDays(first.nextDay, today)}"
                                else "${soon.size} assinaturas renovam em breve",
                                soon.joinToString(" · ") { "${it.name} " + String.format(java.util.Locale.forLanguageTag("pt-BR"), "R$ %.2f", it.amount) },
                            )
                        }
                        Reminders.scheduleSubscriptions(context)
                    } finally {
                        result.finish()
                    }
                }
            }
            Reminders.FOCUS -> {
                val t = app.prefs.focusTimer.value
                if (t != null && t.running) {
                    if (t.isBreak) Reminders.notify(context, Reminders.FOCUS, "Pausa acabou ☕", "Bora para o próximo pomodoro?")
                    else Reminders.notify(context, Reminders.FOCUS, "Pomodoro concluído 🍅", "${t.minutes} min de foco. Hora de uma pausa.")
                }
            }
            Reminders.FAST -> {
                val result = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val f = app.db.dao().runningFast()
                        if (f != null && f.reached(System.currentTimeMillis())) {
                            Reminders.notify(context, Reminders.FAST, "Jejum de ${f.goalHours}h concluído ✓", "Encerre no app quando fizer a refeição.")
                        } else if (f != null) {
                            Reminders.scheduleFast(context, f)
                        }
                    } finally {
                        result.finish()
                    }
                }
            }
        }
    }
}

/** Botões dos lembretes: registra sem abrir o app. */
class QuickLogReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Reminders.quickLog(context.applicationContext, intent)
            } finally {
                result.finish()
            }
        }
    }
}
