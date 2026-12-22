package com.ellery.finder

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private var status = ""
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        build()
    }

    private fun build() {
        val pal = Ui.pal(this); val acc = Ui.accent(this); val sz = if (Ui.big(this)) 1.15f else 1f
        fun dp(v: Int) = Ui.dp(this, v)
        window.statusBarColor = pal.bg; window.navigationBarColor = pal.bg
        if (Build.VERSION.SDK_INT >= 23) window.decorView.systemUiVisibility = if (pal.light) View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR else 0
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(56), dp(20), dp(32)) }
        fun label(t: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
            text = t; textSize = size * sz; setTextColor(color); if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD) }
        fun pill(t: String, filled: Boolean, f: () -> Unit) = TextView(this).apply {
            text = t; textSize = 16f * sz; gravity = Gravity.CENTER; setPadding(dp(16), dp(16), dp(16), dp(16))
            setTextColor(if (filled) Color.WHITE else pal.text); background = Ui.round(if (filled) acc else pal.pill, dp(40).toFloat()); setOnClickListener { f() } }
        fun card(): LinearLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(18), dp(20), dp(18)); background = Ui.round(pal.card, dp(28).toFloat()) }
        fun section(t: String) = label(t, 24f, pal.text).apply { setPadding(dp(4), dp(28), 0, dp(10)) }
        fun row(vararg v: View) = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; v.forEachIndexed { i, x -> addView(x, LinearLayout.LayoutParams(0, -2, 1f).apply { if (i > 0) leftMargin = dp(10) }) } }
        fun toggle(t: String, on: Boolean, f: (Boolean) -> Unit) = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(14), 0, dp(14))
            addView(label(t, 17f, pal.text), LinearLayout.LayoutParams(0, -2, 1f))
            addView(Switch(this@MainActivity).apply { isChecked = on; thumbTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
                trackTintList = android.content.res.ColorStateList.valueOf(if (on) acc else 0xFF6B6B70.toInt()); setOnCheckedChangeListener { _, v -> f(v) } })
        }

        root.addView(label("Ellery", 38f, pal.text))
        root.addView(label("Find your customers in Meta Business Suite", 16f, pal.sub).apply { setPadding(0, dp(2), 0, dp(18)) })
        root.addView(row(
            pill("Start bubble", true) {
                when {
                    !Api.paired(this) -> { status = "Paste and save your code first."; build() }
                    !Settings.canDrawOverlays(this) -> { status = "Allow display over other apps first."; build() }
                    else -> { val i = Intent(this, FloatService::class.java); if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i); status = "Bubble started. Open Meta Business Suite."; build() }
                }
            },
            pill("Stop bubble", false) { stopService(Intent(this, FloatService::class.java)); status = "Bubble stopped."; build() }))
        if (status.isNotEmpty()) root.addView(label(status, 14f, acc).apply { setPadding(dp(6), dp(12), 0, 0) })

        root.addView(section("Connect"))
        val code = EditText(this).apply { hint = "Paste the code from the website"; setHintTextColor(pal.sub); setTextColor(pal.text); minLines = 3; gravity = Gravity.TOP
            setPadding(dp(14), dp(12), dp(14), dp(12)); background = Ui.round(pal.pill, dp(18).toFloat()); textSize = 14f * sz }
        root.addView(card().apply {
            addView(label(if (Api.paired(this@MainActivity)) "Paired. Paste a new code to replace it." else "On the PC open your site's Phone app page and make a code.", 15f, pal.sub).apply { setPadding(0, 0, 0, dp(12)) })
            addView(code)
            addView(pill("Save code", false) { status = if (Api.save(this@MainActivity, code.text.toString())) "Paired." else "That code is not valid."; build() },
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        })

        root.addView(section("Permissions"))
        root.addView(card().apply {
            addView(label("Show the bubble over other apps", 17f, pal.text))
            addView(pill("Allow display over apps", false) { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }.apply { setPadding(dp(16), dp(14), dp(16), dp(14)) },
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10); bottomMargin = dp(18) })
            addView(label("Type the name for me (optional)", 17f, pal.text))
            addView(label("Turn on \"Ellery Finder auto-type\". Without it the name is copied and you paste it.", 13f, pal.sub).apply { setPadding(0, dp(2), 0, 0) })
            addView(pill("Open accessibility settings", false) { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }.apply { setPadding(dp(16), dp(14), dp(16), dp(14)) },
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        })

        root.addView(section("Settings"))
        root.addView(card().apply {
            addView(label("Theme", 17f, pal.text).apply { setPadding(0, 0, 0, dp(10)) })
            val names = listOf("Black", "Glass dark", "Glass light")
            addView(row(*names.mapIndexed { i, n -> pill(n, Ui.theme(this@MainActivity) == i) { Ui.setTheme(this@MainActivity, i); build() } }.toTypedArray()))
            addView(label("Color", 17f, pal.text).apply { setPadding(0, dp(22), 0, dp(10)) })
            addView(LinearLayout(this@MainActivity).apply {
                Ui.colors.forEachIndexed { i, c ->
                    addView(View(this@MainActivity).apply {
                        background = android.graphics.drawable.GradientDrawable().apply { shape = android.graphics.drawable.GradientDrawable.OVAL; setColor(c)
                            if (Ui.color(this@MainActivity) == i) setStroke(dp(4), pal.text) }
                        setOnClickListener { Ui.setColor(this@MainActivity, i); build() } }, LinearLayout.LayoutParams(dp(48), dp(48)).apply { rightMargin = dp(14) })
                }
            })
            addView(toggle("Bigger text", Ui.big(this@MainActivity)) { Ui.setBig(this@MainActivity, it); build() })
            addView(toggle("Vibrate on tap", Ui.vibrate(this@MainActivity)) { Ui.setVibrate(this@MainActivity, it) })
            addView(toggle("Search by first and last name only", Ui.flag(this@MainActivity, "short", true)) { Ui.setFlag(this@MainActivity, "short", it) })
            addView(toggle("Type the name when I tap it", Ui.flag(this@MainActivity, "auto", true)) { Ui.setFlag(this@MainActivity, "auto", it) })
            addView(toggle("Copy the order message when I tap a name", Ui.flag(this@MainActivity, "msg", true)) { Ui.setFlag(this@MainActivity, "msg", it) })
        })

        root.addView(section("Order message"))
        val tpl = EditText(this).apply { setText(Ui.template(this@MainActivity)); setTextColor(pal.text); minLines = 8; gravity = Gravity.TOP
            setPadding(dp(14), dp(12), dp(14), dp(12)); background = Ui.round(pal.pill, dp(18).toFloat()); textSize = 13f * sz }
        root.addView(card().apply {
            addView(label("Copied when you tap a name. {total} becomes the customer's item total.", 13f, pal.sub).apply { setPadding(0, 0, 0, dp(10)) })
            addView(tpl)
            addView(row(
                pill("Save message", true) { Ui.setTemplate(this@MainActivity, tpl.text.toString()); status = "Message saved."; build() },
                pill("Original", false) { Ui.setTemplate(this@MainActivity, Ui.DEFAULT_TPL); status = "Original message restored."; build() }),
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        })
        setContentView(ScrollView(this).apply { setBackgroundColor(pal.bg); addView(root) })
    }
}
