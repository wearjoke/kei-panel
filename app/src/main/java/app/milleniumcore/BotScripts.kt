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
}
