package com.hiago.desempenho.ui

import androidx.biometric.BiometricManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hiago.desempenho.Prefs
import com.hiago.desempenho.data.AppLock
import com.hiago.desempenho.data.Area
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.theme.Accent
import com.hiago.desempenho.ui.theme.AreaPalette
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Bolinhas da cor de destaque, na linha "Cor de destaque" da Aparência. */
@Composable
internal fun AccentRow(prefs: Prefs) {
    val accent by prefs.accent.collectAsStateWithLifecycle()
    val dark = DesempenhoTheme.colors.dark
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Cor de destaque", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Accent.entries.forEach { a ->
            Dot(a.primary(dark), a == accent, a.label, dotSize = 28) { prefs.setAccent(a) }
        }
    }
}

@Composable
private fun Dot(color: Color, selected: Boolean, name: String, dotSize: Int = 28, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected; contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(dotSize.dp)
                .clip(CircleShape)
                .background(color)
                .border(3.dp, if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape),
        )
    }
}

/** Cartão "Cores por área": toque numa área para abrir as 8 cores. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AreaColorsCard(areas: List<Area>, onColor: (Area, Int) -> Unit) {
    if (areas.isEmpty()) return
    var open by remember { mutableStateOf<Long?>(null) }
    val colors = DesempenhoTheme.colors
    AppCard(padding = 0) {
        areas.forEachIndexed { i, a ->
            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable { open = if (open == a.id) null else a.id }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(20.dp).clip(CircleShape).background(colors.area(a.colorIndex)))
                Spacer(Modifier.width(12.dp))
                Text("${a.icon} ${a.name}", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(if (open == a.id) "escolhendo" else "trocar", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
            if (open == a.id) {
                FlowRow(Modifier.padding(start = 40.dp, end = 8.dp, bottom = 8.dp)) {
                    for (c in 0 until AreaPalette.size) {
                        Dot(colors.area(c), c == a.colorIndex, AreaPalette.names[c], dotSize = 24) { onColor(a, c); open = null }
                    }
                }
            }
        }
        Text(
            "A cor da área pinta os itens, os gráficos e o calendário dela.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(16.dp),
        )
    }
}

/** O celular tem digital ou rosto cadastrado? */
@Composable
internal fun rememberBiometricReady(): Boolean {
    val context = LocalContext.current
    return remember {
        BiometricManager.from(context).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
    }
}

/** Ligar, trocar ou desligar o bloqueio. */
@Composable
internal fun LockDialog(prefs: Prefs, onDismiss: () -> Unit) {
    val hash by prefs.lockHash.collectAsStateWithLifecycle()
    val bio by prefs.lockBiometric.collectAsStateWithLifecycle()
    val bioReady = rememberBiometricReady()
    var setting by remember { mutableStateOf(hash == null) }

    if (setting) {
        var first by remember { mutableStateOf("") }
        var second by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(if (hash == null) "Criar PIN" else "Novo PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PinField(first, "PIN de 4 a 6 números") { first = it; error = null }
                    PinField(second, "Repita o PIN") { second = it; error = null }
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    Text(
                        "O app pede o PIN ao abrir e depois de 1 min fora dele, e some da lista de apps recentes. " +
                            "Se esquecer o PIN, a digital ainda abre; sem ela, só apagando os dados do app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DesempenhoTheme.colors.textSecondary,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when {
                        !AppLock.validPin(first) -> error = "Use de 4 a 6 números."
                        first != second -> error = "Os dois PINs não são iguais."
                        else -> { prefs.setLockPin(AppLock.hash(first), first.length); onDismiss() }
                    }
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bloqueio ligado") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pede ao abrir e depois de 1 min fora do app.", style = MaterialTheme.typography.bodyMedium)
                if (bioReady) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Abrir também com a digital", modifier = Modifier.weight(1f))
                        Switch(checked = bio, onCheckedChange = prefs::setLockBiometric)
                    }
                }
                TextButton(onClick = { setting = true }) { Text("Trocar PIN") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
        dismissButton = { TextButton(onClick = { prefs.setLockPin(null, 0); onDismiss() }) { Text("Desligar bloqueio") } },
    )
}

@Composable
private fun PinField(value: String, label: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onChange(v.filter(Char::isDigit).take(AppLock.PIN_LENGTH.last)) },
        label = { Text(label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * Tela de bloqueio: bolinhas do PIN, teclado numérico, botão da digital e apagar.
 * Confere sozinho quando o PIN chega ao tamanho salvo.
 */
@Composable
fun LockScreen(prefs: Prefs, canBiometric: Boolean, onBiometric: () -> Unit, onUnlock: () -> Unit) {
    val hash by prefs.lockHash.collectAsStateWithLifecycle()
    val length = prefs.lockLength().coerceIn(AppLock.PIN_LENGTH)
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    val (savedFails, savedAt) = remember { prefs.lockFailures() }
    var fails by remember { mutableStateOf(savedFails) }
    var waitUntil by remember { mutableLongStateOf(savedAt + AppLock.waitMs(savedFails)) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    androidx.compose.runtime.LaunchedEffect(waitUntil) {
        while (System.currentTimeMillis() < waitUntil) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(500)
        }
        now = System.currentTimeMillis()
    }
    val waiting = now < waitUntil

    fun type(d: Char) {
        if (waiting || pin.length >= length) return
        pin += d
        message = null
        if (pin.length == length) {
            if (AppLock.check(pin, hash)) {
                prefs.setLockFailures(0, 0)
                onUnlock()
            } else {
                fails += 1
                val t = System.currentTimeMillis()
                prefs.setLockFailures(fails, t)
                waitUntil = t + AppLock.waitMs(fails)
                now = t
                message = "PIN errado."
                pin = ""
            }
        }
    }

    val bg = MaterialTheme.colorScheme.background
    Column(
        Modifier.fillMaxWidth().background(bg).padding(top = 96.dp, start = 24.dp, end = 24.dp, bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Box(Modifier.size(64.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.primaryContainer))
        Text("Desempenho está bloqueado", style = MaterialTheme.typography.titleLarge)
        Text(
            when {
                waiting -> "Muitas tentativas. Tente de novo em ${((waitUntil - now) / 1000) + 1} s."
                message != null -> message!!
                canBiometric -> "Use a digital ou digite o PIN"
                else -> "Digite o PIN"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (message != null || waiting) MaterialTheme.colorScheme.error else DesempenhoTheme.colors.textSecondary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.semantics { contentDescription = "${pin.length} de $length números" }) {
            repeat(length) { i ->
                Box(
                    Modifier.size(14.dp).clip(CircleShape)
                        .then(
                            if (i < pin.length) Modifier.background(MaterialTheme.colorScheme.primary)
                            else Modifier.border(2.dp, DesempenhoTheme.colors.textSecondary, CircleShape),
                        ),
                )
            }
        }
        Spacer(Modifier.size(4.dp))
        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "bio", "0", "del")
        keys.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                row.forEach { k ->
                    val surface = MaterialTheme.colorScheme.surfaceContainer
                    when (k) {
                        "bio" -> Key(if (canBiometric) "Digital" else "", null, enabled = canBiometric, outline = true, onClick = onBiometric)
                        "del" -> Key("Apagar", null, enabled = pin.isNotEmpty(), onClick = { pin = pin.dropLast(1) })
                        else -> Key(k, surface, enabled = !waiting, onClick = { type(k[0]) })
                    }
                }
            }
        }
    }
}

@Composable
private fun Key(label: String, fill: Color?, enabled: Boolean, outline: Boolean = false, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        Modifier
            .size(72.dp)
            .clip(CircleShape)
            .then(if (fill != null) Modifier.background(fill) else Modifier)
            .then(if (outline && enabled) Modifier.border(2.dp, primary, CircleShape) else Modifier)
            .clickable(enabled = enabled && label.isNotEmpty(), role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = if (label.length == 1) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.labelLarge,
            color = when {
                outline -> primary
                fill == null -> DesempenhoTheme.colors.textSecondary
                else -> MaterialTheme.colorScheme.onSurface
            },
        )
    }
}
