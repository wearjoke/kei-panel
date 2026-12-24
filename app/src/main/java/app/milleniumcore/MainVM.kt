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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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
    var configured by mutableStateOf<Set<String>>(emptySet())      // у каких секретов есть сохранённое значение
    var codeBackups by mutableStateOf<List<BackupItem>>(emptyList())
    var dataBackups by mutableStateOf<List<BackupItem>>(emptyList())
    var hasSavedTree by mutableStateOf(File(P.treeUri(app).path).exists())
    var pending by mutableStateOf<Pending?>(null)
    var busy by mutableStateOf<String?>(null)
    var message by mutableStateOf<String?>(null)
    val log = mutableStateListOf<String>()
    var flagsVersion by mutableStateOf(0)
    var sub4 by mutableStateOf(false)                      // «Терминал и логи» внутри «Панели»
    var sub2 by mutableStateOf(false)                      // открыт подраздел «Доп. команды»
    var sub3 by mutableStateOf(0)                          // подраздел настроек: 2 — стиль, 3 — пасхалки
    var cust by mutableStateOf(0)                          // раздел кастомизации: 0 — список
    var about by mutableStateOf(false)                     // открыт экран «О приложении»
    var localLog by mutableStateOf<String?>(null)          // CHANGELOG.md приложения (из APK)
    var remoteLog by mutableStateOf<String?>(null)         // CHANGELOG.md приложения с GitHub
    var updInfo by mutableStateOf<AppRelease?>(null)       // последний релиз на GitHub
    var updBusy by mutableStateOf(false)
    var updError by mutableStateOf<String?>(null)
    var updChecked by mutableStateOf(false)
    var dlState by mutableStateOf(0)                       // загрузка обновления: 0 нет, 1 идёт, 2 пауза, 3 готово
    var dlBytes by mutableStateOf(0L)
    var dlTotal by mutableStateOf(0L)
    var dlError by mutableStateOf<String?>(null)
    private var dlJob: Job? = null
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
        if (localLog == null) localLog = runCatching { c.assets.open("CHANGELOG.md").bufferedReader().use { it.readText() } }.getOrNull()
        botVersion = if (installed) BotFiles.currentVersion(c) else null
        changelog = if (installed) BotFiles.changelog(c) else null
        scripts = if (installed) BotScripts.scan(c) else emptyList()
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

    /** Кнопка «Статус» на панели: открыть терминал и запустить status.sh бота. Без скрипта статуса нет. */
    /** Проверка обновлений приложения на GitHub. */
    /** Подхватывает уже скачанный (или недокачанный) файл обновления. */
    private fun syncDl(info: AppRelease) {
        if (dlState == 1) return
        if (!Updates.isNewer(info.version, APP_VERSION)) { UpdateDl.cleanOld(c, ""); dlState = 0; return }
        val f = UpdateDl.file(c, info.version)
        UpdateDl.cleanOld(c, info.version)
        dlTotal = info.size
        if (f.exists() && info.size > 0 && f.length() == info.size) { dlBytes = info.size; dlState = 3 }
        else if (f.exists() && f.length() > 0) { dlBytes = f.length(); dlState = 2 }
        else { dlBytes = 0; dlState = 0 }
    }

    /** Кнопка обновления: загрузить / пауза / продолжить / установить. */
    fun updateButton() {
        val info = updInfo ?: return
        when (dlState) {
            1 -> { dlJob?.cancel(); dlState = 2 }
            3 -> when (UpdateDl.install(c, UpdateDl.file(c, info.version))) {
                1 -> message = t("Разрешите установку из этого приложения и нажмите «Установить» ещё раз.", "Allow installs from this app, then tap “Install” again.")
                2 -> { UpdateDl.file(c, info.version).delete(); dlState = 0; dlBytes = 0
                    message = t("Файл обновления повреждён. Скачайте его заново.", "The update file is damaged. Download it again.") }
                else -> {}
            }
            else -> {
                val url = info.apk
                if (url == null) { dlError = t("В релизе нет APK-файла", "The release has no APK file"); return }
                dlError = null
                dlState = 1
                val f = UpdateDl.file(c, info.version)
                if (dlTotal == 0L) dlTotal = info.size
                dlJob = viewModelScope.launch(Dispatchers.IO) {
                    try {
                        UpdateDl.download(url, f) { b, tot -> dlBytes = b; if (tot > 0) dlTotal = tot }
                        dlState = 3
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        dlError = e.message ?: e.javaClass.simpleName
                        dlState = 2
                    }
                }
            }
        }
    }

    fun checkUpdates() = viewModelScope.launch(Dispatchers.IO) {
        updBusy = true
        updError = null
        try {
            updInfo = Updates.fetchLatest()
            updInfo?.let { syncDl(it) }
            runCatching { remoteLog = Updates.fetchChangelog() }
        } catch (e: Throwable) {
            updError = e.message ?: e.javaClass.simpleName
        } finally {
            updBusy = false
            updChecked = true
        }
    }

    fun showStatus() {
        val sc = scripts.firstOrNull { it.kind == "status" }
        if (sc == null) { tab = 2; term(t("У бота нет status.sh", "The bot has no status.sh")) } else runScript(sc)
    }

    fun restartBot() {
        if (!installed) { term(t("Бот не загружен", "Bot is not loaded")); return }
        viewModelScope.launch(Dispatchers.IO) {
            if (RunState.read(c).active) stopAndWait()
            startBot()
        }
    }

    /** Скрипт бота (status.sh, check.sh…): запускаем его python-файл прямо в приложении и показываем вывод в терминале. */
    fun runScript(sc: BotScript) {
        tab = 2
        term("$ ./${sc.file}")
        val target = sc.target
        if (target == null) { term(t("В скрипте не найден запуск python-файла.", "No python file launch found in the script.")); return }
        term(t("Выполняю…", "Running…"))
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (!com.chaquo.python.Python.isStarted()) com.chaquo.python.Python.start(com.chaquo.python.android.AndroidPlatform(c))
                val envObj = org.json.JSONObject(EnvScanner.buildEnv(c) as Map<*, *>)
                envObj.put("MILLENIUM_CORE", "1")                                   // скрипты бота могут узнать, что они в приложении
                envObj.put("MILLENIUM_BOT_RUNNING", if (run.active) "1" else "0")
                val envJson = envObj.toString()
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
            "status", "статус" -> {
                val sc = scripts.firstOrNull { it.kind == "status" }
                if (sc == null) term(t("У бота нет status.sh", "The bot has no status.sh")) else runScript(sc)
            }
            "backup", "копия" -> { term(t("Создаю копию данных…", "Creating data backup…")); backupData() }
            "clear", "очистить" -> clearLog()
            else -> {
                val sh = scripts.firstOrNull { it.file == cmd.removePrefix("./") || it.file.removeSuffix(".sh") == cmd.lowercase() }
                if (sh == null) term(t("Неизвестная команда. Введите help.", "Unknown command. Type help."))
                else runScript(sh)
            }
        }
    }
    fun logText(): String = log.joinToString("\n")
}
