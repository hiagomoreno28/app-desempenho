@file:OptIn(ExperimentalMaterial3Api::class)

package com.hiago.desempenho.ui.prod

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.data.Prod
import com.hiago.desempenho.data.Project
import com.hiago.desempenho.data.Stoic
import com.hiago.desempenho.data.Task
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.CheckCircle
import com.hiago.desempenho.ui.components.CheckState
import com.hiago.desempenho.ui.components.EmptyState
import com.hiago.desempenho.ui.components.SectionHeader
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.components.showUndo
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import kotlinx.coroutines.launch

private enum class TasksView(val label: String) { Hoje("Hoje"), Semana("Semana"), Todas("Todas"), Projetos("Projetos") }

private sealed interface ProdSheet {
    data class TaskEdit(val task: Task) : ProdSheet
    data class ProjectEdit(val project: Project) : ProdSheet
    data object Plan : ProdSheet
}

/** Tarefas e projetos: hoje (com atrasadas), semana planejada, todas e projetos. */
@Composable
fun TasksScreen(
    state: AppState,
    vm: MainViewModel,
    snackbar: SnackbarHostState,
    onFocus: (Task?) -> Unit,
    onBack: () -> Unit,
) {
    var view by rememberSaveable { mutableStateOf(TasksView.Hoje) }
    var sheet by remember { mutableStateOf<ProdSheet?>(null) }
    var showDone by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val today = state.today
    val newTask = { Task(title = "", createdDay = today, dueDay = if (view == TasksView.Hoje) today else null, weekStart = if (view == TasksView.Semana) Stoic.weekStart(today) else null) }
    val toggle = { t: Task ->
        vm.toggleTask(t)
        if (!t.done) scope.launch { snackbar.showUndo("✓ ${t.title}") { vm.restoreTask(t) } }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tarefas") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") } },
                actions = {
                    TextButton(onClick = { sheet = ProdSheet.Plan }) { Text("Planejar") }
                    IconButton(onClick = { onFocus(null) }) { Icon(Icons.Rounded.PlayArrow, contentDescription = "Pomodoro") }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                sheet = if (view == TasksView.Projetos) ProdSheet.ProjectEdit(Project(name = "")) else ProdSheet.TaskEdit(newTask())
            }) { Icon(Icons.Rounded.Add, contentDescription = if (view == TasksView.Projetos) "Novo projeto" else "Nova tarefa") }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item(key = "abas") {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    TasksView.entries.forEachIndexed { i, v ->
                        SegmentedButton(selected = view == v, onClick = { view = v }, shape = SegmentedButtonDefaults.itemShape(i, TasksView.entries.size)) {
                            Text(v.label, maxLines = 1)
                        }
                    }
                }
            }
            when (view) {
                TasksView.Hoje -> {
                    val due = Prod.dueToday(state.tasks, today)
                    val doneToday = state.tasks.filter { it.doneDay == today }
                    val plan = state.weekPlan(Stoic.weekStart(today))
                    if (plan != null && plan.priorities.isNotEmpty()) {
                        item(key = "prioridades") { PrioritiesCard(plan.priorities) }
                    }
                    if (due.isEmpty() && doneToday.isEmpty()) {
                        item(key = "vazio") { EmptyState("✅", "Nada para hoje", "Tarefas com prazo até hoje aparecem aqui, as atrasadas primeiro.") }
                    }
                    taskItems(due, state, today, onToggle = toggle, onOpen = { sheet = ProdSheet.TaskEdit(it) }, onFocus = onFocus)
                    if (doneToday.isNotEmpty()) {
                        item(key = "feitas") { SectionHeader("Feitas hoje · ${doneToday.size}") }
                        taskItems(doneToday, state, today, onToggle = toggle, onOpen = { sheet = ProdSheet.TaskEdit(it) }, onFocus = onFocus)
                    }
                }
                TasksView.Semana -> {
                    val week = Stoic.weekStart(today)
                    val plan = state.weekPlan(week)
                    item(key = "plano") {
                        if (plan != null && plan.priorities.isNotEmpty()) PrioritiesCard(plan.priorities, onEdit = { sheet = ProdSheet.Plan })
                        else AppCard(Modifier.clickable { sheet = ProdSheet.Plan }) {
                            Text("Semana sem plano", style = MaterialTheme.typography.titleSmall)
                            Text("Escolha até 3 prioridades e as tarefas da semana. No domingo, isso fica junto da revisão.", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
                        }
                    }
                    val planned = state.tasks.filter { it.weekStart == week }.sortedWith(compareBy<Task> { it.done }.then(Prod.order))
                    if (planned.isEmpty()) item(key = "vazio") { Text("Nenhuma tarefa planejada para esta semana.", style = MaterialTheme.typography.bodyMedium, color = DesempenhoTheme.colors.textSecondary) }
                    taskItems(planned, state, today, onToggle = toggle, onOpen = { sheet = ProdSheet.TaskEdit(it) }, onFocus = onFocus)
                    val days = (0..6).map { week + it }
                    val dated = state.tasks.filter { !it.done && it.dueDay != null && it.dueDay in days && it.weekStart != week }.sortedWith(Prod.order)
                    if (dated.isNotEmpty()) {
                        item(key = "prazos") { SectionHeader("Com prazo nesta semana") }
                        taskItems(dated, state, today, onToggle = toggle, onOpen = { sheet = ProdSheet.TaskEdit(it) }, onFocus = onFocus)
                    }
                }
                TasksView.Todas -> {
                    val open = state.tasks.filter { !it.done }.sortedWith(Prod.order)
                    if (open.isEmpty()) item(key = "vazio") { EmptyState("📝", "Nenhuma tarefa aberta", "Toque no + para anotar a primeira.") }
                    taskItems(open, state, today, onToggle = toggle, onOpen = { sheet = ProdSheet.TaskEdit(it) }, onFocus = onFocus)
                    val done = state.tasks.filter { it.done }.sortedByDescending { it.doneDay }
                    if (done.isNotEmpty()) {
                        item(key = "feitas") {
                            SectionHeader("Feitas · ${done.size}") { TextButton(onClick = { showDone = !showDone }) { Text(if (showDone) "Esconder" else "Mostrar") } }
                        }
                        if (showDone) taskItems(done.take(50), state, today, onToggle = toggle, onOpen = { sheet = ProdSheet.TaskEdit(it) }, onFocus = onFocus)
                    }
                }
                TasksView.Projetos -> {
                    if (state.projects.isEmpty()) item(key = "vazio") { EmptyState("📁", "Nenhum projeto", "Projetos juntam tarefas com um objetivo e um prazo.") }
                    state.projects.forEach { p ->
                        item(key = "p${p.id}") {
                            ProjectCard(p, state, today, onEdit = { sheet = ProdSheet.ProjectEdit(p) }, onToggle = toggle, onOpenTask = { sheet = ProdSheet.TaskEdit(it) },
                                onAddTask = { sheet = ProdSheet.TaskEdit(Task(title = "", createdDay = today, projectId = p.id, areaId = p.areaId)) })
                        }
                    }
                }
            }
        }
    }
    when (val s = sheet) {
        is ProdSheet.TaskEdit -> TaskSheet(
            s.task, today, state.areas, state.projects, onSave = vm::saveTask,
            onDelete = if (s.task.id == 0L) null else vm::deleteTask, onDismiss = { sheet = null },
        )
        is ProdSheet.ProjectEdit -> ProjectSheet(
            s.project, today, state.areas, onSave = vm::saveProject,
            onDelete = if (s.project.id == 0L) null else vm::deleteProject, onDismiss = { sheet = null },
        )
        ProdSheet.Plan -> {
            val week = Prod.planWeek(today)
            PlanSheet(
                weekStart = week, today = today, initial = state.weekPlan(week),
                rule = state.weekly.firstOrNull { it.weekStart == week - 7 }?.rule,
                tasks = state.tasks, onSave = vm::saveWeekPlan, onDismiss = { sheet = null },
            )
        }
        null -> {}
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.taskItems(
    list: List<Task>,
    state: AppState,
    today: Long,
    onToggle: (Task) -> Unit,
    onOpen: (Task) -> Unit,
    onFocus: (Task) -> Unit,
) {
    list.forEach { t -> item(key = "t${t.id}") { TaskRow(t, state, today, onToggle, onOpen, onFocus) } }
}

@Composable
internal fun TaskRow(t: Task, state: AppState, today: Long, onToggle: (Task) -> Unit, onOpen: (Task) -> Unit, onFocus: ((Task) -> Unit)?) {
    val colors = DesempenhoTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onOpen(t) }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CheckCircle(
            state = if (t.done) CheckState.Done else CheckState.Empty,
            color = state.area(t.areaId)?.let { colors.area(it.colorIndex) } ?: MaterialTheme.colorScheme.primary,
            onClick = { onToggle(t) },
            label = t.title,
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                (if (t.important) "★ " else "") + t.title,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (t.done) TextDecoration.LineThrough else null,
                color = if (t.done) colors.textSecondary else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val sub = listOfNotNull(
                t.dueDay?.takeIf { !t.done }?.let { Prod.dueLabel(it, today) },
                state.project(t.projectId)?.name,
                state.area(t.areaId)?.let { "${it.icon} ${it.name}" },
            ).joinToString(" · ")
            if (sub.isNotEmpty()) {
                Text(
                    sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (!t.done && (t.dueDay ?: Long.MAX_VALUE) < today) colors.worse else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onFocus != null && !t.done) {
            IconButton(onClick = { onFocus(t) }) { Text("🍅", fontSize = 18.sp) }
        }
    }
}

@Composable
private fun PrioritiesCard(priorities: List<String>, onEdit: (() -> Unit)? = null) {
    AppCard(if (onEdit != null) Modifier.clickable(onClick = onEdit) else Modifier) {
        Text("Prioridades da semana", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(4.dp))
        priorities.forEachIndexed { i, p -> Text("${i + 1}. $p", style = MaterialTheme.typography.bodyLarge) }
    }
}

@Composable
private fun ProjectCard(
    p: Project,
    state: AppState,
    today: Long,
    onEdit: () -> Unit,
    onToggle: (Task) -> Unit,
    onOpenTask: (Task) -> Unit,
    onAddTask: () -> Unit,
) {
    val colors = DesempenhoTheme.colors
    val (done, total) = Prod.progress(state.tasks, p.id)
    var expanded by rememberSaveable(p.id) { mutableStateOf(!p.done) }
    AppCard(Modifier.padding(vertical = 4.dp)) {
        Row(Modifier.clickable { expanded = !expanded }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text((if (p.done) "✓ " else "") + p.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    listOfNotNull(
                        "$done de $total tarefas",
                        p.dueDay?.takeIf { !p.done }?.let { "prazo ${shortDate(it)} (${Prod.dueLabel(it, today).lowercase()})" },
                        state.area(p.areaId)?.let { "${it.icon} ${it.name}" },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (!p.done && (p.dueDay ?: Long.MAX_VALUE) < today) colors.worse else colors.textSecondary,
                )
            }
            TextButton(onClick = onEdit) { Text("Editar") }
        }
        if (total > 0) {
            LinearProgressIndicator(progress = { done.toFloat() / total }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
        }
        if (expanded) {
            state.tasks.filter { it.projectId == p.id }.sortedWith(compareBy<Task> { it.done }.then(Prod.order)).forEach { t ->
                TaskRow(t, state, today, onToggle, onOpenTask, null)
            }
            TextButton(onClick = onAddTask) { Text("+ Tarefa") }
        }
    }
}

/** Em Progresso, junto da revisão de domingo: o plano da próxima semana (ou da atual). */
@Composable
fun WeekPlanCard(state: AppState, vm: MainViewModel) {
    val colors = DesempenhoTheme.colors
    val today = state.today
    val week = Prod.planWeek(today)
    val plan = state.weekPlan(week)
    var open by remember { mutableStateOf(false) }
    val planned = state.tasks.count { it.weekStart == week && !it.done }
    AppCard(Modifier.clickable { open = true }) {
        Text(
            if (week > Stoic.weekStart(today)) "Planejar a próxima semana" else "Plano da semana",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        if (plan == null || plan.priorities.isEmpty()) {
            Text("Depois da revisão: até 3 prioridades e as tarefas que entram na semana.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        } else {
            plan.priorities.forEachIndexed { i, p -> Text("${i + 1}. $p", style = MaterialTheme.typography.bodyLarge) }
        }
        if (planned > 0) Text("$planned tarefas planejadas", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        TextButton(onClick = { open = true }) { Text(if (plan == null) "Planejar" else "Editar plano") }
    }
    if (open) {
        PlanSheet(
            weekStart = week, today = today, initial = plan,
            rule = state.weekly.firstOrNull { it.weekStart == week - 7 }?.rule,
            tasks = state.tasks, onSave = vm::saveWeekPlan, onDismiss = { open = false },
        )
    }
}
