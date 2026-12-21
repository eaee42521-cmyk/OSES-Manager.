package com.oses.manager

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val bg = Color(0xFF08090C)
private val panel = Color(0xFF111318)
private val selected = Color(0xFF10243A)
private val accent = Color(0xFF579BE8)
private val white = Color(0xFFF2F4F8)
private val muted = Color(0xFF9299A6)
private val green = Color(0xFF71D6A0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { OSESApp(this) }
    }
}

private data class Account(val platform: String, val name: String)
private data class Chat(val user: String, val preview: String, val time: String, val type: String)
private data class Setting(val name: String, val icon: ImageVector, val tint: Color, val description: String)

private val settings = listOf(
    Setting("Аккаунт", Icons.Outlined.Person, Color(0xFF79AFFF), "Профили и подключённые магазины."),
    Setting("Тема", Icons.Outlined.DarkMode, Color(0xFFB18BFF), "Тёмное оформление OSES Manager."),
    Setting("Кастомизация", Icons.Outlined.Palette, Color(0xFFFF80B5), "Цвет акцента и плотность интерфейса."),
    Setting("Предложения", Icons.Outlined.LocalOffer, Color(0xFFFFA45F), "Управление товарами и предложениями."),
    Setting("Сообщения", Icons.Outlined.ChatBubbleOutline, Color(0xFF67C8E8), "Диалоги, шаблоны и помощник ответов."),
    Setting("Уведомления", Icons.Outlined.Notifications, Color(0xFFFF8585), "Настройки уведомлений."),
    Setting("Заказы", Icons.Outlined.ShoppingCart, Color(0xFF64D4C0), "Список заказов и статусы."),
    Setting("Финансы", Icons.Outlined.AccountBalanceWallet, green, "Доходы, комиссии и выплаты."),
    Setting("Отзывы", Icons.Outlined.StarOutline, Color(0xFFE9C65F), "Отзывы покупателей."),
    Setting("Поиск по нику", Icons.Outlined.Search, Color(0xFF60C4D8), "Поиск пользователя на площадке."),
    Setting("API", Icons.Outlined.Key, Color(0xFF9AA7BC), "Подключения и API-токены."),
    Setting("Партнёры", Icons.Outlined.Groups, Color(0xFFFFC56B), "Партнёрские инструменты."),
    Setting("Обновления", Icons.Outlined.AutoAwesome, Color(0xFFB4E879), "Версия и список изменений."),
    Setting("Инфо", Icons.Outlined.Info, Color(0xFF69C9E1), "О приложении и ограничениях.")
)

private val demoChats = listOf(
    Chat("Qcoldik36373", "Разве?", "12:08", "Все"),
    Chat("Egorpetrov52", "А как проверить", "12:05", "Заказ"),
    Chat("ItzKait", "ЖДУ", "12:05", "Все"),
    Chat("Dark220", "ок", "12:04", "Арбитраж"),
    Chat("blokstet228", "Продавец ответил на отзыв к заказу", "12:01", "Заказ"),
    Chat("Sergo61578", "тебе тоже", "11:58", "Все"),
    Chat("Mops57477", "50-150", "11:57", "Заказ")
)

private fun loadAccounts(c: Context): List<Account> {
    val raw = c.getSharedPreferences("oses", Context.MODE_PRIVATE)
        .getString("accounts", "FunPay|Основной FunPay;Lolz|Основной Lolz") ?: ""
    return raw.split(";").mapNotNull { item ->
        val p = item.split("|", limit = 2)
        if (p.size == 2 && p[1].isNotBlank()) Account(p[0], p[1]) else null
    }
}
private fun persistAccounts(c: Context, list: List<Account>) {
    c.getSharedPreferences("oses", Context.MODE_PRIVATE).edit()
        .putString("accounts", list.joinToString(";") { "${it.platform}|${it.name.replace("|", " ")}" }).apply()
}

@Composable
private fun OSESApp(context: Context) {
    var page by remember { mutableStateOf("Обзор") }
    var platform by remember { mutableStateOf("FunPay") }
    var accounts by remember { mutableStateOf(loadAccounts(context)) }
    var search by remember { mutableStateOf("") }
    var newAccount by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("Все") }
    var reply by remember { mutableStateOf("Здравствуйте! Спасибо за сообщение. Сейчас проверю информацию и отвечу.") }
    var templates by remember { mutableStateOf(context.getSharedPreferences("oses", Context.MODE_PRIVATE).getString("templates", "Здравствуйте! Спасибо за покупку.|Ваш заказ готов. Приятной игры!|Сейчас проверю информацию и отвечу.").orEmpty().split("|").filter { it.isNotBlank() }) }
    var newTemplate by remember { mutableStateOf("") }
    var statsPeriod by remember { mutableStateOf("7 дней") }
    var suggested by remember { mutableStateOf(false) }
    var stockText by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf(listOf<String>()) }
    var chosenSetting by remember { mutableStateOf<Setting?>(null) }
    var drawer by remember { mutableStateOf(false) }

    BackHandler(enabled = chosenSetting != null || page != "Обзор") {
        if (chosenSetting != null) chosenSetting = null else page = "Обзор"
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = accent, background = bg, surface = panel)) {
        ModalNavigationDrawer(
            drawerState = rememberDrawerState(if (drawer) DrawerValue.Open else DrawerValue.Closed),
            drawerContent = {
                ModalDrawerSheet(drawerContainerColor = panel) {
                    Text("OSES MANAGER", color = white, fontWeight = FontWeight.Black, fontSize = 21.sp, modifier = Modifier.padding(20.dp))
                    listOf("FunPay", "Lolz").forEach { p ->
                        NavigationDrawerItem(label = { Text(p) }, selected = platform == p,
                            onClick = { platform = p; drawer = false },
                            icon = { Icon(if (p == "FunPay") Icons.Outlined.Storefront else Icons.Outlined.ShoppingBag, null) },
                            modifier = Modifier.padding(horizontal = 10.dp))
                    }
                    HorizontalDivider(color = Color(0xFF252A33), modifier = Modifier.padding(vertical = 10.dp))
                    listOf("Обзор", "Сообщения", "Заказы", "Финансы", "Отзывы", "Склад", "Настройки").forEach { item ->
                        NavigationDrawerItem(label = { Text(item) }, selected = page == item,
                            onClick = { page = item; chosenSetting = null; drawer = false },
                            modifier = Modifier.padding(horizontal = 10.dp))
                    }
                }
            }
        ) {
            Scaffold(
                containerColor = bg,
                bottomBar = {
                    NavigationBar(containerColor = Color(0xFF111318)) {
                        listOf(
                            Triple("Обзор", Icons.Outlined.Dashboard, "Обзор"),
                            Triple("Сообщения", Icons.Outlined.ChatBubbleOutline, "Сообщения"),
                            Triple("Заказы", Icons.Outlined.ShoppingCart, "Заказы"),
                            Triple("Настройки", Icons.Outlined.Settings, "Настройки")
                        ).forEach { (label, icon, route) ->
                            NavigationBarItem(selected = page == route, onClick = { page = route; chosenSetting = null },
                                icon = { Icon(icon, null) }, label = { Text(label, fontSize = 10.sp) })
                        }
                    }
                }
            ) { padding ->
                Column(Modifier.fillMaxSize().background(bg).padding(padding).padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { drawer = true }) { Icon(Icons.Outlined.Menu, "Меню", tint = white) }
                        Column(Modifier.weight(1f)) {
                            Text("OSES MANAGER", color = white, fontWeight = FontWeight.Black, fontSize = 20.sp)
                            Text("$platform · панель продавца", color = muted, fontSize = 11.sp)
                        }
                        TextButton(onClick = { platform = if (platform == "FunPay") "Lolz" else "FunPay" }) {
                            Text("Сменить", color = accent)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (chosenSetting != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { chosenSetting = null }) { Icon(Icons.Outlined.ArrowBack, "Назад", tint = white) }
                            Text(chosenSetting!!.name, color = white, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(chosenSetting!!.description, color = muted, modifier = Modifier.padding(12.dp))
                        when (chosenSetting!!.name) {
                            "Предложения" -> {
                                Text("Мои предложения", color = white, fontWeight = FontWeight.SemiBold)
                                OutlinedTextField(stockText, { stockText = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Название / описание предложения") })
                                Button(onClick = { if (stockText.isNotBlank()) { stock = stock + stockText.trim(); stockText = "" } }, modifier = Modifier.padding(top = 8.dp)) { Text("Добавить предложение") }
                                if (stock.isEmpty()) InfoCard("Пока пусто", "Добавь своё предложение. Оно сохранится локально в приложении и не будет опубликовано на площадке.")
                                stock.forEachIndexed { index, item ->
                                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).background(panel, RoundedCornerShape(12.dp)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(item, color = white, modifier = Modifier.weight(1f))
                                        IconButton(onClick = { stock = stock.filterIndexed { i, _ -> i != index } }) { Icon(Icons.Outlined.DeleteOutline, "Удалить", tint = Color(0xFFFF8585)) }
                                    }
                                }
                                InfoCard("Публикация", "Это локальный список. Для публикации и синхронизации требуется подключение к API или разрешённый способ работы с площадкой.")
                            }
                            "Сообщения" -> {
                                Text("Шаблоны ответов", color = white, fontWeight = FontWeight.SemiBold)
                                templates.forEachIndexed { index, item ->
                                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).background(panel, RoundedCornerShape(10.dp)).padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(item, color = white, modifier = Modifier.weight(1f).clickable { reply = item; page = "Сообщения"; chosenSetting = null }.padding(vertical = 10.dp))
                                        IconButton(onClick = { templates = templates.filterIndexed { i, _ -> i != index }; context.getSharedPreferences("oses", Context.MODE_PRIVATE).edit().putString("templates", templates.joinToString("|")).apply() }) { Icon(Icons.Outlined.DeleteOutline, "Удалить", tint = Color(0xFFFF8585)) }
                                    }
                                }
                                OutlinedButton(onClick = { page = "Сообщения"; chosenSetting = null }) { Text("Открыть сообщения") }
                            }
                            "Аккаунт" -> {
                                InfoCard("Аккаунты $platform", "Добавляй несколько локальных профилей. Авторизация на площадке пока не подключена.")
                                accounts.filter { it.platform == platform }.forEach { account ->
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text(account.name, color = white, modifier = Modifier.weight(1f))
                                        IconButton(onClick = { accounts = accounts.filterNot { it == account }; persistAccounts(context, accounts) }) { Icon(Icons.Outlined.DeleteOutline, "Удалить аккаунт", tint = Color(0xFFFF8585)) }
                                    }
                                }
                                OutlinedTextField(newAccount, { newAccount = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Название аккаунта") })
                                Button(onClick = { if (newAccount.isNotBlank()) { accounts = accounts + Account(platform, newAccount.trim()); persistAccounts(context, accounts); newAccount = "" } }) { Text("Добавить аккаунт") }
                            }
                            "API" -> InfoCard("Подключения пока не настроены", "Не вставляй сюда пароль или токен. Для Lolz потребуется API-токен и проверка доступных методов. Для FunPay подтверждённая официальная API-интеграция пока не реализована.")
                            "Тема", "Кастомизация" -> InfoCard("Оформление", "Сейчас доступна тёмная тема OSES. Переключение палитры и настройка плотности интерфейса ещё не реализованы.")
                            "Уведомления" -> InfoCard("Уведомления", "Локальные уведомления приложения пока не подключены к событиям площадок.")
                            "Финансы" -> {
                                InfoCard("Финансовая сводка", "Реальные баланс, комиссии и выплаты пока не загружаются.")
                                OutlinedButton(onClick = { page = "Финансы"; chosenSetting = null }) { Text("Открыть финансовую сводку") }
                            }
                            "Отзывы" -> {
                                InfoCard("Отзывы площадки", "Загрузка и ответы на реальные отзывы пока не подключены.")
                                OutlinedButton(onClick = { page = "Отзывы"; chosenSetting = null }) { Text("Открыть отзывы") }
                            }
                            "Заказы" -> {
                                InfoCard("Заказы площадки", "Реальные заказы пока не загружаются.")
                                OutlinedButton(onClick = { page = "Заказы"; chosenSetting = null }) { Text("Открыть заказы") }
                            }
                            "Поиск по нику" -> InfoCard("Поиск пользователя", "Поиск через FunPay/Lolz пока не подключён. Для него требуется рабочая интеграция с площадкой.")
                            "Партнёры" -> InfoCard("Партнёрская программа", "Партнёрские данные появятся после реализации и подключения соответствующего сервиса.")
                            "Предложения" -> Unit
                            "Обновления" -> InfoCard("OSES Manager 0.7.x", "История версий и проверка обновлений будут доступны здесь. Сейчас обновление выполняется установкой нового APK.")
                            else -> InfoCard("О приложении", "OSES Manager — помощник продавца. Реальные данные площадок не подменяются демонстрационными.")
                        }
                    } else when (page) {
                        "Обзор" -> {
                            Title("Обзор")
                            Text("Сводка $platform", color = muted)
                            Spacer(Modifier.height(12.dp))
                            Stat("Продажи", "—", "Нет подтверждённого подключения", Icons.Outlined.TrendingUp, green)
                            Stat("Доход", "—", "Реальные суммы пока не загружены", Icons.Outlined.AccountBalanceWallet, Color(0xFF79AFFF))
                            Stat("Заказы", "Демо-режим", "Пример данных не является статистикой магазина", Icons.Outlined.ShoppingCart, Color(0xFFFFC56B))
                            Stat("Аккаунты", accounts.count { it.platform == platform }.toString(), "Сохранены локально на устройстве", Icons.Outlined.Person, Color(0xFFB18BFF))
                            InfoCard("Подключение не настроено", "Сейчас здесь нет реальных продаж или заказов. Не вводи пароли и токены в демонстрационные поля.")
                        }
                        "Сообщения" -> {
                            Title("Сообщения")
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                listOf("Все", "Заказ", "Арбитраж").forEach { f ->
                                    FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f) })
                                }
                            }
                            Text("Пример списка диалогов · не данные аккаунта", color = muted, fontSize = 11.sp, modifier = Modifier.padding(vertical = 8.dp))
                            LazyColumn(Modifier.weight(1f)) {
                                items(demoChats.filter { filter == "Все" || it.type == filter }) { chat ->
                                    Row(Modifier.fillMaxWidth().clickable { reply = "Здравствуйте, ${chat.user}! Спасибо за сообщение. Сейчас проверю информацию."; suggested = false }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(shape = RoundedCornerShape(50), color = Color(0xFF202633), modifier = Modifier.size(46.dp)) {
                                            Box(contentAlignment = Alignment.Center) { Text(chat.user.take(1).uppercase(), color = accent, fontWeight = FontWeight.Bold) }
                                        }
                                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                            Text(chat.user, color = white, fontWeight = FontWeight.SemiBold)
                                            Text(chat.preview, color = muted, maxLines = 1)
                                        }
                                        Text(chat.time, color = muted, fontSize = 11.sp)
                                    }
                                    HorizontalDivider(color = Color(0xFF20232B))
                                }
                            }
                            Text("Быстрый ответ", color = white, fontWeight = FontWeight.SemiBold)
                            OutlinedTextField(reply, { reply = it }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { reply = "Здравствуйте! Спасибо за покупку. Если появятся вопросы — напишите." }) { Text("Шаблон") }
                                Button(onClick = { suggested = true }) { Text("Предложить ответ") }
                            }
                            if (suggested) InfoCard("Предложение помощника", "$reply\n\nОтправка не выполнена. Подтверждение и реальное подключение пока отсутствуют.")
                        }
                        "Заказы" -> {
                            Title("Заказы")
                            InfoCard("Нет подключения", "Реальные заказы $platform пока не загружаются. Ниже — демонстрационные статусы.")
                            listOf("Ожидает оплаты", "В работе", "Завершён").forEachIndexed { i, label ->
                                Stat(label, listOf("2", "1", "8")[i], "Демонстрационные значения", Icons.Outlined.ReceiptLong, listOf(Color(0xFFFFC56B), accent, green)[i])
                            }
                        }
                        "Финансы" -> {
                            Title("Финансы")
                            Stat("Баланс", "—", "Нет данных от площадки", Icons.Outlined.AccountBalanceWallet, green)
                            Stat("Доход за период", "—", "Подключение не настроено", Icons.Outlined.TrendingUp, accent)
                            InfoCard("Важно", "Не используй эти поля как финансовую отчётность: реальные операции ещё не получаются из FunPay или Lolz.")
                        }
                        "Отзывы" -> { Title("Отзывы"); InfoCard("Отзывы пока недоступны", "После подтверждения интеграции здесь появятся реальные отзывы и ответы.") }
                        "Склад" -> {
                            Title("Склад Lolz")
                            Text("Локальный список заготовок · без автоматической выдачи", color = muted, fontSize = 12.sp)
                            OutlinedTextField(stockText, { stockText = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Добавить позицию") })
                            Button(onClick = { if (stockText.isNotBlank()) { stock = stock + stockText.trim(); stockText = "" } }, modifier = Modifier.padding(top = 8.dp)) { Text("Добавить") }
                            LazyColumn { items(stock) { item -> Text("• $item", color = white, modifier = Modifier.padding(10.dp)) } }
                        }
                        "Настройки" -> {
                            if (chosenSetting == null) {
                                Title("Настройки")
                                OutlinedTextField(search, { search = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Поиск по настройкам") }, leadingIcon = { Icon(Icons.Outlined.Search, null) })
                                Spacer(Modifier.height(10.dp))
                                LazyColumn {
                                    items(settings.filter { it.name.contains(search, true) }) { s ->
                                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).background(panel, RoundedCornerShape(14.dp)).clickable { chosenSetting = s }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(s.icon, null, tint = s.tint)
                                            Text(s.name, color = white, modifier = Modifier.padding(start = 14.dp).weight(1f))
                                            Icon(Icons.Outlined.ChevronRight, null, tint = muted)
                                        }
                                    }
                                }
                            }
                        }
                        else -> Title(page)
                    }
                    if (page == "Настройки" && chosenSetting == null) {
                        // settings list is rendered above
                    }
                    if (page == "Магазины") {
                        Title("Аккаунты")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("FunPay", "Lolz").forEach { p -> FilterChip(selected = platform == p, onClick = { platform = p }, label = { Text(p) }) }
                        }
                        accounts.filter { it.platform == platform }.forEach { a -> InfoCard(a.name, "Аккаунт хранится локально. Авторизация площадки не подключена.") }
                        OutlinedTextField(newAccount, { newAccount = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Название аккаунта") })
                        Button(onClick = { if (newAccount.isNotBlank()) { accounts = accounts + Account(platform, newAccount.trim()); persistAccounts(context, accounts); newAccount = "" } }, modifier = Modifier.padding(top = 8.dp)) { Text("Добавить аккаунт") }
                    }
                }
            }
        }
    }
}

@Composable private fun Title(t: String) {
    Text(t, color = white, fontSize = 27.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 10.dp))
}
@Composable private fun InfoCard(title: String, body: String) {
    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Column(Modifier.padding(15.dp)) {
            Text(title, color = white, fontWeight = FontWeight.SemiBold)
            Text(body, color = muted, fontSize = 12.sp, modifier = Modifier.padding(top = 5.dp))
        }
    }
}
@Composable private fun Stat(title: String, value: String, note: String, icon: ImageVector, tint: Color) {
    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(28.dp))
            Column(Modifier.padding(start = 13.dp)) {
                Text(title, color = muted, fontSize = 12.sp)
                Text(value, color = white, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(note, color = muted, fontSize = 11.sp)
            }
        }
    }
}
