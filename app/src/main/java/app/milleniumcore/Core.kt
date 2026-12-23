package app.milleniumcore

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import org.json.JSONObject
import java.io.File

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Look.load(this)
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(BotService.CHANNEL, t("Работа бота", "Bot is running"), NotificationManager.IMPORTANCE_LOW)
        )
    }
}

/** Все пути приложения в одном месте. Код бота лежит в files/bot — это рабочая папка бота. */
object P {
    fun bot(c: Context) = File(c.filesDir, "bot").also { it.mkdirs() }
    fun run(c: Context) = File(c.filesDir, "run").also { it.mkdirs() }
    fun backups(c: Context, kind: String) = File(c.filesDir, "backups/$kind").also { it.mkdirs() }
    fun stage(c: Context) = File(c.cacheDir, "stage")
    fun console(c: Context) = File(run(c), "console.log")
    fun state(c: Context) = File(run(c), "state.json")
    fun status(c: Context) = File(run(c), "status.json")
    fun secrets(c: Context) = File(c.filesDir, "secrets.json")
    fun persona(c: Context) = File(bot(c), "persona.txt")
    fun treeUri(c: Context) = File(run(c), "tree_uri.txt")
}

/** Простые флаги в файлах: их читают оба процесса (интерфейс и сервис бота). */
object Flags {
    private fun f(c: Context, n: String) = File(P.run(c), "flag_$n")
    fun get(c: Context, n: String, def: Boolean): Boolean {
        val file = f(c, n)
        return if (!file.exists()) def else file.readText().trim() == "1"
    }
    fun set(c: Context, n: String, v: Boolean) = f(c, n).writeText(if (v) "1" else "0")
}

fun atomicWrite(file: File, text: String) {
    val tmp = File(file.path + ".tmp")
    tmp.writeText(text)
    tmp.renameTo(file)
}

data class RunState(val state: String, val message: String, val since: Long, val restarts: Int, val beat: Long) {
    /** Сервис пишет «пульс» каждые 20 с; если он замолчал — процесс бота завершён. */
    val active get() = state in ACTIVE && System.currentTimeMillis() - beat < 75_000
    val running get() = active && state == "running"

    companion object {
        private val ACTIVE = setOf("starting", "running", "stopping")
        fun read(c: Context): RunState = try {
            val j = JSONObject(P.state(c).readText())
            RunState(j.optString("state"), j.optString("message"), j.optLong("since"), j.optInt("restarts"), j.optLong("beat"))
        } catch (_: Exception) {
            RunState("stopped", "", 0, 0, 0)
        }

        fun write(c: Context, state: String, message: String, since: Long, restarts: Int) {
            val j = JSONObject().put("state", state).put("message", message).put("since", since)
                .put("restarts", restarts).put("beat", System.currentTimeMillis())
            atomicWrite(P.state(c), j.toString())
        }
    }
}

data class AiStat(val name: String, val ok: Boolean, val ms: Double)
data class StatusData(val ts: Long, val ping: Double?, val ai: List<AiStat>) {
    companion object {
        fun read(c: Context): StatusData? = try {
            val j = JSONObject(P.status(c).readText())
            val arr = j.optJSONArray("ai")
            val ai = (0 until (arr?.length() ?: 0)).map {
                val o = arr!!.getJSONObject(it)
                AiStat(o.optString("name"), o.optBoolean("ok"), o.optDouble("ms", 0.0))
            }
            StatusData((j.optDouble("ts") * 1000).toLong(), if (j.isNull("ping")) null else j.optDouble("ping"), ai)
        } catch (_: Exception) {
            null
        }
    }
}

@Suppress("DEPRECATION")
fun isLegacyNotifApi() = Build.VERSION.SDK_INT < 26

const val APP_NAME = "Millenium Core"
const val APP_VERSION = "0.6.3"
