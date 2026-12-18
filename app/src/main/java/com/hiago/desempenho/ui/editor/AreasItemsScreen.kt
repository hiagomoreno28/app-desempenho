@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hiago.desempenho.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.data.Area
import com.hiago.desempenho.data.Item
import com.hiago.desempenho.ui.ItemText
import com.hiago.desempenho.ui.components.ItemIcon
import com.hiago.desempenho.ui.components.SectionHeader
import com.hiago.desempenho.ui.theme.DesempenhoTheme

private val AreaIcons = listOf("💪", "💼", "🎓", "🎬", "❤️", "🧘", "💰", "🏠", "🙏", "⭐", "🎯", "🌱")

/** Ajustes › Áreas e itens: reordenar, mostrar ou esconder (arquivar), criar e editar. */
@Composable
fun AreasItemsScreen(
    state: AppState,
    vm: MainViewModel,
    onEditItem: (Item) -> Unit,
    onNewItem: () -> Unit,
    onBack: () -> Unit,
) {
    var editingArea by remember { mutableStateOf<Area?>(null) }
    val all = state.items // ativos, já em ordem
    val groups: List<Pair<Area?, List<Item>>> =
        state.areas.map { a -> a to all.filter { it.areaId == a.id } } +
            listOf<Pair<Area?, List<Item>>>(null to all.filter { i -> state.areas.none { it.id == i.areaId } })

    /** Troca o item de lugar com o vizinho do mesmo grupo. */
    fun move(item: Item, group: List<Item>, delta: Int) {
        val i = group.indexOf(item)
        val j = i + delta
        if (j !in group.indices) return
        val other = group[j]
        val list = all.toMutableList()
        val a = list.indexOf(item)
        val b = list.indexOf(other)
        list[a] = other
        list[b] = item
        vm.reorderItems(list)
    }

    fun moveArea(area: Area, delta: Int) {
        val list = state.areas.toMutableList()
        val i = list.indexOf(area)
        val j = i + delta
        if (j !in list.indices) return
        list[i] = list[j].also { list[j] = list[i] }
        vm.reorderAreas(list)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Áreas e itens") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            groups.forEach { (area, items) ->
                if (area == null && items.isEmpty()) return@forEach
                item(key = "a-${area?.id ?: "sem"}") {
                    if (area == null) {
                        SectionHeader("Sem área")
                    } else {
                        AreaHeader(
                            area = area,
                            onUp = { moveArea(area, -1) },
                            onDown = { moveArea(area, 1) },
                            onEdit = { editingArea = area },
                        )
                    }
                }
                items(items, key = { "i-${it.id}" }) { item ->
                    ManageRow(
                        item = item,
                        onClick = { onEditItem(item) },
                        onUp = { move(item, items, -1) },
                        onDown = { move(item, items, 1) },
                        visible = true,
                        onVisible = { vm.setArchived(item, !it) },
                    )
                }
            }
            if (state.archived.isNotEmpty()) {
                item(key = "arquivados") { SectionHeader("Arquivados · registros preservados") }
                items(state.archived, key = { "x-${it.id}" }) { item ->
                    ManageRow(
                        item = item,
                        onClick = { onEditItem(item) },
                        onUp = null,
                        onDown = null,
                        visible = false,
                        onVisible = { vm.setArchived(item, !it) },
                    )
                }
            }
            item(key = "acoes") {
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { editingArea = Area(name = "", colorIndex = state.areas.size % 8) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Add, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Nova área")
                    }
                    OutlinedButton(onClick = onNewItem, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Add, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Novo item")
                    }
                }
            }
        }
    }

    editingArea?.let { a ->
        AreaDialog(
            initial = a,
            onSave = { vm.saveArea(it); editingArea = null },
            onDelete = if (a.id != 0L) ({ vm.deleteArea(a); editingArea = null }) else null,
            onDismiss = { editingArea = null },
        )
    }
}

@Composable
private fun AreaHeader(area: Area, onUp: () -> Unit, onDown: () -> Unit, onEdit: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp).alpha(if (area.hidden) 0.5f else 1f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(DesempenhoTheme.colors.area(area.colorIndex)))
        Spacer(Modifier.width(8.dp))
        Text(
            area.name + if (area.hidden) " (oculta)" else "",
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
        )
        IconButton(onClick = onUp) { Icon(Icons.Rounded.KeyboardArrowUp, "Subir área") }
        IconButton(onClick = onDown) { Icon(Icons.Rounded.KeyboardArrowDown, "Descer área") }
        IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "Editar área") }
    }
}

@Composable
private fun ManageRow(
    item: Item,
    onClick: () -> Unit,
    onUp: (() -> Unit)?,
    onDown: (() -> Unit)?,
    visible: Boolean,
    onVisible: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemIcon(item.icon, DesempenhoTheme.colors.area(item.colorIndex), Modifier.alpha(if (visible) 1f else 0.5f), size = 36)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
            Text(
                listOf(item.type.label, ItemText.frequency(item)).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = DesempenhoTheme.colors.textSecondary,
            )
        }
        if (onUp != null) IconButton(onClick = onUp) { Icon(Icons.Rounded.KeyboardArrowUp, "Subir ${item.name}") }
        if (onDown != null) IconButton(onClick = onDown) { Icon(Icons.Rounded.KeyboardArrowDown, "Descer ${item.name}") }
        Switch(checked = visible, onCheckedChange = onVisible, modifier = Modifier.padding(end = 8.dp))
    }
}

@Composable
private fun AreaDialog(initial: Area, onSave: (Area) -> Unit, onDelete: (() -> Unit)?, onDismiss: () -> Unit) {
    var a by remember { mutableStateOf(initial) }
    var confirmDelete by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "Nova área" else "Editar área") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(a.name, { a = a.copy(name = it.take(40)) }, label = { Text("Nome") }, singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    AreaIcons.forEach { i ->
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (i == a.icon) DesempenhoTheme.colors.raised else MaterialTheme.colorScheme.surfaceContainer)
                                .clickable { a = a.copy(icon = i) },
                            contentAlignment = Alignment.Center,
                        ) {
                            val line = com.hiago.desempenho.ui.components.LineIcons.of(i)
                            if (line != null) {
                                androidx.compose.material3.Icon(
                                    line,
                                    contentDescription = null,
                                    tint = if (i == a.icon) MaterialTheme.colorScheme.onSurface else DesempenhoTheme.colors.textSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else Text(i, fontSize = 20.sp)
                        }
                    }
                }
                ColorPicker(a.colorIndex) { a = a.copy(colorIndex = it) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Esconder em Áreas", Modifier.weight(1f))
                    Switch(checked = a.hidden, onCheckedChange = { a = a.copy(hidden = it) })
                }
                if (onDelete != null) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Text("Excluir área (os itens ficam sem área)", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(a) }, enabled = a.name.isNotBlank()) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir \"${initial.name}\"?") },
            text = { Text("Os itens desta área continuam no app, sem área.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Excluir") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}
