package com.example.smarthomelauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.smarthomelauncher.overlay.SidebarService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED &&
            Settings.canDrawOverlays(context)) {
            ContextCompat.startForegroundService(context,
                Intent(context, SidebarService::class.java))
        }
    }
}
