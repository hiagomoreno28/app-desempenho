package com.hiago.desempenho.data

/**
 * Ponto de partida "Usar minhas áreas do painel": as 5 áreas e os itens do painel web,
 * com os ajustes do plano (Criação de conteúdo no lugar de YouTube, Academia como Sim/não,
 * sono, peso e humor começam ocultos). Tudo editável depois. As finanças ficam na aba Dinheiro.
 */
object Defaults {
    fun content(today: Long): Backup.Content {
        val areas = listOf(
            Area(1, "Saúde", "💪", 0, 0),
            Area(2, "Trabalho e finanças", "💼", 1, 1),
            Area(3, "Estudos", "🎓", 2, 2),
            Area(4, "Criação de conteúdo", "🎬", 3, 3),
            Area(5, "Relações", "❤️", 4, 4),
        )
        var id = 0L
        fun item(area: Long, color: Int, name: String, icon: String, base: Item.() -> Item): Item {
            id++
            return Item(id = id, areaId = area, name = name, icon = icon, colorIndex = color, createdDay = today, position = id.toInt() - 1).base()
        }
        fun Item.counter(unit: String, step: Double, shortcuts: String, goal: Double?, weekly: Boolean = true, avg: Boolean = false) =
            copy(type = ItemType.Counter, unit = unit, step = step, shortcuts = shortcuts, goal = goal,
                goalWeekly = weekly && !avg, aggregation = if (avg) Aggregation.Average else Aggregation.Sum)
        fun Item.rating(goal: Double = 4.0) = copy(type = ItemType.Rating, goal = goal, aggregation = Aggregation.Average)

        val items = listOf(
            item(1, 0, "Academia", "🏋️") {
                copy(frequency = Frequency.TimesPerWeek, timesPerWeek = 4, dayPeriod = DayPeriod.Night, essential = true)
            },
            item(1, 0, "Treino", "🏃") { counter("min", 5.0, "30,45,60,90", 240.0).copy(dayPeriod = DayPeriod.Night) },
            item(1, 0, "Evitei maus hábitos", "🚭") { copy(dayPeriod = DayPeriod.Night, essential = true) },
            item(1, 0, "Alimentação", "🥗") { rating().copy(dayPeriod = DayPeriod.Night) },
            item(1, 0, "Sono", "😴") {
                counter("h", 0.5, "6,7,8", 7.5, avg = true).copy(dayPeriod = DayPeriod.Morning, archived = true)
            },
            item(1, 0, "Qualidade do sono", "🛏️") { rating().copy(dayPeriod = DayPeriod.Morning, archived = true) },
            item(1, 0, "Energia e humor", "⚡") { rating().copy(dayPeriod = DayPeriod.Night, archived = true) },
            item(1, 0, "Peso", "⚖️") {
                copy(type = ItemType.Number, unit = "kg", aggregation = Aggregation.Last, betterWhen = BetterWhen.Neutral,
                    bottleneck = false, dayPeriod = DayPeriod.Morning, archived = true)
            },
            item(2, 1, "Horas de trabalho", "💼") {
                counter("h", 0.5, "4,6,8,10", 40.0).copy(betterWhen = BetterWhen.Neutral, dayPeriod = DayPeriod.Afternoon)
            },
            item(2, 1, "Produtividade", "🎯") { rating().copy(dayPeriod = DayPeriod.Afternoon, bottleneck = false) },
            item(3, 2, "Estudo para trabalho", "📚") { counter("h", 0.5, "0.5,1,2", 5.0).copy(dayPeriod = DayPeriod.Night) },
            item(3, 2, "Estudo por hobby", "🧠") { counter("h", 0.5, "0.5,1,2", 3.0) },
            item(3, 2, "Leitura", "📖") { counter("págs", 5.0, "10,20,30,50", 100.0).copy(dayPeriod = DayPeriod.Night) },
            item(3, 2, "Livros concluídos", "🎓") { counter("", 1.0, "", null) },
            item(4, 3, "Produção de conteúdo", "🎬") { counter("h", 0.5, "1,2,3", 6.0) },
            item(4, 3, "Posts publicados", "📱") { counter("", 1.0, "", 1.0) },
            item(5, 4, "Família", "🏠") { counter("h", 0.5, "1,2,4", 6.0) },
            item(5, 4, "Namoro", "❤️") { counter("h", 0.5, "1,2,4", 10.0) },
            item(5, 4, "Amigos", "🗣️") { counter("h", 0.5, "1,2,4", 3.0) },
        )
        return Backup.Content(areas, items, emptyList(), emptyList())
    }
}
