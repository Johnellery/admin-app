package com.ellery.finder

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.view.*
import android.widget.*

class FloatService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var bubble: TextView
    private lateinit var panel: LinearLayout
    private lateinit var list: LinearLayout
    private lateinit var title: TextView
    private lateinit var adminRow: LinearLayout
    private val ui = Handler(Looper.getMainLooper())
    private var admin = ""
    private var customers: List<Customer> = emptyList()
    private val prefs by lazy { getSharedPreferences("done", MODE_PRIVATE) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private val type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    private val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val ch = "finder"
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(NotificationChannel(ch, "Finder bubble", NotificationManager.IMPORTANCE_LOW))
        startForeground(1, Notification.Builder(this, ch).setContentTitle("Ellery Finder is running").setSmallIcon(android.R.drawable.ic_menu_search).build())
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        buildBubble(); buildPanel(); loadAdmins()
    }

    private fun round(c: Int, r: Int) = GradientDrawable().apply { setColor(c); cornerRadius = dp(r).toFloat() }

    private fun buildBubble() {
        bubble = TextView(this).apply { text = "🔍"; textSize = 24f; gravity = Gravity.CENTER; background = round(Ui.accent(this@FloatService), 30) }
        val lp = WindowManager.LayoutParams(dp(56), dp(56), type, flags, PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START; x = dp(8); y = dp(240) }
        var sx = 0f; var sy = 0f; var ox = 0; var oy = 0; var moved = false
        bubble.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; ox = lp.x; oy = lp.y; moved = false }
                MotionEvent.ACTION_MOVE -> { if (Math.abs(e.rawX - sx) + Math.abs(e.rawY - sy) > dp(8)) moved = true
                    lp.x = ox + (e.rawX - sx).toInt(); lp.y = oy + (e.rawY - sy).toInt(); wm.updateViewLayout(bubble, lp) }
                MotionEvent.ACTION_UP -> if (!moved) panel.visibility = if (panel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            }
            true
        }
        wm.addView(bubble, lp)
    }

    private fun buildPanel() {
        panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = round(Ui.pal(this@FloatService).panel, 56); setPadding(dp(10), dp(8), dp(10), dp(8)); visibility = View.GONE; elevation = 12f }
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        title = TextView(this).apply { text = "Pick an admin"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Ui.pal(this@FloatService).text) }
        fun small(t: String, f: () -> Unit) = TextView(this).apply { text = t; textSize = 13f; setPadding(dp(10), dp(6), dp(10), dp(6)); setTextColor(Ui.accent(this@FloatService)); setOnClickListener { f() } }
        top.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(small("Reset ✓") { if (admin.isNotEmpty()) { prefs.edit().remove(admin).apply(); render() } })
        top.addView(small("Hide") { panel.visibility = View.GONE })
        adminRow = LinearLayout(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        panel.addView(top); panel.addView(HorizontalScrollView(this).apply { addView(adminRow) })
        panel.addView(ScrollView(this).apply { addView(list) }, LinearLayout.LayoutParams(-1, 0, 1f))
        val h = (resources.displayMetrics.heightPixels * 0.42).toInt()
        wm.addView(panel, WindowManager.LayoutParams(-1, h, type, flags, PixelFormat.TRANSLUCENT).apply { gravity = Gravity.BOTTOM; x = 0 ; horizontalMargin = 0.02f })
    }

    private var chip: View? = null
    private fun hideChip() { chip?.let { runCatching { wm.removeView(it) } }; chip = null }

    /** A draggable box with the name. Drop it on the search bar (or tap it) and the name is typed there. */
    private fun showChip(name: String) {
        hideChip()
        val v = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; background = round(Ui.accent(this@FloatService), 40); setPadding(dp(16), dp(10), dp(6), dp(10)); elevation = 14f }
        val label = TextView(this).apply { text = "⠿  $name"; textSize = 17f; setTextColor(Color.WHITE); maxWidth = dp(240); maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END }
        val close = TextView(this).apply { text = "✕"; textSize = 17f; setTextColor(Color.WHITE); setPadding(dp(14), dp(4), dp(12), dp(4)); setOnClickListener { hideChip() } }
        v.addView(label); v.addView(close)
        val lp = WindowManager.LayoutParams(-2, -2, type, flags, PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START; x = dp(24); y = dp(150) }
        var sx = 0f; var sy = 0f; var ox = 0; var oy = 0; var moved = false
        label.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; ox = lp.x; oy = lp.y; moved = false }
                MotionEvent.ACTION_MOVE -> { if (Math.abs(e.rawX - sx) + Math.abs(e.rawY - sy) > dp(8)) moved = true
                    lp.x = ox + (e.rawX - sx).toInt(); lp.y = oy + (e.rawY - sy).toInt(); wm.updateViewLayout(v, lp) }
                MotionEvent.ACTION_UP -> {
                    val t = AutoType.me
                    val ok = if (moved) t?.typeAt(e.rawX.toInt(), e.rawY.toInt(), name) == true else t?.type(name) == true
                    if (Ui.vibrate(this)) (getSystemService(VIBRATOR_SERVICE) as android.os.Vibrator).vibrate(30)
                    if (ok) { Toast.makeText(this, "Typed", Toast.LENGTH_SHORT).show(); hideChip() }
                    else Toast.makeText(this, "Tap the search bar first, then drop it there (or paste: the name is copied)", Toast.LENGTH_LONG).show()
                }
            }
            true
        }
        wm.addView(v, lp); chip = v
    }

    private fun bg(block: () -> Unit, fail: (String) -> Unit) = Thread {
        try { block() } catch (e: Exception) { ui.post { fail(e.message ?: "Network error") } }
    }.start()

    private fun loadAdmins() = bg({
        val a = Api.get(this, "action=admins").getJSONArray("admins")
        ui.post {
            adminRow.removeAllViews()
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                adminRow.addView(TextView(this).apply { text = "${o.getString("label")} (${o.getInt("orders")})"; textSize = 14f; setTextColor(Color.WHITE); setPadding(dp(14), dp(8), dp(14), dp(8)); background = round(Ui.accent(this@FloatService), 40); setOnClickListener { pick(o.getString("key")) } }, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(8); topMargin = dp(4); bottomMargin = dp(4) })
            }
            title.text = "Pick an admin"
        }
    }, { title.text = it })

    private fun pick(key: String) { admin = key; title.text = "Loading…"
        bg({ val c = Api.customers(this, key); ui.post { customers = c; render() } }, { title.text = it }) }

    private fun done() = prefs.getStringSet(admin, emptySet()) ?: emptySet()

    private fun render() {
        list.removeAllViews(); val d = done()
        title.text = "$admin – ${d.size}/${customers.size} done"
        customers.forEachIndexed { i, c ->
            val key = "${c.no}|${c.search}"
            list.addView(TextView(this).apply {
                text = (if (key in d) "✓  " else "") + c.search + (if (c.name.isNotBlank() && c.name != c.search) "  · ${c.name}" else "")
                textSize = if (Ui.big(this@FloatService)) 19f else 16f; setPadding(dp(8), dp(11), dp(8), dp(11)); setTextColor(if (key in d) Ui.pal(this@FloatService).sub else Ui.pal(this@FloatService).text)
                if (key in d) paintFlags = paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                setOnClickListener {
                    (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("name", c.search))
                    if (Ui.vibrate(this@FloatService)) (getSystemService(VIBRATOR_SERVICE) as android.os.Vibrator).vibrate(30)
                    showChip(c.search); panel.visibility = View.GONE
                    prefs.edit().putStringSet(admin, HashSet(done()).apply { add(key) }).apply(); render()
                }
            })
        }
    }

    override fun onDestroy() { hideChip(); runCatching { wm.removeView(bubble); wm.removeView(panel) }; super.onDestroy() }
}
