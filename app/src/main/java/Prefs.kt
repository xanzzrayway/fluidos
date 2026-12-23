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
import android.content.Context
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

class Stored<T>(init: T, private val save: (T) -> Unit) : ReadWriteProperty<Any?, T> {
    private val state = mutableStateOf(init)
    override fun getValue(thisRef: Any?, property: KProperty<*>) = state.value
    override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) { state.value = value; save(value) }
}
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("fluid", 0)
    private fun f(k: String, d: Float) = Stored(sp.getFloat(k, d)) { sp.edit().putFloat(k, it).apply() }
    private fun i(k: String, d: Int) = Stored(sp.getInt(k, d)) { sp.edit().putInt(k, it).apply() }
    private fun b(k: String, d: Boolean) = Stored(sp.getBoolean(k, d)) { sp.edit().putBoolean(k, it).apply() }
    private fun s(k: String, d: String) = Stored(sp.getString(k, d) ?: d) { sp.edit().putString(k, it).apply() }
    var liquid by b("liquid", true)
    var blur by f("blur", 18f)
    var opacity by f("opacity", .22f)
    var color by i("color", 0)
    var tint by f("tint", .25f)
    var border by f("border", .4f)
    var distortion by f("distortion", 10f)
    var speed by f("speed", 1f)
    var accent by i("accent", 0)
    var wallpaper by i("wallpaper", 0)
    var uri by s("uri", "")
    var brightness by f("brightness", 1f)
    var sound by b("sound", true)
    var dnd by b("dnd", false)
    var notes by s("notes", "")
}
val accents = listOf(Color(0xFFFF1F2D), Color(0xFFC1124F), Color(0xFFFF5A1F))
val glassColors = listOf(Color(0xFF9A9AA2), Color.White, Color(0xFF8B0010), Color.Black)
