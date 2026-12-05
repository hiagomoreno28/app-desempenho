package com.hiago.desempenho.ui.onboarding

import androidx.activity.compose.BackHandler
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
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Como a pessoa quer começar. */
enum class Start(val emoji: String, val title: String, val text: String) {
    Painel("🗂️", "Usar as áreas do painel", "5 áreas e 15 itens prontos: saúde, trabalho, estudos, conteúdo e relações. Dá para editar tudo depois."),
    Zero("✨", "Começar do zero", "Você cria as suas áreas e itens."),
    Backup("💾", "Restaurar um backup", "De outro celular ou do painel web (arquivo .json)."),
    Exemplo("👀", "Só dar uma olhada", "Abre o app com dados de exemplo. Nada é salvo."),
}

/**
 * Primeiro uso em 3 telas: boas-vindas, como começar, e um resumo de como registrar.
 * [onFinish] recebe a escolha; Backup e Exemplo saem direto da segunda tela.
 */
@Composable
fun OnboardingScreen(onFinish: (Start) -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    var choice by rememberSaveable { mutableIntStateOf(Start.Painel.ordinal) }
    BackHandler(enabled = page > 0) { page-- }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Dots(page, 3, Modifier.align(Alignment.CenterHorizontally))
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (page) {
                    0 -> Welcome()
                    1 -> Choose(Start.entries[choice]) { choice = it.ordinal }
                    else -> HowTo()
                }
            }
            val start = Start.entries[choice]
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (page > 0) TextButton(onClick = { page-- }) { Text("Voltar") }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        when {
                            page == 1 && (start == Start.Backup || start == Start.Exemplo) -> onFinish(start)
                            page < 2 -> page++
                            else -> onFinish(start)
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        when {
                            page == 0 -> "Começar"
                            page == 1 && start == Start.Backup -> "Escolher arquivo"
                            page == 1 && start == Start.Exemplo -> "Ver exemplo"
                            page == 1 -> "Continuar"
                            else -> "Ir para Hoje"
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.Welcome() {
    Spacer(Modifier.height(32.dp))
    Logo(Modifier.size(112.dp).align(Alignment.CenterHorizontally))
    Spacer(Modifier.height(8.dp))
    Text(
        "Desempenho",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
    )
    Text(
        "Hábitos e números da sua vida num lugar só. Registre em segundos, veja o que está puxando o resto para baixo.",
        style = MaterialTheme.typography.bodyLarge,
        color = DesempenhoTheme.colors.textSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    Text(
        "🔒  Tudo fica só neste celular. Sem conta, sem internet.",
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ColumnScope.Choose(current: Start, onSelect: (Start) -> Unit) {
    Text("Como quer começar?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
    Start.entries.forEach { s ->
        val on = s == current
        val primary = MaterialTheme.colorScheme.primary
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (on) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)
                .border(2.dp, if (on) primary else Color.Transparent, RoundedCornerShape(16.dp))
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

@Composable
private fun ColumnScope.HowTo() {
    Text("Registrar é direto na lista", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
    Text(
        "Não tem botão de salvar: cada toque já fica gravado.",
        style = MaterialTheme.typography.bodyLarge,
        color = DesempenhoTheme.colors.textSecondary,
    )
    Tip("👆", "Toque no círculo", "marca um hábito como feito. Nos contadores, use − e +.")
    Tip("👉", "Deslize para a direita", "conclui de uma vez (o contador vai até a meta do dia).")
    Tip("👈", "Deslize para a esquerda", "pula o dia de propósito, sem quebrar a sequência.")
    Tip("✋", "Segure o item", "para nota, editar ou arquivar. Toque no nome para ver o histórico.")
    Tip("💾", "Faça backup de vez em quando", "em Ajustes › Backup. O app avisa se passar de 2 semanas.")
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

@Composable
private fun Dots(page: Int, count: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) { i ->
            Box(
                Modifier
                    .size(width = if (i == page) 24.dp else 8.dp, height = 8.dp)
                    .clip(CircleShape)
                    .background(if (i == page) MaterialTheme.colorScheme.primary else DesempenhoTheme.colors.track),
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
