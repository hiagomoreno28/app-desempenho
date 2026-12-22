@file:OptIn(ExperimentalMaterial3Api::class)

package com.hiago.desempenho.ui.reading

import com.hiago.desempenho.data.Counting
import com.hiago.desempenho.ui.components.CountInRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hiago.desempenho.AppState
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.Prefs
import com.hiago.desempenho.data.Reading
import com.hiago.desempenho.ui.components.ProgressRing
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import kotlinx.coroutines.delay

/** Segundos do cronômetro, atualizados a cada segundo enquanto conta. */
@Composable
internal fun rememberElapsed(t: Prefs.ReadingTimer): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(t) {
        while (true) {
            now = System.currentTimeMillis()
            if (!t.running) break
            delay(1000L - now % 1000L)
        }
    }
    return t.elapsedMs(now) / 1000
}

/**
 * Modo foco: cronômetro grande, tela sempre acesa e nada mais na frente. O tempo fica salvo
 * mesmo se o app fechar. Ao terminar, pergunta a página e o que ficou da leitura.
 */
@Composable
fun FocusScreen(state: AppState, prefs: Prefs, vm: MainViewModel, onBack: () -> Unit) {
    val timer by prefs.readingTimer.collectAsStateWithLifecycle()
    val goals by prefs.readingGoals.collectAsStateWithLifecycle()
    var finishing by remember { mutableStateOf<Int?>(null) }
    var discard by remember { mutableStateOf(false) }

    // tela acesa enquanto está aqui
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    LaunchedEffect(Unit) { if (prefs.readingTimer.value == null) vm.startReading(Reading.currentBook(state.books, state.sessions)?.id) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Modo foco") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") } },
            )
        },
    ) { pad ->
        val t = timer
        if (t == null) {
            Column(Modifier.fillMaxSize().padding(pad), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Nenhuma leitura em andamento.", color = DesempenhoTheme.colors.textSecondary)
            }
            return@Scaffold
        }
        val secs = rememberElapsed(t)
        val book = state.book(t.bookId)
        val todayMin = Reading.minutesOn(state.sessions, state.today) + (secs / 60).toInt()
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            ProgressRing(
                progress = if (goals.dailyMinutes > 0) todayMin.toFloat() / goals.dailyMinutes else 0f,
                size = 240.dp,
                stroke = 12.dp,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(Reading.clock(secs), fontSize = 52.sp, style = MaterialTheme.typography.displayMedium)
                    Text(
                        if (goals.dailyMinutes > 0) "hoje: $todayMin de ${goals.dailyMinutes} min" else "hoje: $todayMin min",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DesempenhoTheme.colors.textSecondary,
                    )
                    if (!t.running) Text("pausado", style = MaterialTheme.typography.labelLarge, color = DesempenhoTheme.colors.warn)
                }
            }
            Text(
                book?.title ?: "Sem livro",
                style = MaterialTheme.typography.titleLarge,
                fontFamily = com.hiago.desempenho.ui.theme.SerifFamily,
                textAlign = TextAlign.Center,
            )
            if (book != null && book.pages > 0) {
                Text(
                    "Começou na página ${t.startPage ?: book.currentPage} de ${book.pages}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DesempenhoTheme.colors.textSecondary,
                )
            }
            Column(Modifier.fillMaxWidth()) { BookPicker(state.books, t.bookId, vm::setTimerBook) }
            var countItem by remember(state.items) { mutableStateOf(vm.countItemFor(Counting.Kind.Reading)) }
            CountInRow(
                Counting.options(state.items, Counting.Kind.Reading), countItem,
                { countItem = it; vm.setCountItem(Counting.Kind.Reading, it) },
                hint = "Em páginas, conta as que você leu nesta sessão; em tempo, os minutos.",
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(
                    onClick = { if (t.running) vm.pauseReading() else vm.resumeReading() },
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                ) {
                    Icon(if (t.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (t.running) "Pausar" else "Continuar")
                }
                Button(
                    onClick = { vm.pauseReading(); finishing = secs.toInt() },
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                ) { Text("Terminar") }
            }
            TextButton(onClick = { discard = true }) { Text("Descartar esta sessão", color = MaterialTheme.colorScheme.error) }
            Text(
                "Dica: ative o Não perturbe do celular enquanto lê. A tela fica acesa aqui, e o tempo continua contando mesmo se você sair do app.",
                style = MaterialTheme.typography.bodySmall,
                color = DesempenhoTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
        }
        finishing?.let { s ->
            FinishSheet(
                seconds = s,
                book = book,
                startPage = t.startPage,
                sessions = state.sessions,
                onSave = { secsRead, end, note, kind -> vm.finishReading(secsRead, end, note, kind); onBack() },
                onDismiss = { finishing = null },
            )
        }
    }
    if (discard) {
        AlertDialog(
            onDismissRequest = { discard = false },
            title = { Text("Descartar a sessão?") },
            text = { Text("O tempo contado agora não será salvo.") },
            confirmButton = { TextButton(onClick = { discard = false; vm.cancelReading(); onBack() }) { Text("Descartar") } },
            dismissButton = { TextButton(onClick = { discard = false }) { Text("Continuar lendo") } },
        )
    }
}
