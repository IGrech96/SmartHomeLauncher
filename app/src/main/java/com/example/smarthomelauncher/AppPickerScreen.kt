package com.example.smarthomelauncher

import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.smarthomelauncher.overlay.SidebarService

data class LaunchableApp(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable)

@Composable
fun AppPickerScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val pm = context.packageManager
    val prefs = remember { context.getSharedPreferences("launcher", 0) }
    val savedApps = remember { prefs.getStringSet("apps", emptySet())?.toSet() ?: emptySet() }
    var apps by remember { mutableStateOf(emptyList<LaunchableApp>()) }
    var selected by remember { mutableStateOf(savedApps) }
    var saved by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        apps = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .map {
                val packageName = it.activityInfo.packageName
                LaunchableApp(it.loadLabel(pm).toString(), packageName, it.loadIcon(pm))
            }
            .distinctBy { it.packageName }
            .filter { it.packageName != context.packageName }
            .sortedBy { it.label.lowercase() }
    }

    Column(modifier.fillMaxSize().padding(16.dp)) {
        Text("Приложения боковой панели", style = MaterialTheme.typography.titleLarge)
        Text("${selected.size} выбрано", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(apps, key = { it.packageName }) { app ->
                Row(
                    Modifier.fillMaxWidth().clickable {
                        selected = if (app.packageName in selected) selected - app.packageName
                                   else selected + app.packageName
                        saved = false
                    }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.ui.viewinterop.AndroidView(
                        factory = { android.widget.ImageView(it).apply {
                            setImageDrawable(app.icon)
                            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                        } },
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(app.label)
                        Text(app.packageName, style = MaterialTheme.typography.labelSmall)
                    }
                    Checkbox(checked = app.packageName in selected, onCheckedChange = {
                        selected = if (it) selected + app.packageName else selected - app.packageName
                        saved = false
                    })
                }
                HorizontalDivider()
            }
        }
        if (saved) {
            Text("Выбор сохранён", color = MaterialTheme.colorScheme.primary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = {
                    selected = prefs.getStringSet("apps", emptySet())?.toSet() ?: emptySet()
                    saved = false
                },
                modifier = Modifier.weight(1f)
            ) { Text("Отмена") }
            Button(
                onClick = {
                    prefs.edit().putStringSet("apps", selected.toSet()).apply()
                    val serviceIntent = Intent(context, SidebarService::class.java).setAction(SidebarService.ACTION_REFRESH)
                    ContextCompat.startForegroundService(context, serviceIntent)
                    saved = true
                },
                modifier = Modifier.weight(1f)
            ) { Text("Сохранить") }
        }
    }
}
