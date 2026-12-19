package app.keipanel

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.util.Date

private val Blue = Color(0xFF7CC4FF)
private val Pink = Color(0xFFF7A3C5)
private val Good = Color(0xFF50DC78)
private val Warn = Color(0xFFF0D246)
private val Slow = Color(0xFFF5963C)
private val Bad = Color(0xFFF05050)

@Composable
fun KeiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Blue, onPrimary = Color(0xFF00263F), secondary = Pink,
            background = Color(0xFF0E1726), surface = Color(0xFF0E1726),
            surfaceVariant = Color(0xFF16233A), onSurface = Color(0xFFE3ECF8), onSurfaceVariant = Color(0xFFA9B8CF),
        ),
        content = content,
    )
}

@Composable
fun AppScreen(vm: MainVM) {
    val ctx = LocalContext.current
    val pickArchive = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::stageArchive) }
    val pickTree = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { it?.let { u -> vm.stageTree(u, true) } }
    val arch = { pickArchive.launch(arrayOf("*/*")) }
    val tree = { pickTree.launch(null) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                listOf("Главная" to Icons.Filled.Home, "Управление" to Icons.Filled.Tune,
                    "Терминал" to Icons.Filled.Terminal, "Настройки" to Icons.Filled.Settings)
                    .forEachIndexed { i, (t, icon) ->
                        NavigationBarItem(selected = vm.tab == i, onClick = { vm.tab = i },
                            icon = { Icon(icon, t) }, label = { Text(t, maxLines = 1, fontSize = 11.sp) })
                    }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (vm.tab) {
                0 -> HomeScreen(vm, arch, tree)
                1 -> ControlScreen(vm, arch, tree)
                2 -> TerminalScreen(vm)
                else -> SettingsScreen(vm)
            }
        }
    }

    vm.busy?.let {
        AlertDialog(onDismissRequest = {}, confirmButton = {}, title = { Text("Подождите") },
            text = { Row(verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(28.dp)); Spacer(Modifier.width(16.dp)); Text(it) } })
    }
    vm.message?.let {
        AlertDialog(onDismissRequest = { vm.message = null }, confirmButton = { TextButton({ vm.message = null }) { Text("OK") } }, text = { Text(it) })
    }
    vm.pending?.let { p ->
        var replace by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = vm::cancelInstall,
            title = { Text(if (vm.installed) "Обновить бота?" else "Загрузить бота?") },
            text = {
                Column {
                    Text("Найдено файлов: ${p.files}." + if (p.hasEnv) "\nКлючи из .env будут перенесены в зашифрованное хранилище, сам файл сохранён не будет." else "")
                    if (vm.installed) {
                        Text("\nПеред обновлением автоматически создаётся снимок текущих файлов — к нему можно откатиться.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (p.hasData) Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(replace, { replace = it })
                            Text("Заменить данные (база, persona.txt) данными из источника")
                        }
                    }
                }
            },
            confirmButton = { Button({ vm.confirmInstall(replace) }) { Text(if (vm.installed) "Обновить" else "Загрузить") } },
            dismissButton = { TextButton(vm::cancelInstall) { Text("Отмена") } },
        )
    }
}

// ============================================================ Главная

private fun levelColor(level: String) = when (level) { "good" -> Good; "warn" -> Warn; "slow" -> Slow; else -> Bad }
private fun aiLevel(ok: Boolean, ms: Double) = if (!ok) "bad" else if (ms < 800) "good" else if (ms < 2000) "warn" else "slow"
private fun pingLevel(ms: Double?) = if (ms == null) "bad" else if (ms < 250) "good" else if (ms < 600) "warn" else "bad"

@Composable
private fun Dot(color: Color) = Text("●", color = color, fontSize = 14.sp)

@Composable
private fun InfoRow(color: Color, title: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Dot(color); Spacer(Modifier.width(8.dp))
        Text(title, color = Pink); Spacer(Modifier.weight(1f)); Text(value)
    }
}

private fun uptime(ms: Long): String {
    val m = ms / 60_000
    return when { m < 1 -> "меньше минуты"; m < 60 -> "$m мин"; m < 1440 -> "${m / 60} ч ${m % 60} мин"; else -> "${m / 1440} д ${(m % 1440) / 60} ч" }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp).fillMaxWidth()) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Pink)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
fun HomeScreen(vm: MainVM, onArchive: () -> Unit, onTree: () -> Unit) {
    val ctx = LocalContext.current
    val run = vm.run
    val st = vm.status
    val (title, color) = when {
        run.active && run.state == "running" -> "Работает" to Good
        run.active && run.state == "stopping" -> "Останавливается…" to Warn
        run.active -> "Запуск…" to Warn
        run.state == "error" -> "Ошибка" to Bad
        else -> "Остановлен" to Slow
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SectionCard("Бот «Кей»") {
                Row(verticalAlignment = Alignment.CenterVertically) { Dot(color); Spacer(Modifier.width(8.dp)); Text(title, style = MaterialTheme.typography.headlineSmall) }
                if (run.running) Text("Аптайм: ${uptime(System.currentTimeMillis() - run.since)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (run.message.isNotBlank() && run.state != "running") Text(run.message, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (run.restarts > 0 && run.active) Text("Перезапусков: ${run.restarts}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                if (!vm.installed) {
                    Text("Приложение пустое: загрузите файлы бота — архив .tar.gz или .zip либо папку с ботом (в списке источников есть и Termux).")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onArchive) { Text("Загрузить архив") }
                        OutlinedButton(onTree) { Text("Выбрать папку") }
                    }
                } else if (run.active) {
                    Button(vm::stopBot, colors = ButtonDefaults.buttonColors(containerColor = Bad), modifier = Modifier.fillMaxWidth()) { Text("Остановить") }
                } else {
                    Button(vm::startBot, modifier = Modifier.fillMaxWidth()) { Text("Запустить") }
                }
            }
        }
        if (run.running) item {
            SectionCard("Сводка") {
                InfoRow(pingColor(st), "Пинг Telegram", st?.let { s -> s.ping?.let { "${it.toInt()} мс" } ?: "недоступен" } ?: "измеряю…")
                InfoRow(Good, "Очередь", "нет")
                val bat = battery(ctx)
                InfoRow(if (bat in 0..14) Bad else Good, "Батарея", if (bat >= 0) "$bat %" else "н/д")
                InfoRow(Good, "Память", memory(ctx))
            }
        }
        if (run.running && st != null && st.ai.isNotEmpty()) item {
            SectionCard("Нейросети") {
                st.ai.forEach { InfoRow(levelColor(aiLevel(it.ok, it.ms)), it.name, if (it.ok) "${it.ms.toInt()} мс" else "недоступна") }
            }
        }
    }
}

private fun pingColor(st: StatusData?) = if (st == null) Warn else levelColor(pingLevel(st.ping))

private fun battery(c: Context): Int =
    (c.getSystemService(Context.BATTERY_SERVICE) as BatteryManager).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)

private fun memory(c: Context): String {
    val mi = ActivityManager.MemoryInfo()
    (c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
    return "свободно ${mi.availMem shr 20} из ${mi.totalMem shr 20} МБ"
}

// ============================================================ Управление

@Composable
fun ControlScreen(vm: MainVM, onArchive: () -> Unit, onTree: () -> Unit) {
    val dateFmt = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    var personaDialog by remember { mutableStateOf(false) }
    var exportItem by remember { mutableStateOf<BackupItem?>(null) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        val item = exportItem
        if (uri != null && item != null) vm.exportBackup(item, uri)
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::importDataZip) }
    var confirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SectionCard("Файлы бота") {
                Text(if (vm.installed) "Загружены. Обновление делается тем же способом; перед ним создаётся снимок для отката."
                else "Бот ещё не загружен.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onArchive) { Text(if (vm.installed) "Обновить из архива" else "Загрузить архив") }
                    OutlinedButton(onTree) { Text("Папка…") }
                }
                if (vm.hasSavedTree) OutlinedButton(vm::stageSavedTree, Modifier.padding(top = 8.dp)) { Text("Обновить из сохранённой папки") }
            }
        }
        if (vm.installed) {
            item {
                SectionCard("История файлов (откат)") {
                    if (vm.codeBackups.isEmpty()) Text("Снимков пока нет — они появятся при обновлении.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    vm.codeBackups.forEach { b ->
                        BackupRow(b, dateFmt.format(Date(b.time)), "Откатить",
                            onMain = { confirm = "Откатить файлы бота к «${b.label}»? Данные не изменятся." to { vm.rollback(b) } },
                            onExport = { exportItem = b; exporter.launch("kei_files_${b.file.name}") },
                            onDelete = { vm.deleteBackup(b) })
                    }
                }
            }
            item {
                SectionCard("Ключи и настройки") {
                    FieldsEditor(vm)
                }
            }
            if (vm.scan.usesPersona) item {
                SectionCard("Персонаж") {
                    Text("Файл persona.txt. Бот подхватывает правки без перезапуска.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button({ personaDialog = true }, Modifier.padding(top = 8.dp)) { Text("Редактировать") }
                }
            }
            item {
                SectionCard("Копии данных (база и persona.txt)") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(vm::backupData, enabled = true) { Text("Создать копию") }
                        OutlinedButton({ importer.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }) { Text("Импорт") }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (vm.dataBackups.isEmpty()) Text("Копий пока нет.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    vm.dataBackups.forEach { b ->
                        BackupRow(b, dateFmt.format(Date(b.time)), "Восстановить",
                            onMain = { confirm = "Заменить текущие данные копией «${b.label}»? Текущие сохранятся отдельной копией." to { vm.restoreData(b) } },
                            onExport = { exportItem = b; exporter.launch("kei_data_${b.file.name}") },
                            onDelete = { vm.deleteBackup(b) })
                    }
                }
            }
        }
    }

    if (personaDialog) PersonaDialog(vm) { personaDialog = false }
    confirm?.let { (text, action) ->
        AlertDialog(onDismissRequest = { confirm = null }, text = { Text(text) },
            confirmButton = { Button({ confirm = null; action() }) { Text("Да") } },
            dismissButton = { TextButton({ confirm = null }) { Text("Отмена") } })
    }
}

@Composable
private fun BackupRow(b: BackupItem, date: String, mainLabel: String, onMain: () -> Unit, onExport: () -> Unit, onDelete: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(b.label.replaceFirstChar { it.uppercase() })
        Text("$date · ${b.size / 1024} КБ", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onMain) { Text(mainLabel) }
            TextButton(onExport) { Text("Экспорт") }
            TextButton(onDelete) { Text("Удалить") }
        }
    }
}

@Composable
private fun FieldsEditor(vm: MainVM) {
    val fields = vm.scan.fields
    if (fields.isEmpty()) { Text("Бот не читает переменные окружения."); return }
    val edits = remember(vm.scan, vm.installed) { mutableStateMapOf<String, String>().apply { fields.forEach { put(it.name, vm.fieldValue(it)) } } }
    Text("Показаны только параметры, которые реально читает код бота. Секреты хранятся зашифрованно и не показываются.",
        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    fields.forEach { f ->
        val saved = f.name in vm.configured
        OutlinedTextField(
            value = edits[f.name].orEmpty(), onValueChange = { edits[f.name] = it },
            label = { Text(f.label + if (f.required) " *" else "") },
            placeholder = { Text(if (f.secret) (if (saved) "сохранён — введите новый, чтобы заменить" else "не задан") else "по умолчанию из кода") },
            singleLine = true,
            visualTransformation = if (f.secret) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions.Default,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
    }
    Button({ vm.saveFields(edits.toMap()) }, Modifier.padding(top = 12.dp)) { Text("Сохранить") }
}

@Composable
private fun PersonaDialog(vm: MainVM, onClose: () -> Unit) {
    var text by remember { mutableStateOf(vm.readPersona()) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("persona.txt") },
        text = { OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 420.dp)) },
        confirmButton = { Button({ vm.savePersona(text); onClose() }) { Text("Сохранить") } },
        dismissButton = { TextButton(onClose) { Text("Отмена") } },
    )
}

// ============================================================ Терминал

@Composable
fun TerminalScreen(vm: MainVM) {
    var filter by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var follow by remember { mutableStateOf(true) }
    val clip = LocalClipboardManager.current
    val lines = vm.log.filter { l ->
        (query.isBlank() || l.contains(query, true)) && when (filter) {
            1 -> " WARNING " in l || " ERROR " in l || " CRITICAL " in l || "Traceback" in l
            2 -> " ERROR " in l || " CRITICAL " in l || "Traceback" in l
            else -> true
        }
    }
    val state = rememberLazyListState()
    LaunchedEffect(lines.size, follow) { if (follow && lines.isNotEmpty()) state.scrollToItem(lines.lastIndex) }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("Все", "Предупр.", "Ошибки").forEachIndexed { i, t -> FilterChip(filter == i, { filter = i }, { Text(t, fontSize = 12.sp) }) }
            Spacer(Modifier.weight(1f))
            FilterChip(follow, { follow = !follow }, { Text("Авто↓", fontSize = 12.sp) })
        }
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text("Поиск") }, singleLine = true)
        Row {
            TextButton({ clip.setText(AnnotatedString(lines.joinToString("\n"))) }) { Text("Копировать") }
            TextButton(vm::clearLog) { Text("Очистить") }
        }
        if (lines.isEmpty()) Text("Пока пусто. Вывод бота появится здесь после запуска.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyColumn(state = state, modifier = Modifier.weight(1f)) {
            items(lines.size) { i ->
                val l = lines[i]
                val col = when {
                    " ERROR " in l || " CRITICAL " in l || l.startsWith("Traceback") -> Bad
                    " WARNING " in l -> Warn
                    l.startsWith("—") -> Pink
                    else -> MaterialTheme.colorScheme.onSurface
                }
                Text(l, color = col, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 14.sp)
            }
        }
    }
}

// ============================================================ Настройки

@Composable
fun SettingsScreen(vm: MainVM) {
    val ctx = LocalContext.current
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SectionCard("Режим работы") {
                Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(true, {}); Text("На этом телефоне") }
                Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(false, {}, enabled = false); Text("На сервере (скоро)", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
        item {
            SectionCard("Фоновая работа") {
                SwitchRow("Автозапуск после перезагрузки", vm.flag("autostart", false)) { vm.setFlag("autostart", it) }
                SwitchRow("Автоперезапуск при падении", vm.flag("autorestart", true)) { vm.setFlag("autorestart", it) }
                SwitchRow("Не давать процессору засыпать (WakeLock)", vm.flag("wakelock", true)) { vm.setFlag("wakelock", it) }
                Text("Изменения вступают в силу при следующем запуске бота.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
        }
        item {
            SectionCard("Чтобы Android не убивал бота") {
                Text("1. Нажмите кнопку ниже и разрешите работу без ограничений.\n" +
                    "2. На Xiaomi / HyperOS: Настройки → Приложения → Kei Panel → Автозапуск (включить) и Экономия энергии → «Нет ограничений».\n" +
                    "3. В списке недавних приложений закрепите Kei Panel (замок).\n" +
                    "Отключайте «Оптимизацию батареи» и для режима экономии заряда.", fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({
                        runCatching {
                            ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")))
                        }
                    }) { Text("Батарея") }
                    OutlinedButton({
                        ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
                    }) { Text("О приложении") }
                }
            }
        }
        item {
            SectionCard("О приложении") {
                Text("Kei Panel 1.0 · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\nКод бота в приложение не встроен: он загружается из архива или папки.")
            }
        }
    }
}

@Composable
private fun SwitchRow(text: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f)); Switch(value, onChange)
    }
}
