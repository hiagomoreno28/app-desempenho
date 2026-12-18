package com.hiago.desempenho.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // --- áreas ---
    @Query("SELECT * FROM areas ORDER BY position, id")
    fun areas(): Flow<List<Area>>

    @Insert
    suspend fun insertArea(area: Area): Long

    @Update
    suspend fun updateArea(area: Area)

    @Update
    suspend fun updateAreas(areas: List<Area>)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM areas")
    suspend fun nextAreaPosition(): Int

    @Query("UPDATE items SET areaId = NULL WHERE areaId = :areaId")
    suspend fun detachItems(areaId: Long)

    @Delete
    suspend fun deleteArea(area: Area)

    // --- itens ---
    @Query("SELECT * FROM items ORDER BY position, id")
    fun items(): Flow<List<Item>>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM items")
    suspend fun nextItemPosition(): Int

    @Insert
    suspend fun insertItem(item: Item): Long

    @Update
    suspend fun updateItem(item: Item)

    @Update
    suspend fun updateItems(items: List<Item>)

    @Delete
    suspend fun deleteItem(item: Item)

    // --- registros ---
    @Query("SELECT * FROM entries")
    fun entries(): Flow<List<Entry>>

    @Query("SELECT * FROM entries WHERE itemId = :itemId AND day = :day")
    suspend fun entry(itemId: Long, day: Long): Entry?

    @Upsert
    suspend fun upsertEntry(entry: Entry)

    @Query("DELETE FROM entries WHERE itemId = :itemId AND day = :day")
    suspend fun deleteEntry(itemId: Long, day: Long)

    // --- nota do dia ---
    @Query("SELECT * FROM day_notes")
    fun dayNotes(): Flow<List<DayNote>>

    @Upsert
    suspend fun upsertDayNote(note: DayNote)

    @Query("DELETE FROM day_notes WHERE day = :day")
    suspend fun deleteDayNote(day: Long)

    // --- backup ---
    @Query("SELECT * FROM areas ORDER BY position, id")
    suspend fun allAreasOnce(): List<Area>

    @Query("SELECT * FROM items ORDER BY position, id")
    suspend fun allItemsOnce(): List<Item>

    @Query("SELECT * FROM entries ORDER BY itemId, day")
    suspend fun allEntriesOnce(): List<Entry>

    /** Registros a partir de um dia (widget: só a última semana). */
    @Query("SELECT * FROM entries WHERE day >= :from")
    suspend fun entriesSince(from: Long): List<Entry>

    @Query("SELECT * FROM day_notes ORDER BY day")
    suspend fun allDayNotesOnce(): List<DayNote>

    @Query("DELETE FROM entries")
    suspend fun deleteAllEntries()

    @Query("DELETE FROM items")
    suspend fun deleteAllItems()

    @Query("DELETE FROM areas")
    suspend fun deleteAllAreas()

    @Query("DELETE FROM day_notes")
    suspend fun deleteAllDayNotes()

    @Insert
    suspend fun insertAreas(areas: List<Area>)

    @Insert
    suspend fun insertItems(items: List<Item>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<Entry>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDayNotes(notes: List<DayNote>)

    // --- dinheiro ---
    @Query("SELECT * FROM money_categories ORDER BY position, id")
    fun moneyCategories(): Flow<List<MoneyCategory>>

    @Query("SELECT * FROM money_entries ORDER BY day DESC, id DESC")
    fun moneyEntries(): Flow<List<MoneyEntry>>

    @Query("SELECT * FROM money_recurring ORDER BY dayOfMonth, id")
    fun recurring(): Flow<List<Recurring>>

    @Query("SELECT * FROM money_wealth ORDER BY day")
    fun wealth(): Flow<List<WealthSnapshot>>

    @Query("SELECT COUNT(*) FROM money_categories")
    suspend fun moneyCategoryCount(): Int

    @Insert
    suspend fun insertMoneyCategories(categories: List<MoneyCategory>)

    @Upsert
    suspend fun upsertMoneyCategory(category: MoneyCategory)

    @Update
    suspend fun updateMoneyCategories(categories: List<MoneyCategory>)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM money_categories")
    suspend fun nextMoneyCategoryPosition(): Int

    @Insert
    suspend fun insertMoneyEntries(entries: List<MoneyEntry>): List<Long>

    @Upsert
    suspend fun upsertMoneyEntry(entry: MoneyEntry)

    @Query("DELETE FROM money_entries WHERE id = :id")
    suspend fun deleteMoneyEntry(id: Long)

    @Query("DELETE FROM money_entries WHERE installmentGroup = :group")
    suspend fun deleteInstallmentGroup(group: Long)

    @Query("SELECT COALESCE(MAX(installmentGroup), 0) + 1 FROM money_entries")
    suspend fun nextInstallmentGroup(): Long

    @Upsert
    suspend fun upsertRecurring(r: Recurring)

    @Insert
    suspend fun insertRecurringOne(r: Recurring): Long

    @Update
    suspend fun updateRecurring(list: List<Recurring>)

    @Query("DELETE FROM money_recurring WHERE id = :id")
    suspend fun deleteRecurring(id: Long)

    @Query("SELECT * FROM money_recurring")
    suspend fun allRecurringOnce(): List<Recurring>

    @Upsert
    suspend fun upsertWealth(w: WealthSnapshot)

    @Query("DELETE FROM money_wealth WHERE day = :day")
    suspend fun deleteWealth(day: Long)

    @Query("SELECT * FROM money_categories ORDER BY position, id")
    suspend fun allMoneyCategoriesOnce(): List<MoneyCategory>

    @Query("SELECT * FROM money_entries ORDER BY day, id")
    suspend fun allMoneyEntriesOnce(): List<MoneyEntry>

    @Query("SELECT * FROM money_wealth ORDER BY day")
    suspend fun allWealthOnce(): List<WealthSnapshot>

    @Query("DELETE FROM money_categories")
    suspend fun deleteAllMoneyCategories()

    @Query("DELETE FROM money_entries")
    suspend fun deleteAllMoneyEntries()

    @Query("DELETE FROM money_recurring")
    suspend fun deleteAllRecurring()

    @Query("DELETE FROM money_wealth")
    suspend fun deleteAllWealth()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurring(list: List<Recurring>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWealth(list: List<WealthSnapshot>)

    // ---------- caixinhas ----------

    @Query("SELECT * FROM money_accounts ORDER BY position, id")
    fun accounts(): Flow<List<MoneyAccount>>

    @Query("SELECT * FROM money_balances ORDER BY day")
    fun balances(): Flow<List<AccountBalance>>

    @Query("SELECT COUNT(*) FROM money_accounts")
    suspend fun accountCount(): Int

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM money_accounts")
    suspend fun nextAccountPosition(): Int

    @Upsert
    suspend fun upsertAccount(a: MoneyAccount)

    @Insert
    suspend fun insertAccountOne(a: MoneyAccount): Long

    @Query("DELETE FROM money_accounts WHERE id = :id")
    suspend fun deleteAccount(id: Long)

    @Query("DELETE FROM money_balances WHERE accountId = :id")
    suspend fun deleteBalancesOf(id: Long)

    @Query("UPDATE money_entries SET accountId = NULL WHERE accountId = :id")
    suspend fun detachEntries(id: Long)

    @Query("UPDATE money_recurring SET accountId = NULL WHERE accountId = :id")
    suspend fun detachRecurring(id: Long)

    @Upsert
    suspend fun upsertBalance(b: AccountBalance)

    @Query("SELECT * FROM money_accounts ORDER BY position, id")
    suspend fun allAccountsOnce(): List<MoneyAccount>

    @Query("SELECT * FROM money_balances ORDER BY day")
    suspend fun allBalancesOnce(): List<AccountBalance>

    @Query("DELETE FROM money_accounts")
    suspend fun deleteAllAccounts()

    @Query("DELETE FROM money_balances")
    suspend fun deleteAllBalances()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccounts(list: List<MoneyAccount>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBalances(list: List<AccountBalance>)

    // ---------- estoico ----------

    @Query("SELECT * FROM stoic_reviews ORDER BY day DESC, kind")
    fun reviews(): Flow<List<Review>>

    @Upsert
    suspend fun upsertReview(r: Review)

    @Query("DELETE FROM stoic_reviews WHERE day = :day AND kind = :kind")
    suspend fun deleteReview(day: Long, kind: ReviewKind)

    @Query("SELECT * FROM stoic_favorites ORDER BY savedDay DESC")
    fun favorites(): Flow<List<FavoriteQuote>>

    @Upsert
    suspend fun upsertFavorite(f: FavoriteQuote)

    @Query("DELETE FROM stoic_favorites WHERE quoteId = :id")
    suspend fun deleteFavorite(id: Int)

    @Query("SELECT * FROM stoic_control ORDER BY day DESC, id DESC")
    fun controlNotes(): Flow<List<ControlNote>>

    @Upsert
    suspend fun upsertControl(c: ControlNote)

    @Query("DELETE FROM stoic_control WHERE id = :id")
    suspend fun deleteControl(id: Long)

    @Query("SELECT * FROM stoic_weekly ORDER BY weekStart DESC")
    fun weeklyReviews(): Flow<List<WeeklyReview>>

    @Upsert
    suspend fun upsertWeekly(w: WeeklyReview)

    @Query("SELECT * FROM stoic_reviews")
    suspend fun allReviewsOnce(): List<Review>

    @Query("SELECT * FROM stoic_favorites")
    suspend fun allFavoritesOnce(): List<FavoriteQuote>

    @Query("SELECT * FROM stoic_control")
    suspend fun allControlOnce(): List<ControlNote>

    @Query("SELECT * FROM stoic_weekly")
    suspend fun allWeeklyOnce(): List<WeeklyReview>

    @Query("DELETE FROM stoic_reviews")
    suspend fun deleteAllReviews()

    @Query("DELETE FROM stoic_favorites")
    suspend fun deleteAllFavorites()

    @Query("DELETE FROM stoic_control")
    suspend fun deleteAllControl()

    @Query("DELETE FROM stoic_weekly")
    suspend fun deleteAllWeekly()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviews(list: List<Review>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorites(list: List<FavoriteQuote>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertControl(list: List<ControlNote>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeekly(list: List<WeeklyReview>)

    // ---------- leitura ----------

    @Query("SELECT * FROM books ORDER BY position, id")
    fun books(): Flow<List<Book>>

    @Query("SELECT * FROM reading_sessions ORDER BY day DESC, id DESC")
    fun readingSessions(): Flow<List<ReadingSession>>

    @Query("SELECT * FROM book_notes ORDER BY day DESC, id DESC")
    fun bookNotes(): Flow<List<BookNote>>

    @Insert
    suspend fun insertBook(b: Book): Long

    @Upsert
    suspend fun upsertBook(b: Book)

    @Query("DELETE FROM books WHERE id = :id")
    suspend fun deleteBook(id: Long)

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun book(id: Long): Book?

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM books")
    suspend fun nextBookPosition(): Int

    @Upsert
    suspend fun upsertSession(s: ReadingSession)

    @Query("DELETE FROM reading_sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)

    /** Livro apagado: as sessões ficam (o tempo lido continua valendo), sem livro. */
    @Query("UPDATE reading_sessions SET bookId = NULL WHERE bookId = :bookId")
    suspend fun detachSessions(bookId: Long)

    @Query("UPDATE book_notes SET bookId = NULL WHERE bookId = :bookId")
    suspend fun detachNotes(bookId: Long)

    @Upsert
    suspend fun upsertBookNote(n: BookNote)

    @Query("DELETE FROM book_notes WHERE id = :id")
    suspend fun deleteBookNote(id: Long)

    @Query("SELECT * FROM books")
    suspend fun allBooksOnce(): List<Book>

    @Query("SELECT * FROM reading_sessions")
    suspend fun allSessionsOnce(): List<ReadingSession>

    @Query("SELECT * FROM book_notes")
    suspend fun allBookNotesOnce(): List<BookNote>

    @Query("DELETE FROM books")
    suspend fun deleteAllBooks()

    @Query("DELETE FROM reading_sessions")
    suspend fun deleteAllSessions()

    @Query("DELETE FROM book_notes")
    suspend fun deleteAllBookNotes()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(list: List<Book>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(list: List<ReadingSession>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookNotes(list: List<BookNote>)

    // ---------- corpo ----------

    @Query("SELECT * FROM body_water ORDER BY day DESC")
    fun water(): Flow<List<WaterDay>>

    @Query("SELECT * FROM body_water WHERE day = :day")
    suspend fun waterOn(day: Long): WaterDay?

    @Upsert
    suspend fun upsertWater(w: WaterDay)

    @Query("DELETE FROM body_water WHERE day = :day")
    suspend fun deleteWater(day: Long)

    @Query("SELECT * FROM body_sleep ORDER BY day DESC")
    fun sleep(): Flow<List<SleepLog>>

    @Upsert
    suspend fun upsertSleep(s: SleepLog)

    @Query("DELETE FROM body_sleep WHERE day = :day")
    suspend fun deleteSleep(day: Long)

    @Query("SELECT * FROM body_fasts ORDER BY startAt DESC")
    fun fasts(): Flow<List<Fast>>

    @Query("SELECT * FROM body_fasts WHERE endAt IS NULL ORDER BY startAt DESC LIMIT 1")
    suspend fun runningFast(): Fast?

    @Upsert
    suspend fun upsertFast(f: Fast)

    @Query("DELETE FROM body_fasts WHERE id = :id")
    suspend fun deleteFast(id: Long)

    @Query("SELECT * FROM body_photos ORDER BY day DESC, id DESC")
    fun photos(): Flow<List<BodyPhoto>>

    @Insert
    suspend fun insertPhoto(p: BodyPhoto): Long

    @Upsert
    suspend fun upsertPhoto(p: BodyPhoto)

    @Query("DELETE FROM body_photos WHERE id = :id")
    suspend fun deletePhoto(id: Long)

    @Query("SELECT * FROM body_water")
    suspend fun allWaterOnce(): List<WaterDay>

    @Query("SELECT * FROM body_sleep")
    suspend fun allSleepOnce(): List<SleepLog>

    @Query("SELECT * FROM body_fasts")
    suspend fun allFastsOnce(): List<Fast>

    @Query("DELETE FROM body_water")
    suspend fun deleteAllWater()

    @Query("DELETE FROM body_sleep")
    suspend fun deleteAllSleep()

    @Query("DELETE FROM body_fasts")
    suspend fun deleteAllFasts()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWater(list: List<WaterDay>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSleep(list: List<SleepLog>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFasts(list: List<Fast>)

    // ---------- mente ----------

    @Query("SELECT * FROM mind_mood ORDER BY day DESC")
    fun moods(): Flow<List<MoodLog>>

    @Upsert
    suspend fun upsertMood(m: MoodLog)

    @Query("DELETE FROM mind_mood WHERE day = :day")
    suspend fun deleteMood(day: Long)

    @Query("SELECT * FROM mind_gratitude ORDER BY day DESC, id DESC")
    fun gratitude(): Flow<List<Gratitude>>

    @Upsert
    suspend fun upsertGratitude(g: Gratitude)

    @Query("DELETE FROM mind_gratitude WHERE id = :id")
    suspend fun deleteGratitude(id: Long)

    @Query("SELECT * FROM mind_breath ORDER BY day DESC, id DESC")
    fun breath(): Flow<List<BreathSession>>

    @Upsert
    suspend fun upsertBreath(b: BreathSession)

    @Query("DELETE FROM mind_breath WHERE id = :id")
    suspend fun deleteBreath(id: Long)

    @Query("SELECT * FROM mind_mood")
    suspend fun allMoodsOnce(): List<MoodLog>

    @Query("SELECT * FROM mind_gratitude")
    suspend fun allGratitudeOnce(): List<Gratitude>

    @Query("SELECT * FROM mind_breath")
    suspend fun allBreathOnce(): List<BreathSession>

    @Query("DELETE FROM mind_mood")
    suspend fun deleteAllMoods()

    @Query("DELETE FROM mind_gratitude")
    suspend fun deleteAllGratitude()

    @Query("DELETE FROM mind_breath")
    suspend fun deleteAllBreath()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMoods(list: List<MoodLog>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGratitude(list: List<Gratitude>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBreath(list: List<BreathSession>)

    // ---------- produtividade ----------

    @Query("SELECT * FROM projects ORDER BY done, position, id")
    fun projects(): Flow<List<Project>>

    @Query("SELECT * FROM tasks ORDER BY id")
    fun tasks(): Flow<List<Task>>

    @Query("SELECT * FROM pomodoros ORDER BY day DESC, id DESC")
    fun pomodoros(): Flow<List<Pomodoro>>

    @Query("SELECT * FROM week_plans ORDER BY weekStart DESC")
    fun weekPlans(): Flow<List<WeekPlan>>

    @Upsert
    suspend fun upsertProject(p: Project)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM projects")
    suspend fun nextProjectPosition(): Int

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProject(id: Long)

    /** Projeto apagado: as tarefas ficam, soltas. */
    @Query("UPDATE tasks SET projectId = NULL WHERE projectId = :projectId")
    suspend fun detachTasks(projectId: Long)

    @Upsert
    suspend fun upsertTask(t: Task)

    @Upsert
    suspend fun upsertTasks(t: List<Task>)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTask(id: Long)

    @Query("UPDATE pomodoros SET taskId = NULL WHERE taskId = :taskId")
    suspend fun detachPomodoros(taskId: Long)

    @Upsert
    suspend fun upsertPomodoro(p: Pomodoro)

    @Query("DELETE FROM pomodoros WHERE id = :id")
    suspend fun deletePomodoro(id: Long)

    @Upsert
    suspend fun upsertWeekPlan(p: WeekPlan)

    @Query("DELETE FROM week_plans WHERE weekStart = :weekStart")
    suspend fun deleteWeekPlan(weekStart: Long)

    @Query("SELECT * FROM projects")
    suspend fun allProjectsOnce(): List<Project>

    @Query("SELECT * FROM tasks")
    suspend fun allTasksOnce(): List<Task>

    @Query("SELECT * FROM pomodoros")
    suspend fun allPomodorosOnce(): List<Pomodoro>

    @Query("SELECT * FROM week_plans")
    suspend fun allWeekPlansOnce(): List<WeekPlan>

    @Query("DELETE FROM projects")
    suspend fun deleteAllProjects()

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()

    @Query("DELETE FROM pomodoros")
    suspend fun deleteAllPomodoros()

    @Query("DELETE FROM week_plans")
    suspend fun deleteAllWeekPlans()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProjects(list: List<Project>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(list: List<Task>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPomodoros(list: List<Pomodoro>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeekPlans(list: List<WeekPlan>)

    // ---------- estudo ----------

    @Query("SELECT * FROM decks ORDER BY position, id")
    fun decks(): Flow<List<Deck>>

    @Query("SELECT * FROM cards ORDER BY id")
    fun cards(): Flow<List<Card>>

    @Query("SELECT * FROM courses ORDER BY position, id")
    fun courses(): Flow<List<Course>>

    @Query("SELECT * FROM study_sessions ORDER BY day DESC, id DESC")
    fun studySessions(): Flow<List<StudySession>>

    @Query("SELECT * FROM language_entries ORDER BY day DESC, id DESC")
    fun languageEntries(): Flow<List<LanguageEntry>>

    @Upsert
    suspend fun upsertDeck(d: Deck)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM decks")
    suspend fun nextDeckPosition(): Int

    @Query("DELETE FROM decks WHERE id = :id")
    suspend fun deleteDeck(id: Long)

    @Query("DELETE FROM cards WHERE deckId = :deckId")
    suspend fun deleteCardsOf(deckId: Long)

    @Upsert
    suspend fun upsertCard(c: Card)

    @Query("DELETE FROM cards WHERE id = :id")
    suspend fun deleteCard(id: Long)

    @Upsert
    suspend fun upsertCourse(c: Course)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM courses")
    suspend fun nextCoursePosition(): Int

    @Query("DELETE FROM courses WHERE id = :id")
    suspend fun deleteCourse(id: Long)

    @Query("UPDATE study_sessions SET courseId = NULL WHERE courseId = :courseId")
    suspend fun detachStudy(courseId: Long)

    @Upsert
    suspend fun upsertStudySession(s: StudySession)

    @Query("DELETE FROM study_sessions WHERE id = :id")
    suspend fun deleteStudySession(id: Long)

    @Upsert
    suspend fun upsertLanguageEntry(e: LanguageEntry)

    @Query("DELETE FROM language_entries WHERE id = :id")
    suspend fun deleteLanguageEntry(id: Long)

    @Query("SELECT * FROM decks")
    suspend fun allDecksOnce(): List<Deck>

    @Query("SELECT * FROM cards")
    suspend fun allCardsOnce(): List<Card>

    @Query("SELECT * FROM courses")
    suspend fun allCoursesOnce(): List<Course>

    @Query("SELECT * FROM study_sessions")
    suspend fun allStudySessionsOnce(): List<StudySession>

    @Query("SELECT * FROM language_entries")
    suspend fun allLanguageEntriesOnce(): List<LanguageEntry>

    @Query("DELETE FROM decks")
    suspend fun deleteAllDecks()

    @Query("DELETE FROM cards")
    suspend fun deleteAllCards()

    @Query("DELETE FROM courses")
    suspend fun deleteAllCourses()

    @Query("DELETE FROM study_sessions")
    suspend fun deleteAllStudySessions()

    @Query("DELETE FROM language_entries")
    suspend fun deleteAllLanguageEntries()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDecks(list: List<Deck>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCards(list: List<Card>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourses(list: List<Course>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudySessions(list: List<StudySession>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLanguageEntries(list: List<LanguageEntry>)

    // ---------- desejos e assinaturas ----------

    @Query("SELECT * FROM wishes ORDER BY position, id")
    fun wishes(): Flow<List<Wish>>

    @Query("SELECT * FROM subscriptions ORDER BY nextDay, id")
    fun subscriptions(): Flow<List<Subscription>>

    @Upsert
    suspend fun upsertWish(w: Wish)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM wishes")
    suspend fun nextWishPosition(): Int

    @Query("DELETE FROM wishes WHERE id = :id")
    suspend fun deleteWish(id: Long)

    @Upsert
    suspend fun upsertSubscription(s: Subscription)

    @Upsert
    suspend fun upsertSubscriptions(s: List<Subscription>)

    @Query("DELETE FROM subscriptions WHERE id = :id")
    suspend fun deleteSubscription(id: Long)

    @Query("SELECT * FROM wishes")
    suspend fun allWishesOnce(): List<Wish>

    @Query("SELECT * FROM subscriptions")
    suspend fun allSubscriptionsOnce(): List<Subscription>

    @Query("DELETE FROM wishes")
    suspend fun deleteAllWishes()

    @Query("DELETE FROM subscriptions")
    suspend fun deleteAllSubscriptions()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWishes(list: List<Wish>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubscriptions(list: List<Subscription>)

    // ---------- metas com prazo ----------

    @Query("SELECT * FROM area_goals ORDER BY position, id")
    fun areaGoals(): Flow<List<AreaGoal>>

    @Upsert
    suspend fun upsertAreaGoal(g: AreaGoal)

    @Query("DELETE FROM area_goals WHERE id = :id")
    suspend fun deleteAreaGoal(id: Long)

    @Query("SELECT * FROM area_goals")
    suspend fun allAreaGoalsOnce(): List<AreaGoal>

    @Query("DELETE FROM area_goals")
    suspend fun deleteAllAreaGoals()

    @Insert
    suspend fun insertAreaGoals(list: List<AreaGoal>)

    // ---------- treinos, medidas e práticas ----------

    @Query("SELECT * FROM workouts ORDER BY day DESC, id DESC")
    fun workouts(): Flow<List<Workout>>

    @Query("SELECT * FROM workout_sets ORDER BY workoutId, position, id")
    fun workoutSets(): Flow<List<WorkoutSet>>

    @Query("SELECT * FROM body_measures ORDER BY day DESC")
    fun measures(): Flow<List<BodyMeasure>>

    @Query("SELECT * FROM stoic_practices ORDER BY day DESC, id DESC")
    fun practices(): Flow<List<StoicPractice>>

    @Insert
    suspend fun insertWorkout(w: Workout): Long

    @Upsert
    suspend fun upsertWorkout(w: Workout)

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun deleteWorkout(id: Long)

    @Upsert
    suspend fun upsertWorkoutSet(s: WorkoutSet)

    @Query("DELETE FROM workout_sets WHERE id = :id")
    suspend fun deleteWorkoutSet(id: Long)

    @Query("DELETE FROM workout_sets WHERE workoutId = :workoutId")
    suspend fun deleteSetsOf(workoutId: Long)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM workout_sets WHERE workoutId = :workoutId")
    suspend fun nextSetPosition(workoutId: Long): Int

    @Upsert
    suspend fun upsertMeasure(m: BodyMeasure)

    @Query("DELETE FROM body_measures WHERE day = :day")
    suspend fun deleteMeasure(day: Long)

    @Upsert
    suspend fun upsertPractice(p: StoicPractice)

    @Query("DELETE FROM stoic_practices WHERE id = :id")
    suspend fun deletePractice(id: Long)

    @Query("SELECT * FROM workouts")
    suspend fun allWorkoutsOnce(): List<Workout>

    @Query("SELECT * FROM workout_sets")
    suspend fun allWorkoutSetsOnce(): List<WorkoutSet>

    @Query("SELECT * FROM body_measures")
    suspend fun allMeasuresOnce(): List<BodyMeasure>

    @Query("SELECT * FROM stoic_practices")
    suspend fun allPracticesOnce(): List<StoicPractice>

    @Query("DELETE FROM workouts")
    suspend fun deleteAllWorkouts()

    @Query("DELETE FROM workout_sets")
    suspend fun deleteAllWorkoutSets()

    @Query("DELETE FROM body_measures")
    suspend fun deleteAllMeasures()

    @Query("DELETE FROM stoic_practices")
    suspend fun deleteAllPractices()

    @Insert
    suspend fun insertWorkouts(list: List<Workout>)

    @Insert
    suspend fun insertWorkoutSets(list: List<WorkoutSet>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasures(list: List<BodyMeasure>)

    @Insert
    suspend fun insertPractices(list: List<StoicPractice>)
}
