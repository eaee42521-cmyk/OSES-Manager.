package com.oses.manager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val bg = Color(0xFF0B0D12)
private val panel = Color(0xFF171B25)
private val purple = Color(0xFF9875FF)
private val muted = Color(0xFF9AA3B5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { OSESApp() }
    }
}

@Composable
private fun OSESApp() {
    var page by remember { mutableStateOf("Обзор") }
    var accounts by remember { mutableStateOf(listOf("Основной FunPay", "Основной Lolz")) }
    var replies by remember { mutableStateOf(listOf("Здравствуйте! Спасибо за покупку.", "Ваш заказ готов. Приятной игры!")) }
    var stock by remember { mutableStateOf(listOf("Демо-позиция — пример склада")) }
    var input by remember { mutableStateOf("") }
    MaterialTheme(colorScheme = darkColorScheme(primary = purple, background = bg, surface = panel)) {
        Scaffold(containerColor = bg, bottomBar = {
            NavigationBar(containerColor = panel) {
                listOf("Обзор", "Магазины", "Ответы", "Склад").forEach { p ->
                    NavigationBarItem(selected = page == p, onClick = { page = p }, icon = {}, label = { Text(p, fontSize = 11.sp) })
                }
            }
        }) { pad ->
            Column(Modifier.fillMaxSize().background(bg).padding(pad).padding(18.dp)) {
                Text("OSES MANAGER", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black)
                Text("Панель управления магазинами", color = muted, fontSize = 12.sp)
                Spacer(Modifier.height(22.dp))
                when (page) {
                    "Обзор" -> {
                        Text("Обзор", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        StatCard("Магазины", accounts.size.toString(), "Аккаунты добавлены локально")
                        StatCard("Заказы", "—", "Подключение площадок не настроено")
                        StatCard("Доход", "—", "Статистика появится после интеграции")
                        Text("Важно: сейчас приложение работает в локальном демонстрационном режиме.", color = muted, fontSize = 12.sp)
                    }
                    "Магазины" -> {
                        Text("Магазины", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        LazyColumn { items(accounts) { ItemCard(it) } }
                        AddField(input, { input = it }, "Название аккаунта")
                        Button(onClick = { if (input.isNotBlank()) { accounts = accounts + input.trim(); input = "" } }) { Text("Добавить аккаунт") }
                    }
                    "Ответы" -> {
                        Text("Быстрые ответы", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        LazyColumn { items(replies) { ItemCard(it) } }
                        AddField(input, { input = it }, "Текст ответа")
                        Button(onClick = { if (input.isNotBlank()) { replies = replies + input.trim(); input = "" } }) { Text("Добавить ответ") }
                    }
                    else -> {
                        Text("Склад аккаунтов", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        LazyColumn { items(stock) { ItemCard(it) } }
                        AddField(input, { input = it }, "Название позиции")
                        Button(onClick = { if (input.isNotBlank()) { stock = stock + input.trim(); input = "" } }) { Text("Добавить позицию") }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, note: String) {
    Card(Modifier.fillMaxWidth().padding(bottom = 10.dp), colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = muted, fontSize = 13.sp)
            Text(value, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text(note, color = muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ItemCard(text: String) {
    Card(Modifier.fillMaxWidth().padding(bottom = 8.dp), colors = CardDefaults.cardColors(containerColor = panel)) {
        Text(text, color = Color.White, modifier = Modifier.padding(15.dp))
    }
}

@Composable
private fun AddField(value: String, onChange: (String) -> Unit, hint: String) {
    OutlinedTextField(value, onChange, label = { Text(hint) }, modifier = Modifier.fillMaxWidth())
}
