package com.xanzzrayway.fluidos
import android.os.Build
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import android.graphics.Bitmap
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot

class Os(val prefs: Prefs, val wall: ImageBitmap, val size: IntSize) {
    val accent get() = accents[prefs.accent]
    fun ms(base: Int) = (base / prefs.speed).toInt()
}
val LocalOs = staticCompositionLocalOf<Os> { error("No OS") }

fun DrawScope.cover(img: ImageBitmap, area: IntSize, at: Offset) {
    val k = maxOf(area.width / img.width.toFloat(), area.height / img.height.toFloat())
    val w = (img.width * k).toInt(); val h = (img.height * k).toInt()
    drawImage(img, dstOffset = IntOffset(((area.width - w) / 2 - at.x).toInt(), ((area.height - h) / 2 - at.y).toInt()), dstSize = IntSize(w, h))
}

@Composable
fun Glass(modifier: Modifier = Modifier, radius: Dp = 24.dp, onClick: (() -> Unit)? = null, content: @Composable BoxScope.() -> Unit) {
    val os = LocalOs.current; val p = os.prefs
    val shape = RoundedCornerShape(radius)
    var pos by remember { mutableStateOf(Offset.Zero) }
    val time = key(p.speed) {
        rememberInfiniteTransition(label = "l").animateFloat(0f, 62.831853f,
            infiniteRepeatable(tween(os.ms(30000), easing = LinearEasing)), label = "t")
    }
    val radiusPx = (if (p.liquid) p.blur / 8 else p.blur / 3).toInt()
    val soft = remember(os.wall, radiusPx) { blurred(os.wall.asAndroidBitmap(), radiusPx) }
    val verts = remember { FloatArray(11 * 21 * 2) }
    Box(modifier.onGloballyPositioned { pos = it.positionInRoot() }.clip(shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)) {
        Canvas(Modifier.matchParentSize()) {
            val k = maxOf(os.size.width / soft.width.toFloat(), os.size.height / soft.height.toFloat())
            val w = soft.width * k; val h = soft.height * k
            val t = if (p.liquid) time.value else 0f
            val amp = if (p.liquid) p.distortion else 0f
            var n = 0
            for (y in 0..20) for (x in 0..10) {
                val vx = (os.size.width - w) / 2 - pos.x + w * x / 10
                val vy = (os.size.height - h) / 2 - pos.y + h * y / 20
                verts[n++] = vx + kotlin.math.sin(y * 2.3f + t) * amp
                verts[n++] = vy + kotlin.math.cos(x * 1.9f + t * 1.3f) * amp
            }
            drawIntoCanvas { it.nativeCanvas.drawBitmapMesh(soft, 10, 20, verts, 0, null, 0, android.graphics.Paint(2)) }
        }
        val base = lerp(glassColors[p.color], os.accent, p.tint)
        Box(Modifier.matchParentSize().background(base.copy(alpha = p.opacity)))
        if (p.liquid) Box(Modifier.matchParentSize()
            .background(Brush.linearGradient(listOf(Color.White.copy(.2f), Color.Transparent, Color.Transparent, os.accent.copy(.18f))))
            .padding(4.dp).border(1.dp, Color.White.copy(p.border * .4f), shape))
        else Box(Modifier.matchParentSize().background(Color.White.copy(.05f)))
        Box(Modifier.matchParentSize().border(1.dp, Color.White.copy(p.border), shape))
        CompositionLocalProvider(LocalContentColor provides Color.White) { content() }
    }
}

// Blur perangkat lunak (box blur), sama di semua versi Android
fun blurred(src: Bitmap, r: Int): Bitmap {
    val w = 270; val h = maxOf(1, src.height * w / src.width)
    val out = Bitmap.createScaledBitmap(src, w, h, true).copy(Bitmap.Config.ARGB_8888, true)
    if (r < 1) return out
    var a = IntArray(w * h); var b = IntArray(w * h)
    out.getPixels(a, 0, w, 0, 0, w, h)
    repeat(4) { pass ->
        val horizontal = pass % 2 == 0
        for (y in 0 until h) for (x in 0 until w) {
            var red = 0; var green = 0; var blue = 0
            for (d in -r..r) {
                val c = if (horizontal) a[y * w + (x + d).coerceIn(0, w - 1)] else a[(y + d).coerceIn(0, h - 1) * w + x]
                red += c shr 16 and 255; green += c shr 8 and 255; blue += c and 255
            }
            val n = 2 * r + 1
            b[y * w + x] = (255 shl 24) or (red / n shl 16) or (green / n shl 8) or (blue / n)
        }
        a = b.also { b = a }
    }
    out.setPixels(a, 0, w, 0, 0, w, h)
    return out
}
