package com.hiago.desempenho

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hiago.desempenho.ui.AppNav
import com.hiago.desempenho.ui.theme.DesempenhoTheme

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = (application as DesempenhoApp).prefs
        setContent {
            val theme by prefs.theme.collectAsStateWithLifecycle()
            DesempenhoTheme(theme) { AppNav(vm, prefs) }
        }
    }

    override fun onResume() {
        super.onResume()
        // o app pode ficar aberto de um dia para o outro: atualiza o "hoje"
        vm.refreshToday()
    }
}
