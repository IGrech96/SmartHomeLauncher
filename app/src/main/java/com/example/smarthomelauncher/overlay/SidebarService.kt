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
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.example.smarthomelauncher.MainActivity

class SidebarService : Service() {
    companion object {
        const val ACTION_REFRESH = "com.example.smarthomelauncher.REFRESH_SIDEBAR"
        const val ACTION_ACTIVITY = "com.example.smarthomelauncher.USER_ACTIVITY"
        const val SIDEBAR_WIDTH_DP = 90
        const val SIDEBAR_OFFSET_DP = 4
    }

    private lateinit var windowManager: WindowManager
    private var sidebar: View? = null
    private var blackout: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private val handler = Handler(Looper.getMainLooper())
    private var dimRunnable: Runnable? = null
    private var offRunnable: Runnable? = null
    private var isDimmed = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(1001, buildNotification())
        if (Settings.canDrawOverlays(this)) showSidebar()
        resetIdleTimer()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_REFRESH -> {
                removeSidebar()
                if (Settings.canDrawOverlays(this)) showSidebar()
                resetIdleTimer()
            }
            ACTION_ACTIVITY -> resetIdleTimer()
            else -> if (sidebar == null && Settings.canDrawOverlays(this)) showSidebar()
        }
        return START_STICKY
    }

    private fun resetIdleTimer() {
        dimRunnable?.let(handler::removeCallbacks)
        offRunnable?.let(handler::removeCallbacks)
        restoreBrightness()
        val prefs = getSharedPreferences("launcher", MODE_PRIVATE)
        val dimMinutes = prefs.getInt("dim_timeout_minutes", 5).coerceAtLeast(1)
        val offMinutes = prefs.getInt("off_timeout_minutes", 15).coerceAtLeast(dimMinutes + 1)
        dimRunnable = Runnable { dimScreen() }
        offRunnable = Runnable { enterWakeOnTouchMode() }
        handler.postDelayed(dimRunnable!!, dimMinutes * 60_000L)
        handler.postDelayed(offRunnable!!, offMinutes * 60_000L)
    }

    private fun dimScreen() {
        setScreenBrightness(0.06f)
    }

    private fun enterWakeOnTouchMode() {
        setScreenBrightness(0f)
        if (::windowManager.isInitialized) showBlackout()
    }

    private fun setScreenBrightness(brightness: Float) {
        isDimmed = true
        layoutParams?.let {
            it.screenBrightness = brightness
            try { sidebar?.let { view -> windowManager.updateViewLayout(view, it) } } catch (_: Exception) { }
        }
    }

    private fun showBlackout() {
        if (blackout != null || !Settings.canDrawOverlays(this)) return
        val view = View(this).apply {
            setBackgroundColor(Color.BLACK)
            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_DOWN) {
                    removeBlackout()
                    restoreBrightness()
                    resetIdleTimer()
                }
                true
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.OPAQUE
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
        }
        blackout = view
        windowManager.addView(view, params)
    }

    private fun removeBlackout() {
        blackout?.let { try { windowManager.removeView(it) } catch (_: Exception) { } }
        blackout = null
    }

    private fun restoreBrightness() {
        if (!isDimmed) return
        isDimmed = false
        layoutParams?.let {
            it.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            try { sidebar?.let { view -> windowManager.updateViewLayout(view, it) } } catch (_: Exception) { }
        }
    }

    private fun removeSidebar() {
        removeBlackout()
        sidebar?.let { try { windowManager.removeView(it) } catch (_: Exception) { } }
        sidebar = null
        layoutParams = null
    }

    private fun showSidebar() {
        if (sidebar != null) return
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val prefs = getSharedPreferences("launcher", MODE_PRIVATE)
        val theme = prefs.getString("theme", "SYSTEM")
        val amoled = theme == "AMOLED"
        val isDark = theme == "DARK" || amoled ||
            (theme == "SYSTEM" && (resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES)
        val bg = when {
            amoled -> Color.BLACK
            isDark -> Color.argb(244, 27, 29, 35)
            else -> Color.argb(244, 245, 245, 245)
        }
        val fg = if (isDark) Color.WHITE else Color.BLACK
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            setPadding(dp(6), dp(10), dp(6), dp(10))
            background = GradientDrawable().apply { setColor(bg); cornerRadius = dp(26).toFloat() }
        }

        addActionItem(bar, "⌂", "Home", fg) { openLauncher("home") }
        addActionItem(bar, "⚙", "Settings", fg) { openLauncher("settings") }
        bar.addView(View(this).apply { setBackgroundColor(if (isDark) 0x55FFFFFF else 0x55000000) },
            LinearLayout.LayoutParams(dp(50), dp(1)).apply { topMargin = dp(6); bottomMargin = dp(6) })

        val appsScroll = ScrollView(this).apply { overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS }
        val appsColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        prefs.getStringSet("apps", emptySet())?.toList().orEmpty().forEach { packageName ->
            val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) try {
                val appInfo = packageManager.getApplicationInfo(packageName, 0)
                addActionItem(appsColumn, packageManager.getApplicationIcon(appInfo),
                    packageManager.getApplicationLabel(appInfo).toString(), fg) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(launchIntent)
                }
            } catch (_: Exception) { }
        }
        appsScroll.addView(appsColumn)
        bar.addView(appsScroll, LinearLayout.LayoutParams(dp(78), dp(380)))

        val params = WindowManager.LayoutParams(
            dp(SIDEBAR_WIDTH_DP), WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.LEFT or Gravity.CENTER_VERTICAL
            x = dp(SIDEBAR_OFFSET_DP)
            screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        layoutParams = params
        sidebar = bar
        windowManager.addView(bar, params)
    }

    private fun addActionItem(parent: LinearLayout, glyph: String, label: String, color: Int, action: () -> Unit) {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(2, dp(6), 2, dp(6)); setOnClickListener { action() }
        }
        item.addView(TextView(this).apply {
            text = glyph; textSize = 29f; setTextColor(color); gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(58), dp(40)))
        item.addView(TextView(this).apply {
            text = label; textSize = 10f; setTextColor(color); gravity = Gravity.CENTER
            maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(dp(74), LinearLayout.LayoutParams.WRAP_CONTENT))
        parent.addView(item, LinearLayout.LayoutParams(dp(78), LinearLayout.LayoutParams.WRAP_CONTENT))
    }

    private fun addActionItem(parent: LinearLayout, icon: android.graphics.drawable.Drawable, label: String, color: Int, action: () -> Unit) {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(2, dp(5), 2, dp(5)); setOnClickListener { action() }
        }
        item.addView(ImageView(this).apply {
            setImageDrawable(icon); scaleType = ImageView.ScaleType.FIT_CENTER
        }, LinearLayout.LayoutParams(dp(42), dp(42)))
        item.addView(TextView(this).apply {
            text = label; textSize = 9f; setTextColor(color); gravity = Gravity.CENTER
            maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(dp(74), LinearLayout.LayoutParams.WRAP_CONTENT))
        parent.addView(item, LinearLayout.LayoutParams(dp(78), LinearLayout.LayoutParams.WRAP_CONTENT))
    }

    private fun openLauncher(page: String) {
        startActivity(Intent(this, MainActivity::class.java).apply {
            putExtra("page", page)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        })
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel("sidebar", "Launcher sidebar", NotificationManager.IMPORTANCE_LOW))
        }
    }

    private fun buildNotification(): Notification =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, "sidebar").setContentTitle("Smart Home Launcher")
                .setContentText("Боковая панель активна").setSmallIcon(android.R.drawable.ic_menu_view).build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this).setContentTitle("Smart Home Launcher")
                .setContentText("Боковая панель активна").setSmallIcon(android.R.drawable.ic_menu_view).build()
        }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (::windowManager.isInitialized) removeSidebar()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
