package com.example.smarthomelauncher

import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private data class AppChoice(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable)

@Composable
fun SettingsScreen(
    currentUrl: String,
    currentTheme: String,
    currentApps: Set<String>,
    currentDimMinutes: Int,
    currentOffMinutes: Int,
    onSave: (String, String, Set<String>, Int, Int) -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestDeviceAdmin: () -> Unit,
    onHome: () -> Unit
) {
    val context = LocalContext.current
    val pm = context.packageManager
    var url by remember(currentUrl) { mutableStateOf(currentUrl) }
    var theme by remember(currentTheme) { mutableStateOf(currentTheme) }
    var selectedApps by remember(currentApps) { mutableStateOf(currentApps.toSet()) }
    var dimMinutes by remember(currentDimMinutes) { mutableIntStateOf(currentDimMinutes) }
    var offMinutes by remember(currentOffMinutes) { mutableIntStateOf(maxOf(currentOffMinutes, currentDimMinutes + 1)) }
    var apps by remember { mutableStateOf(emptyList<AppChoice>()) }

    LaunchedEffect(Unit) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        apps = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .map { info -> AppChoice(info.loadLabel(pm).toString(), info.activityInfo.packageName, info.loadIcon(pm)) }
            .distinctBy { it.packageName }
            .filter { it.packageName != context.packageName }
            .sortedBy { it.label.lowercase() }
    }

    val dirty = url.trim() != currentUrl.trim() || theme != currentTheme ||
        selectedApps != currentApps || dimMinutes != currentDimMinutes || offMinutes != currentOffMinutes

    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Настройки", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = onHome) { Text("На главную") }
        }
        OutlinedTextField(value = url, onValueChange = { url = it },
            label = { Text("URL Home Assistant") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

        HorizontalDivider()
        Text("Тема оформления", style = MaterialTheme.typography.titleMedium)
        listOf("SYSTEM" to "Системная", "LIGHT" to "Светлая", "DARK" to "Тёмная", "AMOLED" to "AMOLED Black").forEach { (value, label) ->
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable { theme = value }) {
                RadioButton(selected = theme == value, onClick = { theme = value })
                Text(label)
            }
        }

        HorizontalDivider()
        Text("Приложения на боковой панели", style = MaterialTheme.typography.titleMedium)
        Text("${selectedApps.size} выбрано", style = MaterialTheme.typography.bodySmall)
        Surface(modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp, max = 280.dp),
            tonalElevation = 1.dp, shape = MaterialTheme.shapes.medium) {
            LazyColumn(contentPadding = PaddingValues(8.dp)) {
                items(apps, key = { it.packageName }) { app ->
                    Row(Modifier.fillMaxWidth().clickable {
                        selectedApps = if (app.packageName in selectedApps) selectedApps - app.packageName else selectedApps + app.packageName
                    }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.ui.viewinterop.AndroidView(
                            factory = { android.widget.ImageView(it).apply { setImageDrawable(app.icon); scaleType = android.widget.ImageView.ScaleType.FIT_CENTER } },
                            modifier = Modifier.size(36.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(app.label, Modifier.weight(1f))
                        Checkbox(checked = app.packageName in selectedApps, onCheckedChange = { checked ->
                            selectedApps = if (checked) selectedApps + app.packageName else selectedApps - app.packageName
                        })
                    }
                }
            }
        }

        HorizontalDivider()
        Text("Автоматическая блокировка экрана", style = MaterialTheme.typography.titleMedium)
        Text("Этап 1: уменьшить яркость через $dimMinutes мин. бездействия")
        Slider(value = dimMinutes.toFloat(), onValueChange = {
            dimMinutes = it.toInt().coerceIn(1, 59)
            if (offMinutes <= dimMinutes) offMinutes = dimMinutes + 1
        }, valueRange = 1f..59f, steps = 57)
        Text("Этап 2: заблокировать экран через $offMinutes мин. бездействия")
        Slider(value = offMinutes.toFloat(), onValueChange = {
            offMinutes = it.toInt().coerceIn(dimMinutes + 1, 60)
        }, valueRange = (dimMinutes + 1).toFloat()..60f,
            steps = (60 - dimMinutes - 2).coerceAtLeast(0))
        Text("Для блокировки используется стандартный экран блокировки Android. Перед использованием активируй права администратора устройства. Чтобы сбрасывать таймер при касаниях в других приложениях, включи службу специальных возможностей.",
            style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = onRequestDeviceAdmin, modifier = Modifier.fillMaxWidth()) {
            Text("Активировать блокировку экрана")
        }
        OutlinedButton(onClick = onRequestAccessibility, modifier = Modifier.fillMaxWidth()) {
            Text("Включить пробуждение касанием")
        }
        OutlinedButton(onClick = onRequestOverlay, modifier = Modifier.fillMaxWidth()) {
            Text("Разрешение поверх других окон")
        }
        Button(onClick = { onSave(url, theme, selectedApps, dimMinutes, offMinutes) },
            enabled = dirty && url.isNotBlank() && offMinutes > dimMinutes,
            modifier = Modifier.fillMaxWidth()) { Text("Сохранить настройки") }
        OutlinedButton(onClick = {
            url = currentUrl
            theme = currentTheme
            selectedApps = currentApps.toSet()
            dimMinutes = currentDimMinutes
            offMinutes = maxOf(currentOffMinutes, currentDimMinutes + 1)
        }, enabled = dirty, modifier = Modifier.fillMaxWidth()) { Text("Отменить изменения") }
    }
}
