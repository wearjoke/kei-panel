package app.milleniumcore

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

/** Все настройки оформления (раздел «Кастомизация»). */
data class Design(
    // форма и плотность
    val radius: Float = 30f, val outline: Boolean = true, val outlineW: Float = 1f, val outlineA: Float = 0.25f,
    val cardAlpha: Float = 0.95f, val dens: Int = 1,
    val pill: Boolean = true, val btnOutline: Boolean = true, val tileH: Float = 72f,
    // цвет
    val bgMix: Float = 0f, val muted: Float = 0f,
    // шрифты
    val fontScale: Float = 1f, val fontFamily: Int = 0, val fontWeight: Int = 0,
    // фон: 0 ровный, 1 градиент, 2 свечение, 3 картинка
    val bgMode: Int = 0, val bgDim: Float = 0.35f, val glowA: Float = 0.5f, val sysBars: Int = 0,
    val bg2On: Boolean = false, val bg2Hue: Float = 300f,
    // жидкое стекло
    val glass: Boolean = false, val glassAlpha: Float = 0.18f, val glassRim: Float = 0.6f, val glassShine: Float = 0.5f,
    val glassTint: Float = 0.25f, val glassBlobs: Boolean = true, val glassNav: Boolean = true,
    val glassBlur: Float = 16f, val glassRefract: Float = 0.5f, val glassScrim: Float = 0.25f, val glassLive: Boolean = true,
    // движение
    val springy: Boolean = true, val springPower: Float = 1f, val haptic: Boolean = false,
    // главный экран
    val showPing: Boolean = true, val showSummary: Boolean = true, val showBotPill: Boolean = true, val powerSize: Float = 210f,
    // витрина (живой образец в кастомизации)
    val showVitrine: Boolean = true,
) {
    val gap: Int get() = listOf(10, 14, 18)[dens.coerceIn(0, 2)]
    val pad: Int get() = listOf(14, 18, 22)[dens.coerceIn(0, 2)]

    fun save(c: Context) {
        fun p(k: String, v: Any) = Prefs.set(c, "d_$k", if (v is Boolean) (if (v) "1" else "0") else v.toString())
        p("radius", radius); p("outline", outline); p("outlineW", outlineW); p("outlineA", outlineA); p("cardAlpha", cardAlpha)
        p("dens", dens); p("pill", pill); p("btnOutline", btnOutline); p("tileH", tileH)
        p("neutral", bgMix); p("muted", muted); p("fontScale", fontScale); p("fontFamily", fontFamily); p("fontWeight", fontWeight)
        p("bgKind", bgMode); p("bgDim", bgDim); p("glowA", glowA); p("sysBars", sysBars); p("bg2On", bg2On); p("bg2Hue", bg2Hue)
        p("glass", glass); p("glassAlpha2", glassAlpha); p("glassRim", glassRim); p("glassShine", glassShine)
        p("glassTint", glassTint); p("glassBlobs", glassBlobs); p("glassNav", glassNav)
        p("glassBlur", glassBlur); p("glassRefract", glassRefract); p("glassScrim", glassScrim); p("glassLive", glassLive)
        p("springy", springy); p("springPower", springPower); p("haptic", haptic)
        p("showPing", showPing); p("showSummary", showSummary); p("showBotPill", showBotPill); p("powerSize", powerSize)
        p("showVitrine", showVitrine)
    }

    companion object {
        fun load(c: Context): Design {
            val d = Design()
            fun f(k: String, def: Float) = Prefs.get(c, "d_$k", "").toFloatOrNull() ?: def
            fun i(k: String, def: Int) = Prefs.get(c, "d_$k", "").toIntOrNull() ?: def
            fun b(k: String, def: Boolean) = Prefs.get(c, "d_$k", if (def) "1" else "0") == "1"
            return Design(
                radius = f("radius", d.radius), outline = b("outline", d.outline), outlineW = f("outlineW", d.outlineW),
                outlineA = f("outlineA", d.outlineA), cardAlpha = f("cardAlpha", d.cardAlpha),
                dens = i("dens", d.dens), pill = b("pill", d.pill), btnOutline = b("btnOutline", d.btnOutline), tileH = f("tileH", d.tileH),
                bgMix = f("neutral", d.bgMix), muted = f("muted", d.muted), fontScale = f("fontScale", d.fontScale),
                fontFamily = i("fontFamily", d.fontFamily), fontWeight = i("fontWeight", d.fontWeight),
                bgMode = i("bgKind", d.bgMode), bgDim = f("bgDim", d.bgDim), glowA = f("glowA", d.glowA), sysBars = i("sysBars", d.sysBars),
                bg2On = b("bg2On", d.bg2On), bg2Hue = f("bg2Hue", d.bg2Hue),
                glass = b("glass", d.glass), glassAlpha = f("glassAlpha2", d.glassAlpha), glassRim = f("glassRim", d.glassRim),
                glassShine = f("glassShine", d.glassShine), glassTint = f("glassTint", d.glassTint),
                glassBlobs = b("glassBlobs", d.glassBlobs), glassNav = b("glassNav", d.glassNav),
                glassBlur = f("glassBlur", d.glassBlur), glassRefract = f("glassRefract", d.glassRefract),
                glassScrim = f("glassScrim", d.glassScrim), glassLive = b("glassLive", d.glassLive),
                springy = b("springy", d.springy), springPower = f("springPower", d.springPower), haptic = b("haptic", d.haptic),
                showPing = b("showPing", d.showPing), showSummary = b("showSummary", d.showSummary),
                showBotPill = b("showBotPill", d.showBotPill), powerSize = f("powerSize", d.powerSize),
                showVitrine = b("showVitrine", d.showVitrine),
            )
        }
    }
}

val LocalDesign = compositionLocalOf { Design() }
val LocalBase = compositionLocalOf<ColorScheme?> { null }

@Composable
fun cardShape() = RoundedCornerShape(LocalDesign.current.radius.dp)

@Composable
fun cardColor(): Color {
    val d = LocalDesign.current
    return if (d.glass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = d.cardAlpha)
}

@Composable
fun cardBorder(): BorderStroke? {
    val d = LocalDesign.current
    if (d.glass) return null
    return if (!d.outline) null else BorderStroke(d.outlineW.dp, MaterialTheme.colorScheme.outline.copy(alpha = d.outlineA))
}

/** Жидкое стекло: светлая кромка, ярче по диагонали. */
fun glassBorder(d: Design): BorderStroke = BorderStroke(
    1.2.dp,
    Brush.linearGradient(listOf(Color.White.copy(alpha = 0.7f * d.glassRim), Color.White.copy(alpha = 0.06f * d.glassRim), Color.White.copy(alpha = 0.4f * d.glassRim))),
)

/** Блик жидкого стекла: мягкий светлый градиент под полупрозрачной заливкой. */
fun Modifier.sheen(shape: androidx.compose.ui.graphics.Shape, k: Float): Modifier =
    this.clip(shape).drawBehind {
        drawRect(Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.24f * k), Color.White.copy(alpha = 0.03f * k), Color.White.copy(alpha = 0.12f * k)),
            start = Offset.Zero, end = Offset(size.width, size.height),
        ))
    }

/** Раньше рисовал блик; теперь стекло собирается слоями в GlassBox, а это — заглушка для совместимости. */
@Composable
fun Modifier.cardGlass(): Modifier = this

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

/** Приглушённость: акцентные цвета тянутся к серому. */
fun mutedScheme(cs: ColorScheme, k: Float): ColorScheme {
    if (k <= 0.01f) return cs
    fun m(c: Color): Color { val l = c.luminance(); return lerp(c, Color(l, l, l, c.alpha), k) }
    return cs.copy(
        primary = m(cs.primary), primaryContainer = m(cs.primaryContainer), onPrimaryContainer = m(cs.onPrimaryContainer),
        secondary = m(cs.secondary), secondaryContainer = m(cs.secondaryContainer), tertiary = m(cs.tertiary),
    )
}

/** Шрифты: гарнитура и начертание для всех стилей текста. Размер масштабируется отдельно (fontScale). */
fun appTypography(d: Design): Typography {
    val fam: FontFamily? = when (d.fontFamily) { 1 -> FontFamily.Serif; 2 -> FontFamily.Monospace; else -> null }
    val w: FontWeight? = when (d.fontWeight) { 1 -> FontWeight.Medium; 2 -> FontWeight.SemiBold; else -> null }
    val b = Typography()
    if (fam == null && w == null) return b
    fun TextStyle.x() = copy(fontFamily = fam ?: fontFamily, fontWeight = w ?: fontWeight)
    return b.copy(
        displayLarge = b.displayLarge.x(), displayMedium = b.displayMedium.x(), displaySmall = b.displaySmall.x(),
        headlineLarge = b.headlineLarge.x(), headlineMedium = b.headlineMedium.x(), headlineSmall = b.headlineSmall.x(),
        titleLarge = b.titleLarge.x(), titleMedium = b.titleMedium.x(), titleSmall = b.titleSmall.x(),
        bodyLarge = b.bodyLarge.x(), bodyMedium = b.bodyMedium.x(), bodySmall = b.bodySmall.x(),
        labelLarge = b.labelLarge.x(), labelMedium = b.labelMedium.x(), labelSmall = b.labelSmall.x(),
    )
}

/** Рисует фон приложения в заданной области: ровный, градиент, свечение или картинка; для стекла — цветные пятна. */
fun DrawScope.drawAppBg(d: Design, cs: ColorScheme, img: ImageBitmap?, area: Size) {
    if (area.width <= 0f || area.height <= 0f) return
    val dark = cs.background.luminance() < 0.5f
    val w = area.width
    val h = area.height
    drawRect(cs.background, Offset.Zero, area)
    val c1 = cs.primary
    val c2 = if (d.bg2On) Color.hsl(d.bg2Hue, 0.75f, if (dark) 0.5f else 0.62f) else cs.secondary
    when (d.bgMode) {
        1 -> drawRect(Brush.verticalGradient(listOf(c1.copy(alpha = 0.34f), c2.copy(alpha = 0.28f)), startY = 0f, endY = h), Offset.Zero, area)
        2 -> {
            val a = ((if (dark) 0.55f else 0.30f) * d.glowA * 2f).coerceIn(0f, 0.9f)
            val r = if (d.bg2On) h * 0.75f else w * 1.1f
            drawRect(Brush.radialGradient(listOf(c1.copy(alpha = a), Color.Transparent), center = Offset(w / 2f, 0f), radius = r), Offset.Zero, area)
            if (d.bg2On) drawRect(Brush.radialGradient(listOf(c2.copy(alpha = a), Color.Transparent), center = Offset(w / 2f, h), radius = r), Offset.Zero, area)
        }
        3 -> if (img != null) {
            val iw = img.width.toFloat()
            val ih = img.height.toFloat()
            val sc = maxOf(w / iw, h / ih)
            val sw = (w / sc).toInt().coerceAtLeast(1)
            val sh = (h / sc).toInt().coerceAtLeast(1)
            drawImage(img, IntOffset(((iw - sw) / 2f).toInt().coerceAtLeast(0), ((ih - sh) / 2f).toInt().coerceAtLeast(0)), IntSize(sw, sh),
                IntOffset.Zero, IntSize(w.toInt(), h.toInt()))
            drawRect(cs.background.copy(alpha = d.bgDim.coerceIn(0f, 0.95f)), Offset.Zero, area)
        }
        else -> {}
    }
    if (d.glass && d.glassBlobs) {
        val a = if (dark) 0.42f else 0.30f
        drawRect(Brush.radialGradient(listOf(c1.copy(alpha = a), Color.Transparent), center = Offset(w * 0.15f, h * 0.18f), radius = w * 0.8f), Offset.Zero, area)
        drawRect(Brush.radialGradient(listOf(c2.copy(alpha = a), Color.Transparent), center = Offset(w * 0.92f, h * 0.5f), radius = w * 0.8f), Offset.Zero, area)
        drawRect(Brush.radialGradient(listOf(cs.tertiary.copy(alpha = a), Color.Transparent), center = Offset(w * 0.3f, h * 0.92f), radius = w * 0.8f), Offset.Zero, area)
    }
}

/** Фон приложения на весь экран. */
@Composable
fun AppBackground(d: Design, cs: ColorScheme) {
    val ctx = LocalContext.current
    if (d.bgMode == 3) LaunchedEffect(Look.bgVersion) { Look.bgImage = withContext(Dispatchers.IO) { Look.loadBg(ctx) } }
    Canvas(Modifier.fillMaxSize()) { drawAppBg(d, cs, Look.bgImage, size) }
}

/** Карточка-переход в подраздел настроек. */
@Composable
fun NavCard(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val src = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick, modifier = Modifier.fillMaxWidth().bounce(src, 0.96f).cardGlass(), shape = cardShape(),
        color = cardColor(), contentColor = cs.onSurface, border = cardBorder(), interactionSource = src,
    ) {
GlassBox(src) {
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

@Composable
internal fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, unit: String = "", fmt: String = "%.0f",
                           onDone: () -> Unit = {}, onChange: (Float) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = cs.onSurfaceVariant, fontSize = 13.sp)
        Text(fmt.format(value) + unit, color = cs.onSurfaceVariant, fontSize = 13.sp)
    }
    Slider(value, onChange, valueRange = range, onValueChangeFinished = onDone)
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
