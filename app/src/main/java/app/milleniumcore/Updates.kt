package app.milleniumcore

import java.net.HttpURLConnection
import java.net.URL

data class AppRelease(val version: String, val name: String, val url: String, val apk: String?, val date: String, val size: Long, val body: String)
data class VersionNotes(val version: String, val date: String, val items: List<String>)

/** Проверка обновлений приложения на GitHub (публичный репозиторий, без токена). */
object Updates {
    const val REPO = "wearjoke/millenium-core"
    const val REPO_URL = "https://github.com/$REPO"

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 15_000
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.setRequestProperty("User-Agent", "MilleniumCore")
        try {
            if (c.responseCode != 200) error("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    fun fetchLatest(): AppRelease {
        val j = org.json.JSONObject(get("https://api.github.com/repos/$REPO/releases/latest"))
        val name = j.optString("name").ifBlank { j.optString("tag_name") }
        val version = Regex("""(\d+(?:\.\d+)+|\d+)""").find(name)?.value ?: j.optString("tag_name")
        var apk: String? = null
        var size = 0L
        val assets = j.optJSONArray("assets")
        if (assets != null) for (i in 0 until assets.length()) {
            val a = assets.getJSONObject(i)
            if (a.optString("name").endsWith(".apk")) { apk = a.optString("browser_download_url"); size = a.optLong("size"); break }
        }
        return AppRelease(version, name, j.optString("html_url", REPO_URL), apk, j.optString("published_at").take(10), size, j.optString("body"))
    }

    /** История версий из репозитория (если там новее, чем в установленном приложении). */
    fun fetchChangelog(): String = get("https://raw.githubusercontent.com/$REPO/main/app/src/main/assets/CHANGELOG.md")

    private fun parts(v: String) = v.split('.').map { it.toIntOrNull() ?: 0 }

    fun isNewer(remote: String, local: String): Boolean {
        val a = parts(remote)
        val b = parts(local)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    /** CHANGELOG.md → список версий: «## 0.3.2 — дата» и пункты «- …» под ним. */
    fun parseChangelog(text: String): List<VersionNotes> {
        val out = ArrayList<VersionNotes>()
        val head = Regex("""^v?(\d+(?:\.\d+)*)\s*(?:[—–-]\s*(.*))?$""")
        var ver: String? = null
        var date = ""
        var items = ArrayList<String>()
        for (raw in text.lines()) {
            val l = raw.trim()
            if (l.startsWith("## ")) {
                ver?.let { out.add(VersionNotes(it, date, items)) }
                val h = l.drop(3).trim()
                val m = head.find(h)
                ver = m?.groupValues?.get(1) ?: h
                date = m?.groupValues?.get(2).orEmpty()
                items = ArrayList()
            } else if (ver != null && (l.startsWith("- ") || l.startsWith("* "))) {
                items.add(l.drop(2))
            } else if (ver != null && l.isNotBlank() && !l.startsWith("#")) {
                items.add(l)
            }
        }
        ver?.let { out.add(VersionNotes(it, date, items)) }
        return out
    }
}
