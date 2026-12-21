package com.hiago.desempenho

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.hiago.desempenho.data.Backup
import com.hiago.desempenho.data.BackupFile
import com.hiago.desempenho.data.Body
import com.hiago.desempenho.ui.body.BodyPhotos
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Backup: monta o arquivo e, quando a pessoa escolhe um lugar, salva por cima dele uma vez por dia.
 * O lugar é um arquivo (não uma pasta) porque o Google Drive só deixa outros apps escolherem arquivos.
 */
object AutoBackup {
    private const val WORK = "backup-diario"
    private const val FLAGS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    /** De tarde: fora do silêncio da noite, para o aviso de falha poder aparecer. */
    private const val HOUR = 13 * 60
    private val lock = Mutex()

    suspend fun content(app: DesempenhoApp): Backup.Content {
        val dao = app.db.dao()
        val prefs = app.prefs
        return Backup.Content(
            dao.allAreasOnce(), dao.allItemsOnce(), dao.allEntriesOnce(), dao.allDayNotesOnce(),
            moneyCategories = dao.allMoneyCategoriesOnce(),
            money = dao.allMoneyEntriesOnce(),
            recurring = dao.allRecurringOnce(),
            wealth = dao.allWealthOnce(),
            accounts = dao.allAccountsOnce(),
            balances = dao.allBalancesOnce(),
            reviews = dao.allReviewsOnce(),
            favorites = dao.allFavoritesOnce(),
            control = dao.allControlOnce(),
            weekly = dao.allWeeklyOnce(),
            books = dao.allBooksOnce(),
            sessions = dao.allSessionsOnce(),
            bookNotes = dao.allBookNotesOnce(),
            readingGoals = prefs.readingGoals.value,
            water = dao.allWaterOnce(),
            sleep = dao.allSleepOnce(),
            fasts = dao.allFastsOnce(),
            bodyGoals = prefs.bodyGoals.value,
            moods = dao.allMoodsOnce(),
            gratitude = dao.allGratitudeOnce(),
            breath = dao.allBreathOnce(),
            projects = dao.allProjectsOnce(),
            tasks = dao.allTasksOnce(),
            pomodoros = dao.allPomodorosOnce(),
            weekPlans = dao.allWeekPlansOnce(),
            decks = dao.allDecksOnce(),
            cards = dao.allCardsOnce(),
            courses = dao.allCoursesOnce(),
            studySessions = dao.allStudySessionsOnce(),
            languages = dao.allLanguageEntriesOnce(),
            wishes = dao.allWishesOnce(),
            subscriptions = dao.allSubscriptionsOnce(),
            areaGoals = dao.allAreaGoalsOnce(),
            workouts = dao.allWorkoutsOnce(),
            workoutSets = dao.allWorkoutSetsOnce(),
            measures = dao.allMeasuresOnce(),
            practices = dao.allPracticesOnce(),
            photos = if (prefs.backupPhotos.value) dao.allPhotosOnce() else emptyList(),
            settings = prefs.exportSettings(),
        )
    }

    /** Salva em [uri]. O arquivo é montado inteiro antes de tocar no destino. */
    suspend fun save(app: DesempenhoApp, uri: Uri) = lock.withLock {
        val c = content(app)
        withContext(Dispatchers.IO) {
            val tmp = File(app.cacheDir, "backup.zip")
            try {
                BackupFile.write(tmp.outputStream(), Backup.toJson(c, LocalDate.now()), c.photos.map { BodyPhotos.file(app, it.file) })
                val out = app.contentResolver.openOutputStream(uri, "wt") ?: error("não foi possível abrir o arquivo")
                out.use { o -> tmp.inputStream().use { it.copyTo(o) } }
            } finally {
                tmp.delete()
            }
        }
        app.prefs.setLastBackup(LocalDate.now().toEpochDay())
    }

    /** Guarda a permissão do arquivo escolhido, salva agora e agenda os próximos dias. */
    suspend fun turnOn(app: DesempenhoApp, uri: Uri) {
        app.contentResolver.takePersistableUriPermission(uri, FLAGS)
        try {
            save(app, uri)
        } catch (e: Exception) {
            if (app.prefs.autoBackup.value != uri.toString()) release(app, uri)
            throw e
        }
        app.prefs.autoBackup.value?.takeIf { it != uri.toString() }?.let { release(app, Uri.parse(it)) }
        app.prefs.setAutoBackup(uri.toString())
        app.prefs.setAutoBackupFailed(false)
        schedule(app)
    }

    fun turnOff(app: DesempenhoApp) {
        WorkManager.getInstance(app).cancelUniqueWork(WORK)
        app.prefs.autoBackup.value?.let { release(app, Uri.parse(it)) }
        app.prefs.setAutoBackup(null)
        app.prefs.setAutoBackupFailed(false)
    }

    private fun release(context: Context, uri: Uri) {
        runCatching { context.contentResolver.releasePersistableUriPermission(uri, FLAGS) }
    }

    /** Garante o trabalho diário (não mexe no que já está agendado). */
    fun schedule(app: DesempenhoApp) {
        if (app.prefs.autoBackup.value == null) return
        val now = LocalDateTime.now()
        val request = PeriodicWorkRequestBuilder<BackupWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(Duration.between(now, Body.nextDaily(now, HOUR)).toMinutes(), TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(app).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }
}

class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as DesempenhoApp
        val uri = app.prefs.autoBackup.value ?: return Result.success()
        return try {
            AutoBackup.save(app, Uri.parse(uri))
            app.prefs.setAutoBackupFailed(false)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (runAttemptCount < 3) return Result.retry()
            app.prefs.setAutoBackupFailed(true)
            Reminders.notify(app, Reminders.BACKUP, "O backup automático falhou", "Abra Ajustes › Backup e dados e escolha o arquivo de novo.")
            Result.failure()
        }
    }
}
