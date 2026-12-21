package com.oses.manager

import android.annotation.SuppressLint
import android.content.Context
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.graphics.Color as AndroidColor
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
import androidx.compose.ui.viewinterop.AndroidView

private val bg = Color(0xFF08090C)
private val tile = Color(0xFF111318)
private val tileSelected = Color(0xFF101E30)
private val purple = Color(0xFF9A72F5)
private val muted = Color(0xFF969BA6)
private val white = Color(0xFFF3F4F7)

data class ShopAccount(val platform: String, val title: String)
data class SettingItem(val title: String, val icon: ImageVector, val color: Color, val detail: String)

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

private val settingsItems = listOf(
    SettingItem("Аккаунт", Icons.Outlined.Person, Color(0xFF79AFFF), "Профили FunPay и Lolz, вход и переключение аккаунтов."),
    SettingItem("Тема", Icons.Outlined.DarkMode, Color(0xFFB18BFF), "Тёмная тема OSES Manager."),
    SettingItem("Кастомизация", Icons.Outlined.Palette, Color(0xFFFF80B5), "Цвета, плотность интерфейса и оформление."),
    SettingItem("Предложения", Icons.Outlined.LocalOffer, Color(0xFFFFA45F), "Инструменты для предложений и товаров."),
    SettingItem("Сообщения", Icons.Outlined.ChatBubbleOutline, Color(0xFF67C8E8), "Переписки и быстрые ответы площадок."),
    SettingItem("Уведомления", Icons.Outlined.Notifications, Color(0xFFFF8585), "Уведомления о сообщениях и заказах."),
    SettingItem("Заказы", Icons.Outlined.ShoppingCart, Color(0xFF64D4C0), "Заказы FunPay и Lolz."),
    SettingItem("Финансы", Icons.Outlined.AccountBalanceWallet, Color(0xFF75D99A), "Доход, комиссии, выплаты и статистика."),
    SettingItem("Отзывы", Icons.Outlined.StarOutline, Color(0xFFE9C65F), "Отзывы покупателей и ответы на них."),
    SettingItem("Поиск по нику", Icons.Outlined.Search, Color(0xFF60C4D8), "Поиск пользователя на площадке."),
    SettingItem("API", Icons.Outlined.Key, Color(0xFF9AA7BC), "Подключение API там, где площадка его предоставляет."),
    SettingItem("Партнёры", Icons.Outlined.Groups, Color(0xFFFFC56B), "Партнёрские инструменты."),
    SettingItem("Обновления", Icons.Outlined.AutoAwesome, Color(0xFFB4E879), "Версия приложения и изменения."),
    SettingItem("Инфо", Icons.Outlined.Info, Color(0xFF69C9E1), "О приложении OSES Manager.")
)

@Composable
private fun OSESApp(context: Context) {
    var page by remember { mutableStateOf("Обзор") }
    var accounts by remember { mutableStateOf(readAccounts(context)) }
    var selectedPlatform by remember { mutableStateOf("FunPay") }
    var selectedAccount by remember { mutableStateOf<ShopAccount?>(null) }
    var input by remember { mutableStateOf("") }
    var webUrl by remember { mutableStateOf("https://funpay.com/") }
    var selectedSetting by remember { mutableStateOf<SettingItem?>(null) }
    var replies by remember { mutableStateOf(listOf("Здравствуйте! Спасибо за покупку.", "Ваш заказ готов. Приятной игры!")) }
    var stock by remember { mutableStateOf(listOf<String>()) }
    var marketplaceView by remember { mutableStateOf<WebView?>(null) }

    MaterialTheme(colorScheme = darkColorScheme(primary = purple, background = bg, surface = tile)) {
        BackHandler(enabled = page == "Веб-площадка") { if (marketplaceView?.canGoBack() == true) marketplaceView?.goBack() else page = "Магазины" }
        Scaffold(containerColor = bg, bottomBar = {
            if (page != "Веб-площадка") NavigationBar(containerColor = Color(0xFF12141B)) {
                val tabs = listOf(Triple("Обзор", Icons.Outlined.Dashboard, "Обзор"),
                    Triple("Сообщения", Icons.Outlined.ChatBubbleOutline, "Сообщения"),
                    Triple("Магазины", Icons.Outlined.Storefront, "Магазины"),
                    Triple("Настройки", Icons.Outlined.Settings, "Настройки"))
                tabs.forEach { (label, icon, route) ->
                    NavigationBarItem(selected = page == route, onClick = { page = route; selectedSetting = null },
                        icon = { Icon(icon, null) }, label = { Text(label, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = purple, indicatorColor = Color(0xFF282238), selectedTextColor = white, unselectedTextColor = muted))
                }
            }
        }) { pad ->
            Column(Modifier.fillMaxSize().background(bg).padding(pad).then(if (page == "Веб-площадка") Modifier else Modifier.padding(horizontal = 18.dp, vertical = 14.dp))) {
                if (page == "Веб-площадка") {
                    Row(
                        modifier = Modifier.fillMaxWidth().background(Color(0xFF101116)).padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { page = "Магазины" }) {
                            Icon(Icons.Outlined.ArrowBack, "Назад в OSES Manager", tint = white)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("OSES MANAGER", color = white, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(if (webUrl.contains("funpay")) "FunPay · защищённый вход" else "Lolz · защищённый вход", color = muted, fontSize = 11.sp)
                        }
                        IconButton(onClick = { marketplaceView?.reload() }) { Icon(Icons.Outlined.Refresh, "Обновить площадку", tint = muted) }
                        Icon(Icons.Outlined.VerifiedUser, null, tint = Color(0xFF75D99A))
                        Spacer(Modifier.width(10.dp))
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("OSES MANAGER", color = white, fontSize = 22.sp, fontWeight = FontWeight.Black)
                            Text("Панель управления магазинами", color = muted, fontSize = 12.sp)
                        }
                        IconButton(onClick = { page = "Настройки"; selectedSetting = settingsItems.last() }) {
                            Icon(Icons.Outlined.MoreVert, "Информация", tint = muted)
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
                when (page) {
                    "Обзор" -> {
                        Text("Обзор", color = white, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(14.dp))
                        StatCard("Магазины", accounts.size.toString(), "Профили сохранены на устройстве", Icons.Outlined.Storefront, Color(0xFF79AFFF))
                        StatCard("Заказы", "Открой площадку", "Реальные данные появятся после интеграции", Icons.Outlined.ShoppingCart, Color(0xFF64D4C0))
                        StatCard("Доход", "—", "Статистика площадок ещё не подключена", Icons.Outlined.AccountBalanceWallet, Color(0xFF75D99A))
                        Text("Используй вкладки снизу для сообщений, магазинов и настроек.", color = muted, fontSize = 12.sp)
                    }
                    "Сообщения" -> {
                        if (selectedSetting != null) selectedSetting = null
                        Text("Сообщения", color = white, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Все", "Заказы", "Арбитраж").forEachIndexed { index, label ->
                                FilterChip(selected = index == 0, onClick = { }, label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF347CC5), selectedLabelColor = white, labelColor = muted))
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Card(colors = CardDefaults.cardColors(containerColor = tile), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Icon(Icons.Outlined.ChatBubbleOutline, null, tint = Color(0xFF67C8E8), modifier = Modifier.size(30.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("Переписки площадок", color = white, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                                Text("Открой сообщения FunPay или Lolz внутри приложения. Здесь появится единый список чатов после подключения чтения переписок.", color = muted, fontSize = 12.sp)
                                Spacer(Modifier.height(12.dp))
                                Button(onClick = { webUrl = "https://funpay.com/chat/"; page = "Веб-площадка" }, modifier = Modifier.fillMaxWidth()) { Text("Открыть сообщения FunPay") }
                                OutlinedButton(onClick = { webUrl = "https://lolz.live/"; page = "Веб-площадка" }, modifier = Modifier.fillMaxWidth()) { Text("Открыть Lolz") }
                            }
                        }
                    }
                    "Магазины" -> {
                        Text("Магазины", color = white, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = selectedPlatform == "FunPay", onClick = { selectedPlatform = "FunPay" }, label = { Text("FunPay") })
                            FilterChip(selected = selectedPlatform == "Lolz", onClick = { selectedPlatform = "Lolz" }, label = { Text("Lolz") })
                        }
                        LazyColumn(Modifier.weight(1f, fill = false)) {
                            items(accounts.filter { it.platform == selectedPlatform }) { a ->
                                Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), colors = CardDefaults.cardColors(containerColor = tile), shape = RoundedCornerShape(16.dp)) {
                                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(if (a.platform == "FunPay") Icons.Outlined.Store else Icons.Outlined.ShoppingBag, null, tint = purple, modifier = Modifier.size(28.dp))
                                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                            Text(a.title, color = white, fontWeight = FontWeight.SemiBold)
                                            Text(a.platform, color = muted, fontSize = 11.sp)
                                        }
                                        TextButton(onClick = { selectedAccount = a; webUrl = if (a.platform == "FunPay") "https://funpay.com/" else "https://lolz.live/"; page = "Веб-площадка" }) { Text("Открыть") }
                                    }
                                }
                            }
                        }
                        AddField(input, { input = it }, "Название аккаунта")
                        Button(onClick = { if (input.isNotBlank()) { val updated = accounts + ShopAccount(selectedPlatform, input.trim()); accounts = updated; saveAccounts(context, updated); input = "" } }, modifier = Modifier.padding(top = 6.dp)) { Text("Добавить аккаунт") }
                    }
                    "Настройки" -> {
                        if (selectedSetting == null) {
                            Text("Настройки", color = white, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(14.dp))
                            OutlinedTextField(input, { input = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Поиск по настройкам", color = muted) }, leadingIcon = { Icon(Icons.Outlined.Search, null, tint = muted) }, singleLine = true)
                            Spacer(Modifier.height(12.dp))
                            val filtered = settingsItems.filter { it.title.contains(input, ignoreCase = true) }
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                filtered.chunked(2).forEach { pair ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        pair.forEach { item ->
                                            SettingTile(item, Modifier.weight(1f)) { selectedSetting = item }
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { selectedSetting = null }) { Icon(Icons.Outlined.ArrowBack, "Назад", tint = white) }
                                Text(selectedSetting!!.title, color = white, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(12.dp))
                            Card(colors = CardDefaults.cardColors(containerColor = tile), shape = RoundedCornerShape(18.dp)) {
                                Column(Modifier.padding(18.dp)) {
                                    Icon(selectedSetting!!.icon, null, tint = selectedSetting!!.color, modifier = Modifier.size(36.dp))
                                    Spacer(Modifier.height(10.dp))
                                    Text(selectedSetting!!.detail, color = white, fontSize = 15.sp)
                                    Spacer(Modifier.height(10.dp))
                                    Text("Раздел подготовлен в интерфейсе. Подключение функций и данных площадок будет добавляться отдельно.", color = muted, fontSize = 12.sp)
                                    if (selectedSetting!!.title == "Аккаунт") {
                                        Button(onClick = { page = "Магазины"; selectedSetting = null }) { Text("Управление аккаунтами") }
                                    }
                                    if (selectedSetting!!.title == "Сообщения") {
                                        Button(onClick = { page = "Сообщения"; selectedSetting = null }) { Text("Открыть сообщения") }
                                    }
                                }
                            }
                        }
                    }
                    "Веб-площадка" -> {
                        MarketplaceWebView(webUrl, Modifier.weight(1f).fillMaxWidth()) { marketplaceView = it }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingTile(item: SettingItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(modifier.height(92.dp).clickable { onClick() }, colors = CardDefaults.cardColors(containerColor = tile), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxSize().padding(horizontal = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(item.icon, null, tint = item.color, modifier = Modifier.size(25.dp))
            Spacer(Modifier.width(10.dp))
            Text(item.title, color = white, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, note: String, icon: ImageVector, accent: Color) {
    Card(Modifier.fillMaxWidth().padding(bottom = 11.dp), colors = CardDefaults.cardColors(containerColor = tile), shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(28.dp))
            Column(Modifier.padding(start = 14.dp)) {
                Text(title, color = muted, fontSize = 13.sp)
                Text(value, color = white, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text(note, color = muted, fontSize = 11.sp)
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun MarketplaceWebView(url: String, modifier: Modifier = Modifier, onCreated: (WebView) -> Unit = {}) {
    key(url) {
        AndroidView(
            modifier = modifier.fillMaxSize().background(Color(0xFF0B0D12)),
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(AndroidColor.rgb(11, 13, 18))
                    overScrollMode = WebView.OVER_SCROLL_NEVER
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadsImagesAutomatically = true
                    settings.allowFileAccess = false
                    settings.javaScriptCanOpenWindowsAutomatically = true
                    settings.setSupportMultipleWindows(false)
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = false
                    settings.textZoom = 100
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: android.webkit.WebResourceRequest): Boolean = false
                        override fun onPageFinished(view: WebView, pageUrl: String) {
                            super.onPageFinished(view, pageUrl)
                            view.evaluateJavascript("""
                                (function() {
                                  var old = document.getElementById('oses-dark-theme');
                                  if (old) old.remove();
                                  var s = document.createElement("style");
                                  s.id = "oses-dark-theme";
                                  s.textContent = "html,body{background:#0b0d12!important;color:#e8eaf0!important;min-height:100%!important}body,.wrapper,.container,.content,.chat,.chat-list,.chat-list-container,.chat-list-body,.chat-list-items,.chat-list-item,.chat-list-item-body,.chat-header,.chat-message-list,.chat-room,.tc,.tc-main{background-color:#0b0d12!important;color:#e8eaf0!important}.chat-list-item,.chat-list-item-body,.chat-list-item:hover,.chat-header,.chat-message,.chat-message-list{border-color:#252a35!important}a{color:#8dbbff!important}input,textarea,select,.form-control{background:#171b24!important;color:#f3f4f7!important;border-color:#343b49!important}.text-muted,.text-secondary,small{color:#969eac!important}img{max-width:100%}";
                                  document.head.appendChild(s);
                                })();
                            """.trimIndent(), null)
                        }
                    }
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    onCreated(this)
                    loadUrl(url)
                }
            },
            update = { view ->
                onCreated(view)
                if (view.url.isNullOrEmpty() || view.url == "about:blank") view.loadUrl(url)
            }
        )
    }
}

@Composable
private fun AddField(value: String, onChange: (String) -> Unit, hint: String) {
    OutlinedTextField(value, onChange, label = { Text(hint) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
}
