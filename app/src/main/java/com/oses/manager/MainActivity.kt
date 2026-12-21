package com.oses.manager

import android.annotation.SuppressLint
import android.content.Context
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

private val bg = Color(0xFF0B0D12)
private val panel = Color(0xFF171B25)
private val purple = Color(0xFF9875FF)
private val muted = Color(0xFF9AA3B5)

data class ShopAccount(val platform: String, val title: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { OSESApp(this) }
    }
}

private fun readAccounts(context: Context): List<ShopAccount> {
    val raw = context.getSharedPreferences("oses", Context.MODE_PRIVATE)
        .getString("accounts", "FunPay|Основной FunPay;Lolz|Основной Lolz") ?: ""
    return raw.split(";").mapNotNull {
        val p = it.split("|", limit = 2)
        if (p.size == 2 && p[1].isNotBlank()) ShopAccount(p[0], p[1]) else null
    }
}
private fun saveAccounts(context: Context, list: List<ShopAccount>) {
    context.getSharedPreferences("oses", Context.MODE_PRIVATE).edit()
        .putString("accounts", list.joinToString(";") { "${it.platform}|${it.title.replace("|", " ")}" }).apply()
}

@Composable
private fun OSESApp(context: Context) {
    var page by remember { mutableStateOf("Обзор") }
    var accounts by remember { mutableStateOf(readAccounts(context)) }
    var selectedPlatform by remember { mutableStateOf("FunPay") }
    var selectedAccount by remember { mutableStateOf<ShopAccount?>(null) }
    var input by remember { mutableStateOf("") }
    var webUrl by remember { mutableStateOf("https://funpay.com/") }
    var replies by remember { mutableStateOf(listOf("Здравствуйте! Спасибо за покупку.", "Ваш заказ готов. Приятной игры!")) }
    var stock by remember { mutableStateOf(listOf<String>()) }

    MaterialTheme(colorScheme = darkColorScheme(primary = purple, background = bg, surface = panel)) {
        Scaffold(containerColor = bg, bottomBar = {
            NavigationBar(containerColor = panel) {
                listOf("Обзор", "Магазины", "Площадки", "Ответы", "Склад").forEach { p ->
                    NavigationBarItem(selected = page == p, onClick = { page = p }, icon = {}, label = { Text(p, fontSize = 10.sp) })
                }
            }
        }) { pad ->
            Column(Modifier.fillMaxSize().background(bg).padding(pad).padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text("OSES MANAGER", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black)
                Text("Единая панель FunPay и Lolz", color = muted, fontSize = 12.sp)
                Spacer(Modifier.height(18.dp))
                when (page) {
                    "Обзор" -> {
                        Text("Обзор", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        StatCard("Подключённые профили", accounts.size.toString(), "Сохранённые профили в приложении")
                        StatCard("Заказы", "Открой площадку", "Заказы и продажи пока просматриваются на сайте")
                        StatCard("Доход", "На сайте", "Покажем сводную статистику после отдельной интеграции")
                        Text("Вход выполняется на официальных сайтах внутри приложения. Не передавай пароли сторонним лицам.", color = muted, fontSize = 12.sp)
                    }
                    "Магазины" -> {
                        Text("Мои аккаунты", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = selectedPlatform == "FunPay", onClick = { selectedPlatform = "FunPay" }, label = { Text("FunPay") })
                            FilterChip(selected = selectedPlatform == "Lolz", onClick = { selectedPlatform = "Lolz" }, label = { Text("Lolz") })
                        }
                        LazyColumn(Modifier.weight(1f, fill = false)) {
                            itemsIndexed(accounts.filter { it.platform == selectedPlatform }) { _, a ->
                                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = panel)) {
                                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(Modifier.weight(1f)) {
                                            Text(a.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                                            Text(a.platform, color = muted, fontSize = 11.sp)
                                        }
                                        TextButton(onClick = { selectedAccount = a; webUrl = if (a.platform == "FunPay") "https://funpay.com/" else "https://lolz.live/"; page = "Площадки" }) { Text("Открыть") }
                                    }
                                }
                            }
                        }
                        AddField(input, { input = it }, "Название аккаунта")
                        Button(onClick = {
                            if (input.isNotBlank()) {
                                val updated = accounts + ShopAccount(selectedPlatform, input.trim())
                                accounts = updated; saveAccounts(context, updated); input = ""
                            }
                        }, modifier = Modifier.padding(top = 6.dp)) { Text("Добавить профиль") }
                        Text("Профиль сохраняет название и ярлык. Для входа нажми «Открыть» и авторизуйся на сайте.", color = muted, fontSize = 11.sp)
                    }
                    "Площадки" -> {
                        Text("Площадки внутри приложения", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { webUrl = "https://funpay.com/" }) { Text("FunPay") }
                            OutlinedButton(onClick = { webUrl = "https://lolz.live/" }) { Text("Lolz") }
                        }
                        Text("Веб-вход: ${selectedAccount?.title ?: "выбери площадку"}", color = muted, fontSize = 11.sp)
                        Spacer(Modifier.height(8.dp))
                        MarketplaceWebView(webUrl, Modifier.weight(1f))
                    }
                    "Ответы" -> {
                        Text("Быстрые ответы", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        LazyColumn(Modifier.weight(1f)) { itemsIndexed(replies) { _, item -> ItemCard(item) } }
                        AddField(input, { input = it }, "Текст ответа")
                        Button(onClick = { if (input.isNotBlank()) { replies = replies + input.trim(); input = "" } }) { Text("Добавить ответ") }
                    }
                    else -> {
                        Text("Склад аккаунтов", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        Text("Локальный список заготовок. Автоматическая выдача ещё не подключена.", color = muted, fontSize = 12.sp)
                        LazyColumn(Modifier.weight(1f)) { itemsIndexed(stock) { _, item -> ItemCard(item) } }
                        AddField(input, { input = it }, "Название / заметка по позиции")
                        Button(onClick = { if (input.isNotBlank()) { stock = stock + input.trim(); input = "" } }) { Text("Добавить позицию") }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun MarketplaceWebView(url: String, modifier: Modifier = Modifier) {
    key(url.substringBefore("/", url)) {
        AndroidView(modifier = modifier.fillMaxWidth(), factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.loadsImagesAutomatically = true
                webChromeClient = WebChromeClient()
                webViewClient = WebViewClient()
                CookieManager.getInstance().setAcceptCookie(true)
                loadUrl(url)
            }
        }, update = { view -> if (view.url != url) view.loadUrl(url) })
    }
}

@Composable
private fun StatCard(title: String, value: String, note: String) {
    Card(Modifier.fillMaxWidth().padding(bottom = 10.dp), colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = muted, fontSize = 13.sp)
            Text(value, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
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
    OutlinedTextField(value, onChange, label = { Text(hint) }, modifier = Modifier.fillMaxWidth(), singleLine = false)
}
