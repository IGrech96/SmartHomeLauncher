package com.example.smarthomelauncher.idle

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.example.smarthomelauncher.overlay.SidebarService

class IdleMonitorAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val userActivity = when (event.eventType) {
            AccessibilityEvent.TYPE_TOUCH_INTERACTION_START,
            AccessibilityEvent.TYPE_VIEW_CLICKED,
            AccessibilityEvent.TYPE_VIEW_SCROLLED,
            AccessibilityEvent.TYPE_GESTURE_DETECTION_START,
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> true
            else -> false
        }
        if (userActivity) {
            try { startService(Intent(this, SidebarService::class.java).setAction(SidebarService.ACTION_ACTIVITY)) }
            catch (_: Exception) { }
        }
    }

    override fun onInterrupt() = Unit
}
