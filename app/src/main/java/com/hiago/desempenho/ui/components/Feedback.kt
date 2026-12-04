package com.hiago.desempenho.ui.components

import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

/** Vibrações curtas do plano (Microinterações). */
class Haptics(private val view: View) {
    /** Toque leve: desmarcar, + ou − no contador. */
    fun tick() { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }

    /** Confirmação curta: marcar feito, bater a meta. */
    fun confirm() {
        val c = if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
        view.performHapticFeedback(c)
    }

    /** Confirmação dupla: dia completo, marco de sequência. */
    fun celebrate() {
        confirm()
        view.postDelayed({ confirm() }, 120)
    }
}

@Composable
fun rememberHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) { Haptics(view) }
}

/** true quando o Android está com "remover animações" ligado. */
@Composable
fun animationsOff(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}
