package com.example.smarthomelauncher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    currentUrl: String,
    onUrlChange: (String) -> Unit,
    currentTheme: String,
    onThemeChange: (String) -> Unit,
    onRequestOverlay: () -> Unit
) {
    var url by remember(currentUrl) { mutableStateOf(currentUrl) }
    var side by remember { mutableStateOf("LEFT") }
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Настройки", style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = url, onValueChange = { url = it },
            label = { Text("URL Home Assistant") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = { onUrlChange(url) }, modifier = Modifier.fillMaxWidth()) {
            Text("Сохранить URL")
        }

        HorizontalDivider()
        Text("Тема оформления", style = MaterialTheme.typography.titleMedium)
        listOf(
            "SYSTEM" to "Системная",
            "LIGHT" to "Светлая",
            "DARK" to "Тёмная",
            "AMOLED" to "AMOLED Black"
        ).forEach { (value, label) ->
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                RadioButton(selected = currentTheme == value, onClick = { onThemeChange(value) })
                Text(label, modifier = Modifier.clickable { onThemeChange(value) })
            }
        }
        Text(
            "Для тёмного режима лаунчер включает затемнение содержимого WebView. Если в Home Assistant принудительно закреплена светлая тема в профиле пользователя, она может иметь приоритет на отдельных экранах.",
            style = MaterialTheme.typography.bodySmall
        )

        HorizontalDivider()
        Text("Расположение боковой панели")
        SingleChoiceSegmentedButtonRow {
            SegmentedButton(selected = side == "LEFT", onClick = { side = "LEFT" },
                shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("Слева") }
            SegmentedButton(selected = side == "RIGHT", onClick = { side = "RIGHT" },
                shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("Справа") }
        }
        Button(onClick = {
            // Position persistence is intentionally left for a separate sidebar layout update.
        }, modifier = Modifier.fillMaxWidth()) { Text("Сохранить расположение") }
        OutlinedButton(onClick = onRequestOverlay, modifier = Modifier.fillMaxWidth()) {
            Text("Разрешение отображения поверх окон")
        }
        Text(
            "Для отображения панели поверх сторонних приложений Android требует специальное разрешение «Поверх других приложений».",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

