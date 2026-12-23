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
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.input.pointer.pointerInput
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.layout.onSizeChanged

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = Prefs(this)
        val tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 30) }.getOrNull()
        fun click() { if (prefs.sound) tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 30) }
        setContent {
            MaterialTheme(darkColorScheme(primary = accents[prefs.accent])) {
                val wall = remember(prefs.wallpaper, prefs.uri) { wallpaper(prefs).asImageBitmap() }
                var size by remember { mutableStateOf(IntSize(1080, 2340)) }
                var app by rememberSaveable { mutableStateOf("") }
                var panel by rememberSaveable { mutableStateOf("") }
                val os = Os(prefs, wall, size)
                fun open(n: String) { click(); app = n }
                fun back() { click(); app = if (app in listOf("", "Settings", "Catatan", "Stopwatch")) "" else "Settings" }
                BackHandler(true) { if (panel != "") panel = "" else if (app != "") back() }
                CompositionLocalProvider(LocalOs provides os) {
                    Box(Modifier.fillMaxSize().background(Color.Black).onSizeChanged { size = it }) {
                        Canvas(Modifier.fillMaxSize()) { cover(wall, size, Offset.Zero) }
                        AnimatedContent(app, transitionSpec = {
                            (fadeIn(tween(os.ms(300))) + scaleIn(tween(os.ms(300)), .94f)) togetherWith fadeOut(tween(os.ms(180)))
                        }, label = "app") { screen ->
                            if (screen == "") Box(Modifier.pointerInput(Unit) {
                                var left = true
                                detectVerticalDragGestures(onDragStart = { left = it.x < this.size.width / 2 }) { _, dy ->
                                    if (dy > 20) panel = if (left) "notif" else "quick"
                                }
                            }) { Home(::open) { click(); panel = it } }
                            else AppScreen(screen, ::open, ::back)
                        }
                        AnimatedVisibility(panel != "", enter = fadeIn(tween(os.ms(250))) + slideInVertically(tween(os.ms(300))) { -it / 4 },
                            exit = fadeOut(tween(os.ms(180)))) {
                            var last by remember { mutableStateOf("quick") }
                            if (panel != "") last = panel
                            Panel(last) { panel = "" }
                        }
                    }
                }
            }
        }
    }

    private fun wallpaper(p: Prefs): Bitmap {
        if (p.wallpaper == 2) runCatching {
            val u = Uri.parse(p.uri)
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, o) }
            o.inSampleSize = maxOf(1, maxOf(o.outWidth, o.outHeight) / 1600)
            o.inJustDecodeBounds = false
            contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, o) }
        }.getOrNull()?.let { return it }
        val out = Bitmap.createBitmap(1080, 2340, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(out)
        val black = android.graphics.Color.BLACK
        fun fade(top: Float, bottom: Float, from: Int, to: Int) = c.drawRect(0f, top, 1080f, bottom,
            Paint().apply { shader = LinearGradient(0f, top, 0f, bottom, from, to, Shader.TileMode.CLAMP) })
        c.drawColor(black)
        if (p.wallpaper == 1) fade(0f, 2340f, black, 0xFF70000C.toInt())
        else {
            val img = BitmapFactory.decodeResource(resources, R.drawable.wall)
            c.drawBitmap(img, null, android.graphics.Rect(0, 630, 1080, 1710), Paint(Paint.FILTER_BITMAP_FLAG))
            fade(630f, 830f, black, 0); fade(1510f, 1710f, 0, black)
        }
        return out
    }
}
