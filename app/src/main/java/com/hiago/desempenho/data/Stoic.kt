package com.hiago.desempenho.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.IsoFields

/** Citações, virtude da semana e contas das funções estoicas. Tudo puro, para testar. */
object Stoic {
    enum class Virtue(val label: String, val text: String) {
        Sabedoria("Sabedoria", "Ver as coisas como são e separar o que depende de você."),
        Coragem("Coragem", "Fazer o difícil e aguentar o desconforto sem reclamar."),
        Justica("Justiça", "Tratar bem os outros e cumprir o seu papel com eles."),
        Temperanca("Temperança", "Medida em tudo: comida, celular, gastos, impulsos."),
    }

    data class Quote(val id: Int, val text: String, val author: String, val source: String, val virtue: Virtue)

    private val S = Virtue.Sabedoria
    private val C = Virtue.Coragem
    private val J = Virtue.Justica
    private val T = Virtue.Temperanca
    private const val MA = "Marco Aurélio"
    private const val SE = "Sêneca"
    private const val EP = "Epicteto"

    /** Ids fixos: as favoritas guardam o id. Só acrescentar no fim, nunca renumerar. */
    val quotes: List<Quote> = listOf(
        Quote(1, "Se algo externo te aflige, não é a coisa que te perturba, mas o teu juízo sobre ela; e está em ti apagar esse juízo agora.", MA, "Meditações VIII, 47", S),
        Quote(2, "A alma se tinge da cor dos seus pensamentos.", MA, "Meditações V, 16", S),
        Quote(3, "Elimine a opinião e some o \"fui prejudicado\"; elimine o \"fui prejudicado\" e some o dano.", MA, "Meditações IV, 7", S),
        Quote(4, "Cave dentro de si. Dentro está a fonte do bem, que sempre jorra se você sempre cavar.", MA, "Meditações VII, 59", S),
        Quote(5, "Algumas coisas dependem de nós, outras não.", EP, "Manual, 1", S),
        Quote(6, "Não são as coisas que perturbam os homens, mas as opiniões sobre as coisas.", EP, "Manual, 5", S),
        Quote(7, "É impossível alguém aprender o que pensa que já sabe.", EP, "Discursos II, 17", S),
        Quote(8, "Se um homem não sabe a que porto se dirige, nenhum vento é favorável.", SE, "Cartas a Lucílio 71", S),
        Quote(9, "Que mal evitei hoje? Que vício combati? Em que me tornei melhor?", SE, "Sobre a ira III, 36", S),
        Quote(10, "Você precisa mudar de alma, não de lugar.", SE, "Cartas a Lucílio 28", S),
        Quote(11, "Não é porque as coisas são difíceis que não ousamos; é porque não ousamos que elas são difíceis.", SE, "Cartas a Lucílio 104", C),
        Quote(12, "Sofremos mais na imaginação do que na realidade.", SE, "Cartas a Lucílio 13", C),
        Quote(13, "O fogo prova o ouro; a adversidade, os homens fortes.", SE, "Sobre a providência 5", C),
        Quote(14, "O impedimento à ação faz avançar a ação. O que está no caminho torna-se o caminho.", MA, "Meditações V, 20", C),
        Quote(15, "Seja como o promontório contra o qual as ondas quebram sem parar: ele fica firme, e a água se acalma ao redor.", MA, "Meditações IV, 49", C),
        Quote(16, "De manhã, quando custar a levantar, tenha à mão este pensamento: levanto-me para o trabalho de um ser humano.", MA, "Meditações V, 1", C),
        Quote(17, "Não perca mais tempo discutindo como deve ser um homem bom. Seja um.", MA, "Meditações X, 16", C),
        Quote(18, "Primeiro diga a si mesmo o que você quer ser; depois faça o que tem de fazer.", EP, "Discursos III, 23", C),
        Quote(19, "Se você fizer algo bom com esforço, o esforço passa e o bem fica.", "Musônio Rufo", "Fragmento 51", C),
        Quote(20, "Não viva como se fosse viver dez mil anos. A morte paira sobre você. Enquanto vive, enquanto pode, seja bom.", MA, "Meditações IV, 17", C),
        Quote(21, "Ao amanhecer, diga a si mesmo: hoje vou encontrar o intrometido, o ingrato, o arrogante. Nenhum deles pode me prejudicar.", MA, "Meditações II, 1", J),
        Quote(22, "A melhor vingança é não se tornar igual a quem te fez mal.", MA, "Meditações VI, 6", J),
        Quote(23, "Todos nos amamos mais do que aos outros, mas damos mais valor à opinião deles do que à nossa.", MA, "Meditações XII, 4", J),
        Quote(24, "O que não é bom para a colmeia não é bom para a abelha.", MA, "Meditações VI, 54", J),
        Quote(25, "Quando alguém te provocar, saiba que foi a tua opinião que te provocou.", EP, "Manual, 20", J),
        Quote(26, "Os homens aprendem enquanto ensinam.", SE, "Cartas a Lucílio 7", J),
        Quote(27, "Onde houver um ser humano, há uma oportunidade para a bondade.", SE, "Sobre a vida feliz 24", J),
        Quote(28, "Não é pobre quem tem pouco, mas quem deseja mais.", SE, "Cartas a Lucílio 2", T),
        Quote(29, "Quem está em toda parte não está em lugar nenhum.", SE, "Cartas a Lucílio 2", T),
        Quote(30, "Se viver de acordo com a natureza, nunca será pobre; se de acordo com a opinião, nunca será rico.", SE, "Cartas a Lucílio 16", T),
        Quote(31, "Reserve alguns dias em que se contente com pouca comida e roupa simples, e pergunte-se: era isto que eu temia?", SE, "Cartas a Lucílio 18", T),
        Quote(32, "Tudo é alheio; só o tempo é nosso.", SE, "Cartas a Lucílio 1", T),
        Quote(33, "Não é que tenhamos pouco tempo, mas desperdiçamos muito.", SE, "Sobre a brevidade da vida 1", T),
        Quote(34, "Não queira que as coisas aconteçam como você quer; queira que aconteçam como acontecem, e você viverá bem.", EP, "Manual, 8", T),
        Quote(35, "Todo hábito e capacidade se mantém e cresce com as ações que lhe correspondem.", EP, "Discursos II, 18", T),
        Quote(36, "Nada grande nasce de repente, nem mesmo a uva ou o figo.", EP, "Discursos I, 15", T),
        Quote(37, "Que o silêncio seja a regra, ou diga-se só o necessário, em poucas palavras.", EP, "Manual, 33", T),
        Quote(38, "Faça cada ato da sua vida como se fosse o último.", MA, "Meditações II, 5", T),
        Quote(39, "Em nenhum lugar o homem se retira com mais tranquilidade do que dentro da própria alma.", MA, "Meditações IV, 3", S),
        Quote(40, "Perde-se a vida adiando-a.", SE, "Cartas a Lucílio 1", C),
    )

    /** Área dos desafios de desconforto voluntário. */
    const val DISCIPLINE_AREA = "Disciplina"

    data class Challenge(val name: String, val icon: String, val text: String, val frequency: Frequency, val timesPerWeek: Int = 0, val period: DayPeriod = DayPeriod.Anytime)

    /** Desafios de desconforto voluntário que viram hábitos (Sim/não) na área Disciplina. */
    val challenges: List<Challenge> = listOf(
        Challenge("Banho frio", "🧊", "Todo dia, de manhã", Frequency.Daily, period = DayPeriod.Morning),
        Challenge("Manhã sem redes", "📵", "Nada de redes até o meio-dia", Frequency.Daily, period = DayPeriod.Morning),
        Challenge("Jejum de 16 h", "⏳", "1 vez por semana", Frequency.TimesPerWeek, timesPerWeek = 1),
        Challenge("Dia sem gastar", "🪙", "1 vez por semana, nada fora do essencial", Frequency.TimesPerWeek, timesPerWeek = 1),
        Challenge("Dia sem açúcar", "🚫", "2 vezes por semana", Frequency.TimesPerWeek, timesPerWeek = 2),
        Challenge("Caminhar sem fone", "🚶", "3 vezes por semana, só com os próprios pensamentos", Frequency.TimesPerWeek, timesPerWeek = 3),
    )

    /** Itens Sim/não dos desafios escolhidos, já na área [areaId]. */
    fun challengeItems(names: Collection<String>, areaId: Long, today: Long, startPosition: Int): List<Item> =
        challenges.filter { it.name in names }.mapIndexed { i, c ->
            Item(
                areaId = areaId, name = c.name, icon = c.icon, colorIndex = 6, type = ItemType.YesNo,
                frequency = c.frequency, timesPerWeek = c.timesPerWeek, dayPeriod = c.period,
                createdDay = today, position = startPosition + i,
            )
        }

    fun quote(id: Int): Quote? = quotes.firstOrNull { it.id == id }

    /** Virtude da semana: gira entre as quatro pela semana ISO do ano. */
    fun virtueOf(day: Long): Virtue {
        val week = LocalDate.ofEpochDay(day).get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
        return Virtue.entries[(week - 1) % Virtue.entries.size]
    }

    /** Citação do dia: uma da virtude da semana, a mesma o dia todo. */
    fun quoteOf(day: Long): Quote {
        val pool = quotes.filter { it.virtue == virtueOf(day) }
        return pool[Math.floorMod(day, pool.size.toLong()).toInt()]
    }

    /** Grade do memento mori: anos completos, semana do ano de vida atual (0–51) e semanas vividas. */
    data class Life(val years: Int, val weekOfYear: Int, val weeksLived: Long, val weeksTotal: Long) {
        val weeksLeft: Long get() = maxOf(0L, weeksTotal - weeksLived)
    }

    fun life(birth: Long, today: Long, lifespan: Int = 80): Life? {
        if (birth >= today) return null
        val b = LocalDate.ofEpochDay(birth)
        val t = LocalDate.ofEpochDay(today)
        val years = java.time.Period.between(b, t).years
        val lastBirthday = b.plusYears(years.toLong()).toEpochDay()
        val week = ((today - lastBirthday) / 7).toInt().coerceIn(0, 51)
        return Life(years, week, (today - birth) / 7, lifespan * 52L)
    }

    /** Segunda-feira da semana do dia. */
    fun weekStart(day: Long): Long = LocalDate.ofEpochDay(day).with(DayOfWeek.MONDAY).toEpochDay()
}
