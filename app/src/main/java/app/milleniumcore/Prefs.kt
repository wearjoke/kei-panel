package app.milleniumcore

import android.content.ComponentName
import android.graphics.BitmapFactory
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.util.Locale

/** Мелкие настройки в файлах (их одинаково читают процесс интерфейса и процесс бота). */
object Prefs {
    private fun f(c: Context, n: String) = File(File(c.filesDir, "prefs").also { it.mkdirs() }, n)
    fun get(c: Context, n: String, def: String): String =
        runCatching { f(c, n).readText().trim() }.getOrNull()?.takeIf { it.isNotEmpty() } ?: def
    fun set(c: Context, n: String, v: String) { runCatching { f(c, n).writeText(v) } }
}

/** Язык интерфейса: system / ru / en. */
object Lang {
    var code by mutableStateOf("system")
    val isEn: Boolean get() = code == "en" || (code == "system" && Locale.getDefault().language != "ru")
    fun load(c: Context) { code = Prefs.get(c, "lang", "system") }
}

/** Русский → английский для строк, которые приходят не из интерфейса (названия полей, подписи копий). */
private val EN_MAP = mapOf(
    "Токен бота" to "Bot token", "Ключ Gemini" to "Gemini key", "Ключ Groq" to "Groq key",
    "Основная модель Gemini" to "Main Gemini model", "Модели Groq (через запятую)" to "Groq models (comma-separated)",
    "Хранить историю, дней" to "Keep history, days", "Имя бота" to "Bot name",
    "до обновления" to "before update", "перед откатом" to "before rollback", "ручная" to "manual",
    "до замены данных" to "before data replace", "перед восстановлением" to "before restore", "импорт" to "import",
)

fun t(ru: String, en: String): String = if (Lang.isEn) en else ru
fun tr(ru: String): String = if (Lang.isEn) EN_MAP[ru] ?: ru else ru

/** Внешний вид: тема, цвета, значок. */
object Look {
    var theme by mutableIntStateOf(0)            // 0 — как в системе, 1 — светлая, 2 — тёмная
    var dynamic by mutableStateOf(true)          // цвета из обоев (Android 12+)
    var hue by mutableFloatStateOf(215f)         // свой акцентный цвет (оттенок 0..360)
    var amoled by mutableStateOf(false)          // чёрный фон в тёмной теме
    var icon by mutableIntStateOf(0)             // вариант значка
    var design by mutableStateOf(Design())       // настройки оформления
    var bgImage by mutableStateOf<ImageBitmap?>(null)   // своя картинка фона
    var bgVersion by mutableIntStateOf(0)

    fun loadBg(c: Context): ImageBitmap? {
        val f = File(c.filesDir, "bg.jpg")
        if (!f.exists()) return null
        return runCatching {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, o)
            var s = 1
            while (maxOf(o.outWidth, o.outHeight) / s > 2000) s *= 2
            BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s })?.asImageBitmap()
        }.getOrNull()
    }

    fun load(c: Context) {
        theme = Prefs.get(c, "theme", "0").toIntOrNull() ?: 0
        dynamic = Prefs.get(c, "dynamic", "1") == "1"
        hue = Prefs.get(c, "hue", "215").toFloatOrNull() ?: 215f
        amoled = Prefs.get(c, "amoled", "0") == "1"
        icon = Prefs.get(c, "icon", "0").toIntOrNull() ?: 0
        if (Prefs.get(c, "icon_mig", "0") != "1") {
            // «Google '26» вырезан: старый 8 → Material You (7), osu! из 9 → 8
            icon = when (icon) { 8 -> 7; 9 -> 8; else -> icon }
            Prefs.set(c, "icon", icon.toString()); Prefs.set(c, "icon_mig", "1")
            runCatching { IconSwitcher.apply(c, icon) }
        }
        design = Design.load(c)
        Eggs.load(c)
        Lang.load(c)
    }
}

/** Смена значка приложения: у каждого варианта своя «точка входа» (activity-alias). */
object IconSwitcher {
    private val ALIASES = listOf("IconWhite", "IconBlack", "IconNoBgDark", "IconNoBgLight", "IconSunset", "IconAmethyst", "IconAurora", "IconGoogle", "IconOsu", "IconGoogle26")
    const val COUNT = 10

    fun apply(c: Context, index: Int) {
        val pm = c.packageManager
        // сначала включаем новый, потом выключаем остальные — чтобы значок не пропадал совсем
        pm.setComponentEnabledSetting(ComponentName(c.packageName, "app.milleniumcore.${ALIASES[index]}"),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        ALIASES.forEachIndexed { i, n ->
            if (i != index) pm.setComponentEnabledSetting(ComponentName(c.packageName, "app.milleniumcore.$n"),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
        }
    }
}
