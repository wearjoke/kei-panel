package app.keipanel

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
    var configured by mutableStateOf<Set<String>>(emptySet())      // у каких секретов есть сохранённое значение
    var codeBackups by mutableStateOf<List<BackupItem>>(emptyList())
    var dataBackups by mutableStateOf<List<BackupItem>>(emptyList())
    var hasSavedTree by mutableStateOf(File(P.treeUri(app).path).exists())
    var pending by mutableStateOf<Pending?>(null)
    var busy by mutableStateOf<String?>(null)
    var message by mutableStateOf<String?>(null)
    val log = mutableStateListOf<String>()
    var flagsVersion by mutableStateOf(0)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            refreshFiles()
            while (true) {
                run = RunState.read(c)
                status = StatusData.read(c)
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
        message = "Сохранено." + if (run.active) " Перезапустите бота, чтобы применить." else ""
    }

    fun readPersona(): String = runCatching { P.persona(c).readText() }.getOrDefault("")
    fun savePersona(text: String) = viewModelScope.launch(Dispatchers.IO) {
        atomicWrite(P.persona(c), text)
        message = "persona.txt сохранён. Бот перечитает его сам, перезапуск не нужен."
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
            message = "Ошибка: ${e.message ?: e.javaClass.simpleName}"
        } finally {
            busy = null
        }
    }

    /** Шаг 1: прочитать источник и показать, что в нём нашлось. */
    fun stageArchive(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        busy = "Читаю архив…"
        try { pending = BotFiles.stageArchive(c, uri) } catch (e: Throwable) { message = "Ошибка: ${e.message}" } finally { busy = null }
    }

    fun stageTree(uri: Uri, remember: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        busy = "Читаю папку…"
        try {
            if (remember) {
                runCatching {
                    c.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    P.treeUri(c).writeText(uri.toString()); hasSavedTree = true
                }
            }
            pending = BotFiles.stageTree(c, uri)
        } catch (e: Throwable) { message = "Ошибка: ${e.message}" } finally { busy = null }
    }

    fun stageSavedTree() {
        val s = runCatching { P.treeUri(c).readText().trim() }.getOrNull()
        if (s.isNullOrEmpty()) { message = "Папка не выбрана"; return }
        stageTree(Uri.parse(s), false)
    }

    /** Шаг 2: подтверждено. */
    fun confirmInstall(replaceData: Boolean) {
        val p = pending ?: return
        pending = null
        op("Устанавливаю файлы бота…") {
            val r = BotFiles.install(c, p, replaceData)
            buildString {
                append(if (r.first) "Бот загружен: ${r.files} файлов." else "Обновлено: ${r.files} файлов.")
                r.snapshot?.let { append("\nСнимок для отката создан.") }
                if (r.envSet.isNotEmpty()) append("\nИз .env перенесено в зашифрованное хранилище: ${r.envSet.joinToString()}.")
                if (r.envSkipped.isNotEmpty()) append("\nНе используются кодом бота и пропущены: ${r.envSkipped.joinToString()}.")
                if (r.dataReplaced) append("\nДанные (база, persona.txt) заменены.") else if (!r.first) append("\nДанные (база, persona.txt) не тронуты.")
            }
        }
    }

    fun cancelInstall() { pending = null; BotFiles.discardStage(c) }

    fun rollback(item: BackupItem) = op("Откатываю файлы…") {
        BotFiles.restoreCode(c, item.file); "Откат выполнен: ${item.label}. Данные не тронуты."
    }

    fun backupData() = op("Создаю копию данных…") { BotFiles.backupData(c, "ручная"); "Копия данных создана." }
    fun restoreData(item: BackupItem) = op("Восстанавливаю данные…") {
        BotFiles.restoreData(c, item.file); "Данные восстановлены. Перед этим сохранена копия текущих."
    }

    fun importDataZip(uri: Uri) = op("Импортирую копию…") { BotFiles.importDataZip(c, uri); "Копия добавлена в список." }
    fun exportBackup(item: BackupItem, dest: Uri) = op("Экспортирую…") { BotFiles.export(c, item.file, dest); "Файл сохранён." }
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

    fun clearLog() { runCatching { P.console(c).writeText("") }; log.clear() }
    fun logText(): String = log.joinToString("\n")
}
