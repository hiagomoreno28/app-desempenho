@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hiago.desempenho.ui.body

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hiago.desempenho.AppState
import com.hiago.desempenho.HealthSync
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.data.Body
import com.hiago.desempenho.data.BodyMeasure
import com.hiago.desempenho.data.Measures
import com.hiago.desempenho.data.Train
import com.hiago.desempenho.data.Workout
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import com.hiago.desempenho.ui.today.parseNumber
import java.util.Locale

private val br = Locale.forLanguageTag("pt-BR")
private fun num(v: Double) = if (v == Math.floor(v)) v.toLong().toString() else String.format(br, "%.1f", v)

/** Treino de hoje: exercícios com séries × repetições e carga, comparados com a última vez. */
@Composable
internal fun TrainCard(state: AppState, vm: MainViewModel) {
    val colors = DesempenhoTheme.colors
    val workout = state.workouts.firstOrNull { it.day == state.today }
    var adding by remember { mutableStateOf(false) }
    var naming by remember { mutableStateOf(false) }
    AppCard(padding = 14) {
        if (workout == null) {
            Text("Treino", style = MaterialTheme.typography.titleSmall)
            val last = state.workouts.firstOrNull()
            Text(
                last?.let { "Último: ${it.name}, ${shortDate(it.day)}" } ?: "Registre séries, repetições e carga de cada exercício.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Spacer(Modifier.size(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.workouts.map { it.name }.distinct().take(3).forEach { n ->
                    FilledTonalButton(onClick = { vm.startWorkout(n) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(n) }
                }
                TextButton(onClick = { naming = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text("+ Novo treino") }
            }
        } else {
            val sets = state.workoutSets.filter { it.workoutId == workout.id }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(workout.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                TextButton(onClick = { naming = true }) { Text("Renomear") }
            }
            Train.exercises(sets).forEach { ex ->
                val line = Train.line(ex, sets) ?: return@forEach
                val prev = Train.previous(ex, state.workouts, state.workoutSets, workout.day)
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(ex, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(line.text, style = MaterialTheme.typography.bodyMedium)
                    Train.delta(line, prev)?.let { d ->
                        Spacer(Modifier.size(8.dp))
                        Text(
                            d,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                d.startsWith("+") -> colors.better
                                d.startsWith("−") -> colors.worse
                                else -> colors.textSecondary
                            },
                        )
                    }
                }
            }
            if (sets.isEmpty()) {
                Text("Nenhuma série ainda.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
            Spacer(Modifier.size(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (sets.isEmpty()) "" else "${sets.size} séries · volume ${num(Train.volume(sets))} kg",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = { adding = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Registrar série") }
            }
        }
        Train.bestProgress(state.workouts, state.workoutSets, state.today)?.let { p ->
            Spacer(Modifier.size(8.dp))
            Text(p.text, style = MaterialTheme.typography.bodySmall, color = colors.better)
        }
    }
    if (naming) {
        NameSheet(workout?.name.orEmpty(), onSave = { n ->
            if (workout == null) vm.startWorkout(n) else vm.saveWorkout(workout.copy(name = n))
            naming = false
        }, onDelete = workout?.let { w -> { vm.deleteWorkout(w); naming = false } }, onDismiss = { naming = false })
    }
    if (adding && workout != null) SetSheet(state, workout, vm, onDismiss = { adding = false })
}

@Composable
private fun NameSheet(initial: String, onSave: (String) -> Unit, onDelete: (() -> Unit)?, onDismiss: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by rememberSaveable { mutableStateOf(initial) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding().imePadding().padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Treino de hoje", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(name, { name = it.take(40) }, Modifier.fillMaxWidth(), label = { Text("Nome") }, placeholder = { Text("Treino A · Peito e tríceps") }, singleLine = true)
            Row {
                if (onDelete != null) TextButton(onClick = onDelete) { Text("Apagar treino", color = MaterialTheme.colorScheme.error) }
                Spacer(Modifier.weight(1f))
                Button(onClick = { onSave(name) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Salvar") }
            }
        }
    }
}

/** Registrar uma série: exercício (com os recentes em chips), repetições e carga; já sugere a última. */
@Composable
private fun SetSheet(state: AppState, workout: Workout, vm: MainViewModel, onDismiss: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val mine = state.workoutSets.filter { it.workoutId == workout.id }
    val recent = (Train.exercises(mine).reversed() + state.workoutSets.reversed().map { it.exercise }).distinct().take(8)
    var exercise by rememberSaveable { mutableStateOf(mine.maxByOrNull { it.position }?.exercise.orEmpty()) }
    fun lastOf(ex: String) = (mine.filter { it.exercise == ex }.maxByOrNull { it.position }
        ?: state.workoutSets.lastOrNull { it.exercise == ex })
    var reps by rememberSaveable { mutableStateOf(lastOf(exercise)?.reps?.toString() ?: "") }
    var weight by rememberSaveable { mutableStateOf(lastOf(exercise)?.weight?.let(::num) ?: "") }
    val done = mine.filter { it.exercise == exercise.trim() }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().imePadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Registrar série", style = MaterialTheme.typography.titleLarge)
            if (recent.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    recent.forEach { ex ->
                        FilterChip(
                            selected = exercise == ex,
                            onClick = {
                                exercise = ex
                                lastOf(ex)?.let { reps = it.reps.toString(); weight = num(it.weight) }
                            },
                            label = { Text(ex) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }
            OutlinedTextField(exercise, { exercise = it.take(40) }, Modifier.fillMaxWidth(), label = { Text("Exercício") }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    reps, { reps = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f), label = { Text("Repetições") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    weight, { weight = it }, Modifier.weight(1f), label = { Text("Carga") }, suffix = { Text("kg") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
            if (done.isNotEmpty()) {
                Text("Feitas hoje", style = MaterialTheme.typography.titleSmall)
                done.sortedBy { it.position }.forEachIndexed { i, s ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Série ${i + 1}: ${s.reps} × ${Train.kg(s.weight)}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        IconButton(onClick = { vm.deleteSet(s) }) { Icon(Icons.Rounded.Close, contentDescription = "Apagar série ${i + 1}") }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Fechar") }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { vm.addSet(workout.id, exercise, reps.toIntOrNull() ?: 0, parseNumber(weight) ?: 0.0) },
                    enabled = exercise.isNotBlank() && (reps.toIntOrNull() ?: 0) > 0,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Salvar série ${done.size + 1}") }
            }
        }
    }
}

/** Peso e medidas: último valor de cada uma e a variação do peso em 30 dias. */
@Composable
internal fun MeasuresCard(state: AppState, vm: MainViewModel) {
    val colors = DesempenhoTheme.colors
    var editing by remember { mutableStateOf(false) }
    AppCard(padding = 14) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Peso e medidas", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = { editing = true }) { Text("Medir hoje") }
        }
        val weight = Measures.latest(state.measures, Measures.Kind.Weight)
        if (weight == null && state.measures.isEmpty()) {
            Text("Anote o peso e, se quiser, cintura, peito, braço, quadril e gordura.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        weight?.let { (day, kg) ->
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${num(kg)} kg", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.size(8.dp))
                Measures.weightChange(state.measures, state.today)?.let { d ->
                    Text(
                        (if (d > 0) "+" else if (d < 0) "−" else "") + num(kotlin.math.abs(d)) + " kg em 30 dias",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
            if (day != state.today) Text("medido em ${shortDate(day)}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        }
        val others = Measures.Kind.entries.filter { it != Measures.Kind.Weight }.mapNotNull { k -> Measures.latest(state.measures, k)?.let { k to it.second } }
        if (others.isNotEmpty()) {
            Spacer(Modifier.size(8.dp))
            others.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    row.forEach { (k, v) ->
                        Text("${k.label} ${num(v)} ${k.unit}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
    if (editing) MeasureSheet(state.measures.firstOrNull { it.day == state.today } ?: BodyMeasure(state.today), onSave = vm::saveMeasure, onDismiss = { editing = false })
}

@Composable
private fun MeasureSheet(initial: BodyMeasure, onSave: (BodyMeasure) -> Unit, onDismiss: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fields = remember { Measures.Kind.entries.associateWith { k -> mutableStateOf(k.of(initial)?.let(::num) ?: "") } }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().imePadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Medidas de ${shortDate(initial.day)}", style = MaterialTheme.typography.titleLarge)
            Text("Preencha só o que mediu.", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
            Measures.Kind.entries.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { k ->
                        val st = fields.getValue(k)
                        OutlinedTextField(
                            st.value, { st.value = it }, Modifier.weight(1f), label = { Text(k.label) }, suffix = { Text(k.unit) }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        )
                    }
                }
            }
            Button(
                onClick = {
                    fun v(k: Measures.Kind) = parseNumber(fields.getValue(k).value)?.takeIf { it > 0 }
                    onSave(
                        BodyMeasure(
                            initial.day, v(Measures.Kind.Weight), v(Measures.Kind.Waist), v(Measures.Kind.Chest),
                            v(Measures.Kind.Arm), v(Measures.Kind.Hip), v(Measures.Kind.Fat),
                        ),
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text("Salvar") }
        }
    }
}

/** Health Connect: conecta, mostra passos do dia e a noite de sono importada. */
@Composable
internal fun HealthCard(vm: MainViewModel) {
    val context = LocalContext.current
    val colors = DesempenhoTheme.colors
    val health by vm.health.collectAsStateWithLifecycle()
    val status = remember { HealthSync.status(context) }
    val launcher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { vm.syncHealth() }
    LaunchedEffect(Unit) { if (status == HealthSync.Status.Available) vm.syncHealth() }
    AppCard(padding = 14) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Health Connect", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (health.connected) Text("Conectado", style = MaterialTheme.typography.labelSmall, color = colors.better)
        }
        when {
            status == HealthSync.Status.Unavailable -> Text(
                "Este celular não tem o Health Connect. Sem problema: tudo aqui funciona lançando à mão.",
                style = MaterialTheme.typography.bodySmall, color = colors.textSecondary,
            )
            status == HealthSync.Status.NeedsUpdate -> Text(
                "Atualize o Health Connect na Play Store para conectar.",
                style = MaterialTheme.typography.bodySmall, color = colors.textSecondary,
            )
            !health.connected -> {
                Text(
                    "Lê passos, sono e peso do relógio ou de outros apps. Só leitura; nada sai do celular.",
                    style = MaterialTheme.typography.bodySmall, color = colors.textSecondary,
                )
                Spacer(Modifier.size(8.dp))
                FilledTonalButton(onClick = { launcher.launch(HealthSync.permissions) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Conectar") }
            }
            else -> {
                Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Text("Passos hoje", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text(health.steps?.let { String.format(br, "%,d", it) } ?: "—", style = MaterialTheme.typography.bodyMedium)
                }
                health.sleepImported?.let { s ->
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                        Text("Sono da noite", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${com.hiago.desempenho.data.WeekPanel.hm(s.minutes.toDouble())} · ${Body.clock(s.bedMinute)} a ${Body.clock(s.wakeMinute)}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                Text(
                    "Sono e peso entram no app quando o dia ainda não tem registro seu.",
                    style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}
