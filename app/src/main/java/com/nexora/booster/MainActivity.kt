package com.nexora.booster

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private var systemData by mutableStateOf(SystemData())
    private var apps by mutableStateOf<List<Game>>(emptyList())
    private var loading by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {

                launch {
                    apps = withContext(Dispatchers.IO) {
                        GameRepository.load(this@MainActivity)
                    }
                    loading = false
                }

                while (isActive) {
                    systemData = SystemMonitor.read(this@MainActivity)
                    delay(2000)
                }
            }
        }

        setContent {
            NexoraApp()
        }
    }

    private fun settings(action: String) {
        runCatching {
            startActivity(Intent(action))
        }.onFailure {
            runCatching {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        }
    }

    @Composable
    private fun NexoraApp() {

        val prefs = remember {
            getSharedPreferences("nexora_v1", Context.MODE_PRIVATE)
        }

        var tab by remember { mutableIntStateOf(0) }

        var themeIndex by remember {
            mutableIntStateOf(
                prefs.getInt("theme", 0)
                    .coerceIn(0, Palettes.lastIndex)
            )
        }

        var animation by remember {
            mutableStateOf(prefs.getBoolean("animation", true))
        }

        var vibration by remember {
            mutableStateOf(prefs.getBoolean("vibration", true))
        }

        var saved by remember {
            mutableStateOf(
                prefs.getStringSet("games", emptySet())
                    .orEmpty().toSet()
            )
        }

        var selected by remember {
            mutableStateOf(prefs.getString("selected", null))
        }

        var hidden by remember {
            mutableStateOf(
                prefs.getStringSet("hidden", emptySet())
                    .orEmpty().toSet()
            )
        }

        var history by remember {
            mutableStateOf(
                prefs.getString("history", "")
                    .orEmpty()
                    .split("|")
                    .filter { it.isNotBlank() }
            )
        }

        var picker by remember { mutableStateOf(false) }
        var report by remember { mutableStateOf(false) }
        var query by remember { mutableStateOf("") }
        var launchRevision by remember { mutableIntStateOf(0) }

        val palette = Palettes[themeIndex]
        val haptic = LocalHapticFeedback.current
        val data = systemData

        val library = remember(apps, saved, hidden) {
            apps.filter {
                (it.isGame || it.pkg in saved) &&
                    it.pkg !in hidden
            }
        }

        val selectedGame = library.find {
            it.pkg == selected
        } ?: library.firstOrNull()

        val recent = remember(apps, history) {
            history.mapNotNull { pkg ->
                apps.find { it.pkg == pkg }
            }
        }

        fun selectGame(game: Game) {
            selected = game.pkg
            prefs.edit()
                .putString("selected", game.pkg)
                .apply()
        }

        fun addGame(game: Game) {
            saved = saved + game.pkg
            hidden = hidden - game.pkg

            prefs.edit()
                .putStringSet("games", saved)
                .putStringSet("hidden", hidden)
                .apply()

            selectGame(game)
        }

        fun removeGame(game: Game) {
            saved = saved - game.pkg
            hidden = hidden + game.pkg

            prefs.edit()
                .putStringSet("games", saved)
                .putStringSet("hidden", hidden)
                .apply()

            if (selected == game.pkg) {
                selected = null
                prefs.edit().remove("selected").apply()
            }
        }

        fun launchGame(game: Game) {
            selectGame(game)

            if (GameRepository.launch(this, game)) {
                val key = "launch_${game.pkg}"

                history = (
                    listOf(game.pkg) +
                    history.filter { it != game.pkg }
                ).take(10)

                prefs.edit()
                    .putInt(key, prefs.getInt(key, 0) + 1)
                    .putString("history", history.joinToString("|"))
                    .apply()

                launchRevision++
            } else {
                Toast.makeText(
                    this,
                    "Не удалось запустить игру",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        val counts = remember(apps, launchRevision) {
            apps.associate {
                it.pkg to prefs.getInt("launch_${it.pkg}", 0)
            }
        }

        val titles = listOf(
            "Главная", "Игры", "Монитор", "Стиль"
        )

        val icons = listOf(
            Icons.Default.Home,
            Icons.Default.SportsEsports,
            Icons.Default.Memory,
            Icons.Default.Palette
        )

        BackHandler(enabled = tab != 0 && !picker && !report) {
            tab = 0
        }

        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = palette.primary,
                secondary = palette.secondary,
                background = Background,
                surface = CardColor,
                onSurface = Color.White,
                onPrimary = Background
            )
        ) {

            Scaffold(
                containerColor = Background,
                bottomBar = {
                    NavigationBar(
                        containerColor = Color(0xFF101019),
                        tonalElevation = 0.dp
                    ) {
                        titles.forEachIndexed { index, title ->
                            NavigationBarItem(
                                selected = tab == index,
                                onClick = { tab = index },
                                icon = {
                                    Icon(
                                        icons[index],
                                        contentDescription = title
                                    )
                                },
                                label = {
                                    Text(title, fontSize = 11.sp)
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = palette.primary,
                                    selectedTextColor = palette.primary,
                                    indicatorColor = palette.primary
                                        .copy(alpha = 0.14f),
                                    unselectedIconColor = Muted,
                                    unselectedTextColor = Muted
                                )
                            )
                        }
                    }
                }
            ) { padding ->

                key(tab) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentPadding = PaddingValues(
                            horizontal = 19.dp,
                            vertical = 19.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(15.dp)
                    ) {

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Bolt,
                                    contentDescription = null,
                                    modifier = Modifier.size(39.dp),
                                    tint = palette.primary
                                )

                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "NEXORA",
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 26.sp,
                                        letterSpacing = 3.sp
                                    )

                                    Text(
                                        "GAMING PERFORMANCE",
                                        fontSize = 10.sp,
                                        color = palette.secondary,
                                        letterSpacing = 1.5.sp
                                    )
                                }

                                Text(
                                    "V1.0",
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            palette.primary.copy(
                                                alpha = 0.15f
                                            )
                                        )
                                        .padding(
                                            horizontal = 12.dp,
                                            vertical = 7.dp
                                        ),
                                    color = palette.primary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        when (tab) {

                            0 -> {
                                item {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement =
                                            Arrangement.spacedBy(9.dp)
                                    ) {
                                        StatCard(
                                            "RAM",
                                            "${data.ramPercent}%",
                                            palette.primary,
                                            Modifier.weight(1f)
                                        )

                                        StatCard(
                                            "БАТАРЕЯ °C",
                                            data.temperature?.let {
                                                "${it.toInt()}°"
                                            } ?: "—",
                                            if (
                                                (data.temperature ?: 0f)
                                                    >= 43f
                                            ) Danger else palette.secondary,
                                            Modifier.weight(1f)
                                        )

                                        StatCard(
                                            "ДИСПЛЕЙ",
                                            "${data.hz} Гц",
                                            Healthy,
                                            Modifier.weight(1f)
                                        )
                                    }
                                }

                                item {
                                    BoostRing(
                                        palette = palette,
                                        animate = animation
                                    ) {
                                        if (vibration) {
                                            haptic.performHapticFeedback(
                                                HapticFeedbackType.LongPress
                                            )
                                        }

                                        systemData = SystemMonitor.read(
                                            this@MainActivity
                                        )

                                        report = true
                                    }
                                }

                                item {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment =
                                            Alignment.CenterHorizontally
                                    ) {
                                        val warning =
                                            data.thermal >= 3 ||
                                            data.lowMemory ||
                                            data.powerSave

                                        Text(
                                            if (warning)
                                                "ПРОВЕРЬТЕ СОСТОЯНИЕ СИСТЕМЫ"
                                            else
                                                "КРИТИЧЕСКИХ ПРЕДУПРЕЖДЕНИЙ НЕТ",
                                            color = if (warning)
                                                Warning else Healthy,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Spacer(Modifier.height(7.dp))

                                        Text(
                                            selectedGame?.name
                                                ?: "Выберите игру",
                                            color = Muted,
                                            fontSize = 14.sp
                                        )
                                    }
                                }

                                item {
                                    Panel {
                                        InfoRow(
                                            "Свободно RAM",
                                            "%.1f ГБ".format(data.freeRam),
                                            palette.secondary
                                        )

                                        LinearProgressIndicator(
                                            progress = {
                                                data.ramPercent / 100f
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                                .clip(CircleShape),
                                            color = palette.primary,
                                            trackColor = Color.White
                                                .copy(alpha = 0.08f)
                                        )

                                        InfoRow(
                                            "Аккумулятор",
                                            data.charge?.let {
                                                "$it%"
                                            } ?: "—",
                                            Healthy
                                        )
                                    }
                                }

                                item {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement =
                                            Arrangement.SpaceBetween,
                                        verticalAlignment =
                                            Alignment.CenterVertically
                                    ) {
                                        SectionTitle("Мои игры")

                                        IconButton(
                                            onClick = { picker = true }
                                        ) {
                                            Icon(
                                                Icons.Default.Add,
                                                contentDescription =
                                                    "Добавить игру",
                                                tint = palette.primary
                                            )
                                        }
                                    }
                                }

                                if (library.isEmpty()) {
                                    item {
                                        Panel {
                                            Text(
                                                if (loading)
                                                    "Поиск установленных игр..."
                                                else
                                                    "Добавьте первую игру в библиотеку.",
                                                color = Muted
                                            )

                                            Spacer(Modifier.height(12.dp))

                                            Button(
                                                onClick = { picker = true }
                                            ) {
                                                Text("Добавить игру")
                                            }
                                        }
                                    }
                                }

                                items(
                                    library.take(5),
                                    key = { "home_${it.pkg}" }
                                ) { game ->
                                    GameRow(
                                        game = game,
                                        palette = palette,
                                        selected =
                                            game.pkg == selectedGame?.pkg,
                                        launches = counts[game.pkg] ?: 0,
                                        onSelect = { selectGame(game) },
                                        onPlay = { launchGame(game) }
                                    )
                                }

                                if (library.size > 5) {
                                    item {
                                        TextButton(
                                            onClick = { tab = 1 }
                                        ) {
                                            Text("Все игры →")
                                        }
                                    }
                                }
                            }

                            1 -> {
                                item {
                                    SectionTitle("Игровая библиотека")
                                }

                                item {
                                    Button(
                                        onClick = { picker = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(55.dp),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = null
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Добавить приложение")
                                    }
                                }

                                item {
                                    Text(
                                        "Игр в библиотеке: ${library.size}",
                                        color = Muted
                                    )
                                }

                                items(
                                    library,
                                    key = { "library_${it.pkg}" }
                                ) { game ->
                                    GameRow(
                                        game = game,
                                        palette = palette,
                                        selected =
                                            game.pkg == selectedGame?.pkg,
                                        launches = counts[game.pkg] ?: 0,
                                        onSelect = { selectGame(game) },
                                        onPlay = { launchGame(game) },
                                        onRemove = { removeGame(game) }
                                    )
                                }

                                if (recent.isNotEmpty()) {
                                    item {
                                        SectionTitle("Недавние запуски")
                                    }

                                    items(
                                        recent,
                                        key = { "recent_${it.pkg}" }
                                    ) { game ->
                                        GameRow(
                                            game = game,
                                            palette = palette,
                                            selected = false,
                                            launches = counts[game.pkg] ?: 0,
                                            onSelect = { selectGame(game) },
                                            onPlay = { launchGame(game) }
                                        )
                                    }
                                }
                            }

                            2 -> {
                                item {
                                    SectionTitle("Монитор системы")
                                }

                                item {
                                    Panel {
                                        Text(
                                            "ОПЕРАТИВНАЯ ПАМЯТЬ",
                                            color = palette.primary,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Spacer(Modifier.height(15.dp))

                                        Text(
                                            "${data.ramPercent}%",
                                            color = Color.White,
                                            fontSize = 38.sp,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Spacer(Modifier.height(10.dp))

                                        LinearProgressIndicator(
                                            progress = {
                                                data.ramPercent / 100f
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(9.dp)
                                                .clip(CircleShape),
                                            color = palette.primary
                                        )

                                        InfoRow(
                                            "Всего",
                                            "%.2f ГБ".format(data.totalRam)
                                        )

                                        InfoRow(
                                            "Доступно",
                                            "%.2f ГБ".format(data.freeRam),
                                            Healthy
                                        )

                                        InfoRow(
                                            "Занято",
                                            "%.2f ГБ".format(
                                                data.totalRam - data.freeRam
                                            )
                                        )
                                    }
                                }

                                item {
                                    Panel {
                                        Text(
                                            "ПИТАНИЕ И ТЕМПЕРАТУРА",
                                            color = palette.secondary,
                                            fontWeight = FontWeight.Bold
                                        )

                                        InfoRow(
                                            "Заряд",
                                            data.charge?.let {
                                                "$it%"
                                            } ?: "—"
                                        )

                                        InfoRow(
                                            "Батарея",
                                            data.temperature?.let {
                                                "$it °C"
                                            } ?: "Нет данных"
                                        )

                                        InfoRow(
                                            "Энергосбережение",
                                            if (data.powerSave)
                                                "Включено"
                                            else "Выключено",
                                            if (data.powerSave)
                                                Warning else Healthy
                                        )

                                        Text(
                                            SystemMonitor.thermalText(
                                                data.thermal
                                            ),
                                            color = if (data.thermal >= 3)
                                                Danger else Healthy
                                        )
                                    }
                                }

                                item {
                                    Panel {
                                        SectionTitle("Дисплей")

                                        InfoRow(
                                            "Частота",
                                            "${data.hz} Гц",
                                            palette.secondary
                                        )

                                        Text(
                                            "Частота экрана не является FPS игры.",
                                            color = Muted,
                                            fontSize = 12.sp
                                        )
                                    }
                                }

                                item {
                                    SectionTitle("Инструменты")
                                }

                                val tools = listOf(
                                    "Управление приложениями" to
                                        Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS,
                                    "Хранилище и очистка" to
                                        Settings.ACTION_INTERNAL_STORAGE_SETTINGS,
                                    "Энергосбережение" to
                                        Settings.ACTION_BATTERY_SAVER_SETTINGS,
                                    "Настройки дисплея" to
                                        Settings.ACTION_DISPLAY_SETTINGS,
                                    "Не беспокоить" to
                                        "android.settings.ZEN_MODE_SETTINGS"
                                )

                                items(tools) { tool ->
                                    OutlinedButton(
                                        onClick = {
                                            settings(tool.second)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(53.dp),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Text(tool.first)
                                    }
                                }

                                item {
                                    Text(
                                        "Данные обновляются каждые 2 секунды, " +
                                            "пока приложение находится на экране.",
                                        color = Muted,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            3 -> {
                                item {
                                    SectionTitle("Персонализация")
                                }

                                item {
                                    Panel {
                                        Text(
                                            "ЦВЕТОВАЯ ТЕМА",
                                            color = palette.primary,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Spacer(Modifier.height(16.dp))

                                        Palettes.forEachIndexed {
                                            index, option ->

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(
                                                        RoundedCornerShape(
                                                            15.dp
                                                        )
                                                    )
                                                    .clickable {
                                                        themeIndex = index
                                                        prefs.edit()
                                                            .putInt(
                                                                "theme",
                                                                index
                                                            )
                                                            .apply()
                                                    }
                                                    .padding(vertical = 13.dp),
                                                verticalAlignment =
                                                    Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    Modifier
                                                        .size(34.dp)
                                                        .background(
                                                            Brush.linearGradient(
                                                                listOf(
                                                                    option.primary,
                                                                    option.secondary
                                                                )
                                                            ),
                                                            CircleShape
                                                        )
                                                )

                                                Spacer(Modifier.width(15.dp))

                                                Text(
                                                    option.name,
                                                    color = Color.White,
                                                    modifier = Modifier
                                                        .weight(1f),
                                                    fontWeight =
                                                        FontWeight.Bold
                                                )

                                                if (themeIndex == index) {
                                                    Icon(
                                                        Icons.Default.Check,
                                                        contentDescription =
                                                            "Выбрано",
                                                        tint = option.primary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                item {
                                    Panel {
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            verticalAlignment =
                                                Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Анимации",
                                                modifier = Modifier.weight(1f)
                                            )

                                            Switch(
                                                checked = animation,
                                                onCheckedChange = {
                                                    animation = it
                                                    prefs.edit()
                                                        .putBoolean(
                                                            "animation", it
                                                        )
                                                        .apply()
                                                }
                                            )
                                        }

                                        Row(
                                            Modifier.fillMaxWidth(),
                                            verticalAlignment =
                                                Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Тактильная отдача",
                                                modifier = Modifier.weight(1f)
                                            )

                                            Switch(
                                                checked = vibration,
                                                onCheckedChange = {
                                                    vibration = it
                                                    prefs.edit()
                                                        .putBoolean(
                                                            "vibration", it
                                                        )
                                                        .apply()
                                                }
                                            )
                                        }
                                    }
                                }

                                item {
                                    Panel {
                                        SectionTitle("О приложении")

                                        InfoRow("Название", "NEXORA")
                                        InfoRow("Версия", "1.0")
                                        InfoRow("Язык", "Kotlin")
                                        InfoRow("Интерфейс", "Compose")

                                        InfoRow(
                                            "Устройство",
                                            android.os.Build.MODEL
                                        )

                                        InfoRow(
                                            "Android",
                                            android.os.Build.VERSION.RELEASE
                                        )

                                        Spacer(Modifier.height(10.dp))

                                        Text(
                                            "Без рекламы. Без регистрации. " +
                                                "Данные хранятся на устройстве.",
                                            color = Muted,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(Modifier.height(14.dp))
                        }
                    }
                }
            }

            if (picker) {
                AlertDialog(
                    onDismissRequest = {
                        picker = false
                        query = ""
                    },
                    title = {
                        Text("Добавить игру")
                    },
                    text = {
                        Column {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                label = { Text("Поиск приложений") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(Modifier.height(12.dp))

                            val filtered = apps.filter {
                                it.name.contains(
                                    query,
                                    ignoreCase = true
                                )
                            }

                            LazyColumn(
                                modifier = Modifier.heightIn(max = 390.dp),
                                verticalArrangement =
                                    Arrangement.spacedBy(8.dp)
                            ) {
                                items(
                                    filtered,
                                    key = { it.pkg }
                                ) { game ->

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                addGame(game)
                                                picker = false
                                                query = ""
                                            }
                                            .padding(7.dp),
                                        verticalAlignment =
                                            Alignment.CenterVertically
                                    ) {
                                        GameIcon(game)

                                        Spacer(Modifier.width(12.dp))

                                        Text(
                                            game.name,
                                            modifier = Modifier.weight(1f),
                                            fontSize = 15.sp
                                        )

                                        if (library.any {
                                            it.pkg == game.pkg
                                        }) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription =
                                                    "Добавлено",
                                                tint = Healthy
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                picker = false
                                query = ""
                            }
                        ) {
                            Text("Закрыть")
                        }
                    }
                )
            }

            if (report) {
                AlertDialog(
                    onDismissRequest = { report = false },
                    title = {
                        Text("⚡ Проверка системы")
                    },
                    text = {
                        Column(
                            modifier = Modifier.verticalScroll(
                                rememberScrollState()
                            )
                        ) {
                            Text(
                                selectedGame?.name
                                    ?: "Игра не выбрана",
                                color = palette.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )

                            Spacer(Modifier.height(14.dp))

                            InfoRow(
                                "Доступно RAM",
                                "%.1f ГБ".format(data.freeRam),
                                Healthy
                            )

                            InfoRow(
                                "Частота дисплея",
                                "${data.hz} Гц"
                            )

                            InfoRow(
                                "Батарея",
                                data.temperature?.let {
                                    "$it °C"
                                } ?: "—"
                            )

                            Text(
                                SystemMonitor.thermalText(data.thermal),
                                color = if (data.thermal >= 3)
                                    Danger else Healthy
                            )

                            if (data.lowMemory) {
                                Spacer(Modifier.height(10.dp))

                                Text(
                                    "Система сообщает о нехватке памяти.",
                                    color = Warning
                                )
                            }

                            if (data.powerSave) {
                                Spacer(Modifier.height(10.dp))

                                Text(
                                    "Энергосбережение может ограничивать " +
                                        "производительность.",
                                    color = Warning
                                )

                                TextButton(
                                    onClick = {
                                        settings(
                                            Settings.ACTION_BATTERY_SAVER_SETTINGS
                                        )
                                    }
                                ) {
                                    Text("Настройки питания")
                                }
                            }

                            if (data.thermal >= 3) {
                                Spacer(Modifier.height(10.dp))

                                Text(
                                    "Рекомендуется дать устройству остыть.",
                                    color = Danger
                                )
                            }

                            Spacer(Modifier.height(14.dp))

                            Text(
                                "Проверка не изменяет частоты процессора " +
                                    "и не отключает системную защиту.",
                                color = Muted,
                                fontSize = 12.sp
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                report = false

                                if (selectedGame != null) {
                                    launchGame(selectedGame)
                                } else {
                                    picker = true
                                }
                            }
                        ) {
                            Text(
                                if (selectedGame != null)
                                    "Запустить"
                                else "Выбрать игру"
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { report = false }
                        ) {
                            Text("Закрыть")
                        }
                    }
                )
            }
        }
    }
}
