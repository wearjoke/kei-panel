package app.milleniumcore

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.util.Date
import kotlin.math.max

private val Good = Color(0xFF50DC78)
private val Warn = Color(0xFFF0D246)
private val Slow = Color(0xFFF5963C)
private val Bad = Color(0xFFF05050)

// ============================================================ Тема и общие элементы

private val FallbackScheme = darkColorScheme(
    primary = Color(0xFF9CCBFF), onPrimary = Color(0xFF00315A),
    primaryContainer = Color(0xFF1F4A75), onPrimaryContainer = Color(0xFFD2E4FF),
    secondary = Color(0xFFF7A3C5), tertiary = Color(0xFFC3A6FF),
    background = Color(0xFF0C1522), surface = Color(0xFF0C1522),
    surfaceContainer = Color(0xFF16233A), surfaceContainerHigh = Color(0xFF1C2B45),
    surfaceVariant = Color(0xFF223049), onSurface = Color(0xFFE3ECF8),
    onSurfaceVariant = Color(0xFFA9B8CF), outline = Color(0xFF5E7090),
)

/** Material You: на Android 12+ цвета берутся из обоев, на старых версиях — своя тёмная палитра. */
@Composable
fun CoreTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val scheme = if (Build.VERSION.SDK_INT >= 31) dynamicDarkColorScheme(ctx) else FallbackScheme
    MaterialTheme(
        colorScheme = scheme,
        shapes = Shapes(
            small = RoundedCornerShape(14.dp), medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(26.dp), extraLarge = RoundedCornerShape(32.dp),
        ),
        content = content,
    )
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
private fun Blob(color: Color, size: Dp, modifier: Modifier) {
    if (Build.VERSION.SDK_INT >= 31) {
        Box(modifier.size(size).background(color, CircleShape).blur(90.dp, BlurredEdgeTreatment.Unbounded))
    } else {
        Box(modifier.size(size).background(Brush.radialGradient(listOf(color, Color.Transparent)), CircleShape))
    }
}

/** Фон: цвет темы с размытыми цветными пятнами. */
@Composable
private fun Backdrop(content: @Composable BoxScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().background(cs.background)) {
        Blob(cs.primary.copy(alpha = 0.30f), 300.dp, Modifier.align(Alignment.TopStart).offset((-110).dp, (-60).dp))
        Blob(cs.tertiary.copy(alpha = 0.22f), 260.dp, Modifier.align(Alignment.CenterEnd).offset(110.dp, 140.dp))
        Blob(cs.secondary.copy(alpha = 0.16f), 240.dp, Modifier.align(Alignment.BottomStart).offset((-90).dp, 40.dp))
        content()
    }
}

@Composable
private fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.18f)),
    ) { Column(Modifier.padding(18.dp), content = content) }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    GlassCard {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun BButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, tonal: Boolean = false, enabled: Boolean = true,
                    container: Color? = null) {
    val src = remember { MutableInteractionSource() }
    val m = modifier.bounce(src)
    val shape = RoundedCornerShape(22.dp)
    if (tonal) FilledTonalButton(onClick, m, enabled, shape = shape, interactionSource = src) { Text(text) }
    else Button(onClick, m, enabled, shape = shape, interactionSource = src,
        colors = if (container != null) ButtonDefaults.buttonColors(containerColor = container) else ButtonDefaults.buttonColors()) { Text(text) }
}

@Composable
private fun SmallButton(text: String, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    TextButton(onClick, Modifier.bounce(src), interactionSource = src) { Text(text) }
}

@Composable
private fun Screen(title: String, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    LazyColumn(contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 120.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column(Modifier.padding(start = 6.dp, top = 8.dp)) {
                Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                if (subtitle != null) Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item { Column(verticalArrangement = Arrangement.spacedBy(14.dp), content = content) }
    }
}

// ============================================================ Каркас и нижняя панель

private val NAV = listOf("Главная" to Icons.Filled.Home, "Панель" to Icons.Filled.Tune,
    "Терминал" to Icons.Filled.Terminal, "Настройки" to Icons.Filled.Settings)

@Composable
fun AppScreen(vm: MainVM) {
    val pickArchive = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::stageArchive) }
    val pickTree = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { it?.let { u -> vm.stageTree(u, true) } }
    val arch = { pickArchive.launch(arrayOf("*/*")) }
    val tree = { pickTree.launch(null) }
    val cs = MaterialTheme.colorScheme
    val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Backdrop {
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
        AnimatedVisibility(
            visible = !imeOpen, modifier = Modifier.align(Alignment.BottomCenter),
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

    vm.busy?.let {
        AlertDialog(onDismissRequest = {}, confirmButton = {}, title = { Text("Подождите") },
            text = { Row(verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(28.dp)); Spacer(Modifier.width(16.dp)); Text(it) } })
    }
    vm.message?.let {
        AlertDialog(onDismissRequest = { vm.message = null }, confirmButton = { TextButton({ vm.message = null }) { Text("OK") } }, text = { Text(it) })
    }
    vm.pending?.let { p ->
        var replace by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = vm::cancelInstall,
            title = { Text(if (vm.installed) "Обновить бота?" else "Загрузить бота?") },
            text = {
                Column {
                    Text("Найдено файлов: ${p.files}." + if (p.hasEnv) "\nКлючи из .env будут перенесены в зашифрованное хранилище, сам файл сохранён не будет." else "")
                    if (vm.installed) {
                        Text("\nПеред обновлением автоматически создаётся снимок текущих файлов — к нему можно откатиться.", color = cs.onSurfaceVariant)
                        if (p.hasData) Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(replace, { replace = it })
                            Text("Заменить данные (база, persona.txt) данными из источника")
                        }
                    }
                }
            },
            confirmButton = { Button({ vm.confirmInstall(replace) }) { Text(if (vm.installed) "Обновить" else "Загрузить") } },
            dismissButton = { TextButton(vm::cancelInstall) { Text("Отмена") } },
        )
    }
}

/** Плавающая панель в стиле Telegram: скруглённая «таблетка» с подсветкой выбранной вкладки. */
@Composable
private fun FloatingNav(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier.padding(horizontal = 18.dp).padding(bottom = 12.dp).navigationBarsPadding(),
        shape = RoundedCornerShape(34.dp),
        color = cs.surfaceContainerHigh.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.25f)),
        shadowElevation = 12.dp,
    ) {
        Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            NAV.forEachIndexed { i, (label, icon) ->
                val sel = i == selected
                val bg by animateColorAsState(if (sel) cs.primaryContainer else Color.Transparent, label = "navbg")
                val fg by animateColorAsState(if (sel) cs.onPrimaryContainer else cs.onSurfaceVariant, label = "navfg")
                val src = remember { MutableInteractionSource() }
                Column(
                    Modifier.weight(1f).bounce(src, 0.88f).clip(RoundedCornerShape(28.dp)).background(bg)
                        .clickable(interactionSource = src, indication = null) { onSelect(i) }
                        .padding(vertical = 9.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(icon, label, tint = fg, modifier = Modifier.size(24.dp))
                    Text(label, color = fg, fontSize = 11.sp, maxLines = 1, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
    }
}

// ============================================================ Главная

private fun levelColor(level: String) = when (level) { "good" -> Good; "warn" -> Warn; "slow" -> Slow; else -> Bad }
private fun aiLevel(ok: Boolean, ms: Double) = if (!ok) "bad" else if (ms < 800) "good" else if (ms < 2000) "warn" else "slow"
private fun pingLevel(ms: Double?) = if (ms == null) "bad" else if (ms < 250) "good" else if (ms < 600) "warn" else "bad"

@Composable
private fun InfoRow(color: Color, title: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("●", color = color, fontSize = 13.sp); Spacer(Modifier.width(10.dp))
        Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.weight(1f)); Text(value, fontWeight = FontWeight.Medium)
    }
}

private fun uptime(ms: Long): String {
    val m = ms / 60_000
    return when { m < 1 -> "меньше минуты"; m < 60 -> "$m мин"; m < 1440 -> "${m / 60} ч ${m % 60} мин"; else -> "${m / 1440} д ${(m % 1440) / 60} ч" }
}

private fun battery(c: Context): Int =
    (c.getSystemService(Context.BATTERY_SERVICE) as BatteryManager).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)

private fun memory(c: Context): String {
    val mi = ActivityManager.MemoryInfo()
    (c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
    return "${mi.availMem shr 20} из ${mi.totalMem shr 20} МБ"
}

@Composable
private fun PowerButton(running: Boolean, starting: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ring by animateColorAsState(if (running) Good else if (starting) Warn else cs.outline, label = "ring")
    val rot by rememberInfiniteTransition(label = "rot").animateFloat(0f, 360f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "rot")
    val src = remember { MutableInteractionSource() }
    val inner = cs.surfaceContainerHigh
    Box(
        Modifier.size(240.dp).bounce(src, 0.94f).clip(CircleShape)
            .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            val spin = if (starting) rot else 0f
            for (i in 0 until 60) {
                val long = i % 5 == 0
                rotate(degrees = i * 6f + spin, pivot = center) {
                    drawLine(ring.copy(alpha = if (long) 1f else 0.55f), Offset(center.x, 3.dp.toPx()),
                        Offset(center.x, (if (long) 22 else 14).dp.toPx()), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                }
            }
            drawCircle(inner, radius = r - 36.dp.toPx())
            drawCircle(ring, radius = r - 36.dp.toPx(), style = Stroke(5.dp.toPx()))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.PowerSettingsNew, null, Modifier.size(54.dp), tint = if (running) Good else cs.onSurface)
            Spacer(Modifier.height(6.dp))
            Text(if (running || starting) "Остановить" else "Запустить", fontWeight = FontWeight.SemiBold)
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
        run.running -> "Работает"
        run.active && run.state == "stopping" -> "Останавливается…"
        run.active -> "Запуск…"
        run.state == "error" -> "Ошибка"
        else -> "Остановлен"
    }
    val color = when { run.running -> Good; run.active -> Warn; run.state == "error" -> Bad; else -> Slow }

    LazyColumn(contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 120.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 6.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(APP_NAME, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Surface(shape = RoundedCornerShape(50), color = cs.surfaceContainer.copy(alpha = 0.8f)) {
                    Text("v$APP_VERSION", Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontSize = 12.sp, color = cs.onSurfaceVariant)
                }
            }
        }
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(8.dp))
                PowerButton(run.running, starting, enabled = vm.installed) { if (run.active) vm.stopBot() else vm.startBot() }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("●", color = color); Spacer(Modifier.width(8.dp))
                    Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                }
                val sub = when {
                    run.running -> "Аптайм ${uptime(System.currentTimeMillis() - run.since)}"
                    run.message.isNotBlank() -> run.message
                    !vm.installed -> "Бот не загружен"
                    else -> "Нажмите кнопку, чтобы запустить"
                }
                Text(sub, color = cs.onSurfaceVariant)
            }
        }
        if (!vm.installed) item {
            GlassCard {
                Text("Приложение пустое", style = MaterialTheme.typography.titleMedium)
                Text("Загрузите файлы бота: архив .tar.gz или .zip либо папку (в списке источников есть и Termux).", color = cs.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BButton("Загрузить архив", onArchive)
                    BButton("Выбрать папку", onTree, tonal = true)
                }
            }
        }
        if (run.running) item {
            SectionCard("Пинг Telegram") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(st?.let { s -> s.ping?.let { "${it.toInt()} мс" } ?: "недоступен" } ?: "измеряю…",
                        style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.weight(1f))
                    Sparkline(vm.pingHistory.toList(), levelColor(pingLevel(st?.ping)), Modifier.width(150.dp).height(44.dp))
                }
            }
        }
        if (run.running) item {
            SectionCard("Сводка") {
                InfoRow(Good, "Очередь", "нет")
                val bat = battery(ctx)
                InfoRow(if (bat in 0..14) Bad else Good, "Батарея", if (bat >= 0) "$bat %" else "н/д")
                InfoRow(Good, "Свободная память", memory(ctx))
                if (run.restarts > 0) InfoRow(Warn, "Перезапусков", run.restarts.toString())
            }
        }
        if (run.running && st != null && st.ai.isNotEmpty()) item {
            SectionCard("Нейросети") {
                st.ai.forEach { InfoRow(levelColor(aiLevel(it.ok, it.ms)), it.name, if (it.ok) "${it.ms.toInt()} мс" else "недоступна") }
            }
        }
    }
}

// ============================================================ Панель (быстрые команды) и «Ключи и файлы»

@Composable
private fun QuickTile(icon: ImageVector, label: String, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val src = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick, modifier = modifier.height(98.dp).bounce(src, 0.9f), enabled = enabled, shape = RoundedCornerShape(26.dp),
        color = if (enabled) cs.primaryContainer.copy(alpha = 0.55f) else cs.surfaceContainer.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.18f)), interactionSource = src,
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, null, tint = if (enabled) cs.onPrimaryContainer else cs.onSurfaceVariant.copy(alpha = 0.5f))
            Text(label, fontWeight = FontWeight.Medium, color = if (enabled) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.5f))
        }
    }
}

@Composable
fun PanelScreen(vm: MainVM, onArchive: () -> Unit, onTree: () -> Unit) {
    BackHandler(enabled = vm.sub) { vm.sub = false }
    if (vm.sub) { KeysFilesScreen(vm, onArchive, onTree); return }

    val run = vm.run
    val cs = MaterialTheme.colorScheme
    Screen("Панель", "Быстрые команды") {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickTile(Icons.Filled.PlayArrow, "Запустить", Modifier.weight(1f), vm.installed && !run.active) { vm.startBot() }
            QuickTile(Icons.Filled.Stop, "Остановить", Modifier.weight(1f), run.active) { vm.stopBot() }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickTile(Icons.Filled.RestartAlt, "Перезапустить", Modifier.weight(1f), vm.installed) { vm.restartBot() }
            QuickTile(Icons.Filled.Backup, "Копия данных", Modifier.weight(1f), vm.installed) { vm.backupData() }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickTile(Icons.Filled.DeleteSweep, "Очистить лог", Modifier.weight(1f)) { vm.clearLog() }
            if (vm.hasSavedTree) QuickTile(Icons.Filled.FolderOpen, "Обновить из папки", Modifier.weight(1f)) { vm.stageSavedTree() }
            else QuickTile(Icons.Filled.FolderOpen, if (vm.installed) "Обновить из архива" else "Загрузить архив", Modifier.weight(1f)) { onArchive() }
        }
        val src = remember { MutableInteractionSource() }
        Surface(
            onClick = { vm.sub = true }, modifier = Modifier.fillMaxWidth().bounce(src, 0.96f), shape = RoundedCornerShape(28.dp),
            color = cs.surfaceContainer.copy(alpha = 0.72f), border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.18f)), interactionSource = src,
        ) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.VpnKey, null, tint = cs.secondary)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Ключи и файлы", style = MaterialTheme.typography.titleMedium)
                    Text("Файлы бота, откат, ключи, персонаж, копии данных", color = cs.onSurfaceVariant, fontSize = 13.sp)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = cs.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun KeysFilesScreen(vm: MainVM, onArchive: () -> Unit, onTree: () -> Unit) {
    val dateFmt = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    var personaDialog by remember { mutableStateOf(false) }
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
                IconButton({ vm.sub = false }, Modifier.bounce(src), interactionSource = src) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
                Text("Ключи и файлы", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            }
        }
        item {
            SectionCard("Файлы бота") {
                Text(if (vm.installed) "Загружены. Обновление делается тем же способом; перед ним создаётся снимок для отката."
                else "Бот ещё не загружен.", color = cs.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BButton(if (vm.installed) "Обновить из архива" else "Загрузить архив", onArchive)
                    BButton("Папка…", onTree, tonal = true)
                }
                if (vm.hasSavedTree) BButton("Обновить из сохранённой папки", vm::stageSavedTree, Modifier.padding(top = 8.dp), tonal = true)
            }
        }
        if (vm.installed) {
            item {
                SectionCard("История файлов (откат)") {
                    if (vm.codeBackups.isEmpty()) Text("Снимков пока нет — они появятся при обновлении.", color = cs.onSurfaceVariant)
                    vm.codeBackups.forEach { b ->
                        BackupRow(b, dateFmt.format(Date(b.time)), "Откатить",
                            onMain = { confirm = "Откатить файлы бота к «${b.label}»? Данные не изменятся." to { vm.rollback(b) } },
                            onExport = { exportItem = b; exporter.launch("millenium_files_${b.file.name}") },
                            onDelete = { vm.deleteBackup(b) })
                    }
                }
            }
            item { SectionCard("Ключи и настройки") { FieldsEditor(vm) } }
            if (vm.scan.usesPersona) item {
                SectionCard("Персонаж") {
                    Text("Файл persona.txt. Бот подхватывает правки без перезапуска.", color = cs.onSurfaceVariant)
                    BButton("Редактировать", { personaDialog = true }, Modifier.padding(top = 8.dp))
                }
            }
            item {
                SectionCard("Копии данных (база и persona.txt)") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BButton("Создать копию", vm::backupData)
                        BButton("Импорт", { importer.launch(arrayOf("*/*")) }, tonal = true)
                    }
                    Spacer(Modifier.height(8.dp))
                    if (vm.dataBackups.isEmpty()) Text("Копий пока нет.", color = cs.onSurfaceVariant)
                    vm.dataBackups.forEach { b ->
                        BackupRow(b, dateFmt.format(Date(b.time)), "Восстановить",
                            onMain = { confirm = "Заменить текущие данные копией «${b.label}»? Текущие сохранятся отдельной копией." to { vm.restoreData(b) } },
                            onExport = { exportItem = b; exporter.launch("millenium_data_${b.file.name}") },
                            onDelete = { vm.deleteBackup(b) })
                    }
                }
            }
        }
    }

    if (personaDialog) PersonaDialog(vm) { personaDialog = false }
    confirm?.let { (text, action) ->
        AlertDialog(onDismissRequest = { confirm = null }, text = { Text(text) },
            confirmButton = { Button({ confirm = null; action() }) { Text("Да") } },
            dismissButton = { TextButton({ confirm = null }) { Text("Отмена") } })
    }
}

@Composable
private fun BackupRow(b: BackupItem, date: String, mainLabel: String, onMain: () -> Unit, onExport: () -> Unit, onDelete: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(b.label.replaceFirstChar { it.uppercase() })
        Text("$date · ${b.size / 1024} КБ", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            SmallButton(mainLabel, onMain); SmallButton("Экспорт", onExport); SmallButton("Удалить", onDelete)
        }
    }
}

@Composable
private fun FieldsEditor(vm: MainVM) {
    val fields = vm.scan.fields
    if (fields.isEmpty()) { Text("Бот не читает переменные окружения."); return }
    val edits = remember(vm.scan, vm.installed) { mutableStateMapOf<String, String>().apply { fields.forEach { put(it.name, vm.fieldValue(it)) } } }
    Text("Показаны только параметры, которые реально читает код бота. Секреты хранятся зашифрованно и не показываются.",
        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    fields.forEach { f ->
        val saved = f.name in vm.configured
        OutlinedTextField(
            value = edits[f.name].orEmpty(), onValueChange = { edits[f.name] = it },
            label = { Text(f.label + if (f.required) " *" else "") },
            placeholder = { Text(if (f.secret) (if (saved) "сохранён — введите новый, чтобы заменить" else "не задан") else "по умолчанию из кода") },
            singleLine = true, shape = RoundedCornerShape(18.dp),
            visualTransformation = if (f.secret) PasswordVisualTransformation() else VisualTransformation.None,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
    }
    BButton("Сохранить", { vm.saveFields(edits.toMap()) }, Modifier.padding(top = 12.dp))
}

@Composable
private fun PersonaDialog(vm: MainVM, onClose: () -> Unit) {
    var text by remember { mutableStateOf(vm.readPersona()) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("persona.txt") },
        text = { OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 420.dp)) },
        confirmButton = { Button({ vm.savePersona(text); onClose() }) { Text("Сохранить") } },
        dismissButton = { TextButton(onClose) { Text("Отмена") } },
    )
}

// ============================================================ Терминал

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
    val state = rememberLazyListState()
    LaunchedEffect(lines.size, follow) { if (follow && lines.isNotEmpty()) state.scrollToItem(lines.lastIndex) }
    val send = { vm.runCommand(input); input = ""; follow = true }

    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 14.dp).padding(bottom = if (imeOpen) 8.dp else 108.dp)) {
        Text("Терминал", Modifier.padding(start = 6.dp, top = 12.dp, bottom = 6.dp),
            style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("Все", "Предупр.", "Ошибки").forEachIndexed { i, t -> FilterChip(filter == i, { filter = i }, { Text(t, fontSize = 12.sp) }) }
            Spacer(Modifier.weight(1f))
            FilterChip(follow, { follow = !follow }, { Text("Авто↓", fontSize = 12.sp) })
        }
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text("Поиск по логу") },
            singleLine = true, shape = RoundedCornerShape(24.dp))
        Row {
            SmallButton("Копировать") { clip.setText(AnnotatedString(lines.joinToString("\n"))) }
            SmallButton("Очистить") { vm.clearLog() }
        }
        Surface(Modifier.weight(1f).fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = cs.surfaceContainer.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.18f))) {
            if (lines.isEmpty()) Text("Пока пусто. Вывод бота появится здесь после запуска. Введите help, чтобы увидеть команды.",
                Modifier.padding(16.dp), color = cs.onSurfaceVariant)
            LazyColumn(state = state, contentPadding = PaddingValues(12.dp)) {
                items(lines.size) { i ->
                    val l = lines[i]
                    val col = when {
                        " ERROR " in l || " CRITICAL " in l || l.startsWith("Traceback") -> Bad
                        " WARNING " in l -> Warn
                        l.startsWith("$ ") -> cs.primary
                        l.startsWith("—") -> cs.secondary
                        else -> cs.onSurface
                    }
                    Text(l, color = col, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                input, { input = it }, Modifier.weight(1f), placeholder = { Text("Команда (help)") }, singleLine = true,
                shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send() }),
            )
            Spacer(Modifier.width(8.dp))
            val src = remember { MutableInteractionSource() }
            FilledIconButton({ send() }, Modifier.size(52.dp).bounce(src, 0.85f), interactionSource = src) {
                Icon(Icons.AutoMirrored.Filled.Send, "Отправить")
            }
        }
    }
}

// ============================================================ Настройки

@Composable
private fun SwitchRow(text: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f)); Switch(value, onChange)
    }
}

@Composable
fun SettingsScreen(vm: MainVM) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    Screen("Настройки") {
        SectionCard("Режим работы") {
            Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(true, {}); Text("На этом телефоне") }
            Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(false, {}, enabled = false); Text("На сервере (скоро)", color = cs.onSurfaceVariant) }
        }
        SectionCard("Фоновая работа") {
            SwitchRow("Автозапуск после перезагрузки", vm.flag("autostart", false)) { vm.setFlag("autostart", it) }
            SwitchRow("Автоперезапуск при падении", vm.flag("autorestart", true)) { vm.setFlag("autorestart", it) }
            SwitchRow("Не давать процессору засыпать (WakeLock)", vm.flag("wakelock", true)) { vm.setFlag("wakelock", it) }
            Text("Изменения вступают в силу при следующем запуске бота.", color = cs.onSurfaceVariant, fontSize = 12.sp)
        }
        SectionCard("Чтобы Android не убивал бота") {
            Text("1. Нажмите «Батарея» и разрешите работу без ограничений.\n" +
                "2. На Xiaomi / HyperOS: Настройки → Приложения → $APP_NAME → Автозапуск (включить) и Экономия энергии → «Нет ограничений».\n" +
                "3. В списке недавних приложений закрепите $APP_NAME (замок).\n" +
                "Отключайте «Оптимизацию батареи» и для режима экономии заряда.", fontSize = 14.sp)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BButton("Батарея", {
                    runCatching {
                        ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")))
                    }
                })
                BButton("О приложении", {
                    ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
                }, tonal = true)
            }
        }
        SectionCard("О приложении") {
            Text("$APP_NAME v$APP_VERSION · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\nКод бота в приложение не встроен: он загружается из архива или папки.")
        }
    }
}
