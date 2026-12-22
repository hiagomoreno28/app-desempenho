package com.hiago.desempenho

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.hiago.desempenho.data.AppLock
import com.hiago.desempenho.ui.AppNav
import com.hiago.desempenho.ui.LockScreen
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** FragmentActivity (e não só ComponentActivity) porque o BiometricPrompt da digital precisa. */
class MainActivity : FragmentActivity() {
    private val vm: MainViewModel by viewModels()
    private val prefs get() = (application as DesempenhoApp).prefs
    private val locked = mutableStateOf(false)
    /** Lembrete tocado, à espera de a tela dele abrir (depois do PIN, se houver). */
    private val opened = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // reaberto pela lista de recentes, o Android repete o intent antigo: aí não vale
        val fromHistory = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !fromHistory) opened.value = intent.getStringExtra(Reminders.EXTRA_OPEN)
        addOnNewIntentListener { i -> i.getStringExtra(Reminders.EXTRA_OPEN)?.let { opened.value = it } }
        setContent {
            val theme by prefs.theme.collectAsStateWithLifecycle()
            val accent by prefs.accent.collectAsStateWithLifecycle()
            val lockHash by prefs.lockHash.collectAsStateWithLifecycle()
            val useBio by prefs.lockBiometric.collectAsStateWithLifecycle()
            LaunchedEffect(lockHash) { hideInRecents(lockHash != null) }
            DesempenhoTheme(theme, accent) {
                if (locked.value && lockHash != null) {
                    val canBio = useBio && biometricReady()
                    LaunchedEffect(Unit) { if (canBio) askBiometric() }
                    Surface(Modifier.fillMaxSize()) {
                        LockScreen(prefs, canBio, onBiometric = ::askBiometric, onUnlock = ::unlock)
                    }
                } else {
                    AppNav(vm, prefs, opened.value, onOpened = { opened.value = null })
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // aberto sem bloqueio conta como desbloqueado: ligar o PIN depois não tranca na mesma hora
        if (prefs.lockHash.value == null) unlockedOnce = true
        if (!unlockedOnce || AppLock.shouldLock(true, leftAt, System.currentTimeMillis())) {
            locked.value = prefs.lockHash.value != null
        }
    }

    override fun onResume() {
        super.onResume()
        // o app pode ficar aberto de um dia para o outro: atualiza o "hoje"
        vm.refreshToday()
    }

    override fun onStop() {
        // o widget do placar acompanha o que foi marcado no app
        lifecycleScope.launch { com.hiago.desempenho.widget.PlacarWidget.refresh(applicationContext) }
        super.onStop()
        if (!isChangingConfigurations && !locked.value) leftAt = System.currentTimeMillis()
    }

    private fun unlock() {
        locked.value = false
        unlockedOnce = true
        leftAt = null
    }

    /** Com o bloqueio ligado a tela some da lista de apps recentes. */
    private fun hideInRecents(hide: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(!hide)
        } else if (hide) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun biometricReady(): Boolean =
        BiometricManager.from(this).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS

    private fun askBiometric() {
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    prefs.setLockFailures(0, 0)
                    unlock()
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Desbloquear o Desempenho")
            .setNegativeButtonText("Usar PIN")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .build()
        prompt.authenticate(info)
    }

    private companion object {
        /** Valem para o processo todo: abrir de novo depois de fechar o app pede o PIN. */
        var unlockedOnce = false
        var leftAt: Long? = null
    }
}
