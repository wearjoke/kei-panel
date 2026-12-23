package app.milleniumcore

import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import kotlin.math.abs

private val HUES = listOf(215f, 185f, 150f, 50f, 28f, 0f, 330f, 265f)

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    Text(title.uppercase(), color = cs.primary, fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
        modifier = Modifier.padding(start = 10.dp, top = 6.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
private fun RadioRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected, onClick)
        Text(text)
    }
}

@Composable
private fun HubRow(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(cs.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = cs.onPrimaryContainer)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(sub, color = cs.onSurfaceVariant, fontSize = 13.sp)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = cs.onSurfaceVariant)
    }
}

/** Витрина: живой образец — среднее между главным экраном и панелью (кнопка запуска + плитки быстрых команд). */
@Composable
private fun Vitrine() {
    val cs = MaterialTheme.colorScheme
    val d = LocalDesign.current
    Column(verticalArrangement = Arrangement.spacedBy(d.gap.dp)) {
        Surface(Modifier.fillMaxWidth().cardGlass(), shape = cardShape(), color = cardColor(), contentColor = cs.onSurface, border = cardBorder()) {
GlassBox() {
            Row(Modifier.padding(d.pad.dp), verticalAlignment = Alignment.CenterVertically) {
                val sz = (d.powerSize / 210f * 60f).dp
                Box(Modifier.size(sz).border(3.dp, cs.outline, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.PowerSettingsNew, null, Modifier.size(sz * 0.45f), tint = cs.onBackground)
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("●", color = Color(0xFFF0D246)); Spacer(Modifier.width(6.dp))
                        Text(t("Остановлен", "Stopped"), style = MaterialTheme.typography.titleMedium)
                    }
                    Text(t("Нажмите кнопку, чтобы запустить", "Tap the button to start"), color = cs.onSurfaceVariant, fontSize = 12.sp)
                }
            }
         }
}
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickTile(Icons.Filled.RestartAlt, t("Перезапустить", "Restart"), Modifier.weight(1f)) {}
            QuickTile(Icons.Filled.MonitorHeart, t("Статус", "Status"), Modifier.weight(1f)) {}
        }
    }
}

@Composable
fun CustomizeScreen(vm: MainVM) {
    val ctx = LocalContext.current
    val sec = vm.cust
    val title = when (sec) {
        1 -> t("Цвет", "Color"); 2 -> t("Шрифты", "Fonts"); 3 -> t("Форма и плотность", "Shape & density")
        4 -> t("Главный экран", "Home screen"); 5 -> t("Движение", "Motion"); 6 -> t("Фон и система", "Background & system")
        7 -> t("Язык и значок", "Language & icon"); 9 -> t("Жидкое стекло", "Liquid glass"); else -> t("Кастомизация", "Customization")
    }
    if (sec == 8) { IconPicker(vm, ctx); return }
    val scroll = rememberScrollState()
    LaunchedEffect(sec) { scroll.scrollTo(0) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton({ if (sec != 0) vm.cust = 0 else vm.sub3 = 0 }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t("Назад", "Back")) }
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
        }
        if (sec != 0 && Look.design.showVitrine) Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Vitrine() }
        Column(
            Modifier.weight(1f).verticalScroll(scroll).padding(16.dp, 8.dp, 16.dp, 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (sec) {
                1 -> ColorSec(ctx)
                2 -> FontSec(ctx)
                3 -> ShapeSec(ctx)
                4 -> HomeSec(ctx)
                5 -> MotionSec(ctx)
                6 -> BgSec(ctx)
                7 -> LangSec(vm, ctx)
                9 -> GlassSec(ctx)
                else -> Hub(vm, ctx)
            }
        }
    }
}

private fun chg(n: Design) { Look.design = n }
private fun both(c: Context, n: Design) { Look.design = n; n.save(c) }

@Composable
private fun Hub(vm: MainVM, ctx: Context) {
    val cs = MaterialTheme.colorScheme
    Group(t("Разделы", "Sections")) {
        Surface(Modifier.cardGlass(), shape = cardShape(), color = cardColor(), border = cardBorder()) {
GlassBox() {
            Column {
                HubRow(Icons.Filled.Palette, t("Цвет", "Color"), t("Тема, цвета из обоев, акцент, приглушённость", "Theme, wallpaper colors, accent, muting")) { vm.cust = 1 }
                HorizontalDivider(Modifier.padding(start = 72.dp), color = cs.outline.copy(alpha = 0.25f))
                HubRow(Icons.Filled.TextFields, t("Шрифты", "Fonts"), t("Гарнитура, размер, жирность", "Family, size, weight")) { vm.cust = 2 }
                HorizontalDivider(Modifier.padding(start = 72.dp), color = cs.outline.copy(alpha = 0.25f))
                HubRow(Icons.Filled.Layers, t("Форма и плотность", "Shape & density"), t("Скругление, отступы, контуры", "Corners, spacing, outlines")) { vm.cust = 3 }
                HorizontalDivider(Modifier.padding(start = 72.dp), color = cs.outline.copy(alpha = 0.25f))
                HubRow(Icons.Filled.WaterDrop, t("Жидкое стекло", "Liquid glass"), t("Прозрачность, блики, кромка", "Transparency, shine, edge")) { vm.cust = 9 }
                HorizontalDivider(Modifier.padding(start = 72.dp), color = cs.outline.copy(alpha = 0.25f))
                HubRow(Icons.Filled.Home, t("Главный экран", "Home screen"), t("Кнопка запуска, блоки", "Power button, blocks")) { vm.cust = 4 }
                HorizontalDivider(Modifier.padding(start = 72.dp), color = cs.outline.copy(alpha = 0.25f))
                HubRow(Icons.Filled.Timeline, t("Движение", "Motion"), t("Пружинка, вибро-отклик", "Springy press, haptics")) { vm.cust = 5 }
                HorizontalDivider(Modifier.padding(start = 72.dp), color = cs.outline.copy(alpha = 0.25f))
                HubRow(Icons.Filled.Image, t("Фон и система", "Background & system"), t("Фон, системные панели", "Background, system bars")) { vm.cust = 6 }
                HorizontalDivider(Modifier.padding(start = 72.dp), color = cs.outline.copy(alpha = 0.25f))
                HubRow(Icons.Filled.Language, t("Язык и значок", "Language & icon"), t("Язык интерфейса, значок приложения", "Interface language, app icon")) { vm.cust = 7 }
            }
         }
}
    }
    Group(t("Витрина", "Showcase")) {
        GlassCard {
            SwitchRow(t("Показывать витрину", "Show showcase"), Look.design.showVitrine) { both(ctx, Look.design.copy(showVitrine = it)) }
            Text(t("Живой образец над каждым разделом: изменения видны сразу.", "A live sample above each section: changes show instantly."),
                color = cs.onSurfaceVariant, fontSize = 12.sp)
        }
        BButton(t("Сбросить оформление", "Reset appearance"), {
            both(ctx, Design())
            Look.theme = 0; Look.dynamic = true; Look.hue = 215f; Look.amoled = false
            Prefs.set(ctx, "theme", "0"); Prefs.set(ctx, "dynamic", "1"); Prefs.set(ctx, "hue", "215"); Prefs.set(ctx, "amoled", "0")
        }, Modifier.fillMaxWidth(), tonal = true)
    }
}

@Composable
private fun ColorSec(ctx: Context) {
    val cs = MaterialTheme.colorScheme
    val d = Look.design
    val canDynamic = Build.VERSION.SDK_INT >= 31
    Group(t("Тема", "Theme")) {
        GlassCard {
            ChipRow(listOf(t("Как в системе", "System"), t("Светлая", "Light"), t("Тёмная", "Dark")), Look.theme) {
                Look.theme = it; Prefs.set(ctx, "theme", it.toString())
            }
        }
    }
    Group(t("Источник цвета", "Color source")) {
        GlassCard {
            if (canDynamic) SwitchRow(t("Цвета из обоев (Material You)", "Wallpaper colors (Material You)"), Look.dynamic) {
                Look.dynamic = it; Prefs.set(ctx, "dynamic", if (it) "1" else "0")
            }
            val custom = !(canDynamic && Look.dynamic)
            Text(t("Свой акцент", "Accent") + if (!custom) t(" (работает при выключенных цветах из обоев)", " (used when wallpaper colors are off)") else "",
                color = cs.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                HUES.forEach { h ->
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
        }
    }
    Group(t("Тонкая настройка", "Fine tuning")) {
        GlassCard {
            LabeledSlider(t("Приглушённость акцента", "Accent muting"), d.muted * 100f, 0f..100f, " %", onDone = { Look.design.save(ctx) }) { chg(Look.design.copy(muted = it / 100f)) }
            LabeledSlider(t("Нейтральность фона и карточек", "Neutral surfaces"), d.bgMix * 100f, 0f..100f, " %", onDone = { Look.design.save(ctx) }) { chg(Look.design.copy(bgMix = it / 100f)) }
        }
    }
}

@Composable
private fun FontSec(ctx: Context) {
    val d = Look.design
    Group(t("Гарнитура", "Family")) {
        GlassCard {
            ChipRow(listOf(t("Системный", "System"), t("С засечками", "Serif"), t("Моноширинный", "Mono")), d.fontFamily) { both(ctx, Look.design.copy(fontFamily = it)) }
        }
    }
    Group(t("Жирность", "Weight")) {
        GlassCard {
            ChipRow(listOf(t("Обычная", "Normal"), t("Средняя", "Medium"), t("Полужирная", "Semibold")), d.fontWeight) { both(ctx, Look.design.copy(fontWeight = it)) }
        }
    }
    Group(t("Размер", "Size")) {
        GlassCard {
            LabeledSlider(t("Масштаб текста", "Text scale"), d.fontScale * 100f, 80f..130f, " %", onDone = { Look.design.save(ctx) }) { chg(Look.design.copy(fontScale = it / 100f)) }
            Text(t("Пример: быстрая бурая лиса прыгает через ленивую собаку.", "Sample: the quick brown fox jumps over the lazy dog."),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ShapeSec(ctx: Context) {
    val d = Look.design
    val done = { Look.design.save(ctx) }
    Group(t("Карточки", "Cards")) {
        GlassCard {
            LabeledSlider(t("Скругление", "Corner radius"), d.radius, 8f..40f, " dp", onDone = done) { chg(Look.design.copy(radius = it)) }
            LabeledSlider(t("Непрозрачность", "Opacity"), d.cardAlpha * 100f, 50f..100f, " %", onDone = done) { chg(Look.design.copy(cardAlpha = it / 100f)) }
        }
    }
    Group(t("Контуры", "Outlines")) {
        GlassCard {
            SwitchRow(t("Обводка карточек", "Card outline"), d.outline) { both(ctx, Look.design.copy(outline = it)) }
            LabeledSlider(t("Толщина", "Width"), d.outlineW, 0.5f..3f, " dp", "%.1f", onDone = done) { chg(Look.design.copy(outlineW = it)) }
            LabeledSlider(t("Яркость", "Strength"), d.outlineA * 100f, 0f..100f, " %", onDone = done) { chg(Look.design.copy(outlineA = it / 100f)) }
        }
    }
    Group(t("Кнопки и плитки", "Buttons & tiles")) {
        GlassCard {
            SwitchRow(t("Кнопки-«таблетки»", "Pill buttons"), d.pill) { both(ctx, Look.design.copy(pill = it)) }
            SwitchRow(t("Обводка кнопок", "Button outline"), d.btnOutline) { both(ctx, Look.design.copy(btnOutline = it)) }
            LabeledSlider(t("Высота плиток быстрых команд", "Quick tile height"), d.tileH, 56f..96f, " dp", onDone = done) { chg(Look.design.copy(tileH = it)) }
        }
    }
    Group(t("Плотность", "Density")) {
        GlassCard {
            ChipRow(listOf(t("Плотная", "Compact"), t("Обычная", "Normal"), t("Свободная", "Roomy")), d.dens) { both(ctx, Look.design.copy(dens = it)) }
        }
    }
}

@Composable
private fun HomeSec(ctx: Context) {
    val d = Look.design
    Group(t("Главный экран", "Home screen")) {
        GlassCard {
            LabeledSlider(t("Размер кнопки запуска", "Power button size"), d.powerSize, 150f..260f, " dp", onDone = { Look.design.save(ctx) }) { chg(Look.design.copy(powerSize = it)) }
            SwitchRow(t("Карточка «Пинг Telegram»", "Telegram ping card"), d.showPing) { both(ctx, Look.design.copy(showPing = it)) }
            SwitchRow(t("Карточка «Сводка»", "Summary card"), d.showSummary) { both(ctx, Look.design.copy(showSummary = it)) }
            SwitchRow(t("Версия бота в шапке", "Bot version in header"), d.showBotPill) { both(ctx, Look.design.copy(showBotPill = it)) }
        }
    }
}

@Composable
private fun MotionSec(ctx: Context) {
    val d = Look.design
    Group(t("Нажатия", "Presses")) {
        GlassCard {
            SwitchRow(t("Пружинка при нажатии", "Springy press"), d.springy) { both(ctx, Look.design.copy(springy = it)) }
            if (d.springy) LabeledSlider(t("Сила", "Strength"), d.springPower * 100f, 30f..160f, " %", onDone = { Look.design.save(ctx) }) { chg(Look.design.copy(springPower = it / 100f)) }
            SwitchRow(t("Вибро-отклик", "Haptic feedback"), d.haptic) { both(ctx, Look.design.copy(haptic = it)) }
        }
    }
}

@Composable
private fun HuePicker(hue: Float, onPick: (Float) -> Unit, onDone: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        HUES.forEach { h ->
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(Color.hsl(h, 0.8f, 0.58f))
                    .then(if (abs(hue - h) < 1f) Modifier.border(3.dp, cs.onBackground, CircleShape) else Modifier)
                    .clickable { onPick(h); onDone() },
            )
        }
    }
    Slider(value = hue, onValueChange = onPick, onValueChangeFinished = onDone, valueRange = 0f..360f)
}

@Composable
private fun BgSec(ctx: Context) {
    val d = Look.design
    val done = { Look.design.save(ctx) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u ->
        if (u != null) {
            runCatching {
                ctx.contentResolver.openInputStream(u)?.use { i -> File(ctx.filesDir, "bg.jpg").outputStream().use { o -> i.copyTo(o) } }
            }
            Look.bgVersion++
            both(ctx, Look.design.copy(bgMode = 3))
        }
    }
    val modes = listOf(t("Ровный", "Flat"), t("Градиент", "Gradient"), t("Свечение", "Glow"), t("Картинка", "Image"))
    Group(t("Фон приложения", "App background")) {
        GlassCard {
            modes.forEachIndexed { i, m -> RadioRow(m, d.bgMode == i) { both(ctx, Look.design.copy(bgMode = i)) } }
        }
        if (d.bgMode == 0) GlassCard {
            SwitchRow(t("Чёрный фон в тёмной теме (AMOLED)", "Pure black dark theme (AMOLED)"), Look.amoled) {
                Look.amoled = it; Prefs.set(ctx, "amoled", if (it) "1" else "0")
            }
            Text(t("Ровный фон — как в Material You: цвет берётся из обоев или акцента.", "Flat background works like Material You: the color comes from the wallpaper or accent."),
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        } else Text(t("Чёрный фон (AMOLED) работает только с фоном «Ровный».", "Pure black (AMOLED) works only with the “Flat” background."),
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp))
        if (d.bgMode == 1 || d.bgMode == 2) GlassCard {
            if (d.bgMode == 2) LabeledSlider(t("Сила свечения", "Glow strength"), d.glowA * 100f, 0f..100f, " %", onDone = done) { chg(Look.design.copy(glowA = it / 100f)) }
            SwitchRow(t("Свой второй цвет фона", "Custom second background color"), d.bg2On) { both(ctx, Look.design.copy(bg2On = it)) }
            if (d.bg2On) HuePicker(d.bg2Hue, { chg(Look.design.copy(bg2Hue = it)) }, done)
        }
        if (d.bgMode == 3) GlassCard {
            LabeledSlider(t("Затемнение", "Dimming"), d.bgDim * 100f, 0f..95f, " %", onDone = done) { chg(Look.design.copy(bgDim = it / 100f)) }
            BButton(t("Выбрать картинку", "Pick image"), { picker.launch("image/*") }, Modifier.fillMaxWidth().padding(top = 8.dp), tonal = true)
        }
    }
    Group(t("Системные панели", "System bars")) {
        GlassCard {
            ChipRow(listOf(t("Авто", "Auto"), t("Светлые", "Light"), t("Тёмные", "Dark")), d.sysBars) { both(ctx, Look.design.copy(sysBars = it)) }
            Text(t("Цвет значков статус-бара и панели навигации. «Светлые» — светлые значки на тёмном фоне.", "Icon color of the status and navigation bars. “Light” means light icons on a dark background."),
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
    }
}

@Composable
private fun GlassSec(ctx: Context) {
    val d = Look.design
    val done = { Look.design.save(ctx) }
    val cs = MaterialTheme.colorScheme
    Group(t("Жидкое стекло", "Liquid glass")) {
        GlassCard {
            SwitchRow(t("Включить жидкое стекло", "Enable liquid glass"), d.glass) { both(ctx, Look.design.copy(glass = it)) }
            if (d.glass) {
                Text(t("Размытие и преломление фона", "Background blur and refraction"), color = cs.primary, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                LabeledSlider(t("Размытие", "Blur"), d.glassBlur, 0f..40f, " dp", onDone = done) { chg(Look.design.copy(glassBlur = it)) }
                LabeledSlider(t("Преломление у краёв", "Edge refraction"), d.glassRefract * 100f, 0f..100f, " %", onDone = done) { chg(Look.design.copy(glassRefract = it / 100f)) }
                Text(t("Подложка и контраст", "Veil and contrast"), color = cs.primary, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                LabeledSlider(t("Затемнение/осветление (контраст текста)", "Dim/lighten (text contrast)"), d.glassScrim * 100f, 0f..60f, " %", onDone = done) { chg(Look.design.copy(glassScrim = it / 100f)) }
                LabeledSlider(t("Плотность оттенка", "Tint density"), d.glassAlpha * 100f, 0f..60f, " %", onDone = done) { chg(Look.design.copy(glassAlpha = it / 100f)) }
                LabeledSlider(t("Оттенок акцентом", "Accent tint"), d.glassTint * 100f, 0f..100f, " %", onDone = done) { chg(Look.design.copy(glassTint = it / 100f)) }
                Text(t("Блики и кромка", "Shine and edge"), color = cs.primary, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                LabeledSlider(t("Подсветка кромки", "Edge highlight"), d.glassRim * 100f, 0f..100f, " %", onDone = done) { chg(Look.design.copy(glassRim = it / 100f)) }
                LabeledSlider(t("Блик", "Shine"), d.glassShine * 100f, 0f..100f, " %", onDone = done) { chg(Look.design.copy(glassShine = it / 100f)) }
                SwitchRow(t("Живое нажатие и фокус", "Live press and focus"), d.glassLive) { both(ctx, Look.design.copy(glassLive = it)) }
                SwitchRow(t("Цветные пятна на фоне", "Colored blobs in background"), d.glassBlobs) { both(ctx, Look.design.copy(glassBlobs = it)) }
                SwitchRow(t("Нижняя панель — стекло", "Bottom bar as glass"), d.glassNav) { both(ctx, Look.design.copy(glassNav = it)) }
            }
        }
        Text(t("Размытие работает на Android 12+, преломление — на Android 13+; на старых версиях остаётся подложка, блики и кромка. Стекло преломляет фон приложения, поэтому лучше всего видно на «Свечении», «Градиенте», «Картинке» или с цветными пятнами. Если текст плохо читается, увеличьте затемнение.",
            "Blur needs Android 12+, refraction needs Android 13+; older versions keep the veil, shine and edge. Glass refracts the app background, so it looks best on Glow, Gradient, Image or with colored blobs. If text is hard to read, raise the dimming."),
            color = cs.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp))
    }
}

private class IconDef(val ru: String, val en: String)

private val ICONS = listOf(
    IconDef("Белый", "White"), IconDef("Чёрный", "Black"), IconDef("Без фона, тёмный", "No bg, dark"), IconDef("Без фона, светлый", "No bg, light"),
    IconDef("Закат", "Sunset"), IconDef("Аметист", "Amethyst"), IconDef("Аврора", "Aurora"), IconDef("Google '24", "Google '24"), IconDef("Google '26", "Google '26"), IconDef("osu!", "osu!"),
)

private fun iconName(i: Int) = ICONS[i.coerceIn(0, ICONS.size - 1)].let { t(it.ru, it.en) }

@Composable
private fun IconThumb(i: Int, size: Dp) {
    val cs = MaterialTheme.colorScheme
    val navy = Color(0xFF172535)
    val shape = if (i < 2) CircleShape else RoundedCornerShape(size * 0.3f)
    val fg: Color = when (i) { 0, 2 -> navy; 1, 3, 6 -> Color.White; 4 -> Color(0xFF1B1530); 5 -> Color(0xFFB58CFF); 8 -> Color(0xFF2F7BFF); 9 -> Color(0xFFFF5FA2); else -> cs.primary }
    val mod = Modifier.size(size).clip(shape)
    val bgMod = when (i) {
        0 -> mod.background(Color.White)
        1 -> mod.background(Color.Black)
        2 -> mod.background(Color(0xFFD9DEE8))
        3 -> mod.background(Color(0xFF2A2F3A))
        4 -> mod.background(Brush.linearGradient(listOf(Color(0xFF8FB4FF), Color(0xFFE08DE8), Color(0xFFFFA67A))))
        5 -> mod.background(Brush.linearGradient(listOf(Color(0xFF3A2A55), Color(0xFF171021))))
        6 -> mod.background(Brush.linearGradient(listOf(Color(0xFFFF6FA8), Color(0xFFFF9E8A))))
        8 -> mod.background(Color.White)
        9 -> mod.background(Color(0xFF3A3033)).drawBehind {
            val w = this.size.width; val h = this.size.height
            fun poly(col: Color, vararg p: Float) {
                val path = androidx.compose.ui.graphics.Path()
                path.moveTo(p[0] * w, p[1] * h)
                var k = 2
                while (k < p.size) { path.lineTo(p[k] * w, p[k + 1] * h); k += 2 }
                path.close()
                drawPath(path, col)
            }
            poly(Color(0xFF483D41), 0f, 0f, 0.65f, 0f, 0.28f, 0.56f, 0f, 0.37f)
            poly(Color(0xFF342B2E), 1f, 0f, 1f, 0.65f, 0.46f, 1f, 0.37f, 0.56f)
            poly(Color(0xFF41373A), 0f, 1f, 0f, 0.56f, 0.32f, 0.7f, 0.46f, 1f)
        }
        else -> mod.background(cs.primaryContainer)
    }
    Box(bgMod.border(1.dp, cs.outline.copy(alpha = 0.3f), shape), contentAlignment = Alignment.Center) {
        if (i == 9) Image(painterResource(R.drawable.ic_osu_mark), null, Modifier.width(size * 0.7f))
        else Image(painterResource(R.drawable.logo_mark), null, Modifier.width(size * 0.62f), colorFilter = ColorFilter.tint(fg))
    }
}

@Composable
private fun LangSec(vm: MainVM, ctx: Context) {
    val cs = MaterialTheme.colorScheme
    val codes = listOf("system", "ru", "en")
    Group(t("Язык", "Language")) {
        GlassCard {
            ChipRow(listOf(t("Как в системе", "System"), "Русский", "English"), codes.indexOf(Lang.code).coerceAtLeast(0)) {
                Lang.code = codes[it]; Prefs.set(ctx, "lang", codes[it])
            }
        }
    }
    Group(t("Значок", "Icon")) {
        Surface(Modifier.fillMaxWidth().cardGlass(), shape = cardShape(), color = cardColor(), contentColor = cs.onSurface, border = cardBorder()) {
GlassBox() {
            Row(Modifier.fillMaxWidth().clickable { vm.cust = 8 }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(cs.primaryContainer), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Apps, null, tint = cs.onPrimaryContainer)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(t("Иконка приложения", "App icon"), style = MaterialTheme.typography.titleMedium)
                    Text(iconName(Look.icon), color = cs.onSurfaceVariant, fontSize = 13.sp)
                }
                IconThumb(Look.icon, 44.dp)
            }
         }
}
        Text(t("Значок на рабочем столе обновляется не сразу; закреплённый ярлык старого значка может пропасть — добавьте новый.",
            "The home-screen icon may take a moment to update; a pinned shortcut of the old icon may disappear — add a new one."),
            color = cs.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp))
    }
}

/** Выбор значка: сетка с галочкой на выбранном и кнопка «Оставить такую». */
@Composable
private fun IconPicker(vm: MainVM, ctx: Context) {
    val cs = MaterialTheme.colorScheme
    var pick by remember { mutableIntStateOf(Look.icon) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp), contentAlignment = Alignment.Center) {
            IconButton({ vm.cust = 7 }, Modifier.align(Alignment.CenterStart).padding(start = 4.dp)) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t("Назад", "Back")) }
            IconThumb(pick, 56.dp)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ICONS.indices.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { i ->
                        val sel = pick == i
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(20.dp))
                                .background(if (sel) cs.surfaceContainerHigh else Color.Transparent)
                                .clickable { pick = i }.padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box {
                                IconThumb(i, 64.dp)
                                if (sel) Box(
                                    Modifier.align(Alignment.BottomEnd).size(24.dp).clip(CircleShape).background(cs.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) { Icon(Icons.Filled.Check, null, Modifier.size(16.dp), tint = cs.onPrimaryContainer) }
                            }
                            Text(iconName(i), Modifier.padding(top = 6.dp), fontSize = 13.sp, maxLines = 1, color = if (sel) cs.onSurface else cs.onSurfaceVariant)
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (pick == 7) Text(t("«Google '24» перекрашивается под обои телефона (Android 12+; на 13+ ещё и тематические значки).", "“Google '24” follows your wallpaper colors (Android 12+; themed icons on 13+)."),
                color = cs.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp))
        }
        BButton(t("Оставить такую", "Keep this one"), {
            Look.icon = pick; Prefs.set(ctx, "icon", pick.toString())
            runCatching { IconSwitcher.apply(ctx, pick) }
            vm.cust = 7
        }, Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp).navigationBarsPadding())
    }
}
