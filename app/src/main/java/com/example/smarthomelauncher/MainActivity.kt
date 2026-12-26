package com.example.smarthomelauncher

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.smarthomelauncher.idle.ScreenLockAdminReceiver
import com.example.smarthomelauncher.overlay.SidebarService

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Keep the Android status bar visible (connectivity, notifications, battery and clock).
        window.decorView.systemUiVisibility = 0
        ensureOverlayPermission()
        startSidebar()
        setContent { LauncherUi(initialPage = if (intent.getStringExtra("page") == "settings") "settings" else "home") }
    }

    private fun ensureOverlayPermission() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
    }

    private fun startSidebar() {
        if (Settings.canDrawOverlays(this)) {
            ContextCompat.startForegroundService(this, Intent(this, SidebarService::class.java))
        }
    }
}

@Composable
private fun LauncherUi(initialPage: String) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("launcher", 0) }
    var page by remember { mutableStateOf(initialPage) }
    var url by remember { mutableStateOf(prefs.getString("url", "http://homeassistant.local:8123") ?: "http://homeassistant.local:8123") }
    var themeChoice by remember { mutableStateOf(prefs.getString("theme", "SYSTEM") ?: "SYSTEM") }
    var selectedApps by remember { mutableStateOf(prefs.getStringSet("apps", emptySet())?.toSet() ?: emptySet()) }
    var dimMinutes by remember { mutableIntStateOf(prefs.getInt("dim_timeout_minutes", 5)) }
    var offMinutes by remember { mutableIntStateOf(prefs.getInt("off_timeout_minutes", 15)) }
    val systemDark = isSystemInDarkTheme()
    val dark = themeChoice == "DARK" || themeChoice == "AMOLED" || (themeChoice == "SYSTEM" && systemDark)
    val homeAssistantUrl = remember(url) { url.trim() }
    val colors = when (themeChoice) {
        "AMOLED" -> darkColorScheme(background = Color.Black, surface = Color.Black,
            surfaceContainer = Color(0xFF080808), surfaceContainerHigh = Color(0xFF111111))
        "DARK" -> darkColorScheme()
        "LIGHT" -> lightColorScheme()
        else -> if (systemDark) darkColorScheme() else lightColorScheme()
    }

    MaterialTheme(colorScheme = colors) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colors.background,
            contentColor = colors.onBackground
        ) {
            Row(Modifier.fillMaxSize()) {
                Spacer(Modifier.width((SidebarService.SIDEBAR_WIDTH_DP + SidebarService.SIDEBAR_OFFSET_DP).dp))
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    if (page == "settings") {
                        SettingsScreen(
                            currentUrl = url,
                            currentTheme = themeChoice,
                            currentApps = selectedApps,
                            currentDimMinutes = dimMinutes,
                            currentOffMinutes = offMinutes,
                            onSave = { newUrl, newTheme, newApps, newDim, newOff ->
                                prefs.edit().putString("url", newUrl.trim()).putString("theme", newTheme)
                                    .putStringSet("apps", newApps.toSet())
                                    .putInt("dim_timeout_minutes", newDim).putInt("off_timeout_minutes", newOff).commit()
                                url = newUrl.trim()
                                themeChoice = newTheme
                                selectedApps = newApps.toSet()
                                dimMinutes = newDim
                                offMinutes = newOff
                                ContextCompat.startForegroundService(context,
                                    Intent(context, SidebarService::class.java).setAction(SidebarService.ACTION_REFRESH))
                            },
                            onRequestOverlay = {
                                context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")))
                            },
                            onRequestAccessibility = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                            onRequestDeviceAdmin = {
                                val admin = ComponentName(context, ScreenLockAdminReceiver::class.java)
                                context.startActivity(Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                                    putExtra(
                                        DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                                        "Разрешение нужно, чтобы автоматически блокировать экран после периода бездействия."
                                    )
                                })
                            },
                            onHome = { page = "home" }
                        )
                    } else {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.loadWithOverviewMode = true
                                    settings.useWideViewPort = true
                                    webViewClient = WebViewClient()
                                    applyWebViewTheme(this, dark)
                                    loadUrl(homeAssistantUrl)
                                }
                            },
                            update = { webView ->
                                applyWebViewTheme(webView, dark)
                                if (webView.url != homeAssistantUrl) webView.loadUrl(homeAssistantUrl)
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun applyWebViewTheme(webView: WebView, dark: Boolean) {
    val settings = webView.settings
    when {
        WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING) ->
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, dark)
        WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK) -> {
            @Suppress("DEPRECATION")
            WebSettingsCompat.setForceDark(settings,
                if (dark) WebSettingsCompat.FORCE_DARK_ON else WebSettingsCompat.FORCE_DARK_OFF)
        }
    }
}
