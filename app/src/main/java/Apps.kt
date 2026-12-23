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
import android.app.ActivityManager
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

@Composable
fun Toggle(label: String, on: Boolean, set: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(label)
        Switch(on, set, colors = SwitchDefaults.colors(checkedTrackColor = LocalOs.current.accent))
    }
@Composable
fun Adjust(label: String, value: Float, range: ClosedFloatingPointRange<Float>, set: (Float) -> Unit) = Column {
    Text("$label: ${"%.2f".format(value)}")
    val a = LocalOs.current.accent
    Slider(value, set, valueRange = range, colors = SliderDefaults.colors(thumbColor = a, activeTrackColor = a))
}
@Composable
fun Choice(names: List<String>, selected: Int, set: (Int) -> Unit) =
    Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        names.forEachIndexed { i, n ->
            FilterChip(i == selected, { set(i) }, { Text(n) }, colors = FilterChipDefaults.filterChipColors(
                labelColor = Color.White, selectedContainerColor = LocalOs.current.accent, selectedLabelColor = Color.White))
        }
    }

@Composable
fun AppScreen(name: String, open: (String) -> Unit, back: () -> Unit) {
    val os = LocalOs.current; val p = os.prefs; val ctx = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u: Uri? ->
        if (u != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            p.uri = u.toString(); p.wallpaper = 2
        }
    }
    Column(Modifier.fillMaxSize().background(Color.Black.copy(.55f)).safeDrawingPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(back) { Icon(Icons.Rounded.ArrowBack, "Kembali", tint = Color.White) }
            Text(name, color = Color.White, fontSize = 24.sp)
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(top = 12.dp), Arrangement.spacedBy(12.dp)) {
            if (name == "Settings") listOf("Display", "Glass Material", "Wallpaper", "Themes", "Animations", "Sound", "System Information").forEach {
                Glass(Modifier.fillMaxWidth(), 18.dp, { open(it) }) { Text(it, Modifier.padding(20.dp)) }
            } else Glass(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), Arrangement.spacedBy(12.dp)) {
                    when (name) {
                        "Display" -> SystemControls()
                        "Glass Material" -> {
                            Glass(Modifier.fillMaxWidth().height(120.dp)) { Text("Live preview", Modifier.align(Alignment.Center)) }
                            Choice(listOf("Frost Glass", "Liquid Glass"), if (p.liquid) 1 else 0) { p.liquid = it == 1 }
                            Adjust("Glass Blur", p.blur, 0f..40f) { p.blur = it }
                            Adjust("Glass Opacity", p.opacity, 0f..0.8f) { p.opacity = it }
                            Text("Glass Color")
                            Choice(listOf("Smoke", "Putih", "Merah", "Hitam"), p.color) { p.color = it }
                            Adjust("Glass Tint", p.tint, 0f..1f) { p.tint = it }
                            Adjust("Border Intensity", p.border, 0f..1f) { p.border = it }
                            Adjust("Liquid Distortion", p.distortion, 0f..30f) { p.distortion = it }
                            Adjust("Animation Speed", p.speed, .5f..2f) { p.speed = it }
                        }
                        "Wallpaper" -> {
                            Choice(listOf("28", "Crimson"), p.wallpaper) { p.wallpaper = it }
                            Button({ picker.launch(arrayOf("image/*")) }, colors = ButtonDefaults.buttonColors(os.accent)) { Text("Pilih dari galeri") }
                        }
                        "Themes" -> Choice(listOf("Red", "Ruby", "Ember"), p.accent) { p.accent = it }
                        "Animations" -> Adjust("Animation Speed", p.speed, .5f..2f) { p.speed = it }
                        "Sound" -> Toggle("Suara sentuhan", p.sound) { p.sound = it }
                        "System Information" -> {
                            val mem = ActivityManager.MemoryInfo().also { (ctx.getSystemService("activity") as ActivityManager).getMemoryInfo(it) }
                            Text("Fluid OS 1.0\n${Build.MANUFACTURER} ${Build.MODEL}\nAndroid ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\nRAM ${mem.totalMem / 1048576} MB")
                        }
                        "Catatan" -> OutlinedTextField(p.notes, { p.notes = it }, Modifier.fillMaxWidth().heightIn(min = 240.dp),
                            textStyle = LocalTextStyle.current.copy(color = Color.White), placeholder = { Text("Tulis catatan") })
                        "Stopwatch" -> {
                            var running by remember { mutableStateOf(false) }
                            var total by remember { mutableLongStateOf(0L) }
                            LaunchedEffect(running) {
                                var last = SystemClock.elapsedRealtime()
                                while (running) { delay(50); val t = SystemClock.elapsedRealtime(); total += t - last; last = t }
                            }
                            Text("%02d:%02d.%d".format(total / 60000, total / 1000 % 60, total / 100 % 10), fontSize = 48.sp)
                            Button({ running = !running }, colors = ButtonDefaults.buttonColors(os.accent)) { Text(if (running) "Jeda" else "Mulai") }
                            TextButton({ running = false; total = 0 }) { Text("Reset", color = Color.White) }
                        }
                    }
                }
            }
        }
    }
}
