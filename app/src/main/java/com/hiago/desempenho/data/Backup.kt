package com.hiago.desempenho.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Backup em JSON, legível por humanos.
 *
 * Versão 2 (atual):
 * { "app": "desempenho", "version": 2, "exportedAt": "2026-12-04",
 *   "areas": [ { "id": 1, "name": "Saúde", "icon": "💪", "colorIndex": 0, "position": 0, "hidden": false } ],
 *   "items": [ { "id": 1, "areaId": 1, "name": "Treino", "type": "Counter", "unit": "min", "goal": 240,
 *                "goalWeekly": true, ... , "createdAt": "2026-11-01" } ],
 *   "entries": [ { "item": 1, "day": "2026-12-01", "value": 45, "skipped": false, "note": null } ],
 *   "dayNotes": [ { "day": "2026-12-01", "energy": "", "drain": "", "tomorrow": "", "free": "" } ],
 *   "money": { "categories": [...], "entries": [...], "recurring": [...], "wealth": [...],
 *              "accounts": [...], "balances": [ { "account": 1, "day": "2026-12-01", "value": 1000 } ] },
 *   "stoic": { "reviews": [...], "favorites": [ { "quote": 11, "day": "2026-12-07" } ], "control": [...], "weekly": [...] },
 *   "reading": { "goals": { "dailyMinutes": 20, "weeklyMinutes": 120, "yearBooks": 12 },
 *                "books": [ { "id": 1, "title": "...", "status": "Reading", "pages": 320, "currentPage": 80, ... } ],
 *                "sessions": [ { "book": 1, "day": "2026-12-07", "seconds": 1500, "pages": 18, ... } ],
 *                "notes": [ { "book": 1, "day": "2026-12-07", "kind": "Insight", "text": "...", "page": 42 } ] },
 *   "body": { "goals": { "waterMl": 2000, "cupMl": 250, "sleepMinutes": 480, "fastHours": 16 },
 *             "water": [ { "day": "2026-12-07", "ml": 1750 } ],
 *             "sleep": [ { "day": "2026-12-07", "bed": "23:30", "wake": "07:00", "quality": 4 } ],
 *             "fasts": [ { "start": 1765000000000, "end": 1765057600000, "goalHours": 16 } ] } }
 *
 *   "mind": { "moods": [ { "day": "2026-12-07", "mood": 4, "note": "" } ],
 *             "gratitude": [ { "day": "2026-12-07", "text": "..." } ],
 *             "breath": [ { "day": "2026-12-07", "seconds": 300, "kind": "Box" } ] }
 *
 *   "prod": { "projects": [ { "id": 1, "name": "...", "area": 2, "due": "2026-12-20", "done": false } ],
 *             "tasks": [ { "id": 1, "title": "...", "project": 1, "area": 2, "due": "2026-12-09", "doneDay": null,
 *                          "important": true, "created": "2026-12-07", "week": "2026-12-07" } ],
 *             "pomodoros": [ { "day": "2026-12-07", "minutes": 25, "area": 2, "task": 1 } ],
 *             "plans": [ { "week": "2026-12-07", "focus": "...", "note": "" } ] }
 *
 *   "study": { "decks": [ { "id": 1, "name": "Inglês" } ],
 *              "cards": [ { "deck": 1, "front": "...", "back": "...", "ease": 2.5, "interval": 6, "reps": 2, "due": "2026-12-13" } ],
 *              "courses": [ { "id": 1, "name": "...", "totalHours": 40, "status": "Doing" } ],
 *              "sessions": [ { "course": 1, "day": "2026-12-07", "minutes": 45 } ],
 *              "languages": [ { "language": "Inglês", "day": "2026-12-07", "text": "...", "words": "...", "minutes": 20 } ] }
 *
 *   "plan": { "wishes": [ { "name": "...", "price": 3500, "saved": 800, "monthly": 400, "account": null, "added": "2026-12-07", "waitDays": 30 } ],
 *             "subscriptions": [ { "name": "...", "amount": 55.9, "cycle": "Monthly", "next": "2026-12-15", "category": 3, "remindDays": 3 } ] }
 *
 *   "train": { "workouts": [ { "id": 1, "day": "2026-12-07", "name": "Treino A", "note": "" } ],
 *              "sets": [ { "workout": 1, "exercise": "Supino reto", "position": 0, "reps": 8, "weight": 62.5 } ],
 *              "measures": [ { "day": "2026-12-07", "weight": 81.4, "waist": 86, "chest": null, "arm": 36, "hip": null, "fat": 18 } ] }
 *   "practices": [ { "day": "2026-12-07", "exercise": "cima", "note": "..." } ]
 *
 *   "goals": [ { "area": 1, "title": "Estudar 20 h em dezembro", "item": 4, "target": 20, "unit": "h",
 *                "start": "2026-12-01", "end": "2026-12-31", "manual": 0, "done": null } ]
 *
 *   "settings": { "acorda": 390, "tema": "Dark", "conta_leitura": 4 }   (chaves em [BackupSettings])
 *
 * As fotos de progresso só entram se a pessoa ligar: "body.photos" lista { "day", "file", "note" } e as
 * imagens vão ao lado, na pasta "fotos" do .zip (ver [BackupFile]).
 *
 * Também lê o backup do painel web (Painel da Vida, "app": "painel-vida", ver [Painel]) e a versão 1 (só hábitos com a lista "done"), do app Hábitos antigo ("app": "habitos")
 * e da primeira versão do Desempenho.
 */
object Backup {
    const val VERSION = 2

    data class Content(
        val areas: List<Area>,
        val items: List<Item>,
        val entries: List<Entry>,
        val dayNotes: List<DayNote>,
        /** De onde veio: "desempenho", "habitos" ou "painel-vida". */
        val origin: String = "desempenho",
        val moneyCategories: List<MoneyCategory> = emptyList(),
        val money: List<MoneyEntry> = emptyList(),
        val recurring: List<Recurring> = emptyList(),
        val wealth: List<WealthSnapshot> = emptyList(),
        val accounts: List<MoneyAccount> = emptyList(),
        val balances: List<AccountBalance> = emptyList(),
        val reviews: List<Review> = emptyList(),
        val favorites: List<FavoriteQuote> = emptyList(),
        val control: List<ControlNote> = emptyList(),
        val weekly: List<WeeklyReview> = emptyList(),
        val books: List<Book> = emptyList(),
        val sessions: List<ReadingSession> = emptyList(),
        val bookNotes: List<BookNote> = emptyList(),
        /** null = backup sem a parte de leitura. */
        val readingGoals: ReadingGoals? = null,
        val water: List<WaterDay> = emptyList(),
        val sleep: List<SleepLog> = emptyList(),
        val fasts: List<Fast> = emptyList(),
        /** null = backup sem a parte do Corpo. */
        val bodyGoals: BodyGoals? = null,
        /** No backup, só quando a pessoa liga as fotos. */
        val photos: List<BodyPhoto> = emptyList(),
        val moods: List<MoodLog> = emptyList(),
        val gratitude: List<Gratitude> = emptyList(),
        val breath: List<BreathSession> = emptyList(),
        val projects: List<Project> = emptyList(),
        val tasks: List<Task> = emptyList(),
        val pomodoros: List<Pomodoro> = emptyList(),
        val weekPlans: List<WeekPlan> = emptyList(),
        val decks: List<Deck> = emptyList(),
        val cards: List<Card> = emptyList(),
        val courses: List<Course> = emptyList(),
        val studySessions: List<StudySession> = emptyList(),
        val languages: List<LanguageEntry> = emptyList(),
        val wishes: List<Wish> = emptyList(),
        val subscriptions: List<Subscription> = emptyList(),
        val areaGoals: List<AreaGoal> = emptyList(),
        val workouts: List<Workout> = emptyList(),
        val workoutSets: List<WorkoutSet> = emptyList(),
        val measures: List<BodyMeasure> = emptyList(),
        val practices: List<StoicPractice> = emptyList(),
        /** Ajustes do app (ver [BackupSettings]); null = backup sem ajustes. */
        val settings: Map<String, Any>? = null,
    ) {
        val hasTrain: Boolean get() = workouts.isNotEmpty() || measures.isNotEmpty()
        val hasPractices: Boolean get() = practices.isNotEmpty()
        val hasGoals: Boolean get() = areaGoals.isNotEmpty()
        val hasPlan: Boolean get() = wishes.isNotEmpty() || subscriptions.isNotEmpty()
        val hasStudy: Boolean
            get() = decks.isNotEmpty() || cards.isNotEmpty() || courses.isNotEmpty() || studySessions.isNotEmpty() || languages.isNotEmpty()
        val hasProd: Boolean get() = projects.isNotEmpty() || tasks.isNotEmpty() || pomodoros.isNotEmpty() || weekPlans.isNotEmpty()
        val hasMind: Boolean get() = moods.isNotEmpty() || gratitude.isNotEmpty() || breath.isNotEmpty()
        val hasBody: Boolean get() = water.isNotEmpty() || sleep.isNotEmpty() || fasts.isNotEmpty()
        val hasReading: Boolean get() = books.isNotEmpty() || sessions.isNotEmpty() || bookNotes.isNotEmpty()
        val hasStoic: Boolean get() = reviews.isNotEmpty() || favorites.isNotEmpty() || control.isNotEmpty() || weekly.isNotEmpty()
        val days: Int get() = entries.map { it.day }.distinct().size
        val firstDay: Long? get() = entries.minOfOrNull { it.day }
        val lastDay: Long? get() = entries.maxOfOrNull { it.day }
    }

    fun toJson(content: Content, today: LocalDate): String {
        val areas = JSONArray()
        content.areas.forEach { a ->
            areas.put(
                JSONObject().put("id", a.id).put("name", a.name).put("icon", a.icon)
                    .put("colorIndex", a.colorIndex).put("position", a.position).put("hidden", a.hidden),
            )
        }
        val items = JSONArray()
        content.items.forEach { i ->
            items.put(
                JSONObject()
                    .put("id", i.id)
                    .put("areaId", i.areaId ?: JSONObject.NULL)
                    .put("name", i.name)
                    .put("icon", i.icon)
                    .put("colorIndex", i.colorIndex)
                    .put("type", i.type.name)
                    .put("unit", i.unit)
                    .put("step", i.step)
                    .put("shortcuts", i.shortcuts)
                    .put("frequency", i.frequency.name)
                    .put("weekdays", i.weekdays)
                    .put("timesPerWeek", i.timesPerWeek)
                    .put("goal", i.goal ?: JSONObject.NULL)
                    .put("goalWeekly", i.goalWeekly)
                    .put("dayPeriod", i.dayPeriod.name)
                    .put("aggregation", i.aggregation.name)
                    .put("betterWhen", i.betterWhen.name)
                    .put("bottleneck", i.bottleneck)
                    .put("essential", i.essential)
                    .put("createdAt", LocalDate.ofEpochDay(i.createdDay).toString())
                    .put("position", i.position)
                    .put("archived", i.archived)
                    .put("slots", i.slots)
                    .put("milestones", i.milestones)
                    .put("slotReminder", i.slotReminder),
            )
        }
        val entries = JSONArray()
        content.entries.sortedWith(compareBy({ it.itemId }, { it.day })).forEach { e ->
            entries.put(
                JSONObject()
                    .put("item", e.itemId)
                    .put("day", LocalDate.ofEpochDay(e.day).toString())
                    .put("value", e.value ?: JSONObject.NULL)
                    .put("skipped", e.skipped)
                    .put("note", e.note ?: JSONObject.NULL),
            )
        }
        val notes = JSONArray()
        content.dayNotes.sortedBy { it.day }.forEach { n ->
            notes.put(
                JSONObject().put("day", LocalDate.ofEpochDay(n.day).toString())
                    .put("energy", n.energy).put("drain", n.drain).put("tomorrow", n.tomorrow).put("free", n.free),
            )
        }
        val cats = JSONArray()
        content.moneyCategories.forEach { c ->
            cats.put(
                JSONObject().put("id", c.id).put("name", c.name).put("icon", c.icon).put("colorIndex", c.colorIndex)
                    .put("budget", c.budget ?: JSONObject.NULL).put("position", c.position).put("archived", c.archived),
            )
        }
        val money = JSONArray()
        content.money.sortedWith(compareBy({ it.day }, { it.id })).forEach { m ->
            money.put(
                JSONObject().put("day", LocalDate.ofEpochDay(m.day).toString()).put("kind", m.kind.name)
                    .put("amount", m.amount).put("category", m.categoryId ?: JSONObject.NULL)
                    .put("description", m.description).put("payment", m.payment)
                    .put("installmentGroup", m.installmentGroup ?: JSONObject.NULL)
                    .put("installment", m.installment).put("installments", m.installments)
                    .put("recurring", m.recurringId ?: JSONObject.NULL).put("confirmed", m.confirmed)
                    .put("account", m.accountId ?: JSONObject.NULL),
            )
        }
        val rec = JSONArray()
        content.recurring.forEach { r ->
            rec.put(
                JSONObject().put("id", r.id).put("name", r.name).put("kind", r.kind.name).put("amount", r.amount)
                    .put("category", r.categoryId ?: JSONObject.NULL).put("dayOfMonth", r.dayOfMonth)
                    .put("active", r.active).put("lastMonth", r.lastMonth)
                    .put("account", r.accountId ?: JSONObject.NULL),
            )
        }
        val wealth = JSONArray()
        content.wealth.sortedBy { it.day }.forEach { w ->
            wealth.put(JSONObject().put("day", LocalDate.ofEpochDay(w.day).toString()).put("value", w.value))
        }
        val accounts = JSONArray()
        content.accounts.forEach { a ->
            accounts.put(
                JSONObject().put("id", a.id).put("name", a.name).put("icon", a.icon)
                    .put("targetMonths", a.targetMonths ?: JSONObject.NULL).put("position", a.position).put("archived", a.archived),
            )
        }
        val balances = JSONArray()
        content.balances.sortedWith(compareBy({ it.day }, { it.accountId })).forEach { b ->
            balances.put(
                JSONObject().put("account", b.accountId).put("day", LocalDate.ofEpochDay(b.day).toString()).put("value", b.value),
            )
        }
        fun day(d: Long) = LocalDate.ofEpochDay(d).toString()
        val reviews = JSONArray()
        content.reviews.sortedWith(compareBy({ it.day }, { it.kind })).forEach { r ->
            reviews.put(
                JSONObject().put("day", day(r.day)).put("kind", r.kind.name)
                    .put("intention", r.intention).put("obstacle", r.obstacle).put("response", r.response)
                    .put("good", r.good).put("bad", r.bad).put("missed", r.missed)
                    .put("outcome", r.outcome?.name ?: JSONObject.NULL).put("savedAt", r.savedAt),
            )
        }
        val favs = JSONArray()
        content.favorites.forEach { f -> favs.put(JSONObject().put("quote", f.quoteId).put("day", day(f.savedDay))) }
        val control = JSONArray()
        content.control.sortedBy { it.day }.forEach { c ->
            control.put(JSONObject().put("day", day(c.day)).put("text", c.text).put("mine", c.mine).put("notMine", c.notMine))
        }
        val weekly = JSONArray()
        content.weekly.sortedBy { it.weekStart }.forEach { w ->
            weekly.put(
                JSONObject().put("weekStart", day(w.weekStart)).put("win", w.win).put("fail", w.fail).put("rule", w.rule)
                    .put("score", w.score ?: JSONObject.NULL),
            )
        }
        val books = JSONArray()
        content.books.forEach { b ->
            books.put(
                JSONObject().put("id", b.id).put("title", b.title).put("author", b.author).put("pages", b.pages)
                    .put("currentPage", b.currentPage).put("status", b.status.name).put("colorIndex", b.colorIndex)
                    .put("addedDay", day(b.addedDay))
                    .put("startedDay", b.startedDay?.let(::day) ?: JSONObject.NULL)
                    .put("finishedDay", b.finishedDay?.let(::day) ?: JSONObject.NULL)
                    .put("rating", b.rating ?: JSONObject.NULL).put("review", b.review).put("position", b.position)
                    .put("isbn", b.isbn).put("cover", b.cover),
            )
        }
        val sessions = JSONArray()
        content.sessions.sortedWith(compareBy({ it.day }, { it.id })).forEach { r ->
            sessions.put(
                JSONObject().put("book", r.bookId ?: JSONObject.NULL).put("day", day(r.day)).put("seconds", r.seconds)
                    .put("pages", r.pages).put("endPage", r.endPage ?: JSONObject.NULL).put("timed", r.timed)
                    .put("startedAt", r.startedAt),
            )
        }
        val bookNotes = JSONArray()
        content.bookNotes.sortedWith(compareBy({ it.day }, { it.id })).forEach { n ->
            bookNotes.put(
                JSONObject().put("book", n.bookId ?: JSONObject.NULL).put("day", day(n.day)).put("kind", n.kind.name)
                    .put("text", n.text).put("page", n.page ?: JSONObject.NULL).put("favorite", n.favorite).put("daily", n.daily),
            )
        }
        val reading = JSONObject().put("books", books).put("sessions", sessions).put("notes", bookNotes)
        content.readingGoals?.let { g ->
            reading.put("goals", JSONObject().put("dailyMinutes", g.dailyMinutes).put("weeklyMinutes", g.weeklyMinutes).put("yearBooks", g.yearBooks))
        }
        return JSONObject()
            .put("app", "desempenho")
            .put("version", VERSION)
            .put("exportedAt", today.toString())
            .put("areas", areas)
            .put("items", items)
            .put("entries", entries)
            .put("dayNotes", notes)
            .put("money", JSONObject().put("categories", cats).put("entries", money).put("recurring", rec).put("wealth", wealth)
                    .put("accounts", accounts).put("balances", balances),
            )
            .put("stoic", JSONObject().put("reviews", reviews).put("favorites", favs).put("control", control).put("weekly", weekly))
            .put("reading", reading)
            .put("body", bodyJson(content))
            .put("mind", mindJson(content))
            .put("prod", prodJson(content))
            .put("study", studyJson(content))
            .put("plan", planJson(content))
            .put("goals", goalsJson(content))
            .put("train", trainJson(content))
            .also { root -> content.settings?.let { s -> root.put("settings", JSONObject(s.filterKeys(BackupSettings::accepts))) } }
            .put("practices", JSONArray().also { a ->
                content.practices.sortedWith(compareBy({ it.day }, { it.id })).forEach { p ->
                    a.put(JSONObject().put("day", LocalDate.ofEpochDay(p.day).toString()).put("exercise", p.exercise).put("note", p.note))
                }
            })
            .toString(2)
    }

    private fun bodyJson(content: Content): JSONObject {
        fun day(d: Long) = LocalDate.ofEpochDay(d).toString()
        val water = JSONArray()
        content.water.sortedBy { it.day }.forEach { water.put(JSONObject().put("day", day(it.day)).put("ml", it.ml)) }
        val sleep = JSONArray()
        content.sleep.sortedBy { it.day }.forEach { s ->
            sleep.put(
                JSONObject().put("day", day(s.day)).put("bed", Body.clock(s.bedMinute)).put("wake", Body.clock(s.wakeMinute))
                    .put("quality", s.quality ?: JSONObject.NULL),
            )
        }
        val fasts = JSONArray()
        content.fasts.sortedBy { it.startAt }.forEach { f ->
            fasts.put(JSONObject().put("start", f.startAt).put("end", f.endAt ?: JSONObject.NULL).put("goalHours", f.goalHours))
        }
        val body = JSONObject().put("water", water).put("sleep", sleep).put("fasts", fasts)
        if (content.photos.isNotEmpty()) {
            val photos = JSONArray()
            content.photos.sortedBy { it.id }.forEach { photos.put(JSONObject().put("day", day(it.day)).put("file", it.file).put("note", it.note)) }
            body.put("photos", photos)
        }
        content.bodyGoals?.let { g ->
            body.put(
                "goals",
                JSONObject().put("waterMl", g.waterMl).put("cupMl", g.cupMl).put("sleepMinutes", g.sleepMinutes).put("fastHours", g.fastHours),
            )
        }
        return body
    }

    private fun mindJson(content: Content): JSONObject {
        fun day(d: Long) = LocalDate.ofEpochDay(d).toString()
        val moods = JSONArray()
        content.moods.sortedBy { it.day }.forEach { m ->
            moods.put(JSONObject().put("day", day(m.day)).put("mood", m.mood).put("note", m.note).put("savedAt", m.savedAt))
        }
        val gratitude = JSONArray()
        content.gratitude.sortedWith(compareBy({ it.day }, { it.id })).forEach { g ->
            gratitude.put(JSONObject().put("day", day(g.day)).put("text", g.text))
        }
        val breath = JSONArray()
        content.breath.sortedWith(compareBy({ it.day }, { it.id })).forEach { b ->
            breath.put(JSONObject().put("day", day(b.day)).put("seconds", b.seconds).put("kind", b.kind.name).put("startedAt", b.startedAt))
        }
        return JSONObject().put("moods", moods).put("gratitude", gratitude).put("breath", breath)
    }

    private fun prodJson(content: Content): JSONObject {
        fun day(d: Long) = LocalDate.ofEpochDay(d).toString()
        fun dayOrNull(d: Long?): Any = d?.let(::day) ?: JSONObject.NULL
        val projects = JSONArray()
        content.projects.forEach { p ->
            projects.put(
                JSONObject().put("id", p.id).put("name", p.name).put("area", p.areaId ?: JSONObject.NULL).put("due", dayOrNull(p.dueDay))
                    .put("done", p.done).put("position", p.position).put("note", p.note),
            )
        }
        val tasks = JSONArray()
        content.tasks.sortedBy { it.id }.forEach { t ->
            tasks.put(
                JSONObject().put("id", t.id).put("title", t.title).put("project", t.projectId ?: JSONObject.NULL)
                    .put("area", t.areaId ?: JSONObject.NULL).put("due", dayOrNull(t.dueDay)).put("doneDay", dayOrNull(t.doneDay))
                    .put("important", t.important).put("created", day(t.createdDay)).put("week", dayOrNull(t.weekStart)).put("note", t.note),
            )
        }
        val pomodoros = JSONArray()
        content.pomodoros.sortedWith(compareBy({ it.day }, { it.id })).forEach { p ->
            pomodoros.put(
                JSONObject().put("day", day(p.day)).put("minutes", p.minutes).put("area", p.areaId ?: JSONObject.NULL)
                    .put("task", p.taskId ?: JSONObject.NULL).put("startedAt", p.startedAt),
            )
        }
        val plans = JSONArray()
        content.weekPlans.sortedBy { it.weekStart }.forEach { w ->
            plans.put(JSONObject().put("week", day(w.weekStart)).put("focus", w.focus).put("note", w.note))
        }
        return JSONObject().put("projects", projects).put("tasks", tasks).put("pomodoros", pomodoros).put("plans", plans)
    }

    private fun studyJson(content: Content): JSONObject {
        fun day(d: Long) = LocalDate.ofEpochDay(d).toString()
        fun dayOrNull(d: Long?): Any = d?.let(::day) ?: JSONObject.NULL
        val decks = JSONArray()
        content.decks.forEach { d -> decks.put(JSONObject().put("id", d.id).put("name", d.name).put("colorIndex", d.colorIndex).put("position", d.position)) }
        val cards = JSONArray()
        content.cards.sortedBy { it.id }.forEach { c ->
            cards.put(
                JSONObject().put("deck", c.deckId).put("front", c.front).put("back", c.back).put("ease", c.ease).put("interval", c.interval)
                    .put("reps", c.reps).put("lapses", c.lapses).put("due", day(c.dueDay)).put("created", day(c.createdDay)),
            )
        }
        val courses = JSONArray()
        content.courses.forEach { c ->
            courses.put(
                JSONObject().put("id", c.id).put("name", c.name).put("platform", c.platform).put("area", c.areaId ?: JSONObject.NULL)
                    .put("totalHours", c.totalHours).put("status", c.status.name).put("started", dayOrNull(c.startedDay))
                    .put("finished", dayOrNull(c.finishedDay)).put("position", c.position).put("note", c.note),
            )
        }
        val sessions = JSONArray()
        content.studySessions.sortedWith(compareBy({ it.day }, { it.id })).forEach { s ->
            sessions.put(JSONObject().put("course", s.courseId ?: JSONObject.NULL).put("day", day(s.day)).put("minutes", s.minutes).put("note", s.note))
        }
        val languages = JSONArray()
        content.languages.sortedWith(compareBy({ it.day }, { it.id })).forEach { e ->
            languages.put(
                JSONObject().put("language", e.language).put("day", day(e.day)).put("text", e.text).put("words", e.words).put("minutes", e.minutes),
            )
        }
        return JSONObject().put("decks", decks).put("cards", cards).put("courses", courses).put("sessions", sessions).put("languages", languages)
    }

    private fun trainJson(content: Content): JSONObject {
        fun day(d: Long) = LocalDate.ofEpochDay(d).toString()
        fun opt(v: Double?): Any = v ?: JSONObject.NULL
        val workouts = JSONArray()
        content.workouts.sortedWith(compareBy({ it.day }, { it.id })).forEach { w ->
            workouts.put(JSONObject().put("id", w.id).put("day", day(w.day)).put("name", w.name).put("note", w.note))
        }
        val sets = JSONArray()
        content.workoutSets.sortedWith(compareBy({ it.workoutId }, { it.position }, { it.id })).forEach { x ->
            sets.put(JSONObject().put("workout", x.workoutId).put("exercise", x.exercise).put("position", x.position).put("reps", x.reps).put("weight", x.weight))
        }
        val measures = JSONArray()
        content.measures.sortedBy { it.day }.forEach { m ->
            measures.put(
                JSONObject().put("day", day(m.day)).put("weight", opt(m.weight)).put("waist", opt(m.waist)).put("chest", opt(m.chest))
                    .put("arm", opt(m.arm)).put("hip", opt(m.hip)).put("fat", opt(m.fat)),
            )
        }
        return JSONObject().put("workouts", workouts).put("sets", sets).put("measures", measures)
    }

    private class TrainPart(val workouts: List<Workout>, val sets: List<WorkoutSet>, val measures: List<BodyMeasure>, val practices: List<StoicPractice>)

    private fun readTrain(root: JSONObject): TrainPart {
        val t = root.optJSONObject("train") ?: JSONObject()
        fun optDay(o: JSONObject, k: String) = if (!o.has(k) || o.isNull(k)) null else o.optString(k).takeIf { it.isNotEmpty() }?.let { runCatching { parseDay(it) }.getOrNull() }
        val ids = mutableMapOf<Long, Long>()
        val workouts = mutableListOf<Workout>()
        val wArr = t.optJSONArray("workouts") ?: JSONArray()
        for (i in 0 until wArr.length()) {
            val o = wArr.optJSONObject(i) ?: continue
            val day = optDay(o, "day") ?: continue
            val id = (workouts.size + 1).toLong()
            ids[o.optLong("id", id)] = id
            workouts += Workout(id = id, day = day, name = o.optString("name").trim().ifEmpty { "Treino" }, note = o.optString("note"))
        }
        val sets = mutableListOf<WorkoutSet>()
        val sArr = t.optJSONArray("sets") ?: JSONArray()
        for (i in 0 until sArr.length()) {
            val o = sArr.optJSONObject(i) ?: continue
            val w = optLong(o, "workout")?.let { ids[it] } ?: continue
            val ex = o.optString("exercise").trim()
            if (ex.isEmpty()) continue
            sets += WorkoutSet(
                id = (sets.size + 1).toLong(), workoutId = w, exercise = ex, position = o.optInt("position", i),
                reps = o.optInt("reps", 0).coerceAtLeast(0), weight = (optDouble(o, "weight") ?: 0.0).coerceAtLeast(0.0),
            )
        }
        val measures = mutableListOf<BodyMeasure>()
        val mArr = t.optJSONArray("measures") ?: JSONArray()
        for (i in 0 until mArr.length()) {
            val o = mArr.optJSONObject(i) ?: continue
            val day = optDay(o, "day") ?: continue
            fun v(k: String) = optDouble(o, k)?.takeIf { it > 0 }
            val m = BodyMeasure(day, v("weight"), v("waist"), v("chest"), v("arm"), v("hip"), v("fat"))
            if (!m.isEmpty) measures += m
        }
        val practices = mutableListOf<StoicPractice>()
        val pArr = root.optJSONArray("practices") ?: JSONArray()
        for (i in 0 until pArr.length()) {
            val o = pArr.optJSONObject(i) ?: continue
            val day = optDay(o, "day") ?: continue
            val ex = o.optString("exercise").trim()
            if (ex.isEmpty()) continue
            practices += StoicPractice(id = (practices.size + 1).toLong(), day = day, exercise = ex, note = o.optString("note"))
        }
        return TrainPart(workouts, sets, measures.distinctBy { it.day }, practices)
    }

    private fun goalsJson(content: Content): JSONArray {
        fun day(d: Long) = LocalDate.ofEpochDay(d).toString()
        val arr = JSONArray()
        content.areaGoals.forEach { g ->
            arr.put(
                JSONObject().put("area", g.areaId).put("title", g.title).put("item", g.itemId ?: JSONObject.NULL)
                    .put("target", g.target).put("unit", g.unit).put("start", day(g.startDay)).put("end", day(g.endDay))
                    .put("manual", g.manual).put("done", g.doneDay?.let(::day) ?: JSONObject.NULL).put("position", g.position),
            )
        }
        return arr
    }

    private fun readGoals(root: JSONObject, areaIds: Map<Long, Long>, itemIds: Map<Long, Long>): List<AreaGoal> {
        val arr = root.optJSONArray("goals") ?: return emptyList()
        fun optDay(o: JSONObject, k: String) = if (!o.has(k) || o.isNull(k)) null else o.optString(k).takeIf { it.isNotEmpty() }?.let(::parseDay)
        val out = mutableListOf<AreaGoal>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val area = optLong(o, "area")?.let { areaIds[it] } ?: continue
            val title = o.optString("title").trim()
            val target = o.optDouble("target", 0.0)
            val start = optDay(o, "start") ?: continue
            val end = optDay(o, "end") ?: continue
            if (title.isEmpty() || target.isNaN() || target <= 0 || end < start) continue
            out += AreaGoal(
                id = (out.size + 1).toLong(), areaId = area, title = title,
                itemId = optLong(o, "item")?.let { itemIds[it] }, target = target, unit = o.optString("unit"),
                startDay = start, endDay = end, manual = o.optDouble("manual", 0.0).takeIf { !it.isNaN() } ?: 0.0,
                doneDay = optDay(o, "done"), position = o.optInt("position", i),
            )
        }
        return out
    }

    private fun planJson(content: Content): JSONObject {
        fun day(d: Long) = LocalDate.ofEpochDay(d).toString()
        val wishes = JSONArray()
        content.wishes.forEach { w ->
            wishes.put(
                JSONObject().put("name", w.name).put("price", w.price).put("saved", w.saved).put("monthly", w.monthly)
                    .put("account", w.accountId ?: JSONObject.NULL).put("added", day(w.addedDay)).put("waitDays", w.waitDays)
                    .put("bought", w.boughtDay?.let(::day) ?: JSONObject.NULL).put("position", w.position).put("note", w.note),
            )
        }
        val subs = JSONArray()
        content.subscriptions.forEach { s ->
            subs.put(
                JSONObject().put("name", s.name).put("amount", s.amount).put("cycle", s.cycle.name).put("next", day(s.nextDay))
                    .put("category", s.categoryId ?: JSONObject.NULL).put("remindDays", s.remindDays).put("active", s.active)
                    .put("autoLog", s.autoLog).put("note", s.note),
            )
        }
        return JSONObject().put("wishes", wishes).put("subscriptions", subs)
    }

    private fun readPlan(root: JSONObject, accIds: Map<Long, Long>, catIds: Map<Long, Long>): Pair<List<Wish>, List<Subscription>> {
        val p = root.optJSONObject("plan") ?: JSONObject()
        fun optDay(o: JSONObject, k: String) = if (!o.has(k) || o.isNull(k)) null else o.optString(k).takeIf { it.isNotEmpty() }?.let(::parseDay)
        val today = LocalDate.now().toEpochDay()
        val wishes = mutableListOf<Wish>()
        val wArr = p.optJSONArray("wishes") ?: JSONArray()
        for (i in 0 until wArr.length()) {
            val o = wArr.getJSONObject(i)
            val name = o.optString("name").trim()
            val price = o.optDouble("price", 0.0)
            if (name.isEmpty() || price.isNaN()) continue
            wishes += Wish(
                id = (wishes.size + 1).toLong(), name = name, price = price.coerceAtLeast(0.0),
                saved = o.optDouble("saved", 0.0).takeIf { !it.isNaN() } ?: 0.0, monthly = o.optDouble("monthly", 0.0).takeIf { !it.isNaN() } ?: 0.0,
                accountId = optLong(o, "account")?.let { accIds[it] }, addedDay = optDay(o, "added") ?: today,
                waitDays = o.optInt("waitDays", 30).coerceIn(0, 365), boughtDay = optDay(o, "bought"), position = o.optInt("position", i),
                note = o.optString("note"),
            )
        }
        val subs = mutableListOf<Subscription>()
        val sArr = p.optJSONArray("subscriptions") ?: JSONArray()
        for (i in 0 until sArr.length()) {
            val o = sArr.getJSONObject(i)
            val name = o.optString("name").trim()
            val amount = o.optDouble("amount", 0.0)
            if (name.isEmpty() || amount.isNaN()) continue
            subs += Subscription(
                id = (subs.size + 1).toLong(), name = name, amount = amount.coerceAtLeast(0.0), cycle = enumOr(o.optString("cycle"), Cycle.Monthly),
                nextDay = optDay(o, "next") ?: today, categoryId = optLong(o, "category")?.let { catIds[it] },
                remindDays = o.optInt("remindDays", 3).coerceIn(0, 30), active = o.optBoolean("active", true),
                autoLog = o.optBoolean("autoLog", false), note = o.optString("note"),
            )
        }
        return wishes to subs
    }

    private class StudyPart(
        val decks: List<Deck>, val cards: List<Card>, val courses: List<Course>,
        val sessions: List<StudySession>, val languages: List<LanguageEntry>,
    )

    private fun readStudy(root: JSONObject, areaIds: Map<Long, Long>): StudyPart {
        val st = root.optJSONObject("study") ?: JSONObject()
        fun sarr(k: String) = st.optJSONArray(k) ?: JSONArray()
        fun optDay(o: JSONObject, k: String) = if (!o.has(k) || o.isNull(k)) null else o.optString(k).takeIf { it.isNotEmpty() }?.let(::parseDay)
        val today = LocalDate.now().toEpochDay()
        val deckIds = mutableMapOf<Long, Long>()
        val decks = mutableListOf<Deck>()
        val dArr = sarr("decks")
        for (i in 0 until dArr.length()) {
            val o = dArr.getJSONObject(i)
            val id = (i + 1).toLong()
            deckIds[o.optLong("id", id)] = id
            decks += Deck(id, o.optString("name").ifBlank { "Baralho ${i + 1}" }, o.optInt("colorIndex", 4).coerceIn(0, 7), o.optInt("position", i))
        }
        val cards = mutableListOf<Card>()
        val cArr = sarr("cards")
        for (i in 0 until cArr.length()) {
            val o = cArr.getJSONObject(i)
            val deck = optLong(o, "deck")?.let { deckIds[it] } ?: continue
            val front = o.optString("front").trim()
            if (front.isEmpty()) continue
            cards += Card(
                id = (cards.size + 1).toLong(), deckId = deck, front = front, back = o.optString("back"),
                ease = o.optDouble("ease", 2.5).takeIf { !it.isNaN() }?.coerceIn(1.3, 5.0) ?: 2.5,
                interval = o.optInt("interval", 0).coerceAtLeast(0), reps = o.optInt("reps", 0).coerceAtLeast(0),
                lapses = o.optInt("lapses", 0).coerceAtLeast(0), dueDay = optDay(o, "due") ?: today, createdDay = optDay(o, "created") ?: today,
            )
        }
        val courseIds = mutableMapOf<Long, Long>()
        val courses = mutableListOf<Course>()
        val coArr = sarr("courses")
        for (i in 0 until coArr.length()) {
            val o = coArr.getJSONObject(i)
            val id = (i + 1).toLong()
            courseIds[o.optLong("id", id)] = id
            courses += Course(
                id = id, name = o.optString("name").ifBlank { "Curso ${i + 1}" }, platform = o.optString("platform"),
                areaId = optLong(o, "area")?.let { areaIds[it] }, totalHours = o.optDouble("totalHours", 0.0).takeIf { !it.isNaN() && it > 0 } ?: 0.0,
                status = enumOr(o.optString("status"), CourseStatus.Doing), startedDay = optDay(o, "started"), finishedDay = optDay(o, "finished"),
                position = o.optInt("position", i), note = o.optString("note"),
            )
        }
        val sessions = mutableListOf<StudySession>()
        val sArr = sarr("sessions")
        for (i in 0 until sArr.length()) {
            val o = sArr.getJSONObject(i)
            val min = o.optInt("minutes", 0)
            if (min <= 0) continue
            sessions += StudySession((sessions.size + 1).toLong(), optLong(o, "course")?.let { courseIds[it] }, parseDay(o.optString("day")), min, o.optString("note"))
        }
        val languages = mutableListOf<LanguageEntry>()
        val lArr = sarr("languages")
        for (i in 0 until lArr.length()) {
            val o = lArr.getJSONObject(i)
            val lang = o.optString("language").trim()
            if (lang.isEmpty()) continue
            languages += LanguageEntry(
                (languages.size + 1).toLong(), lang, parseDay(o.optString("day")), o.optString("text"), o.optString("words"),
                o.optInt("minutes", 0).coerceAtLeast(0),
            )
        }
        return StudyPart(decks, cards, courses, sessions, languages)
    }

    private class ProdPart(val projects: List<Project>, val tasks: List<Task>, val pomodoros: List<Pomodoro>, val plans: List<WeekPlan>)

    private fun readProd(root: JSONObject, areaIds: Map<Long, Long>): ProdPart {
        val o0 = root.optJSONObject("prod") ?: JSONObject()
        fun parr(k: String) = o0.optJSONArray(k) ?: JSONArray()
        fun optDay(o: JSONObject, k: String) = if (!o.has(k) || o.isNull(k)) null else o.optString(k).takeIf { it.isNotEmpty() }?.let(::parseDay)
        fun area(o: JSONObject) = optLong(o, "area")?.let { areaIds[it] }
        val projIds = mutableMapOf<Long, Long>()
        val projects = mutableListOf<Project>()
        val pArr = parr("projects")
        for (i in 0 until pArr.length()) {
            val o = pArr.getJSONObject(i)
            val id = (i + 1).toLong()
            projIds[o.optLong("id", id)] = id
            projects += Project(
                id = id, name = o.optString("name").ifBlank { "Projeto ${i + 1}" }, areaId = area(o), dueDay = optDay(o, "due"),
                done = o.optBoolean("done", false), position = o.optInt("position", i), note = o.optString("note"),
            )
        }
        val taskIds = mutableMapOf<Long, Long>()
        val tasks = mutableListOf<Task>()
        val tArr = parr("tasks")
        for (i in 0 until tArr.length()) {
            val o = tArr.getJSONObject(i)
            val title = o.optString("title").trim()
            if (title.isEmpty()) continue
            val id = (tasks.size + 1).toLong()
            taskIds[o.optLong("id", id)] = id
            tasks += Task(
                id = id, title = title, projectId = optLong(o, "project")?.let { projIds[it] }, areaId = area(o),
                dueDay = optDay(o, "due"), doneDay = optDay(o, "doneDay"), important = o.optBoolean("important", false),
                createdDay = optDay(o, "created") ?: LocalDate.now().toEpochDay(), weekStart = optDay(o, "week"), note = o.optString("note"),
            )
        }
        val pomodoros = mutableListOf<Pomodoro>()
        val poArr = parr("pomodoros")
        for (i in 0 until poArr.length()) {
            val o = poArr.getJSONObject(i)
            val min = o.optInt("minutes", 0)
            if (min <= 0) continue
            pomodoros += Pomodoro(
                id = (pomodoros.size + 1).toLong(), day = parseDay(o.optString("day")), minutes = min, areaId = area(o),
                taskId = optLong(o, "task")?.let { taskIds[it] }, startedAt = o.optLong("startedAt", 0),
            )
        }
        val plans = mutableListOf<WeekPlan>()
        val wArr = parr("plans")
        for (i in 0 until wArr.length()) {
            val o = wArr.getJSONObject(i)
            plans += WeekPlan(parseDay(o.optString("week")), o.optString("focus"), o.optString("note"))
        }
        return ProdPart(projects, tasks, pomodoros, plans.distinctBy { it.weekStart })
    }

    private class MindPart(val moods: List<MoodLog>, val gratitude: List<Gratitude>, val breath: List<BreathSession>)

    private fun readMind(root: JSONObject): MindPart {
        val m = root.optJSONObject("mind") ?: JSONObject()
        fun marr(k: String) = m.optJSONArray(k) ?: JSONArray()
        val moods = mutableListOf<MoodLog>()
        val mArr = marr("moods")
        for (i in 0 until mArr.length()) {
            val o = mArr.getJSONObject(i)
            val mood = o.optInt("mood", 0)
            if (mood !in 1..5) continue
            moods += MoodLog(parseDay(o.optString("day")), mood, o.optString("note"), o.optLong("savedAt", 0))
        }
        val gratitude = mutableListOf<Gratitude>()
        val gArr = marr("gratitude")
        for (i in 0 until gArr.length()) {
            val o = gArr.getJSONObject(i)
            val text = o.optString("text").trim()
            if (text.isEmpty()) continue
            gratitude += Gratitude(id = (i + 1).toLong(), day = parseDay(o.optString("day")), text = text)
        }
        val breath = mutableListOf<BreathSession>()
        val bArr = marr("breath")
        for (i in 0 until bArr.length()) {
            val o = bArr.getJSONObject(i)
            val sec = o.optInt("seconds", 0)
            if (sec <= 0) continue
            breath += BreathSession(
                id = (i + 1).toLong(), day = parseDay(o.optString("day")), seconds = sec,
                kind = enumOr(o.optString("kind"), BreathKind.Meditation), startedAt = o.optLong("startedAt", 0),
            )
        }
        return MindPart(moods.distinctBy { it.day }, gratitude, breath)
    }

    /** "23:30" → 1410; null se não for um horário. */
    internal fun parseClock(s: String): Int? {
        val parts = s.split(':')
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    private class BodyPart(val water: List<WaterDay>, val sleep: List<SleepLog>, val fasts: List<Fast>, val goals: BodyGoals?, val photos: List<BodyPhoto>)

    private fun readBody(root: JSONObject): BodyPart {
        val b = root.optJSONObject("body") ?: JSONObject()
        fun barr(k: String) = b.optJSONArray(k) ?: JSONArray()
        val water = mutableListOf<WaterDay>()
        val wArr = barr("water")
        for (i in 0 until wArr.length()) {
            val o = wArr.getJSONObject(i)
            val ml = o.optInt("ml", 0)
            if (ml > 0) water += WaterDay(parseDay(o.optString("day")), ml)
        }
        val sleep = mutableListOf<SleepLog>()
        val sArr = barr("sleep")
        for (i in 0 until sArr.length()) {
            val o = sArr.getJSONObject(i)
            val bed = parseClock(o.optString("bed")) ?: continue
            val wake = parseClock(o.optString("wake")) ?: continue
            sleep += SleepLog(parseDay(o.optString("day")), bed, wake, optLong(o, "quality")?.toInt()?.coerceIn(1, 5))
        }
        val fasts = mutableListOf<Fast>()
        val fArr = barr("fasts")
        for (i in 0 until fArr.length()) {
            val o = fArr.getJSONObject(i)
            val start = optLong(o, "start") ?: continue
            val end = optLong(o, "end")?.takeIf { it >= start }
            fasts += Fast(id = (i + 1).toLong(), startAt = start, endAt = end, goalHours = o.optInt("goalHours", 16).coerceIn(0, 168))
        }
        // só um jejum pode estar em andamento: os outros abertos são fechados na hora em que começaram
        val open = fasts.filter { it.running }.sortedByDescending { it.startAt }
        val fixed = fasts.map { f -> if (f.running && f != open.first()) f.copy(endAt = f.startAt) else f }
        val goals = b.optJSONObject("goals")?.let { g ->
            val d = BodyGoals()
            BodyGoals(
                waterMl = g.optInt("waterMl", d.waterMl).coerceIn(0, 10_000),
                cupMl = g.optInt("cupMl", d.cupMl).coerceIn(50, 2_000),
                sleepMinutes = g.optInt("sleepMinutes", d.sleepMinutes).coerceIn(0, 1_440),
                fastHours = g.optInt("fastHours", d.fastHours).coerceIn(0, 168),
            )
        }
        val photos = mutableListOf<BodyPhoto>()
        val pArr = barr("photos")
        for (i in 0 until pArr.length()) {
            val o = pArr.getJSONObject(i)
            val file = o.optString("file")
            if (BackupFile.isPhotoName(file)) photos += BodyPhoto(id = (i + 1).toLong(), day = parseDay(o.optString("day")), file = file, note = o.optString("note"))
        }
        return BodyPart(water.distinctBy { it.day }, sleep.distinctBy { it.day }, fixed, goals, photos.distinctBy { it.file })
    }

    /** Lê um backup. Os ids são renumerados a partir de 1. Lança IllegalArgumentException com uma frase para a pessoa. */
    fun fromJson(text: String): Content {
        val root = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw IllegalArgumentException(NOT_A_BACKUP)
        }
        val app = root.optString("app")
        if (app == "painel-vida") return Painel.read(root)
        if (app != "desempenho" && app != "habitos") throw IllegalArgumentException(NOT_A_BACKUP)
        val version = root.optInt("version", 0)
        if (version > VERSION) {
            throw IllegalArgumentException("Este backup é de uma versão mais nova do app. Atualize o app primeiro.")
        }
        return if (root.has("items")) readV2(root) else readV1(root)
    }

    const val NOT_A_BACKUP = "Não deu para ler este arquivo. Ele é um backup deste app?"

    private fun readV1(root: JSONObject): Content {
        val arr = root.optJSONArray("habits") ?: JSONArray()
        val items = mutableListOf<Item>()
        val entries = mutableListOf<Entry>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val id = (i + 1).toLong()
            val name = o.optString("name").trim()
            if (name.isEmpty()) throw IllegalArgumentException("Hábito sem nome na posição ${i + 1}.")
            val doneArr = o.optJSONArray("done") ?: JSONArray()
            val doneDays = (0 until doneArr.length()).map { parseDay(doneArr.getString(it)) }.toSet()
            val created = o.optString("createdAt").takeIf { it.isNotEmpty() }?.let(::parseDay)
                ?: doneDays.minOrNull()
                ?: LocalDate.now().toEpochDay()
            items += Item(
                id = id,
                name = name,
                icon = o.optString("icon").ifEmpty { "✅" },
                colorIndex = parseColor(o.optString("color")),
                type = ItemType.YesNo,
                createdDay = created,
                position = o.optInt("position", i),
                archived = o.optBoolean("archived", false),
            )
            doneDays.forEach { entries += Entry(id, it, 1.0) }
        }
        return Content(emptyList(), items, entries, emptyList(), origin = "habitos")
    }

    private fun readV2(root: JSONObject): Content {
        val areaIds = mutableMapOf<Long, Long>()
        val areas = mutableListOf<Area>()
        val areaArr = root.optJSONArray("areas") ?: JSONArray()
        for (i in 0 until areaArr.length()) {
            val o = areaArr.getJSONObject(i)
            val id = (i + 1).toLong()
            areaIds[o.optLong("id", id)] = id
            areas += Area(
                id = id,
                name = o.optString("name").ifBlank { "Área ${i + 1}" },
                icon = o.optString("icon").ifEmpty { "⭐" },
                colorIndex = o.optInt("colorIndex", 0).coerceIn(0, 7),
                position = o.optInt("position", i),
                hidden = o.optBoolean("hidden", false),
            )
        }
        val itemIds = mutableMapOf<Long, Long>()
        val items = mutableListOf<Item>()
        val itemArr = root.optJSONArray("items") ?: JSONArray()
        for (i in 0 until itemArr.length()) {
            val o = itemArr.getJSONObject(i)
            val id = (i + 1).toLong()
            itemIds[o.optLong("id", id)] = id
            val name = o.optString("name").trim()
            if (name.isEmpty()) throw IllegalArgumentException("Item sem nome na posição ${i + 1}.")
            items += Item(
                id = id,
                areaId = if (o.isNull("areaId")) null else areaIds[o.optLong("areaId")],
                name = name,
                icon = o.optString("icon").ifEmpty { "✅" },
                colorIndex = o.optInt("colorIndex", 0).coerceIn(0, 7),
                type = enumOr(o.optString("type"), ItemType.YesNo),
                unit = o.optString("unit"),
                step = o.optDouble("step", 1.0).takeIf { !it.isNaN() && it > 0 } ?: 1.0,
                shortcuts = o.optString("shortcuts"),
                frequency = enumOr(o.optString("frequency"), Frequency.Daily),
                weekdays = o.optInt("weekdays", 0b1111111),
                timesPerWeek = o.optInt("timesPerWeek", 0),
                goal = if (o.isNull("goal") || !o.has("goal")) null else o.optDouble("goal").takeIf { !it.isNaN() },
                goalWeekly = o.optBoolean("goalWeekly", false),
                dayPeriod = enumOr(o.optString("dayPeriod"), DayPeriod.Anytime),
                aggregation = enumOr(o.optString("aggregation"), Aggregation.Sum),
                betterWhen = enumOr(o.optString("betterWhen"), BetterWhen.Higher),
                bottleneck = o.optBoolean("bottleneck", true),
                essential = o.optBoolean("essential", false),
                createdDay = o.optString("createdAt").takeIf { it.isNotEmpty() }?.let(::parseDay)
                    ?: LocalDate.now().toEpochDay(),
                position = o.optInt("position", i),
                archived = o.optBoolean("archived", false),
                slots = Slots.format(Slots.parse(o.optString("slots"))),
                milestones = Slots.formatMilestones(Slots.parseMilestones(o.optString("milestones"))),
                slotReminder = o.optBoolean("slotReminder", false),
            )
        }
        val entries = mutableListOf<Entry>()
        val entryArr = root.optJSONArray("entries") ?: JSONArray()
        for (i in 0 until entryArr.length()) {
            val o = entryArr.getJSONObject(i)
            val itemId = itemIds[o.optLong("item")] ?: continue
            entries += Entry(
                itemId = itemId,
                day = parseDay(o.optString("day")),
                value = if (o.isNull("value") || !o.has("value")) null else o.optDouble("value").takeIf { !it.isNaN() },
                skipped = o.optBoolean("skipped", false),
                note = if (o.isNull("note")) null else o.optString("note").ifEmpty { null },
            )
        }
        val notes = mutableListOf<DayNote>()
        val noteArr = root.optJSONArray("dayNotes") ?: JSONArray()
        for (i in 0 until noteArr.length()) {
            val o = noteArr.getJSONObject(i)
            notes += DayNote(
                day = parseDay(o.optString("day")),
                energy = o.optString("energy"),
                drain = o.optString("drain"),
                tomorrow = o.optString("tomorrow"),
                free = o.optString("free"),
            )
        }
        val m = root.optJSONObject("money") ?: JSONObject()
        val catIds = mutableMapOf<Long, Long>()
        val cats = mutableListOf<MoneyCategory>()
        val catArr = m.optJSONArray("categories") ?: JSONArray()
        for (i in 0 until catArr.length()) {
            val o = catArr.getJSONObject(i)
            val id = (i + 1).toLong()
            catIds[o.optLong("id", id)] = id
            cats += MoneyCategory(
                id = id,
                name = o.optString("name").ifBlank { "Categoria ${i + 1}" },
                icon = o.optString("icon").ifEmpty { "💸" },
                colorIndex = o.optInt("colorIndex", 0).coerceIn(0, 7),
                budget = optDouble(o, "budget"),
                position = o.optInt("position", i),
                archived = o.optBoolean("archived", false),
            )
        }
        val accIds = mutableMapOf<Long, Long>()
        val accounts = mutableListOf<MoneyAccount>()
        val accArr = m.optJSONArray("accounts") ?: JSONArray()
        for (i in 0 until accArr.length()) {
            val o = accArr.getJSONObject(i)
            val id = (i + 1).toLong()
            accIds[o.optLong("id", id)] = id
            accounts += MoneyAccount(
                id = id,
                name = o.optString("name").ifBlank { "Caixinha ${i + 1}" },
                icon = o.optString("icon").ifEmpty { "🏦" },
                targetMonths = optLong(o, "targetMonths")?.toInt(),
                position = o.optInt("position", i),
                archived = o.optBoolean("archived", false),
            )
        }
        val balances = mutableListOf<AccountBalance>()
        val balArr = m.optJSONArray("balances") ?: JSONArray()
        for (i in 0 until balArr.length()) {
            val o = balArr.getJSONObject(i)
            val acc = optLong(o, "account")?.let { accIds[it] } ?: continue
            val value = o.optDouble("value")
            if (value.isNaN()) continue
            balances += AccountBalance(acc, parseDay(o.optString("day")), value)
        }
        val recIds = mutableMapOf<Long, Long>()
        val rec = mutableListOf<Recurring>()
        val recArr = m.optJSONArray("recurring") ?: JSONArray()
        for (i in 0 until recArr.length()) {
            val o = recArr.getJSONObject(i)
            val id = (i + 1).toLong()
            recIds[o.optLong("id", id)] = id
            rec += Recurring(
                id = id,
                name = o.optString("name"),
                kind = enumOr(o.optString("kind"), MoneyKind.Expense),
                amount = o.optDouble("amount", 0.0),
                categoryId = optLong(o, "category")?.let { catIds[it] },
                dayOfMonth = o.optInt("dayOfMonth", 1).coerceIn(1, 31),
                active = o.optBoolean("active", true),
                lastMonth = o.optInt("lastMonth", 0),
                accountId = optLong(o, "account")?.let { accIds[it] },
            )
        }
        val money = mutableListOf<MoneyEntry>()
        val moneyArr = m.optJSONArray("entries") ?: JSONArray()
        for (i in 0 until moneyArr.length()) {
            val o = moneyArr.getJSONObject(i)
            val amount = o.optDouble("amount")
            if (amount.isNaN()) continue
            money += MoneyEntry(
                id = (i + 1).toLong(),
                day = parseDay(o.optString("day")),
                kind = enumOr(o.optString("kind"), MoneyKind.Expense),
                amount = amount,
                categoryId = optLong(o, "category")?.let { catIds[it] },
                description = o.optString("description"),
                payment = o.optString("payment"),
                installmentGroup = optLong(o, "installmentGroup"),
                installment = o.optInt("installment", 0),
                installments = o.optInt("installments", 0),
                recurringId = optLong(o, "recurring")?.let { recIds[it] },
                confirmed = o.optBoolean("confirmed", true),
                accountId = optLong(o, "account")?.let { accIds[it] },
            )
        }
        val wealth = mutableListOf<WealthSnapshot>()
        val wArr = m.optJSONArray("wealth") ?: JSONArray()
        for (i in 0 until wArr.length()) {
            val o = wArr.getJSONObject(i)
            wealth += WealthSnapshot(parseDay(o.optString("day")), o.optDouble("value", 0.0))
        }
        val st = root.optJSONObject("stoic") ?: JSONObject()
        fun arr(k: String) = st.optJSONArray(k) ?: JSONArray()
        val reviews = mutableListOf<Review>()
        val rArr = arr("reviews")
        for (i in 0 until rArr.length()) {
            val o = rArr.getJSONObject(i)
            reviews += Review(
                day = parseDay(o.optString("day")),
                kind = enumOr(o.optString("kind"), ReviewKind.Evening),
                intention = o.optString("intention"), obstacle = o.optString("obstacle"), response = o.optString("response"),
                good = o.optString("good"), bad = o.optString("bad"), missed = o.optString("missed"),
                outcome = if (o.isNull("outcome")) null else ObstacleOutcome.entries.firstOrNull { it.name == o.optString("outcome") },
                savedAt = o.optLong("savedAt", 0),
            )
        }
        val favorites = mutableListOf<FavoriteQuote>()
        val fArr = arr("favorites")
        for (i in 0 until fArr.length()) {
            val o = fArr.getJSONObject(i)
            favorites += FavoriteQuote(o.optInt("quote"), parseDay(o.optString("day")))
        }
        val control = mutableListOf<ControlNote>()
        val cArr = arr("control")
        for (i in 0 until cArr.length()) {
            val o = cArr.getJSONObject(i)
            control += ControlNote(id = (i + 1).toLong(), day = parseDay(o.optString("day")), text = o.optString("text"), mine = o.optString("mine"), notMine = o.optString("notMine"))
        }
        val weekly = mutableListOf<WeeklyReview>()
        val wkArr = arr("weekly")
        for (i in 0 until wkArr.length()) {
            val o = wkArr.getJSONObject(i)
            weekly += WeeklyReview(
                parseDay(o.optString("weekStart")), o.optString("win"), o.optString("fail"), o.optString("rule"),
                if (o.isNull("score") || !o.has("score")) null else o.optInt("score"),
            )
        }
        val rd = root.optJSONObject("reading") ?: JSONObject()
        fun rarr(k: String) = rd.optJSONArray(k) ?: JSONArray()
        val bookIds = mutableMapOf<Long, Long>()
        val books = mutableListOf<Book>()
        val bArr = rarr("books")
        for (i in 0 until bArr.length()) {
            val o = bArr.getJSONObject(i)
            val id = (i + 1).toLong()
            bookIds[o.optLong("id", id)] = id
            fun optDay(k: String) = if (!o.has(k) || o.isNull(k)) null else o.optString(k).takeIf { it.isNotEmpty() }?.let(::parseDay)
            books += Book(
                id = id,
                title = o.optString("title").ifBlank { "Livro ${i + 1}" },
                author = o.optString("author"),
                pages = o.optInt("pages", 0).coerceAtLeast(0),
                currentPage = o.optInt("currentPage", 0).coerceAtLeast(0),
                status = enumOr(o.optString("status"), BookStatus.Want),
                colorIndex = o.optInt("colorIndex", 1).coerceIn(0, 7),
                addedDay = optDay("addedDay") ?: LocalDate.now().toEpochDay(),
                startedDay = optDay("startedDay"),
                finishedDay = optDay("finishedDay"),
                rating = optLong(o, "rating")?.toInt()?.coerceIn(1, 5),
                review = o.optString("review"),
                position = o.optInt("position", i),
                isbn = o.optString("isbn"),
                cover = o.optString("cover").takeIf { it.startsWith("https://") }.orEmpty(),
            )
        }
        val sessions = mutableListOf<ReadingSession>()
        val sArr = rarr("sessions")
        for (i in 0 until sArr.length()) {
            val o = sArr.getJSONObject(i)
            sessions += ReadingSession(
                id = (i + 1).toLong(),
                bookId = optLong(o, "book")?.let { bookIds[it] },
                day = parseDay(o.optString("day")),
                seconds = o.optInt("seconds", 0).coerceAtLeast(0),
                pages = o.optInt("pages", 0).coerceAtLeast(0),
                endPage = optLong(o, "endPage")?.toInt(),
                timed = o.optBoolean("timed", false),
                startedAt = o.optLong("startedAt", 0),
            )
        }
        val bookNotes = mutableListOf<BookNote>()
        val nArr = rarr("notes")
        for (i in 0 until nArr.length()) {
            val o = nArr.getJSONObject(i)
            val text = o.optString("text").trim()
            if (text.isEmpty()) continue
            bookNotes += BookNote(
                id = (i + 1).toLong(),
                bookId = optLong(o, "book")?.let { bookIds[it] },
                day = parseDay(o.optString("day")),
                kind = enumOr(o.optString("kind"), NoteKind.Insight),
                text = text,
                page = optLong(o, "page")?.toInt(),
                favorite = o.optBoolean("favorite", false),
                daily = o.optBoolean("daily", false),
            )
        }
        val goals = rd.optJSONObject("goals")?.let { g ->
            val d = ReadingGoals()
            ReadingGoals(
                dailyMinutes = g.optInt("dailyMinutes", d.dailyMinutes).coerceAtLeast(0),
                weeklyMinutes = g.optInt("weeklyMinutes", d.weeklyMinutes).coerceAtLeast(0),
                yearBooks = g.optInt("yearBooks", d.yearBooks).coerceAtLeast(0),
            )
        }
        val body = readBody(root)
        val mind = readMind(root)
        val prod = readProd(root, areaIds)
        val study = readStudy(root, areaIds)
        val (wishes, subscriptions) = readPlan(root, accIds, catIds)
        val train = readTrain(root)
        return Content(
            areas, items, entries.distinctBy { it.itemId to it.day }, notes.distinctBy { it.day },
            moneyCategories = cats, money = money, recurring = rec, wealth = wealth.distinctBy { it.day },
            accounts = accounts, balances = balances.distinctBy { it.accountId to it.day },
            reviews = reviews.distinctBy { it.day to it.kind }, favorites = favorites.distinctBy { it.quoteId },
            control = control, weekly = weekly.distinctBy { it.weekStart },
            books = books, sessions = sessions, bookNotes = bookNotes, readingGoals = goals,
            water = body.water, sleep = body.sleep, fasts = body.fasts, bodyGoals = body.goals,
            moods = mind.moods, gratitude = mind.gratitude, breath = mind.breath,
            projects = prod.projects, tasks = prod.tasks, pomodoros = prod.pomodoros, weekPlans = prod.plans,
            decks = study.decks, cards = study.cards, courses = study.courses, studySessions = study.sessions, languages = study.languages,
            wishes = wishes, subscriptions = subscriptions,
            areaGoals = readGoals(root, areaIds, itemIds),
            workouts = train.workouts, workoutSets = train.sets, measures = train.measures, practices = train.practices, photos = body.photos,
            settings = root.optJSONObject("settings")?.let { BackupSettings.read(it, areaIds, itemIds) },
        )
    }

    private fun optDouble(o: JSONObject, key: String): Double? =
        if (!o.has(key) || o.isNull(key)) null else o.optDouble(key).takeIf { !it.isNaN() }

    private fun optLong(o: JSONObject, key: String): Long? =
        if (!o.has(key) || o.isNull(key)) null else o.optLong(key)

    internal inline fun <reified T : Enum<T>> enumOr(name: String, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default

    internal fun parseDay(s: String): Long = try {
        LocalDate.parse(s).toEpochDay()
    } catch (e: Exception) {
        throw IllegalArgumentException("Data inválida no backup: \"$s\".")
    }

    private fun parseColor(s: String): Int {
        val hex = s.removePrefix("#")
        val v = hex.toLongOrNull(16) ?: return 0
        return colorIndexFromArgb(if (hex.length <= 6) v or 0xFF000000L else v)
    }
}
