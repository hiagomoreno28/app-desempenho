package com.hiago.desempenho.ui.mind

import android.content.Context
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hiago.desempenho.data.BreathKind
import com.hiago.desempenho.data.BreathSession
import com.hiago.desempenho.data.Mind
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import kotlinx.coroutines.delay

/**
 * Tela cheia de meditação ou respiração guiada: o círculo enche e esvazia com o ritmo, a tela
 * fica acesa e o fim toca o som de notificação com uma vibração curta. Encerrar antes grava o
 * tempo feito (a partir de 30 s).
 */
@Composable
fun BreathScreen(kind: BreathKind, minutes: Int, today: Long, onSave: (BreathSession) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val total = minutes * 60
    var startedAt by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var accumulated by rememberSaveable { mutableLongStateOf(0L) }
    var runningSince by rememberSaveable { mutableStateOf<Long?>(startedAt) }
    var finished by rememberSaveable { mutableStateOf(false) }
    var now by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    val elapsedMs = accumulated + (runningSince?.let { now - it } ?: 0L)
    val elapsed = (elapsedMs / 1000).toInt().coerceAtMost(total)

    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    LaunchedEffect(runningSince, finished) {
        while (runningSince != null && !finished) {
            now = System.currentTimeMillis()
            if (accumulated + (now - runningSince!!) >= total * 1000L) {
                finished = true
                onSave(BreathSession(day = today, seconds = total, kind = kind, startedAt = startedAt))
                bell(context)
                break
            }
            delay(200)
        }
    }
    fun stop() {
        if (!finished && elapsed >= 30) onSave(BreathSession(day = today, seconds = elapsed, kind = kind, startedAt = startedAt))
        onClose()
    }
    BackHandler { stop() }

    val phase = Mind.phaseAt(kind, elapsed)
    val target = when {
        finished || phase == null -> 0.75f
        phase.full(Mind.cycle(kind)) -> 1f
        else -> 0.5f
    }
    val scale by animateFloatAsState(
        target,
        tween(durationMillis = ((phase?.phase?.seconds ?: 1) * 1000).coerceAtLeast(300)),
        label = "respiração",
    )
    val colors = DesempenhoTheme.colors
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("${kind.emoji} ${kind.label}", style = MaterialTheme.typography.titleMedium)
        Text(kind.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(260.dp).scale(scale).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        when {
                            finished -> "Pronto 🙏"
                            runningSince == null -> "Pausado"
                            phase != null -> phase.phase.text
                            else -> "Respire"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    if (phase != null && !finished && runningSince != null) {
                        Text("${phase.left}", fontSize = 28.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }
        val left = total - elapsed
        Text("%d:%02d".format(left / 60, left % 60), style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(16.dp))
        if (finished) {
            Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Concluir") }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = {
                        val since = runningSince
                        if (since != null) {
                            accumulated += System.currentTimeMillis() - since
                            runningSince = null
                        } else {
                            runningSince = System.currentTimeMillis()
                        }
                        now = System.currentTimeMillis()
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(if (runningSince == null) "Continuar" else "Pausar") }
                Button(onClick = { stop() }, modifier = Modifier.weight(1f)) { Text("Encerrar") }
            }
            TextButton(onClick = onClose) { Text("Sair sem salvar") }
        }
    }
}

/** Som de notificação e uma vibração curta. */
private fun bell(context: Context) {
    runCatching {
        RingtoneManager.getRingtone(context, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))?.play()
    }
    runCatching {
        val vib = if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }
        vib?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 300, 150, 300), -1))
    }
}
