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
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.ui.platform.LocalContext

class Listener : NotificationListenerService() {
    companion object {
        var service by mutableStateOf<Listener?>(null)
        var items by mutableStateOf(listOf<StatusBarNotification>())
    }
    private fun refresh() { items = runCatching { activeNotifications.toList() }.getOrDefault(emptyList()) }
    override fun onListenerConnected() { service = this; refresh() }
    override fun onListenerDisconnected() { service = null }
    override fun onNotificationPosted(sbn: StatusBarNotification?) = refresh()
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = refresh()
}
fun launch(c: Context, action: String, data: Uri? = null) {
    runCatching { c.startActivity(Intent(action, data)) }
}
private var torch = mutableStateOf(false)

@Composable
fun SystemControls() {
    val c = LocalContext.current
    val audio = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    var volume by remember { mutableFloatStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    Adjust("Volume media", volume, 0f..audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat()) {
        volume = it; runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, it.toInt(), 0) }
    }
    var light by remember { mutableFloatStateOf(Settings.System.getInt(c.contentResolver, "screen_brightness", 128).toFloat()) }
    Adjust("Kecerahan sistem", light, 5f..255f) {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.System.canWrite(c))
            launch(c, Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + c.packageName))
        else {
            light = it
            Settings.System.putInt(c.contentResolver, "screen_brightness_mode", 0)
            Settings.System.putInt(c.contentResolver, "screen_brightness", it.toInt())
        }
    }
    if (Build.VERSION.SDK_INT >= 23) {
        Toggle("Senter", torch.value) { on ->
            runCatching {
                val cm = c.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                val id = cm.cameraIdList.first { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
                cm.setTorchMode(id, on); torch.value = on
            }
        }
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        var dnd by remember { mutableStateOf(nm.currentInterruptionFilter > 1) }
        Toggle("Jangan Ganggu", dnd) {
            if (!nm.isNotificationPolicyAccessGranted) launch(c, Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            else { nm.setInterruptionFilter(if (it) 2 else 1); dnd = it }
        }
    }
    TextButton({ launch(c, Settings.ACTION_WIFI_SETTINGS) }) { Text("Pengaturan Wi-Fi", color = Color.White) }
    TextButton({ launch(c, Settings.ACTION_BLUETOOTH_SETTINGS) }) { Text("Pengaturan Bluetooth", color = Color.White) }
    TextButton({ launch(c, "android.settings.HOME_SETTINGS") }) { Text("Jadikan launcher utama", color = Color.White) }
}
