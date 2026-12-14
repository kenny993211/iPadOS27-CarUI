package com.carui.ipados

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class BackAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onServiceConnected() {
        super.onServiceConnected()
        active = this
    }

    override fun onDestroy() {
        if (active === this) active = null
        super.onDestroy()
    }

    companion object {
        @Volatile private var active: BackAccessibilityService? = null
        fun performBack(): Boolean = active?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK) ?: false
    }
}
