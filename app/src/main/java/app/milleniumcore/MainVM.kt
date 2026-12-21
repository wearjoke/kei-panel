package app.milleniumcore

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.RandomAccessFile

class MainVM(app: Application) : AndroidViewModel(app) {
    private val c: Context get() = getApplication()

    var tab by mutableStateOf(0)
    var run by mutableStateOf(RunState.read(app))
    var status by mutableStateOf<StatusData?>(null)
    var installed by mutableStateOf(false)
    var scan by mutableStateOf(Scan(emptyList(), false))
    var botVersion by mutableStateOf<String?>(null)               // версия бота (VERSION или имя архива)
    var changelog by mutableStateOf<String?>(null)                // CHANGELOG.md бота
    var scripts by mutableStateOf<List<BotScript>>(emptyList())   // status.sh и подобные скрипты бота
    var logos by mutableStateOf<List<List<String>>>(emptyList())  // логотип из logo.ansi, если его использует статус
    var configured by mutableStateOf<Set<String>>(emptySet())      // у каких секретов есть сохранённое значение
    var codeBackups by mutableStateOf<List<BackupItem>>(emptyList())
    var dataBackups by mutableStateOf<List<BackupItem>>(emptyList())
    var hasSavedTree by mutableStateOf(File(P.treeUri(app).path).exists())
    var pending by mutableStateOf<Pending?>(null)
    var busy by mutableStateOf<String?>(null)
    var message by mutableStateOf<String?>(null)
    val log = mutableStateListOf<String>()
    var flagsVersion by mutableStateOf(0)
    var sub by mutableStateOf(false)                       // открыт подраздел «Ключи и файлы»
    val pingHistory = mutableStateListOf<Float>()          // для мини-графика на главной
    val localOut = mutableStateListOf<String>()            // ввод и ответы команд терминала
    private var lastStatusTs = 0L

    init {
        viewModelScope.launch(Dispatchers.IO) {
            refreshFiles()
            while (true) {
                run = RunState.read(c)
                status = StatusData.read(c)
                status?.let { st ->
                    if (st.ts != lastStatusTs) {
                        lastStatusTs = st.ts
                        pingHistory.add((st.ping ?: -1.0).toFloat())
                        while (pingHistory.size > 40) pingHistory.removeAt(0)
                    }
                }
                if (tab == 2) readLog()
                delay(2000)
            }
        }
    }

    // ---------- запуск / остановка ----------
    fun startBot() = BotService.start(c)
    fun stopBot() = BotService.stop(c)

    private suspend fun stopAndWait() {
        BotService.stop(c)
        repeat(40) {
            delay(500)
            if (!RunState.read(c).active) return
        }
    }

    // ---------- файлы ----------
    fun refreshFiles() {
        installed = BotFiles.isInstalled(c)
        scan = if (installed) EnvScanner.scanBot(c) else Scan(emptyList(), false)
        botVersion = if (installed) BotFiles.currentVersion(c) else null
        changelog = if (installed) BotFiles.changelog(c) else null
        scripts = if (installed) BotScripts.scan(c) else emptyList()
        logos = if (installed) BotScripts.logos(c, scripts) else emptyList()
        configured = scan.fields.filter { SecretStore.has(c, it.name) }.map { it.name }.toSet()
        codeBackups = BotFiles.list(c, "code")
        dataBackups = BotFiles.list(c, "data")
    }

    fun fieldValue(f: EnvField): String = if (f.secret) "" else SecretStore.get(c, f.name).orEmpty()

    fun saveFields(edits: Map<String, String>) = viewModelScope.launch(Dispatchers.IO) {
        for (f in scan.fields) {
            val v = edits[f.name] ?: continue
            if (f.secret && v.isBlank()) continue          // пустое поле секрета = «не менять»
            SecretStore.set(c, f.name, v)
        }
        refreshFiles()
        message = t("Сохранено.", "Saved.") + if (run.active) t(" Перезапустите бота, чтобы применить.", " Restart the bot to apply.") else ""
    }

    fun readPersona(): String = runCatching { P.persona(c).readText() }.getOrDefault("")
    fun savePersona(text: String) = viewModelScope.launch(Dispatchers.IO) {
        atomicWrite(P.persona(c), text)
        message = t("persona.txt сохранён. Бот перечитает его сам, перезапуск не нужен.", "persona.txt saved. The bot rereads it by itself, no restart needed.")
    }

    private fun op(title: String, block: suspend () -> String) = viewModelScope.launch(Dispatchers.IO) {
        busy = title
        val wasActive = RunState.read(c).active
        try {
            if (wasActive) stopAndWait()
            val msg = block()
            refreshFiles()
            if (wasActive) startBot()
            message = msg
        } catch (e: Throwable) {
            refreshFiles()
            message = t("Ошибка", "Error") + ": ${e.message ?: e.javaClass.simpleName}"
        } finally {
            busy = null
        }
    }

    /** Шаг 1: прочитать источник и показать, что в нём нашлось. */
    fun stageArchive(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        busy = t("Читаю архив…", "Reading archive…")
        try { pending = BotFiles.stageArchive(c, uri) } catch (e: Throwable) { message = t("Ошибка", "Error") + ": ${e.message}" } finally { busy = null }
    }

    fun stageTree(uri: Uri, remember: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        busy = t("Читаю папку…", "Reading folder…")
        try {
            if (remember) {
                runCatching {
                    c.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    P.treeUri(c).writeText(uri.toString()); hasSavedTree = true
                }
            }
            pending = BotFiles.stageTree(c, uri)
        } catch (e: Throwable) { message = t("Ошибка", "Error") + ": ${e.message}" } finally { busy = null }
    }

    fun stageSavedTree() {
        val s = runCatching { P.treeUri(c).readText().trim() }.getOrNull()
        if (s.isNullOrEmpty()) { message = t("Папка не выбрана", "No folder selected"); return }
        stageTree(Uri.parse(s), false)
    }

    /** Шаг 2: подтверждено. */
    fun confirmInstall(replaceData: Boolean) {
        val p = pending ?: return
        pending = null
        op(t("Устанавливаю файлы бота…", "Installing bot files…")) {
            val r = BotFiles.install(c, p, replaceData)
            buildString {
                append(if (r.first) t("Бот загружен: ${r.files} файлов.", "Bot loaded: ${r.files} files.") else t("Обновлено: ${r.files} файлов.", "Updated: ${r.files} files."))
                r.snapshot?.let { append(t("\nСнимок для отката создан.", "\nRollback snapshot created.")) }
                if (r.envSet.isNotEmpty()) append(t("\nИз .env перенесено в зашифрованное хранилище: ${r.envSet.joinToString()}.", "\nMoved from .env to encrypted storage: ${r.envSet.joinToString()}."))
                if (r.envSkipped.isNotEmpty()) append(t("\nНе используются кодом бота и пропущены: ${r.envSkipped.joinToString()}.", "\nNot used by the bot code, skipped: ${r.envSkipped.joinToString()}."))
                if (r.dataReplaced) append(t("\nДанные (база, persona.txt) заменены.", "\nData (database, persona.txt) replaced.")) else if (!r.first) append(t("\nДанные (база, persona.txt) не тронуты.", "\nData (database, persona.txt) untouched."))
            }
        }
    }

    fun cancelInstall() { pending = null; BotFiles.discardStage(c) }

    fun rollback(item: BackupItem) = op(t("Откатываю файлы…", "Rolling back files…")) {
        BotFiles.restoreCode(c, item.file); t("Откат выполнен: ${item.label}. Данные не тронуты.", "Rolled back: ${tr(item.label)}. Data untouched.")
    }

    fun backupData() = op(t("Создаю копию данных…", "Creating data backup…")) { BotFiles.backupData(c, "ручная"); t("Копия данных создана.", "Data backup created.") }
    fun restoreData(item: BackupItem) = op(t("Восстанавливаю данные…", "Restoring data…")) {
        BotFiles.restoreData(c, item.file); t("Данные восстановлены. Перед этим сохранена копия текущих.", "Data restored. A copy of the current data was saved first.")
    }

    fun importDataZip(uri: Uri) = op(t("Импортирую копию…", "Importing backup…")) { BotFiles.importDataZip(c, uri); t("Копия добавлена в список.", "Backup added to the list.") }
    fun exportBackup(item: BackupItem, dest: Uri) = op(t("Экспортирую…", "Exporting…")) { BotFiles.export(c, item.file, dest); t("Файл сохранён.", "File saved.") }
    fun deleteBackup(item: BackupItem) { item.file.delete(); refreshFiles() }

    // ---------- флаги ----------
    fun flag(n: String, def: Boolean): Boolean { flagsVersion; return Flags.get(c, n, def) }
    fun setFlag(n: String, v: Boolean) { Flags.set(c, n, v); flagsVersion++ }

    // ---------- терминал ----------
    private fun readLog() {
        val f = P.console(c)
        if (!f.exists()) { log.clear(); return }
        val lines = try {
            RandomAccessFile(f, "r").use { r ->
                val n = minOf(r.length(), 80_000L)
                r.seek(r.length() - n)
                val b = ByteArray(n.toInt()); r.readFully(b)
                String(b, Charsets.UTF_8).lines().let { if (n < r.length()) it.drop(1) else it }
            }
        } catch (_: Exception) { emptyList() }
        val clean = Redactor.clean(c, lines.takeLast(500).joinToString("\n")).lines()
        if (clean != log.toList()) { log.clear(); log.addAll(clean) }
    }

    fun clearLog() { runCatching { P.console(c).writeText("") }; log.clear(); localOut.clear() }

    // ---------- команды терминала ----------
    private fun term(s: String) {
        localOut.add(s)
        while (localOut.size > 200) localOut.removeAt(0)
    }

    /** Кнопка «Статус» на панели: открыть терминал и вывести статус. */
    fun showStatus() { tab = 2; runCommand("status") }

    fun restartBot() {
        if (!installed) { term(t("Бот не загружен", "Bot is not loaded")); return }
        viewModelScope.launch(Dispatchers.IO) {
            if (RunState.read(c).active) stopAndWait()
            startBot()
        }
    }

    private fun loadAvg(): String = runCatching {
        File("/proc/loadavg").readText().trim().split(" ")[0]
    }.getOrNull() ?: t("н/д", "n/a")

    /** Статус в том же виде, что показывает status.py в Termux. Строки с разметкой: §g/§y/§o/§r — цветная точка, §h — заголовок, §- — линия. */
    fun statusLines(): List<String> {
        val r = run
        val st = status
        val out = ArrayList<String>()
        if (logos.isNotEmpty()) out += "§logo"
        out += "§h " + t("Состояние бота", "Bot status")
        out += "§-"
        val proc = when {
            r.running -> "§g " + t("Процесс: запущен", "Process: running")
            r.active -> "§y " + t("Процесс: запуск/остановка", "Process: starting/stopping")
            r.state == "error" -> "§r " + t("Процесс: ошибка", "Process: error") + " (${r.message})"
            else -> "§r " + t("Процесс: остановлен", "Process: stopped")
        }
        out += proc
        val la = loadAvg()
        out += (if (la == t("н/д", "n/a")) "§y " else "§g ") + t("Загружен: ", "Load: ") + la
        val ping = st?.ping
        val pingLvl = if (ping == null) "r" else if (ping < 250) "g" else if (ping < 600) "y" else "r"
        out += "§$pingLvl " + t("Пинг: ", "Ping: ") + (ping?.let { String.format(java.util.Locale.US, "%.1f", it) + t(" мс", " ms") } ?: t("недоступен", "unavailable"))
        val time = st?.let { java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date(it.ts)) } ?: "—"
        out += "§g " + t("Очередь: нет | ", "Queue: none | ") + time
        if (r.restarts > 0) out += "§y " + t("Перезапусков: ", "Restarts: ") + r.restarts
        if (st != null && st.ai.isNotEmpty()) {
            out += ""
            out += "§h " + t("Нейросети", "Neural networks")
            st.ai.forEach {
                val lvl = if (!it.ok) "r" else if (it.ms < 800) "g" else if (it.ms < 2000) "y" else "o"
                out += "§$lvl ${it.name}: " + if (it.ok) String.format(java.util.Locale.US, "%.1f", it.ms) + t(" мс", " ms") else t("недоступна", "unavailable")
            }
        } else if (!r.running) {
            out += ""
            out += t("Нейросети: данных нет — бот не запущен.", "Neural networks: no data — the bot is not running.")
        }
        // подпись до двоеточия окрашивается цветом логотипа (в разделе нейросетей — нет)
        var heads = 0
        var ai = false
        for (i in out.indices) {
            val l = out[i]
            if (l.startsWith("§h ")) { heads++; if (heads >= 2) ai = true }
            else if (!ai && l.length > 3 && l[0] == '§' && l[1] in "gyor") {
                val k = l.indexOf(": ")
                if (k > 0) out[i] = l.substring(0, k) + "\u0001" + l.substring(k)
            }
        }
        if (logos.isNotEmpty()) out += "§end"
        return out
    }

    /** Любой скрипт бота (кроме status.sh): запускаем его python-файл прямо в приложении и показываем вывод. */
    fun runScript(sc: BotScript) {
        tab = 2
        term("$ ./${sc.file}")
        val target = sc.target
        if (target == null) { term(t("В скрипте не найден запуск python-файла.", "No python file launch found in the script.")); return }
        term(t("Выполняю…", "Running…"))
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (!com.chaquo.python.Python.isStarted()) com.chaquo.python.Python.start(com.chaquo.python.android.AndroidPlatform(c))
                val envJson = org.json.JSONObject(EnvScanner.buildEnv(c) as Map<*, *>).toString()
                val out = com.chaquo.python.Python.getInstance().getModule("millenium_host")
                    .callAttr("run_script", P.bot(c).absolutePath, target, sc.args, envJson).toString()
                Redactor.clean(c, out).trimEnd().lines().forEach { term(it) }
            } catch (e: Throwable) {
                term(t("Ошибка", "Error") + ": ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    fun runCommand(raw: String) {
        val cmd = raw.trim()
        if (cmd.isEmpty()) return
        term("$ $cmd")
        when (cmd.lowercase().split(" ")[0]) {
            "help", "помощь", "?" -> term(t("Команды: start, stop, restart, status, backup, clear, help\nПо-русски: старт, стоп, рестарт, статус, копия, очистить, помощь",
                "Commands: start, stop, restart, status, backup, clear, help\nIn Russian: старт, стоп, рестарт, статус, копия, очистить, помощь"))
                .also { if (scripts.isNotEmpty()) term(t("Скрипты бота: ", "Bot scripts: ") + scripts.joinToString { it.file }) }
            "start", "старт", "запуск" ->
                if (!installed) term(t("Бот не загружен", "Bot is not loaded")) else if (run.active) term(t("Уже запущен", "Already running")) else { startBot(); term(t("Запускаю…", "Starting…")) }
            "stop", "стоп" -> if (run.active) { stopBot(); term(t("Останавливаю…", "Stopping…")) } else term(t("Уже остановлен", "Already stopped"))
            "restart", "рестарт" -> { term(t("Перезапускаю…", "Restarting…")); restartBot() }
            "status", "статус" -> statusLines().forEach { term(it) }
            "backup", "копия" -> { term(t("Создаю копию данных…", "Creating data backup…")); backupData() }
            "clear", "очистить" -> clearLog()
            else -> {
                val sh = scripts.firstOrNull { it.file == cmd.removePrefix("./") || it.file.removeSuffix(".sh") == cmd.lowercase() }
                if (sh == null) term(t("Неизвестная команда. Введите help.", "Unknown command. Type help."))
                else if (sh.kind == "status") statusLines().forEach { term(it) } else runScript(sh)
            }
        }
    }
    fun logText(): String = log.joinToString("\n")
}
