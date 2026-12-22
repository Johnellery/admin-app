package com.ellery.finder

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable

/** Look and feel shared by the app screen and the floating panel. Theme: 0 Black, 1 Glass dark, 2 Glass light. */
class Pal(val bg: Int, val card: Int, val pill: Int, val text: Int, val sub: Int, val panel: Int, val light: Boolean)

object Ui {
    val colors = intArrayOf(0xFF1E7FE3.toInt(), 0xFF2AAB6E.toInt(), 0xFFF08A24.toInt(), 0xFFEA5391.toInt(), 0xFF8F5BE8.toInt())
    private fun p(c: Context) = c.getSharedPreferences("ui", Context.MODE_PRIVATE)
    fun theme(c: Context) = p(c).getInt("theme", 0)
    fun setTheme(c: Context, v: Int) = p(c).edit().putInt("theme", v).apply()
    fun color(c: Context) = p(c).getInt("color", 0)
    fun setColor(c: Context, v: Int) = p(c).edit().putInt("color", v).apply()
    fun accent(c: Context) = colors[color(c).coerceIn(0, colors.size - 1)]
    fun big(c: Context) = p(c).getBoolean("big", false)
    fun setBig(c: Context, v: Boolean) = p(c).edit().putBoolean("big", v).apply()
    fun vibrate(c: Context) = p(c).getBoolean("vib", true)
    fun setVibrate(c: Context, v: Boolean) = p(c).edit().putBoolean("vib", v).apply()
    fun pal(c: Context) = when (theme(c)) {
        1 -> Pal(0xFF0E1522.toInt(), 0x26FFFFFF, 0x33FFFFFF, Color.WHITE, 0xFFA7B0C0.toInt(), 0xEE141C2C.toInt(), false)
        2 -> Pal(0xFFE8EEF6.toInt(), 0xB3FFFFFF.toInt(), 0x14000000, 0xFF111418.toInt(), 0xFF5A6472.toInt(), 0xF2FFFFFF.toInt(), true)
        else -> Pal(Color.BLACK, 0xFF1C1C1E.toInt(), 0xFF3A3A3C.toInt(), Color.WHITE, 0xFF9A9AA0.toInt(), 0xFF1C1C1E.toInt(), false)
    }
    fun round(color: Int, radiusPx: Float) = GradientDrawable().apply { setColor(color); cornerRadius = radiusPx }
    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()
}
