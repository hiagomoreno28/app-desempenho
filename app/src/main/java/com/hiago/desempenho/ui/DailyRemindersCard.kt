package com.hiago.desempenho.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.Reminders
import com.hiago.desempenho.data.DailyReminders
import com.hiago.desempenho.ui.body.TimeStepper
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Lembretes de hábitos pendentes, revisão da noite e leitura (os do Corpo ficam no Corpo). */
@Composable
fun DailyRemindersCard(r: DailyReminders, onChange: (DailyReminders) -> Unit) {
    val context = LocalContext.current
    val colors = DesempenhoTheme.colors
    var blocked by remember { mutableStateOf(false) }
    var pendingChange by remember { mutableStateOf<DailyReminders?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        blocked = !ok
        pendingChange?.let(onChange)
        pendingChange = null
    }
    fun change(n: DailyReminders) {
        val turningOn = (n.habits && !r.habits) || (n.review && !r.review) || (n.reading && !r.reading)
        if (turningOn && Build.VERSION.SDK_INT >= 33 && !Reminders.canNotify(context)) {
            pendingChange = n
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else onChange(n)
    }
    AppCard {
        Toggle("Itens pendentes do dia", r.habits) { change(r.copy(habits = it)) }
        if (r.habits) TimeStepper("Avisar às", r.habitsAt, { change(r.copy(habitsAt = it)) })
        Toggle("Revisão da noite", r.review) { change(r.copy(review = it)) }
        if (r.review) TimeStepper("Avisar às", r.reviewAt, { change(r.copy(reviewAt = it)) })
        Toggle("Leitura", r.reading) { change(r.copy(reading = it)) }
        if (r.reading) TimeStepper("Avisar às", r.readingAt, { change(r.copy(readingAt = it)) })
        Text(
            "Só avisa se ainda faltar: itens sem registro, revisão da noite não feita ou nenhuma leitura no dia. " +
                "Água, sono e jejum ficam em Corpo.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
        if (blocked) {
            Text(
                "As notificações estão bloqueadas. Libere em Ajustes do Android › Apps › Desempenho › Notificações.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.warn,
            )
        }
    }
}

@Composable
private fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
