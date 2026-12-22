package com.ellery.finder

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 64, 48, 48) }
        fun text(t: String, sz: Float = 15f) = TextView(this).apply { this.text = t; textSize = sz; setPadding(0, 12, 0, 12) }
        fun btn(t: String, f: () -> Unit) = Button(this).apply { text = t; setOnClickListener { f() } }
        val status = text("")
        val code = EditText(this).apply { hint = "Paste the code from your website (Connect the Finder app page)"; minLines = 3 }
        box.addView(text("Ellery Finder", 24f))
        box.addView(text("1. On the PC open  your-site/app_link.php  and make a code. Paste it here."))
        box.addView(code)
        box.addView(btn("Save code") { status.text = if (Api.save(this, code.text.toString())) "Paired." else "That code is not valid."; code.setText("") })
        box.addView(text("2. Let the bubble show over other apps."))
        box.addView(btn("Allow display over other apps") { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) })
        box.addView(text("3. (Optional) Turn on \"Ellery Finder auto-type\" so the name types itself. Without it the name is copied and you paste."))
        box.addView(btn("Open accessibility settings") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) })
        box.addView(text("4. Start, then open Meta Business Suite."))
        box.addView(btn("Start bubble") {
            when {
                !Api.paired(this) -> status.text = "Paste and save your code first."
                !Settings.canDrawOverlays(this) -> status.text = "Allow display over other apps first."
                else -> { val i = Intent(this, FloatService::class.java); if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i); status.text = "Bubble started." }
            }
        })
        box.addView(btn("Stop bubble") { stopService(Intent(this, FloatService::class.java)) })
        box.addView(status)
        setContentView(ScrollView(this).apply { addView(box) })
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
    }
}
