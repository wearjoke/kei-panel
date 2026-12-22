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
import androidx.compose.ui.graphics.Color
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

/** Витрина: живой образец, закреплён над разделами. */
@Composable
private fun Vitrine() {
    val cs = MaterialTheme.colorScheme
    val d = LocalDesign.current
    Surface(Modifier.fillMaxWidth(), shape = cardShape(), color = cardColor(), contentColor = cs.onSurface,
        shadowElevation = d.shadow.dp, border = cardBorder()) {
        Column(Modifier.padding(d.pad.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(cs.primary), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.PowerSettingsNew, null, tint = cs.onPrimary)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Millenium Core", style = MaterialTheme.typography.titleMedium)
                    Text(t("Образец оформления", "Style sample"), color = cs.onSurfaceVariant, fontSize = 13.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BButton(t("Запустить", "Start"), {}, Modifier.weight(1f))
                BButton(t("Стоп", "Stop"), {}, Modifier.weight(1f), tonal = true)
            }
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
        7 -> t("Язык и значок", "Language & icon"); else -> t("Кастомизация", "Customization")
    }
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
                7 -> LangSec(ctx)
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
        Surface(shape = cardShape(), color = cardColor(), border = cardBorder()) {
            Column {
                HubRow(Icons.Filled.Palette, t("Цвет", "Color"), t("Тема, цвета из обоев, акцент, приглушённость", "Theme, wallpaper colors, accent, muting")) { vm.cust = 1 }
                HorizontalDivider(Modifier.padding(start = 72.dp), color = cs.outline.copy(alpha = 0.25f))
                HubRow(Icons.Filled.TextFields, t("Шрифты", "Fonts"), t("Гарнитура, размер, жирность", "Family, size, weight")) { vm.cust = 2 }
                HorizontalDivider(Modifier.padding(start = 72.dp), color = cs.outline.copy(alpha = 0.25f))
                HubRow(Icons.Filled.Layers, t("Форма и плотность", "Shape & density"), t("Скругление, отступы, контуры, тени", "Corners, spacing, outlines, shadows")) { vm.cust = 3 }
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
            SwitchRow(t("Чёрный фон в тёмной теме (AMOLED)", "Pure black dark theme (AMOLED)"), Look.amoled) {
                Look.amoled = it; Prefs.set(ctx, "amoled", if (it) "1" else "0")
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
            LabeledSlider(t("Тень", "Shadow"), d.shadow, 0f..12f, " dp", onDone = done) { chg(Look.design.copy(shadow = it)) }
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
private fun BgSec(ctx: Context) {
    val d = Look.design
    val done = { Look.design.save(ctx) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u ->
        if (u != null) {
            runCatching {
                ctx.contentResolver.openInputStream(u)?.use { i -> File(ctx.filesDir, "bg.jpg").outputStream().use { o -> i.copyTo(o) } }
            }
            Look.bgVersion++
            both(ctx, Look.design.copy(bgMode = 5))
        }
    }
    val modes = listOf(t("Ровный", "Flat"), t("Виньетка", "Vignette"), t("Градиент", "Gradient"), t("Свечение", "Glow"), t("Зерно", "Grain"), t("Картинка", "Image"))
    Group(t("Фон приложения", "App background")) {
        GlassCard {
            modes.forEachIndexed { i, m -> RadioRow(m, d.bgMode == i) { both(ctx, Look.design.copy(bgMode = i)) } }
            if (d.bgMode == 1 || d.bgMode == 5) LabeledSlider(t("Затемнение", "Dimming"), d.bgDim * 100f, 0f..95f, " %", onDone = done) { chg(Look.design.copy(bgDim = it / 100f)) }
            if (d.bgMode == 3) {
                LabeledSlider(t("Сила свечения", "Glow strength"), d.glowA * 100f, 0f..100f, " %", onDone = done) { chg(Look.design.copy(glowA = it / 100f)) }
                SwitchRow(t("Фиолетовый оттенок", "Purple tint"), d.glowPurple) { both(ctx, Look.design.copy(glowPurple = it)) }
            }
            if (d.bgMode == 5) BButton(t("Выбрать картинку", "Pick image"), { picker.launch("image/*") }, Modifier.fillMaxWidth().padding(top = 8.dp), tonal = true)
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
private fun LangSec(ctx: Context) {
    val codes = listOf("system", "ru", "en")
    Group(t("Язык", "Language")) {
        GlassCard {
            ChipRow(listOf(t("Как в системе", "System"), "Русский", "English"), codes.indexOf(Lang.code).coerceAtLeast(0)) {
                Lang.code = codes[it]; Prefs.set(ctx, "lang", codes[it])
            }
        }
    }
    val labels = listOf(t("Белый", "White"), t("Чёрный", "Black"), t("Без фона, тёмный", "No bg, dark"), t("Без фона, светлый", "No bg, light"))
    Group(t("Значок приложения", "App icon")) {
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                labels.forEachIndexed { i, l ->
                    IconChoice(i, Look.icon == i, l, Modifier.weight(1f)) {
                        Look.icon = i; Prefs.set(ctx, "icon", i.toString())
                        runCatching { IconSwitcher.apply(ctx, i) }
                    }
                }
            }
            Text(t("Значок на рабочем столе обновляется не сразу; закреплённый ярлык старого значка может пропасть — добавьте новый.",
                "The home-screen icon may take a moment to update; a pinned shortcut of the old icon may disappear — add a new one."),
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
        }
    }
}
