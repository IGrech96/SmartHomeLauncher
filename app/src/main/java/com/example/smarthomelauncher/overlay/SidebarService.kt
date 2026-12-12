package com.example.smarthomelauncher.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.example.smarthomelauncher.MainActivity
import com.example.smarthomelauncher.R

class SidebarService : Service() {
    companion object {
        const val ACTION_REFRESH = "com.example.smarthomelauncher.REFRESH_SIDEBAR"
    }

    private lateinit var windowManager: WindowManager
    private var sidebar: View? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(1001, buildNotification())
        if (Settings.canDrawOverlays(this)) showSidebar()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (Settings.canDrawOverlays(this)) {
            if (intent?.action == ACTION_REFRESH) removeSidebar()
            if (sidebar == null) showSidebar()
        }
        return START_STICKY
    }

    private fun removeSidebar() {
        sidebar?.let {
            try { windowManager.removeView(it) } catch (_: Exception) { }
        }
        sidebar = null
    }

    private fun showSidebar() {
        if (sidebar != null) return
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val prefs = getSharedPreferences("launcher", MODE_PRIVATE)
        val side = prefs.getString("side", "LEFT") ?: "LEFT"
        val amoled = prefs.getString("theme", "SYSTEM") == "AMOLED"
        val isDark = prefs.getString("theme", "SYSTEM") == "DARK" || amoled ||
            (prefs.getString("theme", "SYSTEM") == "SYSTEM" &&
                (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES)
        val backgroundColor = when {
            amoled -> Color.BLACK
            isDark -> Color.argb(242, 28, 30, 36)
            else -> Color.argb(242, 245, 245, 245)
        }
        val foregroundColor = if (isDark) Color.WHITE else Color.BLACK

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(5, 10, 5, 10)
            background = GradientDrawable().apply {
                setColor(backgroundColor)
                cornerRadius = 22f
            }
        }

        addHomeButton(bar, foregroundColor)
        val packages = prefs.getStringSet("apps", emptySet())?.toList().orEmpty()
        packages.forEach { packageName ->
            val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                try {
                    val appInfo = packageManager.getApplicationInfo(packageName, 0)
                    val icon = packageManager.getApplicationIcon(appInfo)
                    val label = packageManager.getApplicationLabel(appInfo).toString()
                    val item = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        setPadding(2, 4, 2, 4)
                        setOnClickListener {
                            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            startActivity(launchIntent)
                        }
                    }
                    val image = ImageView(this).apply {
                        setImageDrawable(icon)
                        scaleType = ImageView.ScaleType.FIT_CENTER
                    }
                    item.addView(image, LinearLayout.LayoutParams(40, 40))
                    val caption = TextView(this).apply {
                        text = label
                        textSize = 9f
                        setTextColor(foregroundColor)
                        gravity = Gravity.CENTER
                        maxLines = 2
                        ellipsize = android.text.TextUtils.TruncateAt.END
                        setPadding(0, 2, 0, 0)
                    }
                    item.addView(caption, LinearLayout.LayoutParams(52, LinearLayout.LayoutParams.WRAP_CONTENT))
                    bar.addView(item, LinearLayout.LayoutParams(56, LinearLayout.LayoutParams.WRAP_CONTENT))
                } catch (_: Exception) { }
            }
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = (if (side == "RIGHT") Gravity.RIGHT else Gravity.LEFT) or Gravity.CENTER_VERTICAL
            x = 8
        }
        sidebar = bar
        windowManager.addView(bar, params)
    }

    private fun addHomeButton(parent: LinearLayout, foregroundColor: Int) {
        val button = ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_view)
            setBackgroundColor(Color.TRANSPARENT)
            setColorFilter(foregroundColor)
            setOnClickListener {
                val home = Intent(this@SidebarService, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
                startActivity(home)
            }
        }
        parent.addView(button, LinearLayout.LayoutParams(52, 48))
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel("sidebar", "Launcher sidebar", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, "sidebar")
                .setContentTitle("Smart Home Launcher")
                .setContentText("Боковая панель активна")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("Smart Home Launcher")
                .setContentText("Боковая панель активна")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build()
        }

    override fun onDestroy() {
        if (::windowManager.isInitialized) removeSidebar()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
