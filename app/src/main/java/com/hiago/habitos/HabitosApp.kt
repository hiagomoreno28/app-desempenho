package com.hiago.habitos

import android.app.Application
import com.hiago.habitos.data.HabitDatabase

class HabitosApp : Application() {
    val db: HabitDatabase by lazy { HabitDatabase.create(this) }
}
