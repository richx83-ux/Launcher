package com.easyhome.launcher.notices

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/** Opens the phone overview when the home Recents button is tapped. */
class RecentsAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        instance = this
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    companion object {
        @Volatile
        private var instance: RecentsAccessibilityService? = null

        fun openRecents(): Boolean {
            val service = instance ?: return false
            return service.performGlobalAction(GLOBAL_ACTION_RECENTS)
        }
    }
}
