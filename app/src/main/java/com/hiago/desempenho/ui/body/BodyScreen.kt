@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hiago.desempenho.ui.body

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.core.content.ContextCompat
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hiago.desempenho.AppState
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.Prefs
import com.hiago.desempenho.Reminders
import com.hiago.desempenho.data.Body
import com.hiago.desempenho.data.BodyGoals
import com.hiago.desempenho.data.BodyPhoto
import com.hiago.desempenho.data.BodyReminders
import com.hiago.desempenho.data.Fast
import com.hiago.desempenho.data.SleepLog
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.ProgressRing
import com.hiago.desempenho.ui.components.SectionHeader
import com.hiago.desempenho.ui.components.Stepper
import com.hiago.desempenho.ui.components.diasText
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.components.weekdayLetter
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Folha aberta no Corpo. */
private sealed interface BodySheet {
    data object Water : BodySheet
    data class Sleep(val log: SleepLog, val isNew: Boolean) : BodySheet
    data class FastEdit(val fast: Fast, val isNew: Boolean) : BodySheet
    data object Goals : BodySheet
}

/**
 * Corpo: água, sono, jejum e fotos de progresso, com os lembretes. Abre pelo cartão em Hoje.
 */
@Composable
fun BodyScreen(state: AppState, prefs: Prefs, vm: MainViewModel, snackbar: SnackbarHostState, onBack: () -> Unit) {
    val goals by prefs.bodyGoals.collectAsStateWithLifecycle()
    val reminders by prefs.bodyReminders.collectAsStateWithLifecycle()
    val onToday by prefs.bodyOnToday.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf<BodySheet?>(null) }
    var photo by remember { mutableStateOf<BodyPhoto?>(null) }
    var compare by remember { mutableStateOf<Pair<BodyPhoto, BodyPhoto>?>(null) }
    val today = state.today

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Corpo") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") } },
                actions = { TextButton(onClick = { sheet = BodySheet.Goals }) { Text("Metas") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "agua") {
                WaterCard(state, goals, onAdd = { vm.addWater(it) }, onEdit = { sheet = BodySheet.Water })
            }
            item(key = "sono") {
                SleepCard(
                    state, goals,
                    onOpen = { log ->
                        sheet = if (log != null) BodySheet.Sleep(log, isNew = false) else {
                            val last = state.sleep.firstOrNull()
                            BodySheet.Sleep(SleepLog(today, last?.bedMinute ?: (23 * 60), last?.wakeMinute ?: (7 * 60)), isNew = true)
                        }
                    },
                )
            }
            item(key = "treino") { TrainCard(state, vm) }
            item(key = "medidas") { MeasuresCard(state, vm) }
            item(key = "health") { HealthCard(vm) }
            item(key = "jejum") {
                FastCard(
                    state, goals,
                    onStart = { vm.startFast(System.currentTimeMillis(), it) },
                    onStartEarlier = { sheet = BodySheet.FastEdit(Fast(startAt = System.currentTimeMillis() - 3_600_000L, goalHours = it), isNew = true) },
                    onEnd = vm::endFast,
                    onEdit = { sheet = BodySheet.FastEdit(it, isNew = false) },
                )
            }
            item(key = "fotos") {
                PhotosCard(state.photos, today, onAdd = { vm.addPhoto(it) }, onOpen = { photo = it }, onCompare = { a, b -> compare = a to b })
            }
            item(key = "lembretes") {
                RemindersCard(reminders, onToday, onChange = { vm.setBodyReminders(it) }, onToday = { prefs.setBodyOnToday(it) })
            }
        }
    }

    when (val s = sheet) {
        BodySheet.Water -> WaterSheet(today, state.water, goals.cupMl, onSave = vm::setWater, onDismiss = { sheet = null })
        is BodySheet.Sleep -> SleepSheet(
            initial = s.log, today = today, isNew = s.isNew,
            onSave = { log ->
                // mudou o dia: apaga o registro antigo
                if (!s.isNew && log.day != s.log.day) vm.deleteSleep(s.log.day)
                vm.saveSleep(log)
            },
            onDelete = if (s.isNew) null else { l -> vm.deleteSleep(l.day) },
            onDismiss = { sheet = null },
        )
        is BodySheet.FastEdit -> FastSheet(
            initial = s.fast, today = today, isNew = s.isNew,
            onSave = { f -> if (s.isNew) vm.startFast(f.startAt, f.goalHours) else vm.saveFast(f) },
            onDelete = if (s.isNew) null else vm::deleteFast,
            onDismiss = { sheet = null },
        )
        BodySheet.Goals -> BodyGoalsSheet(goals, onSave = prefs::setBodyGoals, onDismiss = { sheet = null })
        null -> {}
    }
    photo?.let { p ->
        PhotoDialog(p, onSave = vm::savePhoto, onDelete = { vm.deletePhoto(p); photo = null }, onDismiss = { photo = null })
    }
    compare?.let { (a, b) -> CompareDialog(a, b, onDismiss = { compare = null }) }
}

@Composable
private fun WaterCard(state: AppState, goals: BodyGoals, onAdd: (Int) -> Unit, onEdit: () -> Unit) {
    val colors = DesempenhoTheme.colors
    val today = state.today
    val ml = state.waterOn(today)
    val streak = Body.waterStreak(state.water, goals.waterMl, today)
    AppCard {
        Row(Modifier.clickable(onClick = onEdit), verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(progress = if (goals.waterMl > 0) ml.toFloat() / goals.waterMl else 0f, size = 72.dp) {
                Text("💧", fontSize = 26.sp)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Água", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (goals.waterMl > 0) "${Body.water(ml)} de ${Body.water(goals.waterMl)}" else Body.water(ml),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (streak > 0) {
                    Text("${diasText(streak)} seguidos na meta", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { onAdd(-goals.cupMl) }, enabled = ml > 0) {
                Icon(Icons.Rounded.Remove, contentDescription = "Tirar um copo")
            }
            FilledTonalButton(onClick = { onAdd(goals.cupMl) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Copo (${goals.cupMl} ml)")
            }
            TextButton(onClick = { onAdd(500) }) { Text("+500") }
        }
        Spacer(Modifier.height(12.dp))
        val days = (6 downTo 0).map { today - it }
        MiniBars(
            values = days.map { d -> if (goals.waterMl > 0) state.waterOn(d).toFloat() / goals.waterMl else 0f },
            labels = days.map(::weekdayLetter),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun SleepCard(state: AppState, goals: BodyGoals, onOpen: (SleepLog?) -> Unit) {
    val colors = DesempenhoTheme.colors
    val today = state.today
    val night = state.sleepOn(today)
    val avg = Body.averageSleep(state.sleep, today - 6, today)
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("😴", fontSize = 26.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Sono", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (night != null) "${Body.duration(night.minutes)} esta noite" else "Esta noite ainda sem registro",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (avg != null) {
                    Text(
                        "Média de 7 dias: ${Body.duration(avg)}" + if (goals.sleepMinutes > 0) " · meta ${Body.duration(goals.sleepMinutes)}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
            if (night == null) Button(onClick = { onOpen(null) }) { Text("Registrar") }
        }
        if (state.sleep.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            val days = (6 downTo 0).map { today - it }
            MiniBars(
                values = days.map { d -> state.sleepOn(d)?.let { if (goals.sleepMinutes > 0) it.minutes.toFloat() / goals.sleepMinutes else 1f } ?: 0f },
                labels = days.map(::weekdayLetter),
                color = DesempenhoTheme.colors.area(5),
            )
            Spacer(Modifier.height(8.dp))
            state.sleep.take(5).forEach { s ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onOpen(s) }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (s.day == today) "Hoje" else if (s.day == today - 1) "Ontem" else shortDate(s.day), Modifier.width(72.dp), style = MaterialTheme.typography.bodyMedium)
                    Text("${Body.clock(s.bedMinute)} → ${Body.clock(s.wakeMinute)}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    if (s.quality != null) Text("★${s.quality}  ", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Text(Body.duration(s.minutes), style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@Composable
private fun FastCard(
    state: AppState,
    goals: BodyGoals,
    onStart: (Int) -> Unit,
    onStartEarlier: (Int) -> Unit,
    onEnd: () -> Unit,
    onEdit: (Fast) -> Unit,
) {
    val colors = DesempenhoTheme.colors
    val fast = state.runningFast
    val now = rememberNow(fast != null)
    var goal by rememberSaveable { mutableStateOf(goals.fastHours) }
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("⏳", fontSize = 26.sp)
            Spacer(Modifier.width(12.dp))
            Text("Jejum", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            if (fast != null) TextButton(onClick = { onEdit(fast) }) { Text("Ajustar") }
        }
        Spacer(Modifier.height(8.dp))
        if (fast != null) {
            val elapsed = fast.elapsedMs(now)
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(progress = if (fast.goalHours > 0) elapsed.toFloat() / fast.goalMs else 0f, size = 112.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(Body.timer(elapsed), style = MaterialTheme.typography.titleMedium)
                        Text("de ${fast.goalHours}h", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(Body.fastPhase(elapsed), style = MaterialTheme.typography.titleSmall)
                    Text("Começou ${whenText(fast.startAt, state.today)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    if (fast.reached(now)) {
                        Text("Meta batida ✓", style = MaterialTheme.typography.bodySmall, color = colors.better)
                    } else if (fast.goalHours > 0) {
                        Text("Termina ${whenText(fast.startAt + fast.goalMs, state.today)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = onEnd, modifier = Modifier.fillMaxWidth()) { Text("Encerrar jejum") }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(12, 14, 16, 18, 20, 24).forEach { h ->
                    FilterChip(selected = goal == h, onClick = { goal = h }, label = { Text("${h}h") })
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onStart(goal) }, modifier = Modifier.weight(1f)) { Text("Começar agora") }
                OutlinedButton(onClick = { onStartEarlier(goal) }) { Text("Comecei antes") }
            }
        }
        val done = state.fasts.filter { !it.running }.take(5)
        if (done.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            done.forEach { f ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onEdit(f) }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(whenText(f.startAt, state.today), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    Text(Body.duration((f.elapsedMs(now) / 60_000).toInt()), style = MaterialTheme.typography.titleSmall)
                    Text(if (f.reached(now)) "  ✓" else "  ·", color = if (f.reached(now)) colors.better else colors.textSecondary)
                }
            }
        }
        Text(
            "Referência de fases só para acompanhar, não é orientação médica.",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun PhotosCard(
    photos: List<BodyPhoto>,
    today: Long,
    onAdd: (Uri) -> Unit,
    onOpen: (BodyPhoto) -> Unit,
    onCompare: (BodyPhoto, BodyPhoto) -> Unit,
) {
    val context = LocalContext.current
    val colors = DesempenhoTheme.colors
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    var comparing by rememberSaveable { mutableStateOf(false) }
    var picked by remember { mutableStateOf(listOf<Long>()) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) cameraUri?.let(onAdd)
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(onAdd) }
    // O app declara CAMERA (para escanear lombadas em Leitura); com isso o Android exige a permissão
    // concedida também para abrir o app de câmera do sistema.
    fun openCamera() = BodyPhotos.cameraUri(context).also { cameraUri = it; camera.launch(it) }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) openCamera() }
    AppCard {
        SectionHeader("Fotos de progresso") {
            if (photos.size >= 2) {
                TextButton(onClick = { comparing = !comparing; picked = emptyList() }) { Text(if (comparing) "Cancelar" else "Comparar") }
            }
        }
        Text(
            if (comparing) "Escolha duas fotos para ver lado a lado." else "Ficam só neste celular, fora da galeria. No backup, só se você ligar em Ajustes.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) openCamera()
                    else cameraPermission.launch(Manifest.permission.CAMERA)
                },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Câmera")
            }
            OutlinedButton(
                onClick = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Galeria")
            }
        }
        if (photos.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            photos.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { p ->
                        val sel = p.id in picked
                        Column(Modifier.weight(1f)) {
                            PhotoThumb(
                                p,
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(3f / 4f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .then(if (sel) Modifier.border(BorderStroke(3.dp, MaterialTheme.colorScheme.primary), RoundedCornerShape(12.dp)) else Modifier)
                                    .clickable {
                                        if (!comparing) onOpen(p) else {
                                            picked = if (sel) picked - p.id else (picked + p.id).takeLast(2)
                                            if (picked.size == 2) {
                                                val a = photos.first { it.id == picked[0] }
                                                val b = photos.first { it.id == picked[1] }
                                                val (older, newer) = if (a.day <= b.day) a to b else b to a
                                                onCompare(older, newer)
                                                comparing = false
                                                picked = emptyList()
                                            }
                                        }
                                    },
                            )
                            Text(
                                if (p.day == today) "Hoje" else shortDate(p.day),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun PhotoThumb(p: BodyPhoto, modifier: Modifier, maxSide: Int = 480, crop: Boolean = true) {
    val context = LocalContext.current
    val img by produceState<ImageBitmap?>(null, p.file, maxSide) { value = BodyPhotos.load(context, p.file, maxSide) }
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        val b = img
        if (b != null) {
            Image(b, contentDescription = "Foto de ${shortDate(p.day)}", contentScale = if (crop) ContentScale.Crop else ContentScale.Fit, modifier = Modifier.fillMaxSize())
        } else {
            Text("📷", fontSize = 22.sp)
        }
    }
}

@Composable
private fun PhotoDialog(p: BodyPhoto, onSave: (BodyPhoto) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    var note by rememberSaveable(p.id) { mutableStateOf(p.note) }
    var confirm by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = { if (note != p.note) onSave(p.copy(note = note)); onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = Color.Black) {
            Column {
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (note != p.note) onSave(p.copy(note = note)); onDismiss() }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = Color.White)
                    }
                    Text(shortDate(p.day), Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { if (confirm) onDelete() else confirm = true }) {
                        Text(if (confirm) "Apagar mesmo?" else "Apagar", color = MaterialTheme.colorScheme.error)
                    }
                }
                PhotoThumb(p, Modifier.weight(1f).fillMaxWidth(), maxSide = 1600, crop = false)
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(200) },
                    label = { Text("Nota (peso, medidas…)") },
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    singleLine = true,
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedLabelColor = Color.White, unfocusedLabelColor = Color.LightGray,
                    ),
                )
            }
        }
    }
}

@Composable
private fun CompareDialog(a: BodyPhoto, b: BodyPhoto, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = Color.Black) {
            Column {
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = Color.White) }
                    Text(
                        "${(b.day - a.day)} dias de diferença",
                        Modifier.weight(1f),
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Row(Modifier.weight(1f).fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(a, b).forEach { p ->
                        Column(Modifier.weight(1f)) {
                            PhotoThumb(p, Modifier.weight(1f).fillMaxWidth(), maxSide = 1200, crop = false)
                            Text(
                                shortDate(p.day) + if (p.note.isNotBlank()) " · ${p.note}" else "",
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemindersCard(r: BodyReminders, showOnToday: Boolean, onChange: (BodyReminders) -> Unit, onToday: (Boolean) -> Unit) {
    val context = LocalContext.current
    val colors = DesempenhoTheme.colors
    var blocked by remember { mutableStateOf(false) }
    var pendingChange by remember { mutableStateOf<BodyReminders?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        blocked = !ok
        pendingChange?.let(onChange)
        pendingChange = null
    }
    fun change(n: BodyReminders) {
        val turningOn = (n.water && !r.water) || (n.sleep && !r.sleep) || (n.fastEnd && !r.fastEnd)
        if (turningOn && Build.VERSION.SDK_INT >= 33 && !Reminders.canNotify(context)) {
            pendingChange = n
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else onChange(n)
    }
    AppCard {
        SectionHeader("Lembretes")
        SwitchRow("Resumo do Corpo em Hoje", showOnToday, onToday)
        SwitchRow("Beber água", r.water) { change(r.copy(water = it)) }
        if (r.water) {
            Text("A cada", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2, 3, 4).forEach { h ->
                    FilterChip(selected = r.waterEvery == h, onClick = { change(r.copy(waterEvery = h)) }, label = { Text("${h}h") })
                }
            }
            HourRow("Das", r.waterFrom) { change(r.copy(waterFrom = it.coerceAtMost(r.waterTo))) }
            HourRow("Até", r.waterTo) { change(r.copy(waterTo = it.coerceAtLeast(r.waterFrom))) }
            Text("Não avisa depois que a meta do dia foi batida.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        SwitchRow("Hora de dormir", r.sleep) { change(r.copy(sleep = it)) }
        if (r.sleep) TimeStepper("Avisar às", r.sleepAt, { change(r.copy(sleepAt = it)) })
        SwitchRow("Fim do jejum", r.fastEnd) { change(r.copy(fastEnd = it)) }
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
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun HourRow(label: String, hour: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Stepper(
            valueText = "%02d:00".format(hour),
            onMinus = { onChange((hour - 1).coerceAtLeast(0)) },
            onPlus = { onChange((hour + 1).coerceAtMost(23)) },
            onValueClick = {},
            label = label,
            stepText = "1 hora",
        )
    }
}
