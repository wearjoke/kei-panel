package app.milleniumcore

import android.content.Context
import java.io.File

data class EnvField(val name: String, val aliases: List<String>, val secret: Boolean, val required: Boolean) {
    val label: String
        get() = LABELS[name] ?: name
    val allNames get() = listOf(name) + aliases

    companion object {
        private val LABELS = mapOf(
            "BOT_TOKEN" to "Токен бота",
            "GEMINI_API_KEY" to "Ключ Gemini",
            "GROQ_API_KEY" to "Ключ Groq",
            "GEMINI_MODEL" to "Основная модель Gemini",
            "GROQ_MODELS" to "Модели Groq (через запятую)",
            "MSG_HISTORY_DAYS" to "Хранить историю, дней",
            "BOT_NAME" to "Имя бота",
        )
    }
}

data class Scan(val fields: List<EnvField>, val usesPersona: Boolean)

/**
 * Приложение — «пустышка»: какие настройки показывать, решает сам код бота.
 * Сканируем .py и берём только те переменные окружения, которые бот реально читает
 * (_env("X"), os.getenv("X"), os.environ.get("X"), os.environ["X"]).
 * Ключ, которого в коде нет (например, лишний DEEPSEEK_API_KEY в .env), в настройках не появится.
 */
object EnvScanner {
    private val ENV_CALL = Regex("""\b_env\(([^)]*)\)""")
    private val QUOTED = Regex("""["']([A-Z][A-Z0-9_]+)["']""")
    private val GETENV = Regex("""(?:getenv|environ\.get)\(\s*["']([A-Z][A-Z0-9_]*)["']""")
    private val ENVIRON = Regex("""environ\[\s*["']([A-Z][A-Z0-9_]*)["']\s*]""")
    private val SECRET = Regex("TOKEN|KEY|SECRET|PASS")
    private val SYSTEM = setOf(
        "PATH", "HOME", "TERM", "PREFIX", "TMPDIR", "LANG", "PWD", "USER", "SHELL", "TZ",
        "PYTHONPATH", "LD_LIBRARY_PATH", "PYTHONUNBUFFERED", "PYTHONIOENCODING",
    )
    private val SKIP_DIRS = setOf("__pycache__", ".git", ".venv", "venv", ".idea")

    fun scan(dir: File): Scan {
        val groups = LinkedHashMap<String, MutableList<String>>()   // основное имя -> алиасы
        var persona = false
        dir.walkTopDown()
            .onEnter { it == dir || it.name !in SKIP_DIRS }
            .maxDepth(3)
            .filter { it.isFile && it.extension == "py" }
            .forEach { f ->
                val text = try { f.readText() } catch (_: Exception) { return@forEach }
                if ("persona.txt" in text) persona = true
                ENV_CALL.findAll(text).forEach { m ->
                    val names = QUOTED.findAll(m.groupValues[1].substringBefore("default"))
                        .map { it.groupValues[1] }.filter { it !in SYSTEM }.toList()
                    if (names.isNotEmpty()) {
                        val known = names.firstOrNull { it in groups }
                        val primary = known ?: names.first()
                        val list = groups.getOrPut(primary) { mutableListOf() }
                        names.filter { it != primary && it !in list }.forEach { list.add(it) }
                    }
                }
                (GETENV.findAll(text) + ENVIRON.findAll(text)).forEach { m ->
                    val n = m.groupValues[1]
                    if (n !in SYSTEM && groups.none { (k, v) -> k == n || n in v }) groups[n] = mutableListOf()
                }
            }
        val fields = groups.map { (name, aliases) ->
            EnvField(name, aliases, secret = SECRET.containsMatchIn(name), required = name.contains("TOKEN"))
        }.sortedWith(compareByDescending<EnvField> { it.required }.thenByDescending { it.secret })
        return Scan(fields, persona)
    }

    fun scanBot(c: Context) = scan(P.bot(c))

    /** Переменные окружения для процесса бота: только известные поля и только заданные значения. */
    fun buildEnv(c: Context): Map<String, String> {
        val env = LinkedHashMap<String, String>()
        for (f in scanBot(c).fields) {
            val v = SecretStore.get(c, f.name)?.takeIf { it.isNotBlank() } ?: continue
            env[f.name] = v
        }
        return env
    }

    /** Разбор .env из загружаемого архива: значения уходят в шифрованное хранилище, сам файл не сохраняется. */
    fun importDotEnv(c: Context, root: File, fields: List<EnvField>): Pair<List<String>, List<String>> {
        val f = File(root, ".env")
        if (!f.isFile) return emptyList<String>() to emptyList()
        val set = mutableListOf<String>()
        val skipped = mutableListOf<String>()
        for (raw in f.readLines()) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#") || '=' !in line) continue
            val k = line.substringBefore('=').trim().removePrefix("export ").trim()
            val v = line.substringAfter('=').trim().trim('"', '\'')
            val field = fields.firstOrNull { k in it.allNames }
            if (field == null) skipped.add(k) else if (v.isNotEmpty()) { SecretStore.set(c, field.name, v); set.add(field.label) }
        }
        return set to skipped
    }
}

object Redactor {
    private val TOKEN = Regex("""\d{6,}:[A-Za-z0-9_-]{30,}""")
    fun clean(c: Context, text: String): String {
        var s = TOKEN.replace(text, "<token>")
        for (f in EnvScanner.scanBot(c).fields.filter { it.secret }) {
            val v = SecretStore.get(c, f.name)
            if (!v.isNullOrBlank() && v.length >= 6) s = s.replace(v, "***")
        }
        return s
    }
}
