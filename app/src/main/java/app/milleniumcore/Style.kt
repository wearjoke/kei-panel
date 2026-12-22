package app.milleniumcore

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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

// ============================================================ Оформление

/** Настройки оформления: единственный стиль приложения, его можно подстроить. */
data class Design(
    val radius: Float = 30f,        // скругление карточек, dp
    val outline: Boolean = true,    // обводка карточек и плиток
    val outlineW: Float = 1f,       // толщина обводки, dp
    val outlineA: Float = 0.25f,    // яркость обводки
    val cardAlpha: Float = 0.95f,   // непрозрачность карточек
    val pill: Boolean = true,       // кнопки-пилюли (иначе скруглённые)
    val btnOutline: Boolean = true, // обводка кнопок
    val tileH: Float = 72f,         // высота плиток быстрых команд, dp
    val glow: Boolean = true,       // свечение сверху экрана
    val glowA: Float = 0.5f,        // сила свечения
    val glowPurple: Boolean = false,// фиолетовое свечение вместо цвета акцента
    val bgMix: Float = 0.6f,        // насколько фон нейтральный (0 — цвет темы, 1 — чёрный/светло-серый)
) {
    fun save(c: Context) {
        fun p(k: String, v: String) = Prefs.set(c, "d_$k", v)
        p("radius", radius.toString()); p("outline", if (outline) "1" else "0"); p("outlineW", outlineW.toString())
        p("outlineA", outlineA.toString()); p("cardAlpha", cardAlpha.toString()); p("pill", if (pill) "1" else "0")
        p("btnOutline", if (btnOutline) "1" else "0"); p("tileH", tileH.toString()); p("glow", if (glow) "1" else "0")
        p("glowA", glowA.toString()); p("glowPurple", if (glowPurple) "1" else "0"); p("bgMix", bgMix.toString())
    }

    companion object {
        fun load(c: Context): Design {
            val d = Design()
            fun f(k: String, def: Float) = Prefs.get(c, "d_$k", "").toFloatOrNull() ?: def
            fun b(k: String, def: Boolean) = Prefs.get(c, "d_$k", if (def) "1" else "0") == "1"
            return Design(
                f("radius", d.radius), b("outline", d.outline), f("outlineW", d.outlineW), f("outlineA", d.outlineA), f("cardAlpha", d.cardAlpha),
                b("pill", d.pill), b("btnOutline", d.btnOutline), f("tileH", d.tileH), b("glow", d.glow), f("glowA", d.glowA),
                b("glowPurple", d.glowPurple), f("bgMix", d.bgMix),
            )
        }
    }
}

val LocalDesign = compositionLocalOf { Design() }
val LocalBase = compositionLocalOf<ColorScheme?> { null }

@Composable
fun cardShape() = RoundedCornerShape(LocalDesign.current.radius.dp)

@Composable
fun cardColor(): Color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = LocalDesign.current.cardAlpha)

@Composable
fun cardBorder(): BorderStroke? {
    val d = LocalDesign.current
    return if (!d.outline) null else BorderStroke(d.outlineW.dp, MaterialTheme.colorScheme.outline.copy(alpha = d.outlineA))
}

/** Цвета приложения: базовая схема (из обоев или со своим акцентом) с более нейтральным плоским фоном. */
fun styledScheme(base: ColorScheme, dark: Boolean, mix: Float): ColorScheme {
    val bg = if (dark) Color.Black else Color(0xFFF4F5F8)
    return base.copy(
        background = lerp(base.background, bg, mix),
        surface = lerp(base.surface, bg, mix),
        surfaceContainer = lerp(base.surfaceContainer, if (dark) Color(0xFF202022) else Color.White, mix * 0.67f),
        surfaceContainerHigh = lerp(base.surfaceContainerHigh, if (dark) Color(0xFF2A2A2D) else Color.White, mix * 0.67f),
    )
}

/** Свечение сверху экрана. */
fun glowBrush(d: Design, cs: ColorScheme): Brush? {
    if (!d.glow) return null
    val dark = cs.background.luminance() < 0.5f
    val base = if (d.glowPurple) (if (dark) Color(0xFF6A3BD0) else Color(0xFF9B7BFF)) else cs.primary
    val a = ((if (dark) 0.55f else 0.30f) * d.glowA * 2f).coerceIn(0f, 0.9f)
    return Brush.radialGradient(listOf(base.copy(alpha = a), Color.Transparent), center = Offset(540f, 0f), radius = 1100f)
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
internal fun BackRow(onBack: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    TextButton(onBack, Modifier.bounce(src), interactionSource = src) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
        Spacer(Modifier.width(6.dp))
        Text(t("Назад", "Back"))
    }
}

/** Предпросмотр: карточка, кнопки, переключатель и быстрые команды с выбранными настройками. */
@Composable
private fun DesignPreview(d: Design) {
    val base = LocalBase.current ?: MaterialTheme.colorScheme
    val dark = base.background.luminance() < 0.5f
    val sc = styledScheme(base, dark, d.bgMix)
    MaterialTheme(colorScheme = sc, shapes = MaterialTheme.shapes, typography = MaterialTheme.typography) {
        CompositionLocalProvider(LocalDesign provides d) {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = sc.background, contentColor = sc.onBackground,
                border = BorderStroke(1.dp, sc.outline.copy(alpha = 0.3f))) {
                Box(Modifier.fillMaxWidth()) {
                    glowBrush(d, sc)?.let { g -> Box(Modifier.matchParentSize().background(g)) }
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
}

@Composable
private fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, unit: String = "", fmt: String = "%.0f", onChange: (Float) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = cs.onSurfaceVariant, fontSize = 13.sp)
        Text(fmt.format(value) + unit, color = cs.onSurfaceVariant, fontSize = 13.sp)
    }
    Slider(value, onChange, valueRange = range)
}

@Composable
fun StyleScreen(vm: MainVM) {
    val ctx = LocalContext.current
    var pending by remember { mutableStateOf(Look.design) }
    Screen(t("Оформление", "Design"), t("Настройте внешний вид и посмотрите предпросмотр", "Tune the look and check the preview")) {
        BackRow { vm.sub3 = 0 }
        DesignPreview(pending)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BButton(t("Применить", "Apply"), { Look.design = pending; pending.save(ctx) }, enabled = pending != Look.design)
            BButton(t("Сбросить", "Reset"), { pending = Design(); Look.design = Design(); Design().save(ctx) }, tonal = true)
        }
        SectionCard(t("Карточки", "Cards")) {
            LabeledSlider(t("Скругление", "Corner radius"), pending.radius, 12f..36f, " dp") { pending = pending.copy(radius = it) }
            LabeledSlider(t("Непрозрачность", "Opacity"), pending.cardAlpha * 100f, 50f..100f, " %") { pending = pending.copy(cardAlpha = it / 100f) }
            SwitchRow(t("Обводка карточек и плиток", "Outline on cards and tiles"), pending.outline) { pending = pending.copy(outline = it) }
            if (pending.outline) {
                LabeledSlider(t("Толщина обводки", "Outline width"), pending.outlineW, 0.5f..3f, " dp", "%.1f") { pending = pending.copy(outlineW = it) }
                LabeledSlider(t("Яркость обводки", "Outline strength"), pending.outlineA * 100f, 5f..80f, " %") { pending = pending.copy(outlineA = it / 100f) }
            }
        }
        SectionCard(t("Кнопки", "Buttons")) {
            ChipRow(listOf(t("Пилюля", "Pill"), t("Скруглённые", "Rounded")), if (pending.pill) 0 else 1) { pending = pending.copy(pill = it == 0) }
            SwitchRow(t("Обводка кнопок", "Button outline"), pending.btnOutline) { pending = pending.copy(btnOutline = it) }
            LabeledSlider(t("Высота плиток быстрых команд", "Quick tile height"), pending.tileH, 56f..96f, " dp") { pending = pending.copy(tileH = it) }
        }
        SectionCard(t("Фон", "Background")) {
            LabeledSlider(t("Нейтральность фона", "Background neutrality"), pending.bgMix * 100f, 0f..100f, " %") { pending = pending.copy(bgMix = it / 100f) }
            SwitchRow(t("Свечение сверху экрана", "Glow at the top of the screen"), pending.glow) { pending = pending.copy(glow = it) }
            if (pending.glow) {
                LabeledSlider(t("Сила свечения", "Glow strength"), pending.glowA * 100f, 5f..100f, " %") { pending = pending.copy(glowA = it / 100f) }
                ChipRow(listOf(t("Цвет акцента", "Accent color"), t("Фиолетовое", "Purple")), if (pending.glowPurple) 1 else 0) { pending = pending.copy(glowPurple = it == 1) }
            }
        }
        Text(t("«Сбросить» возвращает оформление по умолчанию.", "“Reset” restores the default design."),
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    }
}

// ============================================================ Пасхалки

class Egg(val id: String, val ru: String, val en: String, val emoji: String, val bulbs: List<Color>, val dot: Color, val rise: Boolean,
          val startM: Int, val startD: Int, val endM: Int, val endD: Int, val periodRu: String, val periodEn: String)

class EggState(val id: String) {
    var mode by mutableIntStateOf(0)            // 0 — по дате, 1 — всегда включена, 2 — выключена
    var particles by mutableStateOf(true)       // снег (искры)
    var garland by mutableStateOf(true)         // гирлянда
    var around by mutableStateOf(true)          // гирлянда и по бокам, а не только сверху
    var banner by mutableStateOf(true)          // поздравление на главной
    var tint by mutableStateOf(true)            // праздничные цвета
    var density by mutableFloatStateOf(0.5f)    // сколько снежинок
    var speed by mutableFloatStateOf(0.4f)      // скорость
    var blink by mutableFloatStateOf(0.5f)      // мерцание гирлянды

    fun load(c: Context) {
        mode = Prefs.get(c, "egg_${id}_mode", "0").toIntOrNull() ?: 0
        particles = Prefs.get(c, "egg_${id}_particles", "1") == "1"
        garland = Prefs.get(c, "egg_${id}_garland", "1") == "1"
        around = Prefs.get(c, "egg_${id}_around", "1") == "1"
        banner = Prefs.get(c, "egg_${id}_banner", "1") == "1"
        tint = Prefs.get(c, "egg_${id}_tint", "1") == "1"
        density = Prefs.get(c, "egg_${id}_density", "0.5").toFloatOrNull() ?: 0.5f
        speed = Prefs.get(c, "egg_${id}_speed", "0.4").toFloatOrNull() ?: 0.4f
        blink = Prefs.get(c, "egg_${id}_blink", "0.5").toFloatOrNull() ?: 0.5f
    }

    fun save(c: Context) {
        Prefs.set(c, "egg_${id}_mode", mode.toString())
        Prefs.set(c, "egg_${id}_particles", if (particles) "1" else "0")
        Prefs.set(c, "egg_${id}_garland", if (garland) "1" else "0")
        Prefs.set(c, "egg_${id}_around", if (around) "1" else "0")
        Prefs.set(c, "egg_${id}_banner", if (banner) "1" else "0")
        Prefs.set(c, "egg_${id}_tint", if (tint) "1" else "0")
        Prefs.set(c, "egg_${id}_density", density.toString())
        Prefs.set(c, "egg_${id}_speed", speed.toString())
        Prefs.set(c, "egg_${id}_blink", blink.toString())
    }

    fun reset(c: Context) {
        mode = 0; particles = true; garland = true; around = true; banner = true; tint = true
        density = 0.5f; speed = 0.4f; blink = 0.5f
        save(c)
    }
}

object Eggs {
    val list = listOf(
        Egg("halloween", "Хеллоуин", "Halloween", "🎃",
            listOf(Color(0xFFFF8A2B), Color(0xFFB36BFF), Color(0xFF8BE04B)), Color(0xFFFFA24D), true,
            10, 25, 11, 1, "25 октября — 1 ноября", "Oct 25 – Nov 1"),
        Egg("newyear", "Новый год", "New Year", "🎄",
            listOf(Color(0xFFFF4D4D), Color(0xFFFFC53D), Color(0xFF4CD964), Color(0xFF4DA3FF)), Color.White, false,
            12, 15, 1, 10, "15 декабря — 10 января", "Dec 15 – Jan 10"),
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

private class Flake(val x: Float, val y0: Float, val v: Float, val r: Float, val sway: Float, val ph: Float, val a: Float)

/** Праздничное оформление поверх приложения: мелкий снег (как в Telegram) и гирлянда. Касания не перехватывает. */
@Composable
fun EggOverlay() {
    val egg = Eggs.active() ?: return
    val s = Eggs.state(egg.id)
    if (!s.particles && !s.garland) return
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
    val count = (18 + s.density * 70).toInt()
    val flakes = remember(egg.id, count) {
        val r = kotlin.random.Random(7)
        List(count) {
            Flake(r.nextFloat(), r.nextFloat(), 0.5f + r.nextFloat() * 0.9f, 1f + r.nextFloat() * 2.2f,
                4f + r.nextFloat() * 12f, r.nextFloat() * 6.28f, 0.35f + r.nextFloat() * 0.5f)
        }
    }
    Box(Modifier.fillMaxSize()) {
        if (egg.id == "halloween") HalloweenLayer(s) { time } else {
        if (s.particles) Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val sp = 0.02f + s.speed * 0.10f
            val dir = if (egg.rise) -1f else 1f
            flakes.forEach { f ->
                val yy = (((f.y0 + dir * time * sp * f.v) % 1f) + 1f) % 1f
                val x = f.x * w + kotlin.math.sin(time * 0.8f * f.v + f.ph) * f.sway * density
                drawCircle(egg.dot.copy(alpha = f.a), radius = f.r * density, center = Offset(x, yy * h))
            }
        }
        if (s.garland) Canvas(Modifier.fillMaxSize().statusBarsPadding()) {
            val d = density
            val w = size.width
            val h = size.height
            val wire = Color(0xFF3B5B45).copy(alpha = 0.75f)
            val rate = 1.5f + s.blink * 4f
            fun q(a: Float, c: Float, b: Float, t: Float) = (1 - t) * (1 - t) * a + 2 * (1 - t) * t * c + t * t * b
            fun bulb(x: Float, y: Float, n: Int) {
                val tw = (0.6f + 0.4f * kotlin.math.sin(time * rate + n * 1.3f)).coerceIn(0.2f, 1f)
                val col = egg.bulbs[n % egg.bulbs.size]
                drawCircle(col.copy(alpha = 0.22f * tw), radius = 8f * d, center = Offset(x, y))
                drawCircle(col.copy(alpha = tw), radius = 3.2f * d, center = Offset(x, y))
            }
            // сверху: провисающие дуги с лампочками
            val swags = 4
            val segW = w / swags
            val sag = 14f * d
            var n = 0
            for (i in 0 until swags) {
                val ax = i * segW
                val bx = (i + 1) * segW
                val cx = (ax + bx) / 2
                val path = Path().apply { moveTo(ax, 0f); quadraticBezierTo(cx, 2 * sag, bx, 0f) }
                drawPath(path, wire, style = Stroke(width = 1.5f * d))
                for (k in 0 until 5) {
                    val t = (k + 0.5f) / 5f
                    bulb(q(ax, cx, bx, t), q(0f, 2 * sag, 0f, t) + 4f * d, n++)
                }
            }
            // по бокам: такие же дуги вдоль краёв
            if (s.around) {
                val segH = 170f * d
                val cnt = (h / segH).toInt() + 1
                val inward = 9f * d
                for (side in 0..1) {
                    val x0 = if (side == 0) 0f else w
                    val cx = if (side == 0) 2 * inward else w - 2 * inward
                    for (i in 0 until cnt) {
                        val ay = i * segH
                        val by = minOf((i + 1) * segH, h)
                        val cy = (ay + by) / 2
                        val path = Path().apply { moveTo(x0, ay); quadraticBezierTo(cx, cy, x0, by) }
                        drawPath(path, wire, style = Stroke(width = 1.5f * d))
                        for (k in 0 until 4) {
                            val t = (k + 0.5f) / 4f
                            val off = if (side == 0) 3f * d else -3f * d
                            bulb(q(x0, cx, x0, t) + off, q(ay, cy, by, t), n++)
                        }
                    }
                }
            }
        }
        }
    }
}

private fun batPath(x: Float, y: Float, s: Float, flap: Float): Path {
    val p = Path()
    for (m in intArrayOf(1, -1)) {
        p.moveTo(x, y)
        p.quadraticBezierTo(x + m * s * 0.5f, y - s * (0.7f + 0.3f * flap), x + m * s, y - s * (0.25f + 0.35f * flap))
        p.quadraticBezierTo(x + m * s * 0.95f, y + s * 0.2f, x + m * s * 0.7f, y + s * 0.18f)
        p.quadraticBezierTo(x + m * s * 0.55f, y + s * 0.34f, x + m * s * 0.4f, y + s * 0.16f)
        p.quadraticBezierTo(x + m * s * 0.2f, y + s * 0.3f, x, y + s * 0.3f)
        p.close()
    }
    return p
}

/** Хеллоуин: летучие мыши пролетают через экран, в верхних углах — паутина. */
@Composable
private fun HalloweenLayer(s: EggState, time: () -> Float) {
    val webCol = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
    val bats = 1 + (s.density * 5).toInt()
    // у каждой мыши: старт, высота, скорость, фаза, направление, размер
    val seeds = remember(bats) {
        val r = kotlin.random.Random(11)
        List(bats) { floatArrayOf(r.nextFloat(), 0.08f + r.nextFloat() * 0.6f, 0.6f + r.nextFloat() * 0.8f, r.nextFloat() * 6.28f, if (r.nextBoolean()) 1f else -1f, 0.8f + r.nextFloat() * 0.6f) }
    }
    Box(Modifier.fillMaxSize()) {
        if (s.particles) Canvas(Modifier.fillMaxSize()) {
            val t = time()
            val w = size.width
            val h = size.height
            val d = density
            val sp = 0.02f + s.speed * 0.08f
            val col = Color(0xFF6B4BA8).copy(alpha = 0.85f)
            seeds.forEach { b ->
                val prog = (((b[0] + b[4] * t * sp * b[2]) % 1f) + 1f) % 1f
                val x = (prog * 1.3f - 0.15f) * w
                val y = b[1] * h + kotlin.math.sin(t * 1.4f * b[2] + b[3]) * 18f * d
                val sz = 16f * d * b[5]
                val flap = kotlin.math.sin(t * 9f + b[3])
                drawPath(batPath(x, y, sz, flap), col)
                drawCircle(col, radius = sz * 0.13f, center = Offset(x, y + sz * 0.1f))
            }
        }
        if (s.garland) Canvas(Modifier.fillMaxSize().statusBarsPadding()) {
            val w = size.width
            val d = density
            val len = 120f * d
            val n = 5
            val step = (kotlin.math.PI / 2).toFloat() / (n - 1)
            fun web(ox: Float, sx: Float) {
                for (k in 0 until n) {
                    val a = k * step
                    drawLine(webCol, Offset(ox, 0f), Offset(ox + sx * len * kotlin.math.cos(a), len * kotlin.math.sin(a)), strokeWidth = 1f * d)
                }
                for (ring in 1..4) {
                    val r = len * ring / 4f
                    val path = Path()
                    for (k in 0 until n) {
                        val a = k * step
                        val px = ox + sx * r * kotlin.math.cos(a)
                        val py = r * kotlin.math.sin(a)
                        if (k == 0) path.moveTo(px, py)
                        else {
                            val am = (k - 0.5f) * step
                            path.quadraticBezierTo(ox + sx * r * 0.82f * kotlin.math.cos(am), r * 0.82f * kotlin.math.sin(am), px, py)
                        }
                    }
                    drawPath(path, webCol, style = Stroke(width = 1f * d))
                }
            }
            web(0f, 1f)
            web(w, -1f)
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
    Screen(t("Пасхалки", "Easter eggs"), t("Праздничное оформление: включается по дате или вручную", "Seasonal decorations: on by date or by hand")) {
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
                    SwitchRow(if (e.id == "halloween") t("Летучие мыши", "Bats") else t("Снег", "Snow"), s.particles) { s.particles = it; s.save(ctx) }
                    if (s.particles) {
                        Text(t("Количество", "Amount"), color = cs.onSurfaceVariant, fontSize = 13.sp)
                        Slider(s.density, { s.density = it }, onValueChangeFinished = { s.save(ctx) })
                        Text(t("Скорость", "Speed"), color = cs.onSurfaceVariant, fontSize = 13.sp)
                        Slider(s.speed, { s.speed = it }, onValueChangeFinished = { s.save(ctx) })
                    }
                    SwitchRow(if (e.id == "halloween") t("Паутина в углах", "Cobwebs in corners") else t("Гирлянда", "Garland"), s.garland) { s.garland = it; s.save(ctx) }
                    if (s.garland && e.id != "halloween") {
                        SwitchRow(t("Вокруг интерфейса (иначе только сверху)", "Around the interface (otherwise top only)"), s.around) { s.around = it; s.save(ctx) }
                        Text(t("Мерцание", "Twinkle"), color = cs.onSurfaceVariant, fontSize = 13.sp)
                        Slider(s.blink, { s.blink = it }, onValueChangeFinished = { s.save(ctx) })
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
