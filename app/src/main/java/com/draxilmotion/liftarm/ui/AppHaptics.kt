package com.draxilmotion.liftarm.ui

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

object AppHaptics {
    @Volatile
    var enabled: Boolean = true
}

class GatedHapticFeedback(private val real: HapticFeedback) : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        if (AppHaptics.enabled) real.performHapticFeedback(hapticFeedbackType)
    }
}

