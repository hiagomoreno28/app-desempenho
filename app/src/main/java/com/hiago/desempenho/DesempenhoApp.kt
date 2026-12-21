package com.hiago.desempenho

import android.app.Application
import com.hiago.desempenho.data.AppDatabase

class DesempenhoApp : Application() {
    val db: AppDatabase by lazy { AppDatabase.create(this) }
    val prefs: Prefs by lazy { Prefs(this) }

    override fun onCreate() {
        super.onCreate()
        // garante os lembretes agendados (app recém-instalado ou alarmes perdidos)
        Reminders.rescheduleAll(this)
        AutoBackup.schedule(this)
    }
}
