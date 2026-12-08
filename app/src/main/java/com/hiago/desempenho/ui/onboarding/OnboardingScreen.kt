package com.hiago.desempenho.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.hiago.desempenho.Reminders
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Switch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.hiago.desempenho.data.Body
import com.hiago.desempenho.data.Starter
import com.hiago.desempenho.data.StartPlan
import com.hiago.desempenho.ui.body.TimeStepper
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Como a pessoa quer começar. */
enum class Start(val emoji: String, val title: String, val text: String) {
    Sugestoes("🧭", "Com sugestões", "Escolho minhas áreas e o app sugere hábitos com metas. Recomendado."),
    Zero("✨", "Do zero", "Lista vazia. Eu crio cada hábito."),
    Backup("💾", "Restaurar backup", "Tenho um arquivo .json do Desempenho ou do Painel da Vida."),
    Exemplo("👀", "Só olhar um exemplo", "9 semanas inventadas para conhecer o app. Nada é salvo."),
}

private const val STEPS = 5

/**
 * Primeiro uso em até 5 passos: boas-vindas, como começar, áreas, hábitos sugeridos e o horário do dia
 * com os lembretes. "Do zero" pula áreas e hábitos; backup e exemplo saem no segundo passo.
 */
@Composable
fun OnboardingScreen(onFinish: (Start, StartPlan?) -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    var choice by rememberSaveable { mutableIntStateOf(Start.Sugestoes.ordinal) }
    var picked by remember { mutableStateOf(Starter.defaults()) }
    var wake by rememberSaveable { mutableIntStateOf(6 * 60 + 30) }
    var sleep by rememberSaveable { mutableIntStateOf(23 * 60) }
    var morning by rememberSaveable { mutableStateOf(true) }
    var evening by rememberSaveable { mutableStateOf(true) }
    var pending by rememberSaveable { mutableStateOf(true) }
    var water by rememberSaveable { mutableStateOf(false) }
    val start = Start.entries[choice]
    fun back() { page = if (page == 4 && start == Start.Zero) 1 else page - 1 }
    BackHandler(enabled = page > 0) { back() }
    val context = LocalContext.current
    var waiting by remember { mutableStateOf<StartPlan?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        waiting?.let { onFinish(start, it) }
        waiting = null
    }
    fun finish(p: StartPlan) {
        val wants = p.morning || p.evening || p.pending || p.water
        if (wants && Build.VERSION.SDK_INT >= 33 && !Reminders.canNotify(context)) {
            waiting = p
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else onFinish(start, p)
    }
    fun plan() = StartPlan(if (start == Start.Sugestoes) picked else emptyMap(), wake, sleep, morning, evening, pending, water)

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Steps(page)
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (page > 0) Text("PASSO ${page + 1} DE $STEPS", style = MaterialTheme.typography.labelMedium, color = DesempenhoTheme.colors.textSecondary)
                when (page) {
                    0 -> Welcome()
                    1 -> Choose(start) { choice = it.ordinal }
                    2 -> Areas(picked) { picked = it }
                    3 -> Habits(picked) { picked = it }
                    else -> Routine(
                        wake, { wake = it }, sleep, { sleep = it },
                        morning, { morning = it }, evening, { evening = it }, pending, { pending = it }, water, { water = it },
                        summary = if (start == Start.Sugestoes) "${picked.size} áreas, ${Starter.count(picked)} hábitos" else null,
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (page == 0) {
                    TextButton(onClick = { onFinish(Start.Backup, null) }) { Text("Já uso: restaurar backup") }
                } else {
                    TextButton(onClick = ::back) { Text("Voltar") }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        when {
                            page == 1 && (start == Start.Backup || start == Start.Exemplo) -> onFinish(start, null)
                            page == 1 && start == Start.Zero -> page = 4
                            page < 4 -> page++
                            else -> finish(plan())
                        }
                    },
                    enabled = !(page == 2 && picked.isEmpty()),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        when {
                            page == 0 -> "Começar"
                            page == 1 && start == Start.Backup -> "Escolher arquivo"
                            page == 1 && start == Start.Exemplo -> "Ver exemplo"
                            page == 2 -> "Continuar com ${picked.size} áreas"
                            page == 3 -> "Continuar com ${Starter.count(picked)} hábitos"
                            page == 4 -> "Abrir o app"
                            else -> "Continuar"
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.Welcome() {
    Spacer(Modifier.height(16.dp))
    Logo(Modifier.size(88.dp))
    Text("Sua vida inteira, num app só", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
    Text(
        "Hábitos, corpo, mente, estudo e dinheiro. Você registra em segundos e o app mostra o que está funcionando.",
        style = MaterialTheme.typography.bodyLarge,
        color = DesempenhoTheme.colors.textSecondary,
    )
    Spacer(Modifier.height(4.dp))
    Tip("🔒", "Tudo fica no seu celular", "Sem conta, sem nuvem, funciona sem internet.")
    Tip("🧭", "Diz qual é a próxima ação", "Pelo horário e pelo que ainda falta no dia.")
    Tip("🔗", "Mostra o que muda o quê", "Sono, foco, humor e gastos cruzados semana a semana.")
}

@Composable
private fun ColumnScope.Choose(current: Start, onSelect: (Start) -> Unit) {
    Text("Como quer começar?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
    Start.entries.forEach { s ->
        val on = s == current
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (on) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)
                .border(2.dp, if (on) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(16.dp))
                .semantics { selected = on }
                .clickable(role = Role.RadioButton) { onSelect(s) }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(s.emoji, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(s.title, style = MaterialTheme.typography.titleMedium)
                Text(s.text, style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.Areas(picked: Map<String, Set<String>>, onChange: (Map<String, Set<String>>) -> Unit) {
    Text("Quais áreas da vida você quer acompanhar?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
    Text(
        "Cada área ganha 2 ou 3 hábitos sugeridos. Dá para mudar tudo depois.",
        style = MaterialTheme.typography.bodyLarge,
        color = DesempenhoTheme.colors.textSecondary,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Starter.packs.forEach { p ->
            val on = p.key in picked
            FilterChip(
                selected = on,
                onClick = {
                    onChange(if (on) picked - p.key else picked + (p.key to p.suggestions.filter { it.on }.map { it.key }.toSet()))
                },
                label = { Text("${p.icon} ${p.name}", style = MaterialTheme.typography.bodyLarge) },
                modifier = Modifier.heightIn(min = 44.dp),
            )
        }
    }
    val names = Starter.packs.filter { it.key in picked }.flatMap { p -> p.suggestions.filter { it.key in picked.getValue(p.key) }.map { it.name } }
    if (names.isNotEmpty()) {
        AppCard {
            Text("VOCÊ VAI COMEÇAR COM", style = MaterialTheme.typography.labelMedium, color = DesempenhoTheme.colors.textSecondary)
            Text(
                if (names.size <= 6) names.joinToString(", ") + "." else names.take(6).joinToString(", ") + " e mais ${names.size - 6}.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ColumnScope.Habits(picked: Map<String, Set<String>>, onChange: (Map<String, Set<String>>) -> Unit) {
    Text("Ajuste os hábitos sugeridos", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
    Text("Comece com poucos. As metas mudam depois em Ajustes › Áreas e itens.", style = MaterialTheme.typography.bodyMedium, color = DesempenhoTheme.colors.textSecondary)
    Starter.packs.filter { it.key in picked }.forEach { p ->
        Text("${p.icon} ${p.name}".uppercase(), style = MaterialTheme.typography.labelMedium, color = DesempenhoTheme.colors.textSecondary, modifier = Modifier.padding(top = 4.dp))
        AppCard(padding = 4) {
            p.suggestions.forEach { s ->
                val on = s.key in picked.getValue(p.key)
                fun toggle() {
                    val set = picked.getValue(p.key)
                    onChange(picked + (p.key to if (on) set - s.key else set + s.key))
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Switch) { toggle() }.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${s.icon} ${s.name}", style = MaterialTheme.typography.bodyLarge)
                        Text(s.label, style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
                    }
                    Switch(checked = on, onCheckedChange = { toggle() })
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.Routine(
    wake: Int, onWake: (Int) -> Unit, sleep: Int, onSleep: (Int) -> Unit,
    morning: Boolean, onMorning: (Boolean) -> Unit, evening: Boolean, onEvening: (Boolean) -> Unit,
    pending: Boolean, onPending: (Boolean) -> Unit, water: Boolean, onWater: (Boolean) -> Unit,
    summary: String?,
) {
    Text("Que horas é o seu dia?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
    AppCard {
        TimeStepper("Acordo", wake, onWake)
        TimeStepper("Durmo", sleep, onSleep)
        Text("Usado na próxima ação e para não avisar de madrugada.", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
    }
    Text("LEMBRETES", style = MaterialTheme.typography.labelMedium, color = DesempenhoTheme.colors.textSecondary, modifier = Modifier.padding(top = 4.dp))
    AppCard(padding = 4) {
        SwitchLine("Rotina da manhã", "Frase, hábitos e intenção · ${Body.clock(wake + 30)}", morning, onMorning)
        SwitchLine("Itens pendentes", "Só se faltar algo · 20:00", pending, onPending)
        SwitchLine("Revisão da noite", "Já vem pré-preenchida · 21:30", evening, onEvening)
        SwitchLine("Beber água", "A cada 2 h, das 9h às 21h", water, onWater)
    }
    val count = listOf(morning, pending, evening, water).count { it }
    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text(
                "Tudo pronto: " + listOfNotNull(summary, if (count == 1) "1 lembrete" else "$count lembretes").joinToString(", "),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            if (count > 0) {
                Text("O Android vai pedir permissão para notificar.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}

@Composable
private fun SwitchLine(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Switch) { onChange(!checked) }.padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun Tip(emoji: String, title: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(emoji, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = DesempenhoTheme.colors.textSecondary)
        }
    }
}

/** Barras do progresso dos passos. */
@Composable
private fun Steps(page: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(STEPS) { i ->
            Box(
                Modifier.weight(1f).height(4.dp).clip(CircleShape)
                    .background(if (i <= page) MaterialTheme.colorScheme.primary else DesempenhoTheme.colors.track),
            )
        }
    }
}

/** Logo: anel de progresso aberto (~78%) com 3 barras subindo. */
@Composable
fun Logo(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val track = DesempenhoTheme.colors.track
    val bars = MaterialTheme.colorScheme.onSurface
    Canvas(modifier) {
        val s = size.minDimension
        val stroke = s * 0.1f
        val r = (s - stroke) / 2
        val tl = Offset(center.x - r, center.y - r)
        drawCircle(track, r, center, style = Stroke(stroke))
        drawArc(primary, -90f, 0.78f * 360f, false, tl, Size(2 * r, 2 * r), style = Stroke(stroke, cap = StrokeCap.Round))
        val w = s * 0.08f
        listOf(-0.15f to 0.12f, 0f to 0.22f, 0.15f to 0.34f).forEach { (dx, h) ->
            val x = center.x + dx * s
            val bottom = center.y + s * 0.17f
            drawLine(bars, Offset(x, bottom), Offset(x, bottom - h * s), w, StrokeCap.Round)
        }
    }
}
