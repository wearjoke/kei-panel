package app.milleniumcore

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize

/** Слой со всем, что нарисовано под нижней панелью (фон и экраны): панель размывает его копию. */
val LocalBackdrop = compositionLocalOf<GraphicsLayer?> { null }

/** Матовое размытие работает на Android 12+ и пока поверхность хоть немного прозрачна. */
internal fun frostOn(alpha: Float, blur: Float): Boolean = blur > 0.5f && alpha < 0.995f && Build.VERSION.SDK_INT >= 31

/**
 * Матовая поверхность: размытая копия фона приложения + заливка цветом карточки с её прозрачностью.
 * kind 0 — карточка, 1 — нижняя панель. Если размытие выключено или поверхность непрозрачна — просто содержимое.
 */
@Composable
internal fun FrostBox(kind: Int = 0, content: @Composable () -> Unit) {
    val d = LocalDesign.current
    val cs = MaterialTheme.colorScheme
    val alpha = if (kind == 1) d.navAlpha else d.cardAlpha
    val blur = if (kind == 1) d.navBlur else d.cardBlur
    if (!frostOn(alpha, blur)) { content(); return }
    val density = LocalDensity.current
    val blurPx = with(density) { blur.dp.toPx() }
    val tint = (if (kind == 1) cs.surfaceContainerHigh else cs.surfaceContainer).copy(alpha = alpha)
    val img = Look.bgImage
    val layer = if (kind == 1) LocalBackdrop.current else null
    var pos by remember { mutableStateOf(Offset.Zero) }
    var root by remember { mutableStateOf(Size.Zero) }
    Box(propagateMinConstraints = true) {
        Box(
            Modifier.matchParentSize()
                .onGloballyPositioned { c -> pos = c.positionInRoot(); root = c.findRootCoordinates().size.toSize() }
                .graphicsLayer {
                    clip = true
                    if (Build.VERSION.SDK_INT >= 31) {
                        renderEffect = android.graphics.RenderEffect
                            .createBlurEffect(blurPx, blurPx, android.graphics.Shader.TileMode.CLAMP).asComposeRenderEffect()
                    }
                }
                .drawBehind {
                    translate(-pos.x, -pos.y) {
                        if (layer != null) drawLayer(layer) else drawAppBg(d, cs, img, root)
                    }
                },
        )
        Box(Modifier.matchParentSize().background(tint))
        content()
    }
}

/** Короткий отклик вибромотора (напрямую, чтобы не зависеть от системной настройки «вибрация при касании»). */
object Haptics {
    @Suppress("DEPRECATION")
    fun tick(c: Context) {
        try {
            val v: Vibrator? = if (Build.VERSION.SDK_INT >= 31) c.getSystemService(VibratorManager::class.java)?.defaultVibrator
            else c.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (v == null || !v.hasVibrator()) return
            v.vibrate(VibrationEffect.createOneShot(22, 200))
        } catch (_: Throwable) {}
    }
}
