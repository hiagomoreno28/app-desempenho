package com.hiago.desempenho.ui.stoic

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.data.DateInput
import com.hiago.desempenho.data.Stoic
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.DateMask
import com.hiago.desempenho.ui.components.fmt
import com.hiago.desempenho.ui.theme.DesempenhoTheme


/** Diário › Memento mori: grade de semanas da vida (cada linha é um ano). Pede a data de nascimento na primeira vez. */
@Composable
fun MementoMori(birth: Long?, today: Long, onBirth: (Long?) -> Unit) {
    var editing by rememberSaveable { mutableStateOf(false) }
    val life = birth?.let { Stoic.life(it, today) }
    if (life == null || editing) {
        BirthForm(birth, onSave = { onBirth(it); editing = false })
        return
    }
    val colors = DesempenhoTheme.colors
    val lived = MaterialTheme.colorScheme.onSurface
    val now = MaterialTheme.colorScheme.primary
    val empty = colors.textSecondary.copy(alpha = 0.45f)
    AppCard {
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Column {
                Text(fmt(life.weeksLived.toDouble(), 0), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Medium)
                Text("semanas vividas", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
            Column {
                Text(fmt(life.weeksLeft.toDouble(), 0), style = MaterialTheme.typography.headlineMedium, color = colors.textSecondary)
                Text("até os 80 anos", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
        Canvas(
            Modifier.fillMaxWidth().aspectRatio(52f / 80f).semantics {
                contentDescription = "Grade da vida: ${life.years} anos e ${life.weekOfYear} semanas vividos de 80 anos"
            },
        ) {
            val step = size.width / 52f
            val cell = step * 0.78f
            val r = CornerRadius(cell * 0.18f)
            for (y in 0 until 80) for (w in 0 until 52) {
                val o = Offset(w * step, y * step)
                when {
                    y < life.years || (y == life.years && w < life.weekOfYear) -> drawRoundRect(lived, o, Size(cell, cell), r)
                    y == life.years && w == life.weekOfYear -> drawRoundRect(now, o, Size(cell, cell), r)
                    else -> drawRoundRect(empty, o, Size(cell, cell), r, style = Stroke(width = cell * 0.12f))
                }
            }
        }
        Text("Cada linha é um ano; o quadrado azul é esta semana.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        TextButton(onClick = { editing = true }) { Text("Mudar data de nascimento") }
    }
    Text(
        "“Não é que tenhamos pouco tempo, mas desperdiçamos muito.” Sêneca, Sobre a brevidade da vida 1",
        fontFamily = com.hiago.desempenho.ui.theme.SerifFamily,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textSecondary,
    )
}

@Composable
private fun BirthForm(birth: Long?, onSave: (Long?) -> Unit) {
    var text by rememberSaveable { mutableStateOf(DateInput.fromDay(birth)) }
    val parsed = DateInput.parse(text)
    AppCard {
        Text("Memento mori", style = MaterialTheme.typography.titleMedium)
        Text(
            "Lembrar que o tempo é finito ajuda a usar bem o de hoje. Informe sua data de nascimento para ver a grade de semanas. Ela fica neste celular e no seu backup.",
            style = MaterialTheme.typography.bodySmall,
            color = DesempenhoTheme.colors.textSecondary,
        )
        OutlinedTextField(
            text,
            { text = DateInput.digits(it) },
            Modifier.fillMaxWidth(),
            label = { Text("Data de nascimento (dd/mm/aaaa)") },
            singleLine = true,
            isError = text.length == 8 && parsed == null,
            supportingText = if (text.length == 8 && parsed == null) ({ Text("Data inválida") }) else null,
            visualTransformation = DateMask,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (birth != null) TextButton(onClick = { onSave(null) }) { Text("Apagar") }
            Button(onClick = { parsed?.let { onSave(it.toEpochDay()) } }, enabled = parsed != null, modifier = Modifier.heightIn(min = 48.dp)) { Text("Ver a grade") }
        }
    }
}
