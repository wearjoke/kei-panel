package app.milleniumcore

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/** Загрузка APK обновления внутри приложения: с паузой и докачкой, затем установка. */
object UpdateDl {
    fun dir(c: Context): File = File(c.cacheDir, "update").also { it.mkdirs() }
    fun file(c: Context, version: String): File = File(dir(c), "millenium-core-$version.apk")

    /** Удаляет файлы других версий (keep = "" удаляет всё). */
    fun cleanOld(c: Context, keep: String) {
        dir(c).listFiles()?.forEach { if (it.name != "millenium-core-$keep.apk") it.delete() }
    }

    /** Качает файл; если часть уже есть — докачивает. Отмена корутины = пауза (файл остаётся). */
    suspend fun download(url: String, out: File, onProgress: (Long, Long) -> Unit) {
        val have = if (out.exists()) out.length() else 0L
        var u = url
        var conn: HttpURLConnection? = null
        for (i in 0 until 6) {
            val c = URL(u).openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 15_000
            c.readTimeout = 20_000
            c.setRequestProperty("User-Agent", "MilleniumCore")
            if (have > 0) c.setRequestProperty("Range", "bytes=$have-")
            val code = c.responseCode
            if (code in 301..308 && code != 304) {
                val loc = c.getHeaderField("Location") ?: error("redirect")
                u = URL(URL(u), loc).toString()
                c.disconnect()
                continue
            }
            conn = c
            break
        }
        val c = conn ?: error("redirects")
        try {
            val code = c.responseCode
            val append: Boolean
            val total: Long
            when (code) {
                206 -> { append = true; total = have + c.contentLengthLong }
                200 -> { append = false; total = c.contentLengthLong }
                416 -> { onProgress(have, have); return }
                else -> error("HTTP $code")
            }
            var done = if (append) have else 0L
            var last = 0L
            c.inputStream.use { inp ->
                FileOutputStream(out, append).use { os ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = inp.read(buf)
                        if (n < 0) break
                        os.write(buf, 0, n)
                        done += n
                        val now = System.currentTimeMillis()
                        if (now - last > 120) { last = now; onProgress(done, total) }
                    }
                }
            }
            onProgress(done, if (total > 0) total else done)
            if (total > 0 && out.length() != total) error("incomplete")
        } finally {
            c.disconnect()
        }
    }

    /** 0 — установщик открыт, 1 — нужно разрешение «Установка неизвестных приложений», 2 — файл не подходит. */
    fun install(c: Context, f: File): Int {
        @Suppress("DEPRECATION")
        val info = c.packageManager.getPackageArchiveInfo(f.path, 0)
        if (info == null || info.packageName != c.packageName) return 2
        if (!c.packageManager.canRequestPackageInstalls()) {
            c.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${c.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return 1
        }
        val uri = FileProvider.getUriForFile(c, "${c.packageName}.files", f)
        c.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        return 0
    }
}
