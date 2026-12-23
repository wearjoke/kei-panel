package app.milleniumcore

import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlin.math.min

/*
 * Жидкое стекло — три слоя поверх динамичного фона приложения:
 *   1. фон за стеклом: его копия, размытая (RenderEffect, Android 12+) и с преломлением у краёв (AGSL, Android 13+);
 *   2. подложка: затемнение/осветление для контраста текста и лёгкий оттенок акцентом;
 *   3. блики и кромка: диагональный блик и светящийся контур; при нажатии/фокусе они «оживают».
 * Текст и иконки рисуются поверх всех слоёв обычным образом.
 * Все параметры берутся из Design (glassBlur, glassRefract, glassScrim, glassAlpha, glassTint, glassRim, glassShine, glassLive).
 */

private const val REFRACT_AGSL = """
uniform shader content;
uniform float2 size;
uniform float radius;
uniform float strength;
half4 main(float2 p) {
    float2 c = size * 0.5;
    float2 q = abs(p - c) - (c - float2(radius));
    float d = length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - radius;
    float edge = clamp(-d / max(radius, 1.0), 0.0, 1.0);
    float bend = pow(1.0 - edge, 2.0) * strength;
    float2 dir = (p - c) / max(length(p - c), 1.0);
    return content.eval(p - dir * bend);
}
"""

private fun glassEffect(size: Size, r: Float, blur: Float, refract: Float): androidx.compose.ui.graphics.RenderEffect? {
    if (Build.VERSION.SDK_INT < 31 || size.width <= 0f || size.height <= 0f) return null
    var fx: android.graphics.RenderEffect? = null
    if (Build.VERSION.SDK_INT >= 33 && refract > 0.5f) {
        val sh = android.graphics.RuntimeShader(REFRACT_AGSL)
        sh.setFloatUniform("size", size.width, size.height)
        sh.setFloatUniform("radius", r)
        sh.setFloatUniform("strength", refract)
        fx = android.graphics.RenderEffect.createRuntimeShaderEffect(sh, "content")
    }
    if (blur > 0.5f) {
        val inner = fx
        fx = if (inner != null) android.graphics.RenderEffect.createBlurEffect(blur, blur, inner, Shader.TileMode.CLAMP)
        else android.graphics.RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP)
    }
    return fx?.asComposeRenderEffect()
}

private fun Color.al(a: Float): Color = copy(alpha = a.coerceIn(0f, 1f))

/** 0..1: стекло «оживает» при наведении, фокусе и нажатии. */
@Composable
private fun InteractionSource?.liveLevel(enabled: Boolean): Float {
    val s = this ?: remember { MutableInteractionSource() }
    val pressed by s.collectIsPressedAsState()
    val focused by s.collectIsFocusedAsState()
    val hovered by s.collectIsHoveredAsState()
    val target = if (!enabled) 0f else if (pressed) 1f else if (focused || hovered) 0.55f else 0f
    val v by animateFloatAsState(target, spring(dampingRatio = 0.7f, stiffness = 260f), label = "glassLive")
    return v
}

@Composable
fun GlassBackdrop(modifier: Modifier = Modifier, src: InteractionSource? = null, radius: Dp? = null) {
    val d = LocalDesign.current
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val dark = cs.background.luminance() < 0.5f
    var pos by remember { mutableStateOf(Offset.Zero) }
    var root by remember { mutableStateOf(Size.Zero) }
    val live = src.liveLevel(d.glassLive)
    val img = Look.bgImage
    val rPx = with(density) { (radius ?: d.radius.dp).toPx() }
    val blurPx = with(density) { d.glassBlur.dp.toPx() }
    val refractPx = with(density) { (d.glassRefract * 28f).dp.toPx() }
    val veil = lerp(cs.surfaceContainer, cs.primary, d.glassTint * 0.5f).al(d.glassAlpha)
    val scrim = (if (dark) Color.Black else Color.White).al(d.glassScrim)

    Box(modifier) {
        // слой 1: размытая и преломлённая копия фона
        Box(
            Modifier.matchParentSize()
                .onGloballyPositioned { c -> pos = c.positionInRoot(); root = c.findRootCoordinates().size.toSize() }
                .graphicsLayer {
                    clip = true
                    renderEffect = glassEffect(size, min(rPx, min(size.width, size.height) / 2f), blurPx, refractPx * (1f + 0.6f * live))
                }
                .drawBehind { translate(-pos.x, -pos.y) { drawAppBg(d, cs, img, root) } },
        )
        // слой 2: подложка для контраста и оттенок
        Box(Modifier.matchParentSize().background(scrim).background(veil))
        // слой 3: блики и кромка
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val rr = min(rPx, min(w, h) / 2f)
            val corner = CornerRadius(rr, rr)
            val boost = 1f + live * 0.9f
            val shift = live * w * 0.4f
            drawRoundRect(
                Brush.linearGradient(
                    listOf(Color.White.al(0.30f * d.glassShine * boost), Color.Transparent, Color.White.al(0.12f * d.glassShine * boost)),
                    start = Offset(-shift, 0f), end = Offset(w - shift, h),
                ),
                cornerRadius = corner,
            )
            drawRoundRect(
                Brush.verticalGradient(listOf(Color.White.al(0.22f * d.glassShine * boost), Color.Transparent), startY = 0f, endY = h * 0.35f),
                cornerRadius = corner,
            )
            drawRoundRect(
                Brush.linearGradient(
                    listOf(Color.White.al(0.80f * d.glassRim * boost), Color.White.al(0.05f * d.glassRim), Color.White.al(0.50f * d.glassRim * boost)),
                    start = Offset(shift * 0.5f, 0f), end = Offset(w, h),
                ),
                cornerRadius = corner, style = Stroke(1.4.dp.toPx()),
            )
        }
    }
}

/** Контейнер: при включённом стекле кладёт под содержимое слои стекла. [on] — отдельный выключатель (например, для нижней панели). */
@Composable
fun GlassBox(src: InteractionSource? = null, radius: Dp? = null, on: Boolean = true, content: @Composable () -> Unit) {
    val d = LocalDesign.current
    Box(propagateMinConstraints = true) {
        if (d.glass && on) GlassBackdrop(Modifier.matchParentSize(), src, radius)
        content()
    }
}
