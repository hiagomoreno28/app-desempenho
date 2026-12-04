package com.hiago.habitos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.hiago.habitos.ui.HabitosNav
import com.hiago.habitos.ui.theme.HabitosTheme

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { HabitosTheme { HabitosNav(vm) } }
    }

    override fun onResume() {
        super.onResume()
        // o app pode ficar aberto de um dia para o outro: atualiza o "hoje"
        vm.refreshToday()
    }
}
