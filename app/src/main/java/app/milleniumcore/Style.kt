package app.milleniumcore

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

// ============================================================ Стили приложения

/** Параметры формы для стиля: 0 — Millenium You, 1 — Hyper Millenium, 2 — Millenium You+. */
class StyleSpec(val radius: Dp, val tileRadius: Dp, val border: Float, val cardAlpha: Float)

fun styleSpec(s: Int): StyleSpec = when (s) {
    1 -> StyleSpec(30.dp, 30.dp, 0f, 1f)
    2 -> StyleSpec(30.dp, 28.dp, 0.06f, 0.95f)
    else -> StyleSpec(28.dp, 26.dp, 0.18f, 0.85f)
}

val LocalStyle = compositionLocalOf { 0 }
val LocalBase = compositionLocalOf<ColorScheme?> { null }

@Composable
fun cardShape() = RoundedCornerShape(styleSpec(LocalStyle.current).radius)

@Composable
fun cardColor(): Color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = styleSpec(LocalStyle.current).cardAlpha)

@Composable
fun cardBorder(): BorderStroke? {
    val a = styleSpec(LocalStyle.current).border
    return if (a <= 0f) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = a))
}

/** Цвета выбранного стиля поверх базовой схемы (из обоев или со своим акцентом). */
fun styledScheme(base: ColorScheme, style: Int, dark: Boolean): ColorScheme = when (style) {
    1 -> base.copy(
        primary = if (dark) Color(0xFF3482FF) else Color(0xFF2F6BFF), onPrimary = Color.White,
        primaryContainer = if (dark) Color(0xFF1E2F52) else Color(0xFFDCE7FF),
        onPrimaryContainer = if (dark) Color(0xFF4C8DFF) else Color(0xFF1F5FE0),
        secondary = if (dark) Color(0xFF4C8DFF) else Color(0xFF2F6BFF),
        background = if (dark) Color.Black else Color(0xFFF2F3F7), surface = if (dark) Color.Black else Color(0xFFF2F3F7),
        onBackground = if (dark) Color.White else Color(0xFF111111), onSurface = if (dark) Color.White else Color(0xFF111111),
        surfaceContainer = if (dark) Color(0xFF242424) else Color.White,
        surfaceContainerHigh = if (dark) Color(0xFF2E2E30) else Color.White,
        onSurfaceVariant = if (dark) Color(0xFF9A9AA0) else Color(0xFF70747C),
        outline = if (dark) Color(0xFF3A3A3C) else Color(0xFFD0D2D8),
    )
    2 -> base.copy(
        background = lerp(base.background, if (dark) Color.Black else Color(0xFFF4F5F8), 0.6f),
        surface = lerp(base.surface, if (dark) Color.Black else Color(0xFFF4F5F8), 0.6f),
        surfaceContainer = lerp(base.surfaceContainer, if (dark) Color(0xFF202022) else Color.White, 0.4f),
        surfaceContainerHigh = lerp(base.surfaceContainerHigh, if (dark) Color(0xFF2A2A2D) else Color.White, 0.4f),
    )
    else -> base
}

/** Карточка-переход в подраздел настроек. */
@Composable
fun NavCard(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val src = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick, modifier = Modifier.fillMaxWidth().bounce(src, 0.96f), shape = cardShape(),
        color = cardColor(), contentColor = cs.onSurface, border = cardBorder(), interactionSource = src,
    ) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = cs.secondary)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(sub, color = cs.onSurfaceVariant, fontSize = 13.sp)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = cs.onSurfaceVariant)
        }
    }
}

@Composable
private fun BackRow(onBack: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    TextButton(onBack, Modifier.bounce(src), interactionSource = src) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
        Spacer(Modifier.width(6.dp))
        Text(t("Назад", "Back"))
    }
}

@Composable
private fun StyleOption(title: String, sub: String, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = cardShape(), color = cardColor(), contentColor = cs.onSurface,
        border = if (selected) BorderStroke(2.dp, cs.primary) else cardBorder(),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected, onClick)
            Spacer(Modifier.width(6.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(sub, color = cs.onSurfaceVariant, fontSize = 13.sp)
            }
        }
    }
}

/** Предпросмотр: карточка, кнопки, переключатель и быстрые команды в выбранном стиле. */
@Composable
private fun StylePreview(style: Int) {
    val base = LocalBase.current ?: MaterialTheme.colorScheme
    val dark = base.background.luminance() < 0.5f
    val sc = styledScheme(base, style, dark)
    MaterialTheme(colorScheme = sc, shapes = MaterialTheme.shapes, typography = MaterialTheme.typography) {
        CompositionLocalProvider(LocalStyle provides style) {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = sc.background, contentColor = sc.onBackground,
                border = BorderStroke(1.dp, sc.outline.copy(alpha = 0.3f))) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(APP_NAME, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Surface(shape = RoundedCornerShape(50), color = sc.surfaceContainer, contentColor = sc.onSurfaceVariant) {
                            Text("v$APP_VERSION", Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontSize = 12.sp)
                        }
                    }
                    GlassCard {
                        Text(t("Карточка", "Card"), style = MaterialTheme.typography.titleMedium, color = sc.secondary)
                        Text(t("Так выглядят разделы и настройки", "This is how sections and settings look"), color = sc.onSurfaceVariant, fontSize = 13.sp)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BButton(t("Кнопка", "Button"), {})
                            BButton(t("Тональная", "Tonal"), {}, tonal = true)
                        }
                        SwitchRow(t("Переключатель", "Switch"), true) {}
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickTile(Icons.Filled.RestartAlt, t("Перезапустить", "Restart"), Modifier.weight(1f)) {}
                        QuickTile(Icons.Filled.Backup, t("Копия данных", "Data backup"), Modifier.weight(1f)) {}
                    }
                }
            }
        }
    }
}

@Composable
fun StyleScreen(vm: MainVM) {
    val ctx = LocalContext.current
    var pending by remember { mutableStateOf(Look.style) }
    Screen(t("Стиль приложения", "App style"), t("Выберите стиль и посмотрите предпросмотр", "Pick a style and check the preview")) {
        BackRow { vm.sub3 = 0 }
        StyleOption("Millenium You", t("Стиль Material You: цвета из обоев, мягкие карточки с обводкой", "Material You style: wallpaper colors, soft outlined cards"),
            pending == 0) { pending = 0 }
        StyleOption("Hyper Millenium", t("Стиль HyperOS: чёрный фон, плоские серые карточки, синий акцент", "HyperOS style: black background, flat gray cards, blue accent"),
            pending == 1) { pending = 1 }
        StyleOption("Millenium You+", t("Среднее: цвета Material You и плоские карточки HyperOS", "In between: Material You colors with flat HyperOS-like cards"),
            pending == 2) { pending = 2 }
        Text(t("Предпросмотр", "Preview"), Modifier.padding(start = 6.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        StylePreview(pending)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BButton(t("Применить", "Apply"), { Look.style = pending; Prefs.set(ctx, "style", pending.toString()) }, enabled = pending != Look.style)
            BButton(t("Сбросить", "Reset"), { pending = 0; Look.style = 0; Prefs.set(ctx, "style", "0") }, tonal = true)
        }
        Text(t("«Сбросить» возвращает стиль Millenium You.", "“Reset” returns the Millenium You style."),
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    }
}

// ============================================================ Пасхалки

class Egg(val id: String, val ru: String, val en: String, val emoji: String, val particles: List<String>,
          val startM: Int, val startD: Int, val endM: Int, val endD: Int, val periodRu: String, val periodEn: String)

class EggState(val id: String) {
    var mode by mutableIntStateOf(0)            // 0 — по дате, 1 — всегда включена, 2 — выключена
    var particles by mutableStateOf(true)       // падающие частицы
    var banner by mutableStateOf(true)          // поздравление на главной
    var tint by mutableStateOf(true)            // праздничные цвета
    var density by mutableFloatStateOf(0.5f)    // сколько частиц
    var speed by mutableFloatStateOf(0.5f)      // скорость падения

    fun load(c: Context) {
        mode = Prefs.get(c, "egg_${id}_mode", "0").toIntOrNull() ?: 0
        particles = Prefs.get(c, "egg_${id}_particles", "1") == "1"
        banner = Prefs.get(c, "egg_${id}_banner", "1") == "1"
        tint = Prefs.get(c, "egg_${id}_tint", "1") == "1"
        density = Prefs.get(c, "egg_${id}_density", "0.5").toFloatOrNull() ?: 0.5f
        speed = Prefs.get(c, "egg_${id}_speed", "0.5").toFloatOrNull() ?: 0.5f
    }

    fun save(c: Context) {
        Prefs.set(c, "egg_${id}_mode", mode.toString())
        Prefs.set(c, "egg_${id}_particles", if (particles) "1" else "0")
        Prefs.set(c, "egg_${id}_banner", if (banner) "1" else "0")
        Prefs.set(c, "egg_${id}_tint", if (tint) "1" else "0")
        Prefs.set(c, "egg_${id}_density", density.toString())
        Prefs.set(c, "egg_${id}_speed", speed.toString())
    }

    fun reset(c: Context) { mode = 0; particles = true; banner = true; tint = true; density = 0.5f; speed = 0.5f; save(c) }
}

object Eggs {
    val list = listOf(
        Egg("halloween", "Хеллоуин", "Halloween", "🎃", listOf("🎃", "🦇", "👻", "🕸"), 10, 25, 11, 1, "25 октября — 1 ноября", "Oct 25 – Nov 1"),
        Egg("newyear", "Новый год", "New Year", "🎄", listOf("❄", "❄", "✨", "🎄"), 12, 15, 1, 10, "15 декабря — 10 января", "Dec 15 – Jan 10"),
    )
    private val states = list.associate { it.id to EggState(it.id) }

    fun state(id: String): EggState = states.getValue(id)
    fun load(c: Context) { states.values.forEach { it.load(c) } }

    private fun inSeason(e: Egg): Boolean {
        val cal = Calendar.getInstance()
        val cur = (cal.get(Calendar.MONTH) + 1) * 100 + cal.get(Calendar.DAY_OF_MONTH)
        val a = e.startM * 100 + e.startD
        val b = e.endM * 100 + e.endD
        return if (a <= b) cur in a..b else cur >= a || cur <= b
    }

    /** Какая пасхалка включена сейчас (принудительно или по дате). */
    fun active(): Egg? = list.firstOrNull { e ->
        when (state(e.id).mode) { 1 -> true; 2 -> false; else -> inSeason(e) }
    }

    fun greeting(e: Egg): String {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR) + if (cal.get(Calendar.MONTH) == Calendar.DECEMBER) 1 else 0
        return if (e.id == "halloween") t("Счастливого Хеллоуина!", "Happy Halloween!")
        else t("С Новым годом! $year", "Happy New Year! $year")
    }

    /** Праздничные цвета поверх схемы (если включены). */
    fun tinted(base: ColorScheme, dark: Boolean): ColorScheme {
        val e = active() ?: return base
        if (!state(e.id).tint) return base
        return if (e.id == "halloween") base.copy(
            primary = if (dark) Color(0xFFFF8A2B) else Color(0xFFC85A00), onPrimary = if (dark) Color(0xFF2B1400) else Color.White,
            primaryContainer = if (dark) Color(0xFF4A2A0A) else Color(0xFFFFDDBF),
            onPrimaryContainer = if (dark) Color(0xFFFFB877) else Color(0xFF5A2A00),
            secondary = if (dark) Color(0xFFB388FF) else Color(0xFF6A3FB5),
        ) else base.copy(
            primary = if (dark) Color(0xFF7CC7FF) else Color(0xFF0F6FB5), onPrimary = if (dark) Color(0xFF00243D) else Color.White,
            primaryContainer = if (dark) Color(0xFF123A57) else Color(0xFFD3ECFF),
            onPrimaryContainer = if (dark) Color(0xFFB5E0FF) else Color(0xFF00334F),
            secondary = if (dark) Color(0xFFFFD166) else Color(0xFF9A6B00),
        )
    }
}

private class Particle(val x: Float, val y0: Float, val v: Float, val size: Float, val sway: Float, val ph: Float, val ch: String)

/** Падающие частицы поверх приложения (касания не перехватывает). */
@Composable
fun EggOverlay() {
    val egg = Eggs.active()
    val s = egg?.let { Eggs.state(it.id) }
    if (egg == null || s == null || !s.particles) return
    val count = (6 + s.density * 34).toInt()
    val ps = remember(egg.id, count) {
        val r = kotlin.random.Random(egg.id.hashCode())
        List(count) {
            Particle(r.nextFloat(), r.nextFloat(), 0.4f + r.nextFloat() * 0.8f, 14f + r.nextFloat() * 16f,
                8f + r.nextFloat() * 20f, r.nextFloat() * 6.28f, egg.particles[r.nextInt(egg.particles.size)])
        }
    }
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(egg.id) {
        var last = 0L
        while (true) {
            withFrameNanos { n ->
                if (last != 0L) time += (n - last) / 1_000_000_000f
                last = n
            }
        }
    }
    val paint = remember { android.graphics.Paint().apply { isAntiAlias = true } }
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val sp = 0.03f + s.speed * 0.17f
        val nc = drawContext.canvas.nativeCanvas
        ps.forEach { p ->
            val y = ((p.y0 + time * sp * p.v) % 1f) * (h + 80f * density) - 40f * density
            val x = p.x * w + kotlin.math.sin(time * p.v + p.ph) * p.sway * density
            paint.textSize = p.size * density
            paint.alpha = 200
            nc.drawText(p.ch, x, y, paint)
        }
    }
}

/** Поздравление на главной. */
@Composable
fun EggBanner(egg: Egg) {
    val cs = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(50), color = cs.primaryContainer, contentColor = cs.onPrimaryContainer) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(egg.emoji, fontSize = 18.sp)
            Spacer(Modifier.width(8.dp))
            Text(Eggs.greeting(egg), fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun EggsScreen(vm: MainVM) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val now = Eggs.active()
    Screen(t("Пасхалки", "Easter eggs"), t("Праздничные эффекты: включаются по дате или вручную", "Seasonal effects: on by date or by hand")) {
        BackRow { vm.sub3 = 0 }
        Text(
            if (now != null) t("Сейчас включена: ", "Active now: ") + now.emoji + " " + t(now.ru, now.en) else t("Сейчас ничего не включено", "Nothing is active now"),
            Modifier.padding(start = 6.dp), color = cs.onSurfaceVariant,
        )
        Eggs.list.forEach { e ->
            val s = Eggs.state(e.id)
            SectionCard(e.emoji + " " + t(e.ru, e.en)) {
                Text(t("Период: ", "Period: ") + t(e.periodRu, e.periodEn), color = cs.onSurfaceVariant, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                ChipRow(listOf(t("По дате", "By date"), t("Включить", "Force on"), t("Выключить", "Off")), s.mode) { s.mode = it; s.save(ctx) }
                if (s.mode != 2) {
                    SwitchRow(t("Падающие частицы", "Falling particles"), s.particles) { s.particles = it; s.save(ctx) }
                    if (s.particles) {
                        Text(t("Количество", "Amount"), color = cs.onSurfaceVariant, fontSize = 13.sp)
                        Slider(s.density, { s.density = it }, onValueChangeFinished = { s.save(ctx) })
                        Text(t("Скорость", "Speed"), color = cs.onSurfaceVariant, fontSize = 13.sp)
                        Slider(s.speed, { s.speed = it }, onValueChangeFinished = { s.save(ctx) })
                    }
                    SwitchRow(t("Поздравление на главной", "Greeting on Home"), s.banner) { s.banner = it; s.save(ctx) }
                    SwitchRow(t("Праздничные цвета", "Festive colors"), s.tint) { s.tint = it; s.save(ctx) }
                }
                Spacer(Modifier.height(6.dp))
                BButton(t("Сбросить настройки", "Reset settings"), { s.reset(ctx) }, tonal = true)
            }
        }
    }
}
