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
    fun flag(c: Context, k: String, def: Boolean) = p(c).getBoolean(k, def)
    fun setFlag(c: Context, k: String, v: Boolean) = p(c).edit().putBoolean(k, v).apply()

    const val DEFAULT_TPL = "Hi Sis! \uD83E\uDD70\nThank you for trusting Closet by GR Denim Collections!\nPlease see your order details below.\n\nTotal Amount: \u20B1{total}\n\nKindly complete your payment using the QR Code provided.\nAfter payment, please send us a screenshot or photo of your payment receipt so we can verify it and immediately process your shipment.\nThank you so much for your support! \uD83D\uDC96"
    fun template(c: Context) = p(c).getString("tpl", null) ?: DEFAULT_TPL
    fun setTemplate(c: Context, v: String) = p(c).edit().putString("tpl", v).apply()
    /** The order message with the customer's item total filled in (1,250 or 1,250.50). */
    fun message(c: Context, total: Double): String {
        val t = if (total % 1.0 == 0.0) String.format(java.util.Locale.US, "%,d", total.toLong()) else String.format(java.util.Locale.US, "%,.2f", total)
        return template(c).replace("{total}", t)
    }
    /** "Mary Jane S. Mesa" -> "Mary Mesa": Meta search often fails on long names, so first + last name only. */
    fun shorten(full: String): String {
        val parts = full.replace(",", " ").trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.toMutableList()
        val suffix = setOf("jr", "jr.", "sr", "sr.", "ii", "iii", "iv")
        while (parts.size > 2 && parts.last().lowercase() in suffix) parts.removeAt(parts.size - 1)
        return if (parts.size <= 2) parts.joinToString(" ") else parts.first() + " " + parts.last()
    }
    fun term(c: Context, full: String) = if (flag(c, "short", true)) shorten(full) else full

    fun round(color: Int, radiusPx: Float) = GradientDrawable().apply { setColor(color); cornerRadius = radiusPx }
    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()
}
