package com.hiago.desempenho.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Um primeiro passo: texto e se já foi feito. */
data class FirstStep(val text: String, val done: Boolean)

/** "Primeiros passos" em Hoje: some sozinho quando tudo estiver feito, ou no X. */
@Composable
fun FirstStepsCard(steps: List<FirstStep>, onClose: () -> Unit) {
    val done = steps.count { it.done }
    LaunchedEffect(done) { if (done == steps.size) onClose() }
    AppCard(padding = 14) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Primeiros passos · $done de ${steps.size}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Fechar primeiros passos") }
        }
        steps.forEach { s ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (s.done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (s.done) "feito" else "a fazer",
                    tint = if (s.done) DesempenhoTheme.colors.better else DesempenhoTheme.colors.textSecondary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.size(10.dp))
                Text(
                    s.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (s.done) DesempenhoTheme.colors.textSecondary else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (s.done) TextDecoration.LineThrough else null,
                )
            }
        }
        Text("Some sozinho quando você terminar.", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
    }
}

private val tips = listOf(
    "Registre direto na lista" to "Deslize um item para a direita para marcar feito. Para a esquerda, pula só hoje. Segure para editar.",
    "Veja a história de cada item" to "Toque no nome de um item para ver o gráfico, a sequência e o calendário dele.",
    "Tudo se ajusta em Ajustes" to "A engrenagem no topo abre lembretes, tema, áreas e backup. Faça um backup de vez em quando.",
)

/** Dicas da tela Hoje, uma de cada vez; aparecem só uma vez (dá para rever em Ajustes › Ajuda). */
@Composable
fun TipCard(index: Int, onNext: (Int) -> Unit) {
    val (title, text) = tips.getOrNull(index) ?: return
    Surface(color = MaterialTheme.colorScheme.inverseSurface, contentColor = MaterialTheme.colorScheme.inverseOnSurface, shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("DICA ${index + 1} DE ${tips.size}", style = MaterialTheme.typography.labelSmall)
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(text, style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onNext(-1) }) { Text("Pular dicas", color = MaterialTheme.colorScheme.inverseOnSurface) }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { onNext(if (index + 1 < tips.size) index + 1 else -1) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.inversePrimary, contentColor = MaterialTheme.colorScheme.inverseSurface),
                ) { Text(if (index + 1 < tips.size) "Próxima" else "Entendi") }
            }
        }
    }
}
