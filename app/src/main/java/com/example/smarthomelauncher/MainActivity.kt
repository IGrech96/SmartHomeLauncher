package com.example.smarthomelauncher

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.smarthomelauncher.overlay.SidebarService

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (
            android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        )
        ensureOverlayPermission()
        startSidebar()
        setContent { LauncherUi() }
    }

    private fun ensureOverlayPermission() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")))
        }
    }

    private fun startSidebar() {
        if (Settings.canDrawOverlays(this)) {
            ContextCompat.startForegroundService(this, Intent(this, SidebarService::class.java))
        }
    }
}

@Composable
private fun LauncherUi() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("launcher", 0) }
    var page by remember { mutableStateOf("home") }
    var url by remember { mutableStateOf(prefs.getString("url", "http://homeassistant.local:8123") ?: "http://homeassistant.local:8123") }
    var themeChoice by remember { mutableStateOf(prefs.getString("theme", "SYSTEM") ?: "SYSTEM") }
    val systemDark = isSystemInDarkTheme()
    val dark = themeChoice == "DARK" || themeChoice == "AMOLED" || (themeChoice == "SYSTEM" && systemDark)
    // Home Assistant has its own theme system; pass the selected theme in its URL.
    // The built-in "dark" and "default" themes work without installing custom themes.
    val homeAssistantTheme = if (dark) "dark" else "default"
    val homeAssistantUrl = remember(url, homeAssistantTheme) {
        Uri.parse(url).buildUpon()
            .clearQuery()
            .apply {
                val original = Uri.parse(url)
                original.queryParameterNames.forEach { key ->
                    if (key != "theme") original.getQueryParameters(key).forEach { value -> appendQueryParameter(key, value) }
                }
                appendQueryParameter("theme", homeAssistantTheme)
            }
            .build().toString()
    }
    val colors = when (themeChoice) {
        "AMOLED" -> darkColorScheme(
            background = Color.Black, surface = Color.Black,
            surfaceContainer = Color(0xFF080808), surfaceContainerHigh = Color(0xFF111111)
        )
        "DARK" -> darkColorScheme()
        "LIGHT" -> lightColorScheme()
        else -> if (systemDark) darkColorScheme() else lightColorScheme()
    }

    MaterialTheme(colorScheme = colors) {
        Scaffold(
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(selected = page == "home", onClick = { page = "home" },
                        icon = { Icon(Icons.Default.Home, null) }, label = { Text("Главная") })
                    NavigationBarItem(selected = page == "apps", onClick = { page = "apps" },
                        icon = { Icon(Icons.Default.Apps, null) }, label = { Text("Приложения") })
                    NavigationBarItem(selected = page == "settings", onClick = { page = "settings" },
                        icon = { Icon(Icons.Default.Settings, null) }, label = { Text("Настройки") })
                }
            }
        ) { padding ->
            when (page) {
                "home" -> AndroidView(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            webViewClient = WebViewClient()
                            loadUrl(homeAssistantUrl)
                        }
                    },
                    update = { webView ->
                        if (webView.url != homeAssistantUrl) webView.loadUrl(homeAssistantUrl)
                    }
                )
                "apps" -> AppPickerScreen(Modifier.padding(padding))
                else -> SettingsScreen(
                    modifier = Modifier.padding(padding),
                    currentUrl = url,
                    onUrlChange = {
                        url = it
                        prefs.edit().putString("url", it).apply()
                    },
                    currentTheme = themeChoice,
                    onThemeChange = {
                        themeChoice = it
                        prefs.edit().putString("theme", it).apply()
                    },
                    onRequestOverlay = {
                        context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")))
                    }
                )
            }
        }
    }
}
