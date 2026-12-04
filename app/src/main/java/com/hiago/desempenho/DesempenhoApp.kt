package com.hiago.desempenho

import android.app.Application
import com.hiago.desempenho.data.HabitDatabase

class DesempenhoApp : Application() {
    val db: HabitDatabase by lazy { HabitDatabase.create(this) }
    val prefs: Prefs by lazy { Prefs(this) }
}
