package app.milleniumcore

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val Good = Color(0xFF50DC78)
private val Warn = Color(0xFFF0D246)
private val Slow = Color(0xFFF5963C)
private val Bad = Color(0xFFF05050)
private val LogoNavy = Color(0xFF172535)

// ============================================================ Тема и общие элементы

/** Схема из одного «семени»-оттенка: отдельно светлая и тёмная. */
private fun seedScheme(h: Float, dark: Boolean): ColorScheme {
    fun c(hh: Float, s: Float, l: Float) = Color.hsl(((hh % 360f) + 360f) % 360f, s, l)
    return if (dark) darkColorScheme(
        primary = c(h, 0.85f, 0.76f), onPrimary = c(h, 0.90f, 0.14f),
        primaryContainer = c(h, 0.55f, 0.26f), onPrimaryContainer = c(h, 0.90f, 0.90f),
        secondary = c(h + 40, 0.65f, 0.78f), tertiary = c(h + 80, 0.60f, 0.78f),
        background = c(h, 0.28f, 0.07f), onBackground = c(h, 0.25f, 0.92f),
        surface = c(h, 0.28f, 0.07f), onSurface = c(h, 0.25f, 0.92f),
        surfaceContainer = c(h, 0.26f, 0.12f), surfaceContainerHigh = c(h, 0.26f, 0.16f),
        surfaceVariant = c(h, 0.20f, 0.20f), onSurfaceVariant = c(h, 0.15f, 0.72f), outline = c(h, 0.12f, 0.50f),
    ) else lightColorScheme(
        primary = c(h, 0.65f, 0.38f), onPrimary = Color.White,
        primaryContainer = c(h, 0.85f, 0.90f), onPrimaryContainer = c(h, 0.90f, 0.14f),
        secondary = c(h + 40, 0.50f, 0.38f), tertiary = c(h + 80, 0.50f, 0.38f),
        background = c(h, 0.35f, 0.97f), onBackground = c(h, 0.30f, 0.10f),
        surface = c(h, 0.35f, 0.97f), onSurface = c(h, 0.30f, 0.10f),
        surfaceContainer = c(h, 0.30f, 0.93f), surfaceContainerHigh = c(h, 0.30f, 0.90f),
        surfaceVariant = c(h, 0.25f, 0.88f), onSurfaceVariant = c(h, 0.15f, 0.32f), outline = c(h, 0.10f, 0.50f),
    )
}

/** Тема: светлая / тёмная / как в системе; цвета из обоев (Material You) или свой акцент. */
@Composable
fun CoreTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val dark = when (Look.theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    var base = if (Look.dynamic && Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    } else seedScheme(Look.hue, dark)
    if (dark && Look.amoled) base = base.copy(
        background = Color.Black, surface = Color.Black,
        surfaceContainer = Color(0xFF0E0E10), surfaceContainerHigh = Color(0xFF17171B),
    )
    val scheme = Eggs.tinted(styledScheme(base, Look.style, dark), dark)
    val view = LocalView.current
    SideEffect {
        val w = (view.context as? android.app.Activity)?.window
        if (w != null) {
            val ic = WindowCompat.getInsetsController(w, view)
            ic.isAppearanceLightStatusBars = !dark
            ic.isAppearanceLightNavigationBars = !dark
        }
    }
    CompositionLocalProvider(LocalStyle provides Look.style, LocalBase provides base) {
        MaterialTheme(
            colorScheme = scheme,
            shapes = Shapes(
                small = RoundedCornerShape(14.dp), medium = RoundedCornerShape(20.dp),
                large = RoundedCornerShape(26.dp), extraLarge = RoundedCornerShape(32.dp),
            ),
            content = content,
        )
    }
}

/** «Пружинка» как в iOS: при нажатии элемент сжимается и возвращается с отскоком. */
fun Modifier.bounce(src: MutableInteractionSource, pressed: Float = 0.92f): Modifier = composed {
    val down by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (down) pressed else 1f,
        spring(dampingRatio = 0.38f, stiffness = Spring.StiffnessMedium), label = "spring",
    )
    graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
internal fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier.fillMaxWidth(), shape = cardShape(),
        color = cardColor(), contentColor = cs.onSurface,
        border = cardBorder(),
    ) { Column(Modifier.padding(18.dp), content = content) }
}

@Composable
internal fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    GlassCard {
        val hyper = LocalStyle.current == 1
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = if (hyper) FontWeight.SemiBold else null,
            color = if (hyper) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
internal fun BButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, tonal: Boolean = false, enabled: Boolean = true,
                    container: Color? = null) {
    val cs = MaterialTheme.colorScheme
    val style = LocalStyle.current
    val src = remember { MutableInteractionSource() }
    // в стилях HyperOS кнопки — высокие «пилюли»
    val m = if (style == 0) modifier.bounce(src) else modifier.bounce(src).heightIn(min = 48.dp)
    val shape = if (style == 0) RoundedCornerShape(22.dp) else RoundedCornerShape(50)
    if (tonal) {
        val colors = if (style == 1) ButtonDefaults.filledTonalButtonColors(containerColor = cs.primaryContainer, contentColor = cs.onPrimaryContainer)
        else ButtonDefaults.filledTonalButtonColors()
        FilledTonalButton(onClick, m, enabled, shape = shape, colors = colors, interactionSource = src) { Text(text) }
    } else Button(onClick, m, enabled, shape = shape, interactionSource = src,
        colors = if (container != null) ButtonDefaults.buttonColors(containerColor = container) else ButtonDefaults.buttonColors()) { Text(text) }
}

@Composable
internal fun SmallButton(text: String, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    TextButton(onClick, Modifier.bounce(src), interactionSource = src) { Text(text) }
}

@Composable
internal fun Screen(title: String, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    LazyColumn(contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 120.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column(Modifier.padding(start = 6.dp, top = 8.dp)) {
                Text(title, style = if (LocalStyle.current == 1) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                if (subtitle != null) Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item { Column(verticalArrangement = Arrangement.spacedBy(14.dp), content = content) }
    }
}

// ============================================================ Заставка с логотипом

/** Логотип — одноцветная метка: красится в цвет текста темы, поэтому на светлом фоне он тёмный, на тёмном — светлый. */
@Composable
fun Splash(onDone: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val pop = remember { Animatable(0.5f) }
    val fade = remember { Animatable(0f) }
    val wave = remember { Animatable(0f) }
    val away = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        coroutineScope {
            launch { fade.animateTo(1f, tween(380)) }
            launch { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 130f)) }
            launch { wave.animateTo(1f, tween(1200, easing = FastOutSlowInEasing)) }
        }
        delay(350)
        away.animateTo(0f, tween(400))
        onDone()
    }
    val ringColor = cs.primary
    Box(
        Modifier.fillMaxSize().graphicsLayer { alpha = away.value }.background(cs.background)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(300.dp)) {
            val k = wave.value
            drawCircle(ringColor.copy(alpha = (1f - k) * 0.55f), radius = size.minDimension / 2 * (0.35f + 0.65f * k), style = Stroke(3.dp.toPx()))
        }
        Image(
            painterResource(R.drawable.logo_mark), null,
            Modifier.width(190.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value; alpha = fade.value },
            colorFilter = ColorFilter.tint(cs.onBackground),
        )
    }
}

// ============================================================ Каркас и нижняя панель

@Composable
fun AppScreen(vm: MainVM) {
    val pickArchive = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::stageArchive) }
    val pickTree = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { it?.let { u -> vm.stageTree(u, true) } }
    val arch = { pickArchive.launch(arrayOf("*/*")) }
    val tree = { pickTree.launch(null) }
    val cs = MaterialTheme.colorScheme
    val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Surface(Modifier.fillMaxSize(), color = cs.background, contentColor = cs.onBackground) {
        Box(Modifier.fillMaxSize()) {
            glowBrush(LocalStyle.current, cs)?.let { g -> Box(Modifier.fillMaxSize().background(g)) }
            Box(Modifier.fillMaxSize().statusBarsPadding()) {
                Crossfade(vm.tab, label = "tab") { tab ->
                    when (tab) {
                        0 -> HomeScreen(vm, arch, tree)
                        1 -> PanelScreen(vm, arch, tree)
                        2 -> TerminalScreen(vm)
                        else -> SettingsScreen(vm)
                    }
                }
            }
            EggOverlay()
            AnimatedVisibility(
                visible = !imeOpen && !(vm.tab == 3 && vm.about), modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(),
            ) {
                Box {
                    // мягкое затухание контента под плавающей панелью
                    Box(Modifier.fillMaxWidth().height(130.dp).align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, cs.background.copy(alpha = 0.92f)))))
                    FloatingNav(vm.tab, { vm.tab = it }, Modifier.align(Alignment.BottomCenter))
                }
            }
        }
    }

    vm.busy?.let {
        AlertDialog(onDismissRequest = {}, confirmButton = {}, title = { Text(t("Подождите", "Please wait")) },
            text = { Row(verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(28.dp)); Spacer(Modifier.width(16.dp)); Text(it) } })
    }
    vm.message?.let {
        AlertDialog(onDismissRequest = { vm.message = null }, confirmButton = { TextButton({ vm.message = null }) { Text("OK") } }, text = { Text(it) })
    }
    vm.pending?.let { p ->
        var replace by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = vm::cancelInstall,
            title = { Text(if (vm.installed) t("Обновить бота?", "Update the bot?") else t("Загрузить бота?", "Load the bot?")) },
            text = {
                Column {
                    Text(t("Найдено файлов: ${p.files}.", "Files found: ${p.files}.") +
                        if (p.hasEnv) t("\nКлючи из .env будут перенесены в зашифрованное хранилище, сам файл сохранён не будет.",
                            "\nKeys from .env will be moved to encrypted storage; the file itself will not be kept.") else "")
                    if (vm.installed) {
                        Text(t("\nПеред обновлением автоматически создаётся снимок текущих файлов — к нему можно откатиться.",
                            "\nA snapshot of the current files is created automatically before the update — you can roll back to it."), color = cs.onSurfaceVariant)
                        if (p.hasData) Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(replace, { replace = it })
                            Text(t("Заменить данные (база, persona.txt) данными из источника", "Replace data (database, persona.txt) with the source's data"))
                        }
                    }
                }
            },
            confirmButton = { Button({ vm.confirmInstall(replace) }) { Text(if (vm.installed) t("Обновить", "Update") else t("Загрузить", "Load")) } },
            dismissButton = { TextButton(vm::cancelInstall) { Text(t("Отмена", "Cancel")) } },
        )
    }
}

/**
 * Плавающая панель как в Telegram: «капля»-подсветка скользит между вкладками с пружиной,
 * растягивается по ходу движения, увеличивается под пальцем, а саму панель можно тянуть пальцем.
 */
@Composable
private fun FloatingNav(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val items = listOf(
        t("Главная", "Home") to Icons.Filled.Home, t("Панель", "Panel") to Icons.Filled.Tune,
        t("Терминал", "Terminal") to Icons.Filled.Terminal, t("Настройки", "Settings") to Icons.Filled.Settings,
    )
    val n = items.size
    val pos = remember { Animatable(selected.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    var held by remember { mutableStateOf(false) }
    var widthPx by remember { mutableFloatStateOf(1f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(selected, dragging) {
        if (!dragging) pos.animateTo(selected.toFloat(), spring(dampingRatio = 0.55f, stiffness = 300f))
    }
    val grow by animateFloatAsState(if (held || dragging) 1.1f else 1f, spring(dampingRatio = 0.5f, stiffness = 380f), label = "grow")
    val pillColor = cs.primaryContainer

    Surface(
        modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 12.dp).navigationBarsPadding(),
        shape = RoundedCornerShape(34.dp),
        color = cs.surfaceContainerHigh.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.25f)),
        shadowElevation = 12.dp,
    ) {
        Box(
            Modifier.padding(6.dp).fillMaxWidth()
                .onSizeChanged { widthPx = it.width.toFloat() }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = { held = true; tryAwaitRelease(); held = false },
                        onTap = { o -> onSelect(((o.x / widthPx) * n).toInt().coerceIn(0, n - 1)) },
                    )
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { o ->
                            dragging = true
                            scope.launch { pos.snapTo(((o.x / widthPx) * n - 0.5f).coerceIn(0f, (n - 1).toFloat())) }
                        },
                        onDragEnd = { dragging = false; onSelect(pos.value.roundToInt().coerceIn(0, n - 1)) },
                        onDragCancel = { dragging = false },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            scope.launch { pos.snapTo((pos.value + amount / (widthPx / n)).coerceIn(0f, (n - 1).toFloat())) }
                        },
                    )
                },
        ) {
            Canvas(Modifier.matchParentSize()) {
                val tabW = size.width / n
                val dist = min(abs(pos.value - selected), 1f)
                val dirRight = selected > pos.value
                val ext = if (dragging) 0f else dist * tabW * 0.5f      // растяжение «капли» в сторону цели
                val cx = (pos.value + 0.5f) * tabW
                val half = tabW / 2f * grow - 2.dp.toPx()
                var left = cx - half
                var right = cx + half
                if (dirRight) right += ext else left -= ext
                val ph = size.height * (1f - 0.08f * dist)               // при движении слегка сплющивается
                drawRoundRect(pillColor, Offset(left, (size.height - ph) / 2f), Size(right - left, ph), CornerRadius(ph / 2f))
            }
            Row(Modifier.fillMaxWidth()) {
                items.forEachIndexed { i, (label, icon) ->
                    val close = 1f - min(abs(pos.value - i), 1f)
                    val fg = lerp(cs.onSurfaceVariant, cs.onPrimaryContainer, close)
                    Column(Modifier.weight(1f).padding(vertical = 9.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(icon, label, tint = fg, modifier = Modifier.size(24.dp))
                        Text(label, color = fg, fontSize = 11.sp, maxLines = 1, fontWeight = if (close > 0.5f) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }
            }
        }
    }
}

// ============================================================ Главная

private fun levelColor(level: String) = when (level) { "good" -> Good; "warn" -> Warn; "slow" -> Slow; else -> Bad }
private fun pingLevel(ms: Double?) = if (ms == null) "bad" else if (ms < 250) "good" else if (ms < 600) "warn" else "bad"

@Composable
internal fun InfoRow(color: Color, title: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("●", color = color, fontSize = 13.sp); Spacer(Modifier.width(10.dp))
        Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.weight(1f)); Text(value, fontWeight = FontWeight.Medium)
    }
}

private fun uptime(ms: Long): String {
    val m = ms / 60_000
    return when {
        m < 1 -> t("меньше минуты", "less than a minute")
        m < 60 -> t("$m мин", "$m min")
        m < 1440 -> t("${m / 60} ч ${m % 60} мин", "${m / 60} h ${m % 60} min")
        else -> t("${m / 1440} д ${(m % 1440) / 60} ч", "${m / 1440} d ${(m % 1440) / 60} h")
    }
}

private fun memory(c: Context): String {
    val mi = ActivityManager.MemoryInfo()
    (c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
    return t("${mi.availMem shr 20} из ${mi.totalMem shr 20} МБ", "${mi.availMem shr 20} of ${mi.totalMem shr 20} MB")
}

/** Кнопка запуска без «засечек»: круг цвета состояния, при запуске по кольцу бежит дуга. Подпись берёт цвет темы, а не цвет кнопки. */
@Composable
private fun PowerButton(running: Boolean, starting: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ring by animateColorAsState(if (running) Good else if (starting) Warn else cs.outline, label = "ring")
    val rot by rememberInfiniteTransition(label = "rot").animateFloat(0f, 360f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "rot")
    val src = remember { MutableInteractionSource() }
    Box(
        Modifier.size(210.dp).bounce(src, 0.94f).clip(CircleShape)
            .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize().padding(6.dp)) {
            drawCircle(ring.copy(alpha = 0.14f))
            drawCircle(ring, style = Stroke(6.dp.toPx()))
            if (starting) drawArc(cs.onBackground, rot, 80f, false, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.PowerSettingsNew, null, Modifier.size(54.dp), tint = if (running) Good else cs.onBackground)
            Spacer(Modifier.height(6.dp))
            Text(if (running || starting) t("Остановить", "Stop") else t("Запустить", "Start"), color = cs.onBackground, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun Sparkline(values: List<Float>, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val mx = max(values.max(), 1f)
        val step = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { i, v ->
            val x = i * step
            val y = size.height - (v.coerceAtLeast(0f) / mx) * size.height * 0.85f - 4.dp.toPx()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun HomeScreen(vm: MainVM, onArchive: () -> Unit, onTree: () -> Unit) {
    val ctx = LocalContext.current
    val run = vm.run
    val st = vm.status
    val cs = MaterialTheme.colorScheme
    val starting = run.active && run.state != "running"
    val title = when {
        run.running -> t("Работает", "Running")
        run.active && run.state == "stopping" -> t("Останавливается…", "Stopping…")
        run.active -> t("Запуск…", "Starting…")
        run.state == "error" -> t("Ошибка", "Error")
        else -> t("Остановлен", "Stopped")
    }
    val color = when { run.running -> Good; run.active -> Warn; run.state == "error" -> Bad; else -> Slow }

    LazyColumn(contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 120.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 6.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(APP_NAME, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                vm.botVersion?.let { bv ->
                    Surface(shape = RoundedCornerShape(50), color = cs.surfaceContainer, contentColor = cs.onSurfaceVariant) {
                        Text(bv, Modifier.padding(horizontal = 12.dp, vertical = 6.dp).widthIn(max = 110.dp), fontSize = 12.sp,
                            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Surface(shape = RoundedCornerShape(50), color = cs.surfaceContainer, contentColor = cs.onSurfaceVariant) {
                    Text("v$APP_VERSION", Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontSize = 12.sp, maxLines = 1)
                }
            }
        }
        Eggs.active()?.takeIf { Eggs.state(it.id).banner }?.let { eg -> item { EggBanner(eg) } }
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(12.dp))
                PowerButton(run.running, starting, enabled = vm.installed) { if (run.active) vm.stopBot() else vm.startBot() }
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("●", color = color); Spacer(Modifier.width(8.dp))
                    Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                }
                val sub = when {
                    run.running -> t("Аптайм ", "Uptime ") + uptime(System.currentTimeMillis() - run.since)
                    run.message.isNotBlank() -> run.message
                    !vm.installed -> t("Бот не загружен", "Bot is not loaded")
                    else -> t("Нажмите кнопку, чтобы запустить", "Tap the button to start")
                }
                Text(sub, color = cs.onSurfaceVariant)
            }
        }
        if (!vm.installed) item {
            GlassCard {
                Text(t("Приложение пустое", "The app is empty"), style = MaterialTheme.typography.titleMedium)
                Text(t("Загрузите файлы бота: архив .tar.gz или .zip либо папку (в списке источников есть и Termux).",
                    "Load the bot files: a .tar.gz or .zip archive, or a folder (Termux is in the source list too)."), color = cs.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BButton(t("Загрузить архив", "Load archive"), onArchive)
                    BButton(t("Выбрать папку", "Pick folder"), onTree, tonal = true)
                }
            }
        }
        if (run.running) item {
            SectionCard(t("Пинг Telegram", "Telegram ping")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(st?.let { s -> s.ping?.let { "${it.toInt()} ${t("мс", "ms")}" } ?: t("недоступен", "unavailable") } ?: t("измеряю…", "measuring…"),
                        style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.weight(1f))
                    Sparkline(vm.pingHistory.toList(), levelColor(pingLevel(st?.ping)), Modifier.width(150.dp).height(44.dp))
                }
            }
        }
        if (run.running) item {
            SectionCard(t("Сводка", "Summary")) {
                InfoRow(Good, t("Очередь", "Queue"), t("нет", "none"))
                InfoRow(Good, t("Свободная память", "Free memory"), memory(ctx))
                if (run.restarts > 0) InfoRow(Warn, t("Перезапусков", "Restarts"), run.restarts.toString())
            }
        }
    }
}

// ============================================================ Панель (быстрые команды) и «Ключи и файлы»

@Composable
internal fun QuickTile(icon: ImageVector, label: String, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val src = remember { MutableInteractionSource() }
    val style = LocalStyle.current
    val sp = styleSpec(style)
    val fg = when {
        !enabled -> cs.onSurfaceVariant.copy(alpha = 0.5f)
        style == 1 -> cs.onSurface
        else -> cs.onPrimaryContainer
    }
    val iconColor = if (enabled && style == 1) cs.primary else fg
    val bg = when {
        !enabled -> cs.surfaceContainer.copy(alpha = 0.6f)
        style == 1 -> cs.surfaceContainer
        style == 2 -> cs.primaryContainer.copy(alpha = 0.5f)
        else -> cs.primaryContainer.copy(alpha = 0.7f)
    }
    // размер как у больших плиток центра управления HyperOS: низкая широкая плитка, значок слева, подпись справа
    Surface(
        onClick = onClick, modifier = modifier.height(72.dp).bounce(src, 0.94f), enabled = enabled, shape = RoundedCornerShape(sp.tileRadius),
        color = bg, contentColor = fg, border = cardBorder(), interactionSource = src,
    ) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(26.dp), tint = iconColor)
            Spacer(Modifier.width(12.dp))
            Text(label, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 17.sp, maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, color = fg)
        }
    }
}

@Composable
fun PanelScreen(vm: MainVM, onArchive: () -> Unit, onTree: () -> Unit) {
    BackHandler(enabled = vm.sub || vm.sub2) { vm.sub = false; vm.sub2 = false }
    if (vm.sub) { KeysFilesScreen(vm, onArchive, onTree); return }
    if (vm.sub2) { ExtraCommandsScreen(vm); return }

    val cs = MaterialTheme.colorScheme
    // Базовые команды есть всегда. Остальные появляются, только если у бота есть свои скрипты (status.sh и подобные).
    class Tile(val icon: ImageVector, val label: String, val enabled: Boolean, val onClick: () -> Unit)
    val tiles = ArrayList<Tile>()
    tiles += Tile(Icons.Filled.RestartAlt, t("Перезапустить", "Restart"), vm.installed) { vm.restartBot() }
    tiles += Tile(Icons.Filled.Backup, t("Копия данных", "Data backup"), vm.installed) { vm.backupData() }
    tiles += Tile(Icons.Filled.DeleteSweep, t("Очистить лог", "Clear log"), true) { vm.clearLog() }
    if (vm.hasSavedTree) {
        tiles += Tile(Icons.Filled.FolderOpen, t("Обновить из папки", "Update from folder"), true) { vm.stageSavedTree() }
    } else {
        val updLabel = if (vm.installed) t("Обновить из архива", "Update from archive") else t("Загрузить архив", "Load archive")
        tiles += Tile(Icons.Filled.FolderOpen, updLabel, true) { onArchive() }
    }
    // «Статус» — только если у бота есть status.sh; остальные скрипты бота уходят в «Доп. команды».
    if (vm.scripts.any { it.kind == "status" }) tiles += Tile(Icons.Filled.MonitorHeart, t("Статус", "Status"), true) { vm.showStatus() }
    val hasExtra = vm.scripts.any { it.kind != "status" }
    Screen(t("Панель", "Panel"), t("Быстрые команды", "Quick commands")) {
        tiles.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { tl -> QuickTile(tl.icon, tl.label, Modifier.weight(1f), tl.enabled, tl.onClick) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (hasExtra) {
            val srcX = remember { MutableInteractionSource() }
            Surface(
                onClick = { vm.sub2 = true }, modifier = Modifier.fillMaxWidth().bounce(srcX, 0.96f), shape = cardShape(),
                color = cardColor(), contentColor = cs.onSurface,
                border = cardBorder(), interactionSource = srcX,
            ) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Terminal, null, tint = cs.secondary)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t("Доп. команды", "Extra commands"), style = MaterialTheme.typography.titleMedium)
                        Text(t("Скрипты, встроенные в бота", "Scripts built into the bot"), color = cs.onSurfaceVariant, fontSize = 13.sp)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = cs.onSurfaceVariant)
                }
            }
        }
        val src = remember { MutableInteractionSource() }
        Surface(
            onClick = { vm.sub = true }, modifier = Modifier.fillMaxWidth().bounce(src, 0.96f), shape = cardShape(),
            color = cardColor(), contentColor = cs.onSurface,
            border = cardBorder(), interactionSource = src,
        ) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.VpnKey, null, tint = cs.secondary)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(t("Ключи и файлы", "Keys and files"), style = MaterialTheme.typography.titleMedium)
                    Text(t("Файлы бота, откат, ключи, персонаж, копии данных", "Bot files, rollback, keys, persona, data backups"),
                        color = cs.onSurfaceVariant, fontSize = 13.sp)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = cs.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ExtraCommandsScreen(vm: MainVM) {
    val extra = vm.scripts.filter { it.kind != "status" }
    Screen(t("Доп. команды", "Extra commands"), t("Скрипты бота: запускаются прямо здесь", "Bot scripts: run right here")) {
        val src = remember { MutableInteractionSource() }
        TextButton({ vm.sub2 = false }, Modifier.bounce(src), interactionSource = src) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
            Spacer(Modifier.width(6.dp))
            Text(t("Назад", "Back"))
        }
        extra.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { sc -> QuickTile(Icons.Filled.Terminal, sc.label, Modifier.weight(1f), true) { vm.runScript(sc) } }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun KeysFilesScreen(vm: MainVM, onArchive: () -> Unit, onTree: () -> Unit) {
    val dateFmt = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    var personaDialog by remember { mutableStateOf(false) }
    var changelogDialog by remember { mutableStateOf(false) }
    var exportItem by remember { mutableStateOf<BackupItem?>(null) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        val item = exportItem
        if (uri != null && item != null) vm.exportBackup(item, uri)
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::importDataZip) }
    var confirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    val cs = MaterialTheme.colorScheme

    LazyColumn(contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val src = remember { MutableInteractionSource() }
                IconButton({ vm.sub = false }, Modifier.bounce(src), interactionSource = src) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t("Назад", "Back")) }
                Text(t("Ключи и файлы", "Keys and files"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            }
        }
        item {
            SectionCard(t("Файлы бота", "Bot files")) {
                Text(if (vm.installed) t("Загружены. Обновление делается тем же способом; перед ним создаётся снимок для отката.",
                    "Loaded. Update the same way; a rollback snapshot is created first.")
                else t("Бот ещё не загружен.", "The bot is not loaded yet."), color = cs.onSurfaceVariant)
                vm.botVersion?.let { Text(t("Версия бота: ", "Bot version: ") + it, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 6.dp)) }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BButton(if (vm.installed) t("Обновить из архива", "Update from archive") else t("Загрузить архив", "Load archive"), onArchive)
                    BButton(t("Папка…", "Folder…"), onTree, tonal = true)
                }
                if (vm.hasSavedTree) BButton(t("Обновить из сохранённой папки", "Update from saved folder"), vm::stageSavedTree, Modifier.padding(top = 8.dp), tonal = true)
            }
        }
        if (vm.installed && vm.changelog != null) item {
            SectionCard(t("История изменений бота", "Bot changelog")) {
                Text(vm.changelog.orEmpty().lines().firstOrNull { it.isNotBlank() }?.trimStart('#', ' ').orEmpty(), color = cs.onSurfaceVariant, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                BButton(t("Открыть", "Open"), { changelogDialog = true }, Modifier.padding(top = 8.dp))
            }
        }
        if (vm.installed) {
            item {
                SectionCard(t("История файлов (откат)", "File history (rollback)")) {
                    if (vm.codeBackups.isEmpty()) Text(t("Снимков пока нет — они появятся при обновлении.", "No snapshots yet — they appear on update."), color = cs.onSurfaceVariant)
                    vm.codeBackups.forEach { b ->
                        BackupRow(b, dateFmt.format(Date(b.time)), b.version, t("Откатить", "Roll back"),
                            onMain = { confirm = t("Откатить файлы бота к «${b.label}»? Данные не изменятся.", "Roll the bot files back to “${tr(b.label)}”? Data stays unchanged.") to { vm.rollback(b) } },
                            onExport = { exportItem = b; exporter.launch("millenium_files_${b.file.name}") },
                            onDelete = { vm.deleteBackup(b) })
                    }
                }
            }
            item { SectionCard(t("Ключи и настройки", "Keys and settings")) { FieldsEditor(vm) } }
            if (vm.scan.usesPersona) item {
                SectionCard(t("Персонаж", "Persona")) {
                    Text(t("Файл persona.txt. Бот подхватывает правки без перезапуска.", "The persona.txt file. The bot picks up edits without a restart."), color = cs.onSurfaceVariant)
                    BButton(t("Редактировать", "Edit"), { personaDialog = true }, Modifier.padding(top = 8.dp))
                }
            }
            item {
                SectionCard(t("Копии данных (база и persona.txt)", "Data backups (database and persona.txt)")) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BButton(t("Создать копию", "Create backup"), vm::backupData)
                        BButton(t("Импорт", "Import"), { importer.launch(arrayOf("*/*")) }, tonal = true)
                    }
                    Spacer(Modifier.height(8.dp))
                    if (vm.dataBackups.isEmpty()) Text(t("Копий пока нет.", "No backups yet."), color = cs.onSurfaceVariant)
                    vm.dataBackups.forEach { b ->
                        BackupRow(b, dateFmt.format(Date(b.time)), null, t("Восстановить", "Restore"),
                            onMain = { confirm = t("Заменить текущие данные копией «${b.label}»? Текущие сохранятся отдельной копией.",
                                "Replace the current data with “${tr(b.label)}”? The current data is saved as a separate backup.") to { vm.restoreData(b) } },
                            onExport = { exportItem = b; exporter.launch("millenium_data_${b.file.name}") },
                            onDelete = { vm.deleteBackup(b) })
                    }
                }
            }
        }
    }

    if (personaDialog) PersonaDialog(vm) { personaDialog = false }
    if (changelogDialog) ChangelogDialog(vm.changelog.orEmpty()) { changelogDialog = false }
    confirm?.let { (text, action) ->
        AlertDialog(onDismissRequest = { confirm = null }, text = { Text(text) },
            confirmButton = { Button({ confirm = null; action() }) { Text(t("Да", "Yes")) } },
            dismissButton = { TextButton({ confirm = null }) { Text(t("Отмена", "Cancel")) } })
    }
}

@Composable
private fun BackupRow(b: BackupItem, date: String, version: String?, mainLabel: String, onMain: () -> Unit, onExport: () -> Unit, onDelete: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(tr(b.label).replaceFirstChar { it.uppercase() })
        if (version != null) Text(t("Версия бота: ", "Bot version: ") + version, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Text("$date · ${b.size / 1024} ${t("КБ", "KB")}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            SmallButton(mainLabel, onMain); SmallButton(t("Экспорт", "Export"), onExport); SmallButton(t("Удалить", "Delete"), onDelete)
        }
    }
}

@Composable
private fun FieldsEditor(vm: MainVM) {
    val fields = vm.scan.fields
    if (fields.isEmpty()) { Text(t("Бот не читает переменные окружения.", "The bot does not read environment variables.")); return }
    val edits = remember(vm.scan, vm.installed) { mutableStateMapOf<String, String>().apply { fields.forEach { put(it.name, vm.fieldValue(it)) } } }
    Text(t("Показаны только параметры, которые реально читает код бота. Секреты хранятся зашифрованно и не показываются.",
        "Only parameters the bot code really reads are shown. Secrets are stored encrypted and never displayed."),
        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    fields.forEach { f ->
        val saved = f.name in vm.configured
        OutlinedTextField(
            value = edits[f.name].orEmpty(), onValueChange = { edits[f.name] = it },
            label = { Text(tr(f.label) + if (f.required) " *" else "") },
            placeholder = { Text(if (f.secret) (if (saved) t("сохранён — введите новый, чтобы заменить", "saved — type a new one to replace") else t("не задан", "not set"))
                else t("по умолчанию из кода", "default from the code")) },
            singleLine = true, shape = RoundedCornerShape(18.dp),
            visualTransformation = if (f.secret) PasswordVisualTransformation() else VisualTransformation.None,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
    }
    BButton(t("Сохранить", "Save"), { vm.saveFields(edits.toMap()) }, Modifier.padding(top = 12.dp))
}

/** Простой показ markdown: заголовки, списки, без вложенной разметки. */
@Composable
private fun ChangelogDialog(text: String, onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(t("История изменений бота", "Bot changelog")) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                text.lines().forEach { raw ->
                    val l = raw.trimEnd().replace("**", "").replace("`", "")
                    when {
                        l.isBlank() -> Spacer(Modifier.height(6.dp))
                        l.startsWith("## ") -> Text(l.drop(3), Modifier.padding(top = 10.dp), style = MaterialTheme.typography.titleMedium, color = cs.secondary)
                        l.startsWith("# ") -> Text(l.drop(2), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        l.startsWith("- ") || l.startsWith("* ") -> Text("• " + l.drop(2), Modifier.padding(top = 3.dp), fontSize = 14.sp)
                        else -> Text(l, fontSize = 14.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClose) { Text("OK") } },
    )
}

@Composable
private fun PersonaDialog(vm: MainVM, onClose: () -> Unit) {
    var text by remember { mutableStateOf(vm.readPersona()) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("persona.txt") },
        text = { OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 420.dp)) },
        confirmButton = { Button({ vm.savePersona(text); onClose() }) { Text(t("Сохранить", "Save")) } },
        dismissButton = { TextButton(onClose) { Text(t("Отмена", "Cancel")) } },
    )
}

// ============================================================ Терминал

private val TermBg = Color.Black
private val TermText = Color(0xFFE4E4E4)
private val TermDim = Color(0xFF9A9A9A)
private val TermPink = Color(0xFFFF8FC8)
private val TermBlue = Color(0xFF8AB4FF)

private val ANSI16 = listOf(
    Color(0xFF000000), Color(0xFFCD3131), Color(0xFF0DBC79), Color(0xFFE5E510), Color(0xFF2472C8), Color(0xFFBC3FBC), Color(0xFF11A8CD), Color(0xFFE5E5E5),
    Color(0xFF666666), Color(0xFFF14C4C), Color(0xFF23D18B), Color(0xFFF5F543), Color(0xFF3B8EEA), Color(0xFFD670D6), Color(0xFF29B8DB), Color(0xFFFFFFFF),
)

/** Разбор ANSI-цветов (SGR) в раскрашенный текст — для вывода скриптов бота. */
private fun ansiText(src: String): AnnotatedString = buildAnnotatedString {
    var color: Color? = null
    var bold = false
    val sb = StringBuilder()
    fun flush() {
        if (sb.isNotEmpty()) {
            withStyle(SpanStyle(color = color ?: TermText, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)) { append(sb.toString()) }
            sb.setLength(0)
        }
    }
    var i = 0
    while (i < src.length) {
        val ch = src[i]
        if (ch == '\u001B' && i + 1 < src.length && src[i + 1] == '[') {
            var j = i + 2
            while (j < src.length && !src[j].isLetter()) j++
            if (j >= src.length) break
            if (src[j] == 'm') {
                flush()
                val p = src.substring(i + 2, j).split(';').mapNotNull { it.toIntOrNull() }
                if (p.isEmpty()) { color = null; bold = false }
                var k = 0
                while (k < p.size) {
                    val v = p[k]
                    if (v == 0) { color = null; bold = false }
                    else if (v == 1) bold = true
                    else if (v == 22) bold = false
                    else if (v == 39) color = null
                    else if (v in 30..37) color = ANSI16[v - 30]
                    else if (v in 90..97) color = ANSI16[v - 90 + 8]
                    else if (v == 38 && k + 4 < p.size && p[k + 1] == 2) { color = Color(p[k + 2].coerceIn(0, 255), p[k + 3].coerceIn(0, 255), p[k + 4].coerceIn(0, 255)); k += 4 }
                    k++
                }
            }
            i = j + 1
        } else { sb.append(ch); i++ }
    }
    flush()
}

private class LogoCell(val ch: Char, val color: Color)
private class Logo(val cols: Int, val rows: List<List<LogoCell>>)

/** logo.ansi → сетка символов ▀ ▄ █ с цветом (в этом файле только цвет символа, без фона). */
private fun parseLogo(lines: List<String>): Logo {
    val rows = lines.map { ln ->
        val cells = ArrayList<LogoCell>()
        var color = Color.White
        var i = 0
        while (i < ln.length) {
            if (ln[i] == '\u001B' && i + 1 < ln.length && ln[i + 1] == '[') {
                var j = i + 2
                while (j < ln.length && !ln[j].isLetter()) j++
                if (j >= ln.length) break
                if (ln[j] == 'm') {
                    val p = ln.substring(i + 2, j).split(';').mapNotNull { it.toIntOrNull() }
                    if (p.isEmpty() || p[0] == 0) color = Color.White
                    else if (p.size >= 5 && p[0] == 38 && p[1] == 2) color = Color(p[2].coerceIn(0, 255), p[3].coerceIn(0, 255), p[4].coerceIn(0, 255))
                }
                i = j + 1
            } else { cells.add(LogoCell(ln[i], color)); i++ }
        }
        cells as List<LogoCell>
    }
    return Logo(rows.maxOfOrNull { it.size } ?: 0, rows)
}

@Composable
private fun LogoView(logo: Logo, unit: androidx.compose.ui.unit.Dp) {
    Canvas(Modifier.size(unit * logo.cols, unit * 2 * logo.rows.size)) {
        val u = unit.toPx()
        logo.rows.forEachIndexed { r, row ->
            row.forEachIndexed { cIdx, cell ->
                val x = cIdx * u
                val y = r * 2 * u
                when (cell.ch) {
                    '█' -> drawRect(cell.color, Offset(x, y), Size(u + 0.5f, 2 * u + 0.5f))
                    '▀' -> drawRect(cell.color, Offset(x, y), Size(u + 0.5f, u + 0.5f))
                    '▄' -> drawRect(cell.color, Offset(x, y + u), Size(u + 0.5f, u + 0.5f))
                    else -> {}
                }
            }
        }
    }
}

private class LogoRows(val rows: List<String>)

private val ansiRe = Regex("\u001B\\[[0-9;]*[A-Za-z]")

/** Строка логотипа: после удаления ANSI остаются только пробелы и блоки ▀▄█ (хотя бы один блок). */
private fun isLogoRow(l: String): Boolean {
    val p = l.replace(ansiRe, "")
    return p.isNotBlank() && p.all { it == ' ' || it == '▀' || it == '▄' || it == '█' }
}

/** Логотип из вывода скрипта: рисуется канвой, на узком экране сжимается по ширине. */
@Composable
private fun LogoRowsView(rows: List<String>) {
    val logo = remember(rows) { parseLogo(rows) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val unit = minOf(5.dp, maxWidth / maxOf(logo.cols, 1))
        LogoView(logo, unit)
    }
}

/** Строка терминала. Разметка статуса: §g/§y/§o/§r — цветная точка, §h — заголовок, §- — линия. */
@Composable
private fun TermLine(l: String, accent: Color = TermText) {
    when {
        l.startsWith("§h ") -> Text(l.drop(3), color = accent, fontFamily = FontFamily.Monospace, fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp)
        l.startsWith("§-") -> Box(Modifier.padding(vertical = 4.dp).width(190.dp).height(1.dp).background(accent.copy(alpha = 0.7f)))
        l.length > 2 && l[0] == '§' && l[1] in "gyor" && l[2] == ' ' -> {
            val dot = when (l[1]) { 'g' -> Good; 'y' -> Warn; 'o' -> Slow; else -> Bad }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("● ", color = dot, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                val body = l.drop(3)
                val k = body.indexOf('\u0001')
                if (k >= 0) {
                    Text(buildAnnotatedString {
                        withStyle(SpanStyle(color = accent)) { append(body.substring(0, k)) }
                        withStyle(SpanStyle(color = TermText)) { append(body.substring(k + 1)) }
                    }, fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 17.sp)
                } else Text(body, color = TermText, fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 17.sp)
            }
        }
        '\u001B' in l -> Text(ansiText(l), fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 16.sp)
        else -> {
            val col = when {
                " ERROR " in l || " CRITICAL " in l || l.startsWith("Traceback") -> Bad
                " WARNING " in l -> Warn
                l.startsWith("$ ") -> TermBlue
                l.startsWith("—") -> TermPink
                else -> TermText
            }
            Text(l, color = col, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
fun TerminalScreen(vm: MainVM) {
    var filter by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var follow by remember { mutableStateOf(true) }
    var input by remember { mutableStateOf("") }
    val clip = LocalClipboardManager.current
    val cs = MaterialTheme.colorScheme
    val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val lines = (vm.log + vm.localOut).filter { l ->
        (query.isBlank() || l.contains(query, true)) && when (filter) {
            1 -> " WARNING " in l || " ERROR " in l || " CRITICAL " in l || "Traceback" in l
            2 -> " ERROR " in l || " CRITICAL " in l || "Traceback" in l
            else -> true
        }
    }
    // Подряд идущие строки логотипа (≥3) рисуются одной картинкой; остальное — обычные строки (цвета ANSI берутся из скрипта).
    val entries = ArrayList<Any>()
    val pend = ArrayList<String>()
    fun flushLogo() {
        if (pend.size >= 3) entries.add(LogoRows(ArrayList(pend))) else entries.addAll(pend)
        pend.clear()
    }
    for (ln in lines) {
        if (isLogoRow(ln)) pend.add(ln) else { flushLogo(); entries.add(ln) }
    }
    flushLogo()
    val state = rememberLazyListState()
    LaunchedEffect(entries.size, follow) { if (follow && entries.isNotEmpty()) state.scrollToItem(entries.lastIndex) }
    val send = { vm.runCommand(input); input = ""; follow = true }

    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 14.dp).padding(bottom = if (imeOpen) 8.dp else 108.dp)) {
        Text(t("Терминал", "Terminal"), Modifier.padding(start = 6.dp, top = 12.dp, bottom = 6.dp),
            style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(t("Все", "All"), t("Предупр.", "Warnings"), t("Ошибки", "Errors")).forEachIndexed { i, tx ->
                FilterChip(filter == i, { filter = i }, { Text(tx, fontSize = 12.sp) })
            }
            Spacer(Modifier.weight(1f))
            FilterChip(follow, { follow = !follow }, { Text(t("Авто↓", "Auto↓"), fontSize = 12.sp) })
        }
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text(t("Поиск по логу", "Search the log")) },
            singleLine = true, shape = RoundedCornerShape(24.dp))
        Row {
            SmallButton(t("Копировать", "Copy")) { clip.setText(AnnotatedString(lines.joinToString("\n") { it.replace(ansiRe, "").removePrefix("§h ").removePrefix("§-").replace("\u0001", "") })) }
            SmallButton(t("Очистить", "Clear")) { vm.clearLog() }
        }
        Surface(Modifier.weight(1f).fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = TermBg, contentColor = TermText,
            border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.35f))) {
            if (lines.isEmpty()) Text(t("Пока пусто. Вывод бота появится здесь после запуска. Введите help, чтобы увидеть команды.",
                "Empty for now. The bot output appears here after it starts. Type help to see the commands."),
                Modifier.padding(16.dp), color = TermDim)
            LazyColumn(state = state, contentPadding = PaddingValues(12.dp)) {
                items(entries.size) { i ->
                    val e = entries[i]
                    if (e is String) TermLine(e) else if (e is LogoRows) LogoRowsView(e.rows)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                input, { input = it }, Modifier.weight(1f), placeholder = { Text(t("Команда (help)", "Command (help)")) }, singleLine = true,
                shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send() }),
            )
            Spacer(Modifier.width(8.dp))
            val src = remember { MutableInteractionSource() }
            FilledIconButton({ send() }, Modifier.size(52.dp).bounce(src, 0.85f), interactionSource = src) {
                Icon(Icons.AutoMirrored.Filled.Send, t("Отправить", "Send"))
            }
        }
    }
}

// ============================================================ Настройки

@Composable
internal fun SwitchRow(text: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f)); Switch(value, onChange)
    }
}

@Composable
internal fun ChipRow(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, tx -> FilterChip(selected == i, { onSelect(i) }, { Text(tx, fontSize = 13.sp, maxLines = 1) }, Modifier.weight(1f)) }
    }
}

private val SWATCH_HUES = listOf(215f, 185f, 150f, 50f, 28f, 0f, 330f, 265f)

@Composable
private fun AppearanceCard() {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val canDynamic = Build.VERSION.SDK_INT >= 31
    SectionCard(t("Внешний вид", "Appearance")) {
        Text(t("Тема", "Theme"), color = cs.onSurfaceVariant, fontSize = 13.sp)
        ChipRow(listOf(t("Как в системе", "System"), t("Светлая", "Light"), t("Тёмная", "Dark")), Look.theme) {
            Look.theme = it; Prefs.set(ctx, "theme", it.toString())
        }
        Spacer(Modifier.height(10.dp))
        if (canDynamic) SwitchRow(t("Цвета из обоев (Material You)", "Wallpaper colors (Material You)"), Look.dynamic) {
            Look.dynamic = it; Prefs.set(ctx, "dynamic", if (it) "1" else "0")
        }
        val custom = !(canDynamic && Look.dynamic)
        Text(t("Свой цвет", "Accent color") + if (!custom) t(" (включится, когда выключены цвета из обоев)", " (used when wallpaper colors are off)") else "",
            color = cs.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            SWATCH_HUES.forEach { h ->
                val sel = custom && abs(Look.hue - h) < 1f
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(Color.hsl(h, 0.8f, 0.58f))
                        .then(if (sel) Modifier.border(3.dp, cs.onBackground, CircleShape) else Modifier)
                        .clickable { Look.hue = h; Look.dynamic = false; Prefs.set(ctx, "hue", h.toString()); Prefs.set(ctx, "dynamic", "0") },
                )
            }
        }
        Slider(
            value = Look.hue, onValueChange = { Look.hue = it; Look.dynamic = false },
            onValueChangeFinished = { Prefs.set(ctx, "hue", Look.hue.toString()); Prefs.set(ctx, "dynamic", "0") },
            valueRange = 0f..360f,
        )
        SwitchRow(t("Чёрный фон в тёмной теме (AMOLED)", "Pure black background in dark theme (AMOLED)"), Look.amoled) {
            Look.amoled = it; Prefs.set(ctx, "amoled", if (it) "1" else "0")
        }
    }
}

@Composable
private fun LanguageCard() {
    val ctx = LocalContext.current
    val codes = listOf("system", "ru", "en")
    SectionCard(t("Язык", "Language")) {
        ChipRow(listOf(t("Как в системе", "System"), "Русский", "English"), codes.indexOf(Lang.code).coerceAtLeast(0)) {
            Lang.code = codes[it]; Prefs.set(ctx, "lang", codes[it])
        }
    }
}

@Composable
private fun IconChoice(i: Int, selected: Boolean, label: String, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val round = i < 2
    val bg = when (i) { 0 -> Color.White; 1 -> Color.Black; 2 -> Color(0xFFD9DEE8); else -> Color(0xFF2A2F3A) }
    val fg = when (i) { 0, 2 -> LogoNavy; else -> Color.White }
    val shape = if (round) CircleShape else RoundedCornerShape(14.dp)
    val src = remember { MutableInteractionSource() }
    Column(modifier.bounce(src, 0.9f).clickable(interactionSource = src, indication = null, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(62.dp).clip(shape).background(bg)
                .border(if (selected) 3.dp else 1.dp, if (selected) cs.primary else cs.outline.copy(alpha = 0.4f), shape),
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(R.drawable.logo_mark), null, Modifier.width(40.dp), colorFilter = ColorFilter.tint(fg))
        }
        Text(label, fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 4.dp),
            color = if (selected) cs.primary else cs.onSurfaceVariant)
    }
}

@Composable
private fun IconCard() {
    val ctx = LocalContext.current
    val labels = listOf(t("Белый", "White"), t("Чёрный", "Black"), t("Без фона, тёмный", "No bg, dark"), t("Без фона, светлый", "No bg, light"))
    SectionCard(t("Значок приложения", "App icon")) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            labels.forEachIndexed { i, l ->
                IconChoice(i, Look.icon == i, l, Modifier.weight(1f)) {
                    Look.icon = i; Prefs.set(ctx, "icon", i.toString())
                    runCatching { IconSwitcher.apply(ctx, i) }
                }
            }
        }
        Text(t("Варианты «без фона» показываются без подложки и маски — лаунчер может добавить свою. Значок на рабочем столе обновляется не сразу; закреплённый ярлык старого значка может пропасть — добавьте новый.",
            "The “no bg” variants have no backing or mask — your launcher may add its own. The home-screen icon may take a moment to update; a pinned shortcut of the old icon may disappear — add a new one."),
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
fun SettingsScreen(vm: MainVM) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    BackHandler(enabled = vm.about || vm.sub3 != 0) { vm.about = false; vm.sub3 = 0 }
    if (vm.about) { AboutScreen(vm); return }
    if (vm.sub3 == 2) { StyleScreen(vm); return }
    if (vm.sub3 == 3) { EggsScreen(vm); return }
    Screen(t("Настройки", "Settings")) {
        AppearanceCard()
        NavCard(Icons.Filled.Tune, t("Стиль приложения", "App style"), "Millenium You · Hyper Millenium · You+") { vm.sub3 = 2 }
        NavCard(Icons.Filled.Star, t("Пасхалки", "Easter eggs"), t("Хеллоуин, Новый год и другие праздники", "Halloween, New Year and other holidays")) { vm.sub3 = 3 }
        LanguageCard()
        IconCard()
        SectionCard(t("Режим работы", "Run mode")) {
            Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(true, {}); Text(t("На этом телефоне", "On this phone")) }
            Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(false, {}, enabled = false); Text(t("На сервере (скоро)", "On a server (soon)"), color = cs.onSurfaceVariant) }
        }
        SectionCard(t("Фоновая работа", "Background work")) {
            SwitchRow(t("Автозапуск после перезагрузки", "Autostart after reboot"), vm.flag("autostart", false)) { vm.setFlag("autostart", it) }
            SwitchRow(t("Автоперезапуск при падении", "Auto-restart on crash"), vm.flag("autorestart", true)) { vm.setFlag("autorestart", it) }
            SwitchRow(t("Не давать процессору засыпать (WakeLock)", "Keep the CPU awake (WakeLock)"), vm.flag("wakelock", true)) { vm.setFlag("wakelock", it) }
            Text(t("Изменения вступают в силу при следующем запуске бота.", "Changes take effect the next time the bot starts."), color = cs.onSurfaceVariant, fontSize = 12.sp)
        }
        SectionCard(t("Чтобы Android не убивал бота", "Keep Android from killing the bot")) {
            Text(t("1. Нажмите «Батарея» и разрешите работу без ограничений.\n" +
                "2. На Xiaomi / HyperOS: Настройки → Приложения → $APP_NAME → Автозапуск (включить) и Экономия энергии → «Нет ограничений».\n" +
                "3. В списке недавних приложений закрепите $APP_NAME (замок).\n" +
                "Отключайте «Оптимизацию батареи» и для режима экономии заряда.",
                "1. Tap “Battery” and allow unrestricted background work.\n" +
                "2. On Xiaomi / HyperOS: Settings → Apps → $APP_NAME → Autostart (on) and Battery saver → “No restrictions”.\n" +
                "3. Lock $APP_NAME in the recent apps list.\n" +
                "Also turn off battery optimization for power-saving mode."), fontSize = 14.sp)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BButton(t("Батарея", "Battery"), {
                    runCatching {
                        ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")))
                    }
                })
                BButton(t("О приложении", "App info"), {
                    ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
                }, tonal = true)
            }
        }
        val srcA = remember { MutableInteractionSource() }
        Surface(
            onClick = { vm.about = true }, modifier = Modifier.fillMaxWidth().bounce(srcA, 0.96f), shape = cardShape(),
            color = cardColor(), contentColor = cs.onSurface,
            border = cardBorder(), interactionSource = srcA,
        ) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Info, null, tint = cs.secondary)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(t("О приложении", "About"), style = MaterialTheme.typography.titleMedium)
                    Text("$APP_NAME v$APP_VERSION · " + t("обновления, история версий", "updates, version history"), color = cs.onSurfaceVariant, fontSize = 13.sp)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = cs.onSurfaceVariant)
            }
        }
    }
}


private fun mb(bytes: Long): String = "%.1f ".format(bytes / 1048576.0) + t("МБ", "MB")

@Composable
private fun UpdateButton(label: String, progress: Float?, enabled: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val src = remember { MutableInteractionSource() }
    val frac by animateFloatAsState(progress ?: 0f, tween(200), label = "dl")
    val shape = RoundedCornerShape(50)
    Box(
        Modifier.fillMaxWidth().height(56.dp).bounce(src, 0.97f).clip(shape)
            .background(if (progress != null) cs.onSurfaceVariant.copy(alpha = 0.35f) else if (enabled) cs.primary else cs.onSurface.copy(alpha = 0.12f))
            .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (progress != null) Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth(frac.coerceIn(0f, 1f)).background(cs.primary))
        Text(label, color = if (enabled) cs.onPrimary else cs.onSurface.copy(alpha = 0.38f), fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
    }
}

@Composable
private fun AboutScreen(vm: MainVM) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    LaunchedEffect(Unit) { if (!vm.updChecked && !vm.updBusy) vm.checkUpdates() }
    val open = { url: String -> runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }; Unit }
    val notes = remember(vm.remoteLog, vm.localLog) { Updates.parseChangelog(vm.remoteLog ?: vm.localLog ?: "") }
    val info = vm.updInfo
    val newer = info != null && Updates.isNewer(info.version, APP_VERSION)
    val shown = if (newer && info != null) info.version else APP_VERSION
    val items = notes.firstOrNull { it.version == shown }?.items
        ?: info?.body?.lines()?.map { it.trim().removePrefix("- ") }?.filter { it.isNotBlank() && !it.startsWith("#") }.orEmpty()
    val pct = if (vm.dlTotal > 0) (vm.dlBytes * 100 / vm.dlTotal).toInt() else 0
    val frac = if (vm.dlTotal > 0) vm.dlBytes.toFloat() / vm.dlTotal else 0f

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(20.dp, 8.dp, 20.dp, 170.dp), verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item { Row(Modifier.fillMaxWidth()) { BackRow { vm.about = false } } }
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(painterResource(R.drawable.logo_mark), null, Modifier.width(64.dp), colorFilter = ColorFilter.tint(cs.onBackground))
                    Spacer(Modifier.height(14.dp))
                    Text(buildAnnotatedString {
                        append("Millenium ")
                        withStyle(SpanStyle(color = cs.primary)) { append("Core") }
                    }, fontSize = 34.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text(if (newer && info != null) "v${info.version}" + (if (info.size > 0) " | " + mb(info.size) else "") else "v$APP_VERSION",
                        color = cs.onSurfaceVariant)
                    val state = when {
                        vm.updBusy -> t("Проверяю обновления…", "Checking for updates…")
                        vm.updError != null -> t("Не удалось проверить: ", "Could not check: ") + vm.updError
                        newer -> t("Доступно обновление", "Update available")
                        info != null -> t("У вас последняя версия", "You have the latest version")
                        else -> ""
                    }
                    if (state.isNotBlank()) Text(state, color = if (vm.updError != null) cs.error else cs.primary, fontSize = 13.sp)
                    Text("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", color = cs.onSurfaceVariant, fontSize = 12.sp)
                }
            }
            item { HorizontalDivider(color = cs.outline.copy(alpha = 0.35f)) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(t("Что нового", "What's new") + " · v$shown", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    if (items.isEmpty()) Text(t("Нет данных", "No data"), color = cs.onSurfaceVariant)
                    items.forEach { Text("•  $it", color = cs.onSurfaceVariant, fontSize = 15.sp) }
                }
            }
            if (newer) {
                item { HorizontalDivider(color = cs.outline.copy(alpha = 0.35f)) }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(t("Внимание!", "Attention!"), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        Text(t("•  Файлы бота, ключи и настройки сохранятся: обновление ставится поверх.", "•  Bot files, keys and settings are kept: the update installs over the current app."),
                            color = cs.onSurfaceVariant, fontSize = 15.sp)
                        Text(t("•  Во время загрузки нажмите на кнопку, чтобы поставить её на паузу, и ещё раз — чтобы продолжить.", "•  While downloading, tap the button to pause and tap again to resume."),
                            color = cs.onSurfaceVariant, fontSize = 15.sp)
                        Text(t("•  Android попросит подтвердить установку, а при первой установке — разрешить её из этого приложения.", "•  Android will ask you to confirm the install and, the first time, to allow installs from this app."),
                            color = cs.onSurfaceVariant, fontSize = 15.sp)
                        if (vm.dlError != null) Text(t("Ошибка загрузки: ", "Download error: ") + vm.dlError, color = cs.error, fontSize = 14.sp)
                    }
                }
            }
            item { HorizontalDivider(color = cs.outline.copy(alpha = 0.35f)) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(t("История изменений", "Changelog"), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    notes.forEach { n ->
                        var exp by remember(n.version) { mutableStateOf(false) }
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { exp = !exp }.padding(vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("v${n.version}", fontWeight = FontWeight.SemiBold)
                                if (n.version == APP_VERSION) {
                                    Spacer(Modifier.width(8.dp))
                                    Text(t("текущая", "current"), color = cs.primary, fontSize = 12.sp)
                                }
                                Spacer(Modifier.weight(1f))
                                if (n.date.isNotBlank()) Text(n.date, color = cs.onSurfaceVariant, fontSize = 12.sp)
                                Icon(if (exp) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = cs.onSurfaceVariant)
                            }
                            if (exp) n.items.forEach { Text("•  $it", Modifier.padding(top = 4.dp, start = 4.dp), color = cs.onSurfaceVariant, fontSize = 14.sp) }
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(t("Репозиторий", "Repository"), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Text(Updates.REPO_URL, color = cs.primary, modifier = Modifier.clickable { open(Updates.REPO_URL) })
                    Text(t("Приложение для личного пользования. Код бота в него не встроен: он загружается из архива или папки.",
                        "A personal app. The bot code is not built in: it is loaded from an archive or a folder."), color = cs.onSurfaceVariant, fontSize = 13.sp)
                }
            }
        }
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, cs.background)))
                .padding(horizontal = 24.dp).padding(top = 28.dp, bottom = 14.dp).navigationBarsPadding(),
        ) {
            when {
                vm.updBusy -> UpdateButton(t("Проверка…", "Checking…"), null, false) {}
                newer -> when (vm.dlState) {
                    1 -> UpdateButton(t("Загрузка $pct %", "Downloading $pct %"), frac, true) { vm.updateButton() }
                    2 -> UpdateButton(t("Продолжить · $pct %", "Resume · $pct %"), frac, true) { vm.updateButton() }
                    3 -> UpdateButton(t("Установить", "Install"), null, true) { vm.updateButton() }
                    else -> UpdateButton(t("Загрузить обновление", "Download update"), null, true) { vm.updateButton() }
                }
                else -> UpdateButton(t("Проверить обновления", "Check for updates"), null, true) { vm.checkUpdates() }
            }
        }
    }
}
