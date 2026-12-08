package com.hiago.desempenho.data

/**
 * Primeiro uso "com sugestões": a pessoa escolhe as áreas e liga ou desliga os hábitos sugeridos de
 * cada uma. Daqui saem as áreas e os itens iniciais. Sem Android, para testar.
 */
object Starter {
    /** Um hábito sugerido: [label] é a meta como aparece na tela ("4x por semana"). */
    class Suggestion(val key: String, val name: String, val icon: String, val label: String, val on: Boolean, val build: Item.() -> Item)

    class Pack(val key: String, val name: String, val icon: String, val color: Int, val on: Boolean, val suggestions: List<Suggestion>)

    private fun Item.counter(unit: String, step: Double, shortcuts: String, goal: Double, weekly: Boolean = false, avg: Boolean = false) =
        copy(type = ItemType.Counter, unit = unit, step = step, shortcuts = shortcuts, goal = goal, goalWeekly = weekly,
            aggregation = if (avg) Aggregation.Average else Aggregation.Sum)

    val packs: List<Pack> = listOf(
        Pack("saude", "Saúde", "💪", 0, true, listOf(
            Suggestion("academia", "Academia", "🏋️", "4x por semana", true) {
                copy(frequency = Frequency.TimesPerWeek, timesPerWeek = 4, dayPeriod = DayPeriod.Night, essential = true)
            },
            Suggestion("sono", "Sono", "😴", "7 h 30 por noite", true) {
                counter("h", 0.5, "6,7,8", 7.5, avg = true).copy(dayPeriod = DayPeriod.Morning)
            },
            Suggestion("alimentacao", "Alimentação", "🥗", "nota de 1 a 5", false) {
                copy(type = ItemType.Rating, goal = 4.0, aggregation = Aggregation.Average, dayPeriod = DayPeriod.Night)
            },
        )),
        Pack("trabalho", "Trabalho", "💼", 1, true, listOf(
            Suggestion("trabalho_h", "Horas de trabalho focado", "🎯", "4 h por dia", true) {
                counter("h", 0.5, "1,2,4,6", 4.0).copy(dayPeriod = DayPeriod.Afternoon)
            },
            Suggestion("produtividade", "Produtividade", "📈", "nota de 1 a 5", false) {
                copy(type = ItemType.Rating, goal = 4.0, aggregation = Aggregation.Average, dayPeriod = DayPeriod.Afternoon, bottleneck = false)
            },
        )),
        Pack("estudos", "Estudos", "🎓", 2, true, listOf(
            Suggestion("estudo", "Estudo", "📚", "5 h por semana", true) {
                counter("h", 0.5, "0.5,1,2", 5.0, weekly = true).copy(dayPeriod = DayPeriod.Night)
            },
            Suggestion("leitura", "Leitura", "📖", "20 págs por dia", true) {
                counter("págs", 5.0, "10,20,30,50", 20.0).copy(dayPeriod = DayPeriod.Night)
            },
        )),
        Pack("dinheiro", "Dinheiro", "💰", 6, true, listOf(
            Suggestion("gastos", "Anotei os gastos do dia", "🧾", "todo dia", true) { copy(dayPeriod = DayPeriod.Night) },
            Suggestion("impulso", "Sem compra por impulso", "🛑", "todo dia", false) { copy(dayPeriod = DayPeriod.Night) },
        )),
        Pack("relacoes", "Relações", "❤️", 4, false, listOf(
            Suggestion("familia", "Tempo com a família", "🏠", "6 h por semana", true) { counter("h", 0.5, "1,2,4", 6.0, weekly = true) },
            Suggestion("amigos", "Falar com um amigo", "🗣️", "3x por semana", true) {
                copy(frequency = Frequency.TimesPerWeek, timesPerWeek = 3)
            },
        )),
        Pack("conteudo", "Conteúdo", "🎬", 3, false, listOf(
            Suggestion("producao", "Produção de conteúdo", "🎬", "6 h por semana", true) { counter("h", 0.5, "1,2,3", 6.0, weekly = true) },
            Suggestion("posts", "Posts publicados", "📱", "1 por dia", false) { counter("", 1.0, "", 1.0) },
        )),
        Pack("espiritualidade", "Espiritualidade", "🕊️", 7, false, listOf(
            Suggestion("meditacao", "Meditação", "🧘", "10 min por dia", true) {
                counter("min", 5.0, "5,10,20", 10.0).copy(dayPeriod = DayPeriod.Morning)
            },
            Suggestion("gratidao", "Gratidão", "🙏", "todo dia", false) { copy(dayPeriod = DayPeriod.Night) },
        )),
        Pack("disciplina", Stoic.DISCIPLINE_AREA, "🛡️", 5, true, listOf(
            Suggestion("banho_frio", "Banho frio", "🚿", "todo dia", true) { copy(dayPeriod = DayPeriod.Morning) },
            Suggestion("sem_redes", "Sem redes antes das 10h", "📵", "todo dia", false) { copy(dayPeriod = DayPeriod.Morning, essential = true) },
        )),
    )

    /** Áreas ligadas por padrão e, em cada uma, os hábitos ligados por padrão. */
    fun defaults(): Map<String, Set<String>> =
        packs.filter { it.on }.associate { p -> p.key to p.suggestions.filter { it.on }.map { it.key }.toSet() }

    /** Áreas e itens a partir da escolha (pacote → hábitos). Área sem hábito escolhido entra vazia. */
    fun content(choice: Map<String, Set<String>>, today: Long): Backup.Content {
        val areas = mutableListOf<Area>()
        val items = mutableListOf<Item>()
        packs.filter { it.key in choice }.forEachIndexed { pos, p ->
            val areaId = pos + 1L
            areas += Area(id = areaId, name = p.name, icon = p.icon, colorIndex = p.color, position = pos)
            p.suggestions.filter { it.key in choice.getValue(p.key) }.forEach { s ->
                val id = items.size + 1L
                items += Item(id = id, areaId = areaId, name = s.name, icon = s.icon, colorIndex = p.color, createdDay = today, position = id.toInt() - 1).(s.build)()
            }
        }
        return Backup.Content(areas, items, emptyList(), emptyList())
    }

    fun count(choice: Map<String, Set<String>>): Int = choice.values.sumOf { it.size }
}

/** O que o primeiro uso decidiu: áreas e hábitos (pacote → hábitos), horários do dia e lembretes ligados. */
data class StartPlan(
    val choice: Map<String, Set<String>>,
    val wake: Int,
    val sleep: Int,
    val morning: Boolean,
    val evening: Boolean,
    val pending: Boolean,
    val water: Boolean,
)
