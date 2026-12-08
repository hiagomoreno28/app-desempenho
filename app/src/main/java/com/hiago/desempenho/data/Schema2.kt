package com.hiago.desempenho.data

/**
 * SQL da versão 2 do banco, igual ao que o Room gera (app/schemas/.../2.json).
 * Usado pela migração 1 → 2; o teste `Schema2Test` confere contra o esquema gerado.
 */
object Schema2 {
    val statements: List<String> = listOf(
        "CREATE TABLE IF NOT EXISTS `areas` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
            "`icon` TEXT NOT NULL, `colorIndex` INTEGER NOT NULL, `position` INTEGER NOT NULL, `hidden` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `areaId` INTEGER, " +
            "`name` TEXT NOT NULL, `icon` TEXT NOT NULL, `colorIndex` INTEGER NOT NULL, `type` TEXT NOT NULL, " +
            "`unit` TEXT NOT NULL, `step` REAL NOT NULL, `shortcuts` TEXT NOT NULL, `frequency` TEXT NOT NULL, " +
            "`weekdays` INTEGER NOT NULL, `timesPerWeek` INTEGER NOT NULL, `goal` REAL, `goalWeekly` INTEGER NOT NULL, " +
            "`dayPeriod` TEXT NOT NULL, `aggregation` TEXT NOT NULL, `betterWhen` TEXT NOT NULL, " +
            "`bottleneck` INTEGER NOT NULL, `essential` INTEGER NOT NULL, `createdDay` INTEGER NOT NULL, " +
            "`position` INTEGER NOT NULL, `archived` INTEGER NOT NULL)",
        "CREATE INDEX IF NOT EXISTS `index_items_areaId` ON `items` (`areaId`)",
        "CREATE TABLE IF NOT EXISTS `entries` (`itemId` INTEGER NOT NULL, `day` INTEGER NOT NULL, `value` REAL, " +
            "`skipped` INTEGER NOT NULL, `note` TEXT, PRIMARY KEY(`itemId`, `day`), " +
            "FOREIGN KEY(`itemId`) REFERENCES `items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE INDEX IF NOT EXISTS `index_entries_day` ON `entries` (`day`)",
        "CREATE TABLE IF NOT EXISTS `day_notes` (`day` INTEGER NOT NULL, `energy` TEXT NOT NULL, " +
            "`drain` TEXT NOT NULL, `tomorrow` TEXT NOT NULL, PRIMARY KEY(`day`))",
    )
}

/**
 * SQL da versão 3: igual à 2, com a coluna `free` (texto livre) em day_notes.
 * O teste `SchemaTest` confere contra app/schemas/.../3.json, gerado pelo Room no CI.
 */
object Schema3 {
    const val DAY_NOTES = "CREATE TABLE IF NOT EXISTS `day_notes` (`day` INTEGER NOT NULL, `energy` TEXT NOT NULL, " +
        "`drain` TEXT NOT NULL, `tomorrow` TEXT NOT NULL, `free` TEXT NOT NULL DEFAULT '', PRIMARY KEY(`day`))"

    val statements: List<String> = Schema2.statements.map { if (it.contains("`day_notes`")) DAY_NOTES else it }

    const val MIGRATE_2_3 = "ALTER TABLE `day_notes` ADD COLUMN `free` TEXT NOT NULL DEFAULT ''"
}

/**
 * SQL da versão 4: a 3 mais as tabelas do Dinheiro. A migração 3 → 4 só cria as tabelas novas.
 * O teste `SchemaTest` confere contra app/schemas/.../4.json.
 */
object Schema4 {
    val money: List<String> = listOf(
        "CREATE TABLE IF NOT EXISTS `money_categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            "`name` TEXT NOT NULL, `icon` TEXT NOT NULL, `colorIndex` INTEGER NOT NULL, `budget` REAL, " +
            "`position` INTEGER NOT NULL, `archived` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `money_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            "`day` INTEGER NOT NULL, `kind` TEXT NOT NULL, `amount` REAL NOT NULL, `categoryId` INTEGER, " +
            "`description` TEXT NOT NULL, `payment` TEXT NOT NULL, `installmentGroup` INTEGER, " +
            "`installment` INTEGER NOT NULL, `installments` INTEGER NOT NULL, `recurringId` INTEGER, " +
            "`confirmed` INTEGER NOT NULL)",
        "CREATE INDEX IF NOT EXISTS `index_money_entries_day` ON `money_entries` (`day`)",
        "CREATE TABLE IF NOT EXISTS `money_recurring` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            "`name` TEXT NOT NULL, `kind` TEXT NOT NULL, `amount` REAL NOT NULL, `categoryId` INTEGER, " +
            "`dayOfMonth` INTEGER NOT NULL, `active` INTEGER NOT NULL, `lastMonth` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `money_wealth` (`day` INTEGER NOT NULL, `value` REAL NOT NULL, PRIMARY KEY(`day`))",
    )

    val statements: List<String> = Schema3.statements + money
}

/**
 * SQL da versão 5: caixinhas de investimento. A migração 4 → 5 cria money_accounts e
 * money_balances e acrescenta `accountId` em money_entries e money_recurring.
 * O teste `SchemaTest` confere contra app/schemas/.../5.json.
 */
object Schema5 {
    val accounts: List<String> = listOf(
        "CREATE TABLE IF NOT EXISTS `money_accounts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            "`name` TEXT NOT NULL, `icon` TEXT NOT NULL, `targetMonths` INTEGER, `position` INTEGER NOT NULL, " +
            "`archived` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `money_balances` (`accountId` INTEGER NOT NULL, `day` INTEGER NOT NULL, " +
            "`value` REAL NOT NULL, PRIMARY KEY(`accountId`, `day`))",
    )

    val alter: List<String> = listOf(
        "ALTER TABLE `money_entries` ADD COLUMN `accountId` INTEGER",
        "ALTER TABLE `money_recurring` ADD COLUMN `accountId` INTEGER",
    )

    val statements: List<String> = Schema4.statements.map {
        when {
            it.contains("TABLE IF NOT EXISTS `money_entries`") -> it.removeSuffix(")") + ", `accountId` INTEGER)"
            it.contains("TABLE IF NOT EXISTS `money_recurring`") -> it.removeSuffix(")") + ", `accountId` INTEGER)"
            else -> it
        }
    } + accounts
}

/**
 * SQL da versão 6: tabelas estoicas (revisões, frases favoritas, dicotomia do controle e
 * revisão de domingo). A migração 5 → 6 só cria as tabelas. `SchemaTest` confere contra 6.json.
 */
object Schema6 {
    val stoic: List<String> = listOf(
        "CREATE TABLE IF NOT EXISTS `stoic_reviews` (`day` INTEGER NOT NULL, `kind` TEXT NOT NULL, " +
            "`intention` TEXT NOT NULL, `obstacle` TEXT NOT NULL, `response` TEXT NOT NULL, `good` TEXT NOT NULL, " +
            "`bad` TEXT NOT NULL, `missed` TEXT NOT NULL, `outcome` TEXT, `savedAt` INTEGER NOT NULL, " +
            "PRIMARY KEY(`day`, `kind`))",
        "CREATE TABLE IF NOT EXISTS `stoic_favorites` (`quoteId` INTEGER NOT NULL, `savedDay` INTEGER NOT NULL, " +
            "PRIMARY KEY(`quoteId`))",
        "CREATE TABLE IF NOT EXISTS `stoic_control` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            "`day` INTEGER NOT NULL, `text` TEXT NOT NULL, `mine` TEXT NOT NULL, `notMine` TEXT NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `stoic_weekly` (`weekStart` INTEGER NOT NULL, `win` TEXT NOT NULL, " +
            "`fail` TEXT NOT NULL, `rule` TEXT NOT NULL, `score` INTEGER, PRIMARY KEY(`weekStart`))",
    )

    val statements: List<String> = Schema5.statements + stoic
}

/**
 * SQL da versão 7: leitura (estante, sessões e aprendizados). A migração 6 → 7 só cria as
 * tabelas. `SchemaTest` confere contra 7.json.
 */
object Schema7 {
    val reading: List<String> = listOf(
        "CREATE TABLE IF NOT EXISTS `books` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, " +
            "`author` TEXT NOT NULL, `pages` INTEGER NOT NULL, `currentPage` INTEGER NOT NULL, `status` TEXT NOT NULL, " +
            "`colorIndex` INTEGER NOT NULL, `addedDay` INTEGER NOT NULL, `startedDay` INTEGER, `finishedDay` INTEGER, " +
            "`rating` INTEGER, `review` TEXT NOT NULL, `position` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `reading_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookId` INTEGER, " +
            "`day` INTEGER NOT NULL, `seconds` INTEGER NOT NULL, `pages` INTEGER NOT NULL, `endPage` INTEGER, " +
            "`timed` INTEGER NOT NULL, `startedAt` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `book_notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookId` INTEGER, " +
            "`day` INTEGER NOT NULL, `kind` TEXT NOT NULL, `text` TEXT NOT NULL, `page` INTEGER, `favorite` INTEGER NOT NULL)",
    )

    val statements: List<String> = Schema6.statements + reading
}

/** SQL da versão 8: ISBN e endereço da capa nos livros. `SchemaTest` confere contra 8.json. */
object Schema8 {
    val alter: List<String> = listOf(
        "ALTER TABLE `books` ADD COLUMN `isbn` TEXT NOT NULL DEFAULT ''",
        "ALTER TABLE `books` ADD COLUMN `cover` TEXT NOT NULL DEFAULT ''",
    )

    private val books =
        "CREATE TABLE IF NOT EXISTS `books` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, " +
            "`author` TEXT NOT NULL, `pages` INTEGER NOT NULL, `currentPage` INTEGER NOT NULL, `status` TEXT NOT NULL, " +
            "`colorIndex` INTEGER NOT NULL, `addedDay` INTEGER NOT NULL, `startedDay` INTEGER, `finishedDay` INTEGER, " +
            "`rating` INTEGER, `review` TEXT NOT NULL, `position` INTEGER NOT NULL, `isbn` TEXT NOT NULL DEFAULT '', " +
            "`cover` TEXT NOT NULL DEFAULT '')"

    val statements: List<String> = Schema7.statements.filterNot { it.contains("EXISTS `books`") } + books
}

/** SQL da versão 9: Corpo (água, sono, jejum e fotos de progresso). `SchemaTest` confere contra 9.json. */
object Schema9 {
    val body: List<String> = listOf(
        "CREATE TABLE IF NOT EXISTS `body_water` (`day` INTEGER NOT NULL, `ml` INTEGER NOT NULL, PRIMARY KEY(`day`))",
        "CREATE TABLE IF NOT EXISTS `body_sleep` (`day` INTEGER NOT NULL, `bedMinute` INTEGER NOT NULL, " +
            "`wakeMinute` INTEGER NOT NULL, `quality` INTEGER, PRIMARY KEY(`day`))",
        "CREATE TABLE IF NOT EXISTS `body_fasts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            "`startAt` INTEGER NOT NULL, `endAt` INTEGER, `goalHours` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `body_photos` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            "`day` INTEGER NOT NULL, `file` TEXT NOT NULL, `note` TEXT NOT NULL)",
    )

    val statements: List<String> = Schema8.statements + body
}

/** SQL da versão 10: Mente (humor, gratidão e sessões de meditação/respiração). `SchemaTest` confere contra 10.json. */
object Schema10 {
    val mind: List<String> = listOf(
        "CREATE TABLE IF NOT EXISTS `mind_mood` (`day` INTEGER NOT NULL, `mood` INTEGER NOT NULL, `note` TEXT NOT NULL, " +
            "`savedAt` INTEGER NOT NULL, PRIMARY KEY(`day`))",
        "CREATE TABLE IF NOT EXISTS `mind_gratitude` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `day` INTEGER NOT NULL, " +
            "`text` TEXT NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `mind_breath` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `day` INTEGER NOT NULL, " +
            "`seconds` INTEGER NOT NULL, `kind` TEXT NOT NULL, `startedAt` INTEGER NOT NULL)",
    )

    val statements: List<String> = Schema9.statements + mind
}

/** SQL da versão 11: Produtividade (projetos, tarefas, pomodoros e planejamento da semana). `SchemaTest` confere contra 11.json. */
object Schema11 {
    val prod: List<String> = listOf(
        "CREATE TABLE IF NOT EXISTS `projects` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
            "`areaId` INTEGER, `dueDay` INTEGER, `done` INTEGER NOT NULL, `position` INTEGER NOT NULL, `note` TEXT NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, " +
            "`projectId` INTEGER, `areaId` INTEGER, `dueDay` INTEGER, `doneDay` INTEGER, `important` INTEGER NOT NULL, " +
            "`createdDay` INTEGER NOT NULL, `weekStart` INTEGER, `note` TEXT NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `pomodoros` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `day` INTEGER NOT NULL, " +
            "`minutes` INTEGER NOT NULL, `areaId` INTEGER, `taskId` INTEGER, `startedAt` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `week_plans` (`weekStart` INTEGER NOT NULL, `focus` TEXT NOT NULL, `note` TEXT NOT NULL, " +
            "PRIMARY KEY(`weekStart`))",
    )

    val statements: List<String> = Schema10.statements + prod
}

/** SQL da versão 12: Estudo (flashcards, cursos, sessões de estudo e diário de idiomas). `SchemaTest` confere contra 12.json. */
object Schema12 {
    val study: List<String> = listOf(
        "CREATE TABLE IF NOT EXISTS `decks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
            "`colorIndex` INTEGER NOT NULL, `position` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `cards` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `deckId` INTEGER NOT NULL, " +
            "`front` TEXT NOT NULL, `back` TEXT NOT NULL, `ease` REAL NOT NULL, `interval` INTEGER NOT NULL, `reps` INTEGER NOT NULL, " +
            "`lapses` INTEGER NOT NULL, `dueDay` INTEGER NOT NULL, `createdDay` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `courses` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
            "`platform` TEXT NOT NULL, `areaId` INTEGER, `totalHours` REAL NOT NULL, `status` TEXT NOT NULL, `startedDay` INTEGER, " +
            "`finishedDay` INTEGER, `position` INTEGER NOT NULL, `note` TEXT NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `study_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `courseId` INTEGER, " +
            "`day` INTEGER NOT NULL, `minutes` INTEGER NOT NULL, `note` TEXT NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `language_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `language` TEXT NOT NULL, " +
            "`day` INTEGER NOT NULL, `text` TEXT NOT NULL, `words` TEXT NOT NULL, `minutes` INTEGER NOT NULL)",
    )

    val statements: List<String> = Schema11.statements + study
}

/** SQL da versão 13: Dinheiro (lista de desejos e assinaturas). `SchemaTest` confere contra 13.json. */
object Schema13 {
    val plan: List<String> = listOf(
        "CREATE TABLE IF NOT EXISTS `wishes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
            "`price` REAL NOT NULL, `saved` REAL NOT NULL, `monthly` REAL NOT NULL, `accountId` INTEGER, `addedDay` INTEGER NOT NULL, " +
            "`waitDays` INTEGER NOT NULL, `boughtDay` INTEGER, `position` INTEGER NOT NULL, `note` TEXT NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `subscriptions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
            "`amount` REAL NOT NULL, `cycle` TEXT NOT NULL, `nextDay` INTEGER NOT NULL, `categoryId` INTEGER, " +
            "`remindDays` INTEGER NOT NULL, `active` INTEGER NOT NULL, `autoLog` INTEGER NOT NULL, `note` TEXT NOT NULL)",
    )

    val statements: List<String> = Schema12.statements + plan
}

/** SQL da versão 14: horários e metas parciais nos itens. `SchemaTest` confere contra 14.json. */
object Schema14 {
    val plan: List<String> = listOf(
        "ALTER TABLE `items` ADD COLUMN `slots` TEXT NOT NULL DEFAULT ''",
        "ALTER TABLE `items` ADD COLUMN `milestones` TEXT NOT NULL DEFAULT ''",
        "ALTER TABLE `items` ADD COLUMN `slotReminder` INTEGER NOT NULL DEFAULT 0",
    )

    val statements: List<String> = Schema13.statements.map {
        if (it.startsWith("CREATE TABLE IF NOT EXISTS `items`")) {
            it.removeSuffix(")") + ", `slots` TEXT NOT NULL DEFAULT '', `milestones` TEXT NOT NULL DEFAULT '', " +
                "`slotReminder` INTEGER NOT NULL DEFAULT 0)"
        } else it
    }
}

/** SQL da versão 15: metas com prazo por área. `SchemaTest` confere contra 15.json. */
object Schema15 {
    val plan: List<String> = listOf(
        "CREATE TABLE IF NOT EXISTS `area_goals` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `areaId` INTEGER NOT NULL, " +
            "`title` TEXT NOT NULL, `itemId` INTEGER, `target` REAL NOT NULL, `unit` TEXT NOT NULL, `startDay` INTEGER NOT NULL, " +
            "`endDay` INTEGER NOT NULL, `manual` REAL NOT NULL, `doneDay` INTEGER, `position` INTEGER NOT NULL)",
    )

    val statements: List<String> = Schema14.statements + plan
}

/** SQL da versão 16: treinos, peso e medidas, exercícios estoicos e destaques na frase do dia. `SchemaTest` confere contra 16.json. */
object Schema16 {
    val plan: List<String> = listOf(
        "ALTER TABLE `book_notes` ADD COLUMN `daily` INTEGER NOT NULL DEFAULT 0",
        "CREATE TABLE IF NOT EXISTS `workouts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `day` INTEGER NOT NULL, " +
            "`name` TEXT NOT NULL, `note` TEXT NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `workout_sets` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `workoutId` INTEGER NOT NULL, " +
            "`exercise` TEXT NOT NULL, `position` INTEGER NOT NULL, `reps` INTEGER NOT NULL, `weight` REAL NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `body_measures` (`day` INTEGER NOT NULL, `weight` REAL, `waist` REAL, `chest` REAL, " +
            "`arm` REAL, `hip` REAL, `fat` REAL, PRIMARY KEY(`day`))",
        "CREATE TABLE IF NOT EXISTS `stoic_practices` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `day` INTEGER NOT NULL, " +
            "`exercise` TEXT NOT NULL, `note` TEXT NOT NULL)",
    )

    val statements: List<String> = Schema15.statements.map {
        if (it.startsWith("CREATE TABLE IF NOT EXISTS `book_notes`")) it.removeSuffix(")") + ", `daily` INTEGER NOT NULL DEFAULT 0)" else it
    } + plan.drop(1)
}
