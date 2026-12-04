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
