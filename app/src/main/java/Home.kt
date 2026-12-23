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
import android.content.Intent
import android.net.Uri
import android.os.BatteryManager
import android.provider.MediaStore
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.foundation.lazy.grid.*
import android.content.ComponentName
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay

@Composable
fun now(pattern: String): String {
    val time by produceState(Date()) { while (true) { value = Date(); delay(1000) } }
    return SimpleDateFormat(pattern, Locale("id", "ID")).format(time)
}
@Composable
fun AppIcon(name: String, icon: ImageVector, label: Boolean = true, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Glass(Modifier.size(60.dp), 18.dp, onClick) {
            Icon(icon, name, Modifier.align(Alignment.Center).size(28.dp), tint = lerp(Color.White, LocalOs.current.accent, .3f))
        }
        if (label) Text(name, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
    }
}
class App(val label: String, val component: ComponentName, val icon: ImageBitmap)

@Composable
fun Home(open: (String) -> Unit, panel: (String) -> Unit) {
    val ctx = LocalContext.current
    fun launch(i: Intent) { runCatching { ctx.startActivity(i) } }
    fun main() = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val apps by produceState(emptyList<App>()) {
        while (true) {
            value = withContext(Dispatchers.IO) {
                val pm = ctx.packageManager
                pm.queryIntentActivities(main(), 0).filter { it.activityInfo.packageName != ctx.packageName }.map {
                    val bmp = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)
                    it.loadIcon(pm).apply { setBounds(0, 0, 144, 144) }.draw(android.graphics.Canvas(bmp))
                    App(it.loadLabel(pm).toString(), ComponentName(it.activityInfo.packageName, it.activityInfo.name), bmp.asImageBitmap())
                }.sortedBy { it.label.lowercase() }
            }
            delay(30000)
        }
    }
    val battery by produceState(0) {
        while (true) { value = (ctx.getSystemService("batterymanager") as BatteryManager).getIntProperty(4); delay(10000) }
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            IconButton({ panel("notif") }) { Icon(Icons.Rounded.Notifications, "Notifikasi", tint = Color.White) }
            IconButton({ panel("quick") }) { Icon(Icons.Rounded.Tune, "Quick Settings", tint = Color.White) }
        }
        Glass(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text(now("HH:mm"), fontSize = 56.sp, fontWeight = FontWeight.Light)
                Text(now("EEEE, d MMMM yyyy"))
                Text("Baterai $battery%")
            }
        }
        LazyVerticalGrid(GridCells.Fixed(4), Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item { AppIcon("Settings", Icons.Rounded.Settings) { open("Settings") } }
            item { AppIcon("Catatan", Icons.Rounded.EditNote) { open("Catatan") } }
            item { AppIcon("Stopwatch", Icons.Rounded.Timer) { open("Stopwatch") } }
            items(apps) { app ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Glass(Modifier.size(60.dp), 18.dp, { launch(main().setComponent(app.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }) {
                        Image(app.icon, app.label, Modifier.align(Alignment.Center).size(42.dp).clip(CircleShape))
                    }
                    Text(app.label, color = Color.White, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
        Glass(Modifier.fillMaxWidth(), 30.dp) {
            Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.SpaceEvenly) {
                AppIcon("Telepon", Icons.Rounded.Phone, false) { launch(Intent(Intent.ACTION_DIAL)) }
                AppIcon("Pesan", Icons.Rounded.Sms, false) { launch(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))) }
                AppIcon("Browser", Icons.Rounded.Language, false) { launch(Intent(Intent.ACTION_VIEW, Uri.parse("https://google.com"))) }
                AppIcon("Kamera", Icons.Rounded.PhotoCamera, false) { launch(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)) }
            }
        }
    }
}

@Composable
fun Panel(type: String, close: () -> Unit) {
    val os = LocalOs.current; val p = os.prefs; val ctx = LocalContext.current
    Box(Modifier.fillMaxSize().background(Color.Black.copy(.75f)).clickable(onClick = close).safeDrawingPadding().padding(12.dp)) {
        Glass(Modifier.fillMaxWidth()) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(12.dp)) {
                if (type == "notif") {
                    Text("Notifikasi", fontSize = 22.sp)
                    if (Listener.service == null) TextButton({ launch(ctx, "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS") }) { Text("Izinkan akses notifikasi", color = os.accent) }
                    else if (Listener.items.isEmpty()) Text("Tidak ada notifikasi")
                    else {
                        Listener.items.forEach { n ->
                            val e = n.notification.extras
                            Column(Modifier.fillMaxWidth().clickable { runCatching { n.notification.contentIntent?.send() } }) {
                                Text(e.getCharSequence("android.title")?.toString() ?: n.packageName, fontWeight = FontWeight.Bold)
                                Text(e.getCharSequence("android.text")?.toString() ?: "", maxLines = 2)
                            }
                        }
                        TextButton({ Listener.service?.cancelAllNotifications() }) { Text("Hapus semua", color = os.accent) }
                    }
                } else {
                    Text("Quick Settings", fontSize = 22.sp)
                    Toggle("Liquid Glass", p.liquid) { p.liquid = it }
                    SystemControls()
                }
                TextButton(close) { Text("Tutup", color = Color.White) }
            }
        }
    }
}
