package app.milleniumcore

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupItem(val file: File, val label: String, val time: Long, val size: Long, val version: String? = null)
data class Pending(val root: File, val files: Int, val hasData: Boolean, val hasEnv: Boolean, val fromTree: Boolean, val version: String = "")
data class Report(
    val files: Int, val envSet: List<String>, val envSkipped: List<String>,
    val snapshot: String?, val dataReplaced: Boolean, val first: Boolean,
)

/**
 * Файлы бота: загрузка из архива/папки, обновление, снимки кода (откат), копии данных.
 * Код бота и данные (БД, persona.txt) разделены: обновление кода данные не трогает,
 * если явно не попросить их заменить.
 */
object BotFiles {
    private val SKIP_DIRS = setOf("__pycache__", ".git", ".venv", "venv", ".idea", "node_modules")
    private const val KEEP = 12

    private fun skipFile(n: String) = n == ".env" || n.endsWith(".pyc") || n.endsWith(".log") || n.endsWith(".out") ||
        n.endsWith(".session") || n.endsWith(".session-journal") || n.endsWith(".tar.gz") || n.endsWith(".zip")

    /** .env нужен только при чтении из источника: значения уходят в шифрованное хранилище. */
    private fun skipStage(n: String) = n != ".env" && skipFile(n)

    fun isData(rel: String): Boolean {
        val n = rel.substringAfterLast('/')
        return n == "persona.txt" || n.endsWith(".db") || n.endsWith(".db-wal") || n.endsWith(".db-shm") ||
            n.endsWith(".sqlite") || n.endsWith(".sqlite3")
    }

    fun isInstalled(c: Context) = File(P.bot(c), "bot.py").isFile

    // ---------- чтение источника во временную папку ----------

    private fun displayName(c: Context, uri: Uri): String? = runCatching {
        c.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cur ->
            if (cur.moveToFirst()) cur.getString(0) else null
        }
    }.getOrNull()

    /** Имя источника без расширений архива: «kei_bot_2026.tar.gz» → «kei_bot_2026». */
    private fun cleanName(n: String): String =
        n.removeSuffix(".gz").removeSuffix(".tar").removeSuffix(".zip").removeSuffix(".tgz").trim()

    fun stageArchive(c: Context, uri: Uri): Pending {
        val srcName = displayName(c, uri)?.let { cleanName(it) } ?: ""
        val dir = P.stage(c).also { it.deleteRecursively(); it.mkdirs() }
        val raw = c.contentResolver.openInputStream(uri) ?: error(t("Не удалось открыть файл", "Cannot open the file"))
        BufferedInputStream(raw).use { ins ->
            ins.mark(4)
            val b0 = ins.read(); val b1 = ins.read()
            ins.reset()
            when {
                b0 == 0x1f && b1 == 0x8b -> TarArchiveInputStream(GzipCompressorInputStream(ins)).use { t ->
                    while (true) {
                        val e = t.nextEntry ?: break
                        writeEntry(dir, e.name, e.isDirectory, t)
                    }
                }
                b0 == 'P'.code && b1 == 'K'.code -> ZipInputStream(ins).use { z ->
                    while (true) {
                        val e = z.nextEntry ?: break
                        writeEntry(dir, e.name, e.isDirectory, z)
                    }
                }
                else -> error(t("Нужен архив .tar.gz или .zip", "A .tar.gz or .zip archive is required"))
            }
        }
        return finishStage(dir, false, srcName)
    }

    fun stageTree(c: Context, tree: Uri): Pending {
        val dir = P.stage(c).also { it.deleteRecursively(); it.mkdirs() }
        val doc = DocumentFile.fromTreeUri(c, tree) ?: error(t("Папка недоступна", "Folder is not accessible"))
        copyTree(c, doc, dir)
        return finishStage(dir, true, doc.name?.let { cleanName(it) } ?: "")
    }

    private fun copyTree(c: Context, doc: DocumentFile, dest: File) {
        for (child in doc.listFiles()) {
            val n = child.name ?: continue
            if (child.isDirectory) {
                if (n in SKIP_DIRS) continue
                copyTree(c, child, File(dest, n).also { it.mkdirs() })
            } else {
                if (skipStage(n)) continue
                c.contentResolver.openInputStream(child.uri)?.use { i -> FileOutputStream(File(dest, n)).use { o -> i.copyTo(o) } }
            }
        }
    }

    private fun writeEntry(dest: File, name: String, isDir: Boolean, ins: InputStream) {
        val clean = name.replace('\\', '/').trimStart('/')
        if (clean.isEmpty()) return
        val parts = clean.split('/')
        if (parts.any { it == ".." }) return
        if (parts.dropLast(if (isDir) 0 else 1).any { it in SKIP_DIRS }) return
        val out = File(dest, clean)
        if (!out.canonicalPath.startsWith(dest.canonicalPath + File.separator)) return   // защита от zip-slip
        if (isDir) { out.mkdirs(); return }
        if (skipStage(parts.last())) return
        out.parentFile?.mkdirs()
        FileOutputStream(out).use { ins.copyTo(it) }
    }

    private fun readVersionFile(dir: File): String? {
        val f = dir.listFiles()?.firstOrNull { it.isFile && it.name.lowercase() in setOf("version", "version.txt") } ?: return null
        return runCatching { f.readLines().firstOrNull { it.isNotBlank() }?.trim()?.take(40) }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    private fun finishStage(stage: File, tree: Boolean, srcName: String): Pending {
        val root = findRoot(stage) ?: run { stage.deleteRecursively(); error(t("В источнике не найден bot.py", "bot.py not found in the source")) }
        val files = root.walkTopDown().filter { it.isFile && it.name != ".env" }.toList()
        // версия бота: файл VERSION, а если его нет — название архива (или папки)
        val version = readVersionFile(root) ?: srcName
        return Pending(root, files.size, files.any { isData(it.relativeTo(root).path) }, File(root, ".env").isFile, tree, version)
    }

    private fun findRoot(stage: File): File? {
        fun has(d: File) = File(d, "bot.py").isFile
        if (has(stage)) return stage
        for (d in stage.listFiles()?.filter { it.isDirectory } ?: emptyList()) {
            if (has(d)) return d
            for (g in d.listFiles()?.filter { it.isDirectory } ?: emptyList()) if (has(g)) return g
        }
        return null
    }

    fun discardStage(c: Context) { P.stage(c).deleteRecursively() }

    // ---------- установка / обновление ----------

    fun install(c: Context, p: Pending, replaceData: Boolean): Report {
        val bot = P.bot(c)
        val first = !isInstalled(c)
        val replace = replaceData && !first
        var snap: File? = null
        if (!first) {
            snap = snapshotCode(c, "до обновления")
            if (replace) runCatching { backupData(c, "до замены данных") }
        }
        val scan = EnvScanner.scan(p.root)
        val (envSet, envSkipped) = EnvScanner.importDotEnv(c, p.root, scan.fields)
        var count = 0
        try {
            bot.walkTopDown().filter { it.isFile }.toList().forEach {
                if (replace || !isData(it.relativeTo(bot).path)) it.delete()
            }
            p.root.walkTopDown().filter { it.isFile }.forEach { f ->
                val rel = f.relativeTo(p.root).path.replace(File.separatorChar, '/')
                val parts = rel.split('/')
                if (parts.dropLast(1).any { it in SKIP_DIRS } || skipFile(parts.last())) return@forEach
                val target = File(bot, rel)
                if (isData(rel) && !replace && !first && target.exists()) return@forEach
                target.parentFile?.mkdirs()
                f.copyTo(target, overwrite = true)
                count++
            }
            pruneEmptyDirs(bot)
            runCatching { File(bot, ".mc_version").writeText(p.version) }     // версия попадает и в снимки для отката
        } catch (e: Exception) {
            snap?.let { runCatching { restoreCode(c, it, false) } }
            throw e
        } finally {
            discardStage(c)
        }
        return Report(count, envSet, envSkipped, snap?.name, replace, first)
    }

    private fun pruneEmptyDirs(root: File) {
        root.walkBottomUp().filter { it.isDirectory && it != root && it.listFiles().isNullOrEmpty() }.forEach { it.delete() }
    }

    // ---------- снимки кода и откат ----------

    private fun stamp() = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
    private fun safe(label: String) = label.map { if (it.isLetterOrDigit()) it else '_' }.joinToString("")

    private fun codeFiles(bot: File) = bot.walkTopDown().filter {
        it.isFile && !isData(it.relativeTo(bot).path) &&
            it.relativeTo(bot).path.split(File.separatorChar).none { s -> s in SKIP_DIRS } && !skipFile(it.name)
    }.toList()

    fun snapshotCode(c: Context, label: String): File {
        val bot = P.bot(c)
        val out = File(P.backups(c, "code"), "${stamp()}__${safe(label)}.zip")
        zip(codeFiles(bot).map { it.relativeTo(bot).path to it }, out)
        prune(c, "code")
        return out
    }

    fun restoreCode(c: Context, zip: File, snapshotFirst: Boolean = true) {
        val bot = P.bot(c)
        if (snapshotFirst && isInstalled(c)) snapshotCode(c, "перед откатом")
        codeFiles(bot).forEach { it.delete() }
        unzip(zip, bot) { !isData(it) }
        pruneEmptyDirs(bot)
    }

    // ---------- копии данных ----------

    private fun dataFiles(bot: File) = bot.walkTopDown().filter { it.isFile && isData(it.relativeTo(bot).path) }.toList()

    /** Версия установленного бота: метка при установке, иначе файл VERSION в папке бота. */
    fun currentVersion(c: Context): String? {
        val bot = P.bot(c)
        val mark = runCatching { File(bot, ".mc_version").readText().trim() }.getOrNull()?.takeIf { it.isNotEmpty() }
        return mark ?: readVersionFile(bot)
    }

    /** История изменений бота: CHANGELOG.md (или CHANGES.md, если он есть вместо него). */
    fun changelog(c: Context): String? {
        val bot = P.bot(c)
        val f = bot.listFiles()?.firstOrNull { it.isFile && it.name.lowercase() == "changelog.md" }
            ?: bot.listFiles()?.firstOrNull { it.isFile && it.name.lowercase() == "changes.md" } ?: return null
        return runCatching { f.readText() }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    private fun zipVersion(z: File): String? = runCatching {
        ZipFile(z).use { zf ->
            val e = zf.getEntry(".mc_version") ?: zf.getEntry("VERSION") ?: zf.getEntry("version.txt")
            e?.let { zf.getInputStream(it).bufferedReader().readLines().firstOrNull { l -> l.isNotBlank() }?.trim()?.take(40) }
        }
    }.getOrNull()?.takeIf { it.isNotEmpty() }

    fun hasData(c: Context) = dataFiles(P.bot(c)).isNotEmpty()

    /** Для SQLite в режиме WAL копируем .db вместе с -wal и -shm: при открытии база восстанавливается целиком. */
    fun backupData(c: Context, label: String): File {
        val bot = P.bot(c)
        val files = dataFiles(bot)
        if (files.isEmpty()) error(t("Данных бота пока нет", "No bot data yet"))
        val out = File(P.backups(c, "data"), "${stamp()}__${safe(label)}.zip")
        zip(files.map { it.relativeTo(bot).path to it }, out)
        prune(c, "data")
        return out
    }

    fun restoreData(c: Context, zip: File) {
        val bot = P.bot(c)
        if (dataFiles(bot).isNotEmpty()) backupData(c, "перед восстановлением")
        dataFiles(bot).forEach { it.delete() }
        unzip(zip, bot) { isData(it) }
    }

    fun importDataZip(c: Context, uri: Uri): File {
        val out = File(P.backups(c, "data"), "${stamp()}__импорт.zip")
        c.contentResolver.openInputStream(uri)?.use { i -> FileOutputStream(out).use { o -> i.copyTo(o) } } ?: error(t("Не удалось открыть файл", "Cannot open the file"))
        val ok = try {
            ZipInputStream(out.inputStream()).use { z ->
                var found = false
                while (true) { val e = z.nextEntry ?: break; if (!e.isDirectory && isData(e.name)) found = true }
                found
            }
        } catch (_: Exception) { false }
        if (!ok) { out.delete(); error(t("В файле нет данных бота (ожидается zip с базой и persona.txt)", "No bot data in the file (expected a zip with the database and persona.txt)")) }
        return out
    }

    fun export(c: Context, src: File, dest: Uri) {
        c.contentResolver.openOutputStream(dest)?.use { o -> src.inputStream().use { it.copyTo(o) } } ?: error(t("Не удалось записать файл", "Cannot write the file"))
    }

    // ---------- список / очистка ----------

    fun list(c: Context, kind: String): List<BackupItem> =
        P.backups(c, kind).listFiles { f -> f.name.endsWith(".zip") }.orEmpty()
            .sortedByDescending { it.name }
            .map { BackupItem(it, it.name.substringAfter("__").removeSuffix(".zip").replace('_', ' '), it.lastModified(), it.length(),
                if (kind == "code") zipVersion(it) else null) }

    private fun prune(c: Context, kind: String) {
        list(c, kind).drop(KEEP).forEach { it.file.delete() }
    }

    // ---------- zip ----------

    private fun zip(entries: List<Pair<String, File>>, out: File) {
        ZipOutputStream(FileOutputStream(out).buffered()).use { z ->
            for ((name, f) in entries) {
                z.putNextEntry(ZipEntry(name.replace(File.separatorChar, '/')))
                f.inputStream().use { it.copyTo(z) }
                z.closeEntry()
            }
        }
    }

    private fun unzip(zip: File, dest: File, accept: (String) -> Boolean) {
        ZipInputStream(zip.inputStream().buffered()).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                if (e.isDirectory) continue
                val name = e.name.replace('\\', '/').trimStart('/')
                if (name.split('/').any { it == ".." } || !accept(name)) continue
                val out = File(dest, name)
                if (!out.canonicalPath.startsWith(dest.canonicalPath + File.separator)) continue
                out.parentFile?.mkdirs()
                FileOutputStream(out).use { z.copyTo(it) }
            }
        }
    }
}
