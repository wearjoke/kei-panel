package app.milleniumcore

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import org.json.JSONObject

/**
 * Foreground-сервис бота. Работает в отдельном процессе (:bot): остановка корректно просит бота
 * завершиться, а через 8 секунд процесс завершается принудительно, поэтому «зависнуть» он не может.
 * Интерфейс общается с сервисом через файлы в files/run (состояние, статус, консоль).
 */
class BotService : Service() {
    companion object {
        const val CHANNEL = "millenium_bot"
        const val ACTION_START = "app.milleniumcore.START"
        const val ACTION_STOP = "app.milleniumcore.STOP"
        private const val NID = 1

        fun start(c: Context) {
            Flags.set(c, "desired", true)
            androidx.core.content.ContextCompat.startForegroundService(c, Intent(c, BotService::class.java).setAction(ACTION_START))
        }

        fun stop(c: Context) {
            c.startService(Intent(c, BotService::class.java).setAction(ACTION_STOP))
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var worker: Thread? = null
    private var wakeLock: PowerManager.WakeLock? = null
    @Volatile private var stopRequested = false
    @Volatile private var state = "stopped"
    @Volatile private var message = ""
    @Volatile private var startedAt = 0L
    @Volatile private var restarts = 0

    private val beat = object : Runnable {
        override fun run() {
            if (state != "stopped") writeState()
            handler.postDelayed(this, 20_000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Lang.load(this)
        foreground()
        if (intent?.action == ACTION_STOP) {
            Flags.set(this, "desired", false)
            shutdown()
            return START_NOT_STICKY
        }
        // intent == null: система перезапустила сервис после нехватки памяти
        if (intent == null && !Flags.get(this, "desired", false)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (worker?.isAlive != true) beginRun()
        return START_STICKY
    }

    private fun beginRun() {
        stopRequested = false
        restarts = 0
        setState("starting", t("Запуск…", "Starting…"))
        handler.removeCallbacks(beat)
        handler.postDelayed(beat, 20_000)
        worker = Thread({ workerLoop() }, "millenium-bot").also { it.start() }
    }

    private fun workerLoop() {
        val env = EnvScanner.buildEnv(this)
        val token = EnvScanner.scanBot(this).fields.firstOrNull { it.required }
        if (!BotFiles.isInstalled(this)) return fail(t("Бот не загружен", "Bot is not loaded"))
        if (token != null && env[token.name].isNullOrBlank()) return fail(t("Не задан ${token.label}", "Not set: ${tr(token.label)}"))
        if (Flags.get(this, "wakelock", true)) {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "milleniumcore:bot").apply { setReferenceCounted(false); acquire() }
        }
        try {
            if (!Python.isStarted()) Python.start(AndroidPlatform(applicationContext))
        } catch (e: Throwable) {
            return fail(t("Python не запустился: ${e.message}", "Python failed to start: ${e.message}"))
        }
        val envJson = JSONObject(env as Map<*, *>).toString()
        var backoff = 5_000L
        while (!stopRequested) {
            startedAt = System.currentTimeMillis()
            setState("running", "")
            val result = try {
                Python.getInstance().getModule("millenium_host")
                    .callAttr("run", P.bot(this).absolutePath, envJson, P.run(this).absolutePath).toString()
            } catch (e: Throwable) {
                t("сбой", "crash") + ": ${e.javaClass.simpleName}"
            }
            if (stopRequested) break
            if (System.currentTimeMillis() - startedAt > 300_000) backoff = 5_000L
            restarts++
            if (!Flags.get(this, "autorestart", true)) return fail(t("Бот остановился ($result)", "Bot stopped ($result)"))
            setState("starting", t("Перезапуск через ${backoff / 1000} с ($result)", "Restarting in ${backoff / 1000} s ($result)"))
            try { Thread.sleep(backoff) } catch (_: InterruptedException) { break }
            backoff = minOf(backoff * 2, 60_000L)
        }
    }

    private fun fail(msg: String) {
        Flags.set(this, "desired", false)
        setState("error", msg)
        handler.post { finish() }
    }

    private fun shutdown() {
        if (stopRequested) return
        stopRequested = true
        setState("stopping", t("Останавливаю…", "Stopping…"))
        Thread {
            try {
                if (Python.isStarted()) Python.getInstance().getModule("millenium_host").callAttr("stop")
            } catch (_: Throwable) {}
            worker?.join(8_000)
            worker?.interrupt()
            setState("stopped", "")
            handler.post { finish() }
        }.start()
    }

    private fun finish() {
        handler.removeCallbacks(beat)
        wakeLock?.takeIf { it.isHeld }?.release()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        // отдельный процесс завершаем целиком: чистая память и никаких зависших потоков
        Process.killProcess(Process.myPid())
    }

    private fun setState(s: String, msg: String) {
        state = s; message = msg
        writeState()
        getSystemService(android.app.NotificationManager::class.java).notify(NID, notification())
    }

    private fun writeState() = RunState.write(this, state, message, startedAt, restarts)

    private fun foreground() {
        val n = notification()
        if (Build.VERSION.SDK_INT >= 34) startForeground(NID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(NID, n)
    }

    private fun notification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stop = PendingIntent.getForegroundService(
            this, 1, Intent(this, BotService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE
        )
        val text = when (state) {
            "running" -> t("Работает", "Running")
            "starting" -> message.ifBlank { t("Запуск…", "Starting…") }
            "stopping" -> t("Останавливаю…", "Stopping…")
            "error" -> message
            else -> t("Остановлен", "Stopped")
        }
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("Millenium Core")
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(0, t("Остановить", "Stop"), stop).build())
            .build()
    }
}

class BootReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (Flags.get(c, "autostart", false) && BotFiles.isInstalled(c)) BotService.start(c)
    }
}
