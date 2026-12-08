package com.hiago.desempenho.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.Prefs
import com.hiago.desempenho.Reminders
import com.hiago.desempenho.data.Body
import com.hiago.desempenho.ui.body.TimeStepper
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.SectionHeader
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Todos os lembretes num lugar só, com o silêncio da noite. Cada um só avisa quando ainda falta algo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(prefs: Prefs, vm: MainViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = DesempenhoTheme.colors
    val daily by prefs.dailyReminders.collectAsStateWithLifecycle()
    val body by prefs.bodyReminders.collectAsStateWithLifecycle()
    val quiet by prefs.quiet.collectAsStateWithLifecycle()
    val subs by prefs.subsReminder.collectAsStateWithLifecycle()
    val moneyAlerts by prefs.moneyAlerts.collectAsStateWithLifecycle()
    val routine by prefs.routine.collectAsStateWithLifecycle()
    var blocked by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        blocked = !ok
        pending?.invoke()
        pending = null
    }
    /** Ligar um lembrete pede a permissão de notificar antes (Android 13+). */
    fun turn(on: Boolean, apply: () -> Unit) {
        if (on && Build.VERSION.SDK_INT >= 33 && !Reminders.canNotify(context)) {
            pending = apply
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else apply()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lembretes") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") } },
            )
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppCard(padding = 12) {
                Toggle(
                    "Silêncio das ${Body.clock(routine.second)} às ${Body.clock(routine.first)}",
                    "Nada toca enquanto você dorme (muda em Ajustes › Horários do dia)",
                    quiet,
                ) { prefs.setQuiet(it) }
            }
            if (blocked) {
                Text(
                    "As notificações estão bloqueadas. Libere em Ajustes do Android › Apps › Desempenho › Notificações.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.warn,
                )
            }

            SectionHeader("Dia")
            AppCard(padding = 12) {
                Toggle("Rotina da manhã", "Frase do dia, hábitos da manhã e intenção", daily.morning) { on -> turn(on) { vm.setDailyReminders(daily.copy(morning = on)) } }
                if (daily.morning) TimeStepper("Avisar às", daily.morningAt, { vm.setDailyReminders(daily.copy(morningAt = it)) })
                Divider()
                Toggle("Itens pendentes", "Só se faltar algo no dia", daily.habits) { on -> turn(on) { vm.setDailyReminders(daily.copy(habits = on)) } }
                if (daily.habits) TimeStepper("Avisar às", daily.habitsAt, { vm.setDailyReminders(daily.copy(habitsAt = it)) })
                Divider()
                Toggle("Revisão da noite", "Se ainda não foi feita", daily.review) { on -> turn(on) { vm.setDailyReminders(daily.copy(review = on)) } }
                if (daily.review) TimeStepper("Avisar às", daily.reviewAt, { vm.setDailyReminders(daily.copy(reviewAt = it)) })
                Divider()
                Toggle("Hora de desacelerar", "Telas de lado antes de dormir", body.sleep) { on -> turn(on) { vm.setBodyReminders(body.copy(sleep = on)) } }
                if (body.sleep) TimeStepper("Avisar às", body.sleepAt, { vm.setBodyReminders(body.copy(sleepAt = it)) })
            }

            SectionHeader("Corpo")
            AppCard(padding = 12) {
                Toggle(
                    "Beber água",
                    "A cada ${body.waterEvery} h, das ${body.waterFrom}h às ${body.waterTo}h · ajuste em Corpo",
                    body.water,
                ) { on -> turn(on) { vm.setBodyReminders(body.copy(water = on)) } }
                Divider()
                Toggle("Fim do jejum", "Quando o jejum chega na meta", body.fastEnd) { on -> turn(on) { vm.setBodyReminders(body.copy(fastEnd = on)) } }
            }

            SectionHeader("Mente e estudo")
            AppCard(padding = 12) {
                Toggle("Leitura", "Se você ainda não leu no dia", daily.reading) { on -> turn(on) { vm.setDailyReminders(daily.copy(reading = on)) } }
                if (daily.reading) TimeStepper("Avisar às", daily.readingAt, { vm.setDailyReminders(daily.copy(readingAt = it)) })
            }

            SectionHeader("Dinheiro")
            AppCard(padding = 12) {
                Toggle("Assinaturas", "Às 9h, quando uma renovação está perto", subs) { on ->
                    turn(on) {
                        prefs.setSubsReminder(on)
                        Reminders.scheduleSubscriptions(context)
                    }
                }
                Toggle("Contas e orçamento", "Às 9h: conta fixa 2 dias antes e no dia; categoria que passou do limite", moneyAlerts) { on ->
                    turn(on) {
                        prefs.setMoneyAlerts(on)
                        Reminders.scheduleSubscriptions(context)
                    }
                }
            }
            Text(
                "O Android pode atrasar um aviso em alguns minutos para poupar bateria.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun Toggle(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun Divider() = HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outline)
