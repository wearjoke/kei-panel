package app.milleniumcore

import android.content.Context
import java.io.File

/**
 * Скрипты взаимодействия с ботом (status.sh и подобные), которые лежат в папке бота.
 * Быстрые команды на панели зависят от них: «Статус» появляется, только если у бота есть status.sh.
 * start.sh / stop.sh / backup.sh — запуск, остановка и копии для Termux: у приложения для этого свои базовые команды.
 */
data class BotScript(val file: String, val label: String, val kind: String, val target: String?, val args: String)

object BotScripts {
    private val BASE = setOf("start.sh", "stop.sh", "restart.sh", "backup.sh")
    private val PY = Regex("""\bpython3?\s+(?:-u\s+)?([\w./-]+\.py)\b([^\n]*)""")

    fun scan(c: Context): List<BotScript> {
        val dir = P.bot(c)
        val files = dir.listFiles { f -> f.isFile && f.extension == "sh" && f.name !in BASE } ?: return emptyList()
        return files.sortedBy { it.name }.map { f ->
            val text = runCatching { f.readText() }.getOrDefault("")
            val m = PY.find(text)
            val target = m?.groupValues?.get(1)
            val args = m?.groupValues?.get(2)?.replace("\"\$@\"", "")?.replace("\$@", "")?.trim().orEmpty()
            val status = f.name == "status.sh" || target == "status.py"
            val label = if (status) t("Статус", "Status") else f.nameWithoutExtension.replace('_', ' ').replace('-', ' ').replaceFirstChar { it.uppercase() }
            BotScript(f.name, label, if (status) "status" else "run", target, args)
        }
    }

    /** Логотип из logo.ansi — только если им пользуется скрипт статуса (status.sh / status.py). Несколько размеров разделены строкой @@. */
    fun logos(c: Context, scripts: List<BotScript>): List<List<String>> {
        val st = scripts.firstOrNull { it.kind == "status" } ?: return emptyList()
        val dir = P.bot(c)
        val used = listOfNotNull(File(dir, st.file), st.target?.let { File(dir, it) })
            .any { f -> runCatching { "logo.ansi" in f.readText() }.getOrDefault(false) }
        if (!used) return emptyList()
        val f = File(dir, "logo.ansi")
        if (!f.isFile) return emptyList()
        return runCatching {
            f.readText().split("\n@@\n").map { it.trim('\n') }.filter { it.isNotBlank() }.map { it.split("\n") }
        }.getOrDefault(emptyList())
    }
}
