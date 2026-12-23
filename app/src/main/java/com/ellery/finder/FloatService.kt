package com.ellery.finder

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.*

class FloatService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var bubble: TextView
    private lateinit var panel: LinearLayout
    private lateinit var list: LinearLayout
    private lateinit var title: TextView
    private lateinit var warn: TextView
    private var closedAt = 0L
    private var current: Customer? = null          // the customer picked last: the message button uses it
    private lateinit var stack: LinearLayout         // bubble + Next + Message, dragged together
    private lateinit var adminRow: LinearLayout
    val ui = Handler(Looper.getMainLooper())
    private var admin = ""
    private var customers: List<Customer> = emptyList()
    private val prefs by lazy { getSharedPreferences("done", MODE_PRIVATE) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private val type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    private val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS

    override fun onBind(i: Intent?): IBinder? = null

    companion object {
        var me: FloatService? = null
        fun deliver(c: Customer) { me?.let { s -> s.ui.postDelayed({ s.use(c, null) }, 700) } }   // wait for Meta to come back to the front
        fun say(t: String) { me?.let { s -> s.ui.post { Toast.makeText(s, t, Toast.LENGTH_LONG).show() } } }
    }

    override fun onCreate() {
        super.onCreate()
        val ch = "finder"
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(NotificationChannel(ch, "Finder bubble", NotificationManager.IMPORTANCE_LOW))
        startForeground(1, Notification.Builder(this, ch).setContentTitle("Ellery Finder is running").setSmallIcon(android.R.drawable.ic_menu_search).build())
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        me = this
        buildBubble(); buildPanel(); loadAdmins()
    }

    private fun round(c: Int, r: Int) = GradientDrawable().apply { setColor(c); cornerRadius = dp(r).toFloat() }

    /** A tap outside the list already closed it a moment ago, so the tap on the bubble must not open it again. */
    private fun togglePanel() {
        if (SystemClock.uptimeMillis() - closedAt < 600) return
        if (panel.visibility == View.VISIBLE) { panel.visibility = View.GONE; return }
        warn.visibility = if (AutoType.me == null) View.VISIBLE else View.GONE
        panel.visibility = View.VISIBLE
    }

    /** ▶ : the next name not done yet, typed into the search box, with its message copied. */
    private fun next() {
        if (admin.isEmpty() || customers.isEmpty()) { Toast.makeText(this, "Open the list and pick an admin first.", Toast.LENGTH_SHORT).show(); return }
        val d = done()
        val c = customers.firstOrNull { "${it.no}|${it.search}" !in d }
        if (c == null) { Toast.makeText(this, "All done for this admin.", Toast.LENGTH_SHORT).show(); return }
        use(c, "${c.no}|${c.search}")
        Toast.makeText(this, "Next: ${Ui.term(this, c.search)}", Toast.LENGTH_SHORT).show()
    }

    /** ✉ : after opening the chat, types that customer's order message into the message box. It never presses Send. */
    private fun typeMessage() {
        val c = current ?: run { Toast.makeText(this, "Pick a customer first.", Toast.LENGTH_SHORT).show(); return }
        val m = Ui.message(this, c.total)
        clip(m)
        if (AutoType.me?.type(m) == true) Toast.makeText(this, "Message added for ${Ui.term(this, c.search)}. Check it, then press Send.", Toast.LENGTH_LONG).show()
        else Toast.makeText(this, "Message copied. Tap the message box, then press ✉ again or paste.", Toast.LENGTH_LONG).show()
    }

    private fun buildBubble() {
        bubble = TextView(this).apply { text = "🔍"; textSize = 24f; gravity = Gravity.CENTER; background = round(Ui.accent(this@FloatService), 30) }
        val lp = WindowManager.LayoutParams(-2, -2, type, flags, PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START; x = dp(8); y = dp(240) }
        var sx = 0f; var sy = 0f; var ox = 0; var oy = 0; var moved = false
        bubble.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; ox = lp.x; oy = lp.y; moved = false }
                MotionEvent.ACTION_MOVE -> { if (Math.abs(e.rawX - sx) + Math.abs(e.rawY - sy) > dp(8)) moved = true
                    lp.x = ox + (e.rawX - sx).toInt(); lp.y = oy + (e.rawY - sy).toInt(); wm.updateViewLayout(stack, lp) }
                MotionEvent.ACTION_UP -> if (!moved) togglePanel()
            }
            true
        }
        stack = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        fun mini(t: String, f: () -> Unit) = TextView(this).apply { text = t; textSize = 20f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = round(Ui.accent(this@FloatService), 30); alpha = 0.92f; setOnClickListener { f() } }
        fun small() = LinearLayout.LayoutParams(dp(46), dp(46)).apply { topMargin = dp(8) }
        stack.addView(bubble, LinearLayout.LayoutParams(dp(56), dp(56)))
        stack.addView(mini("▶") { next() }, small())
        stack.addView(mini("✉") { typeMessage() }, small())
        wm.addView(stack, lp)
    }

    private fun buildPanel() {
        panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = round(Ui.pal(this@FloatService).panel, 26); setPadding(dp(16), dp(12), dp(16), dp(12)); visibility = View.GONE; elevation = 12f }
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        title = TextView(this).apply { text = "Pick an admin"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Ui.pal(this@FloatService).text) }
        fun small(t: String, f: () -> Unit) = TextView(this).apply { text = t; textSize = 13f; setPadding(dp(10), dp(6), dp(10), dp(6)); setTextColor(Ui.accent(this@FloatService)); setOnClickListener { f() } }
        top.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(small("Scan QR") { panel.visibility = View.GONE; startActivity(Intent(this, ScanActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)) })
        top.addView(small("Reset ✓") { if (admin.isNotEmpty()) { prefs.edit().remove(admin).apply(); render() } })
        top.addView(small("Hide") { panel.visibility = View.GONE })
        adminRow = LinearLayout(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        warn = TextView(this).apply { text = "Auto-type is OFF. Tap here to turn it on."; textSize = 13f; setTextColor(Color.WHITE); visibility = View.GONE
            setPadding(dp(12), dp(8), dp(12), dp(8)); background = round(0xFFE07B00.toInt(), 14)
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
        panel.addView(top); panel.addView(warn, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        panel.addView(HorizontalScrollView(this).apply { addView(adminRow) })
        panel.addView(ScrollView(this).apply { addView(list) }, LinearLayout.LayoutParams(-1, 0, 1f))
        val h = (resources.displayMetrics.heightPixels * 0.46).toInt()
        // a touch anywhere outside the list closes it (the touch still reaches the app underneath)
        panel.setOnTouchListener { _, e -> if (e.action == MotionEvent.ACTION_OUTSIDE && panel.visibility == View.VISIBLE) { panel.visibility = View.GONE; closedAt = SystemClock.uptimeMillis() }; false }
        wm.addView(panel, WindowManager.LayoutParams(resources.displayMetrics.widthPixels - dp(24), h, type, flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH, PixelFormat.TRANSLUCENT).apply { gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; y = dp(12) })
    }

    private fun clip(t: String) = (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("text", t))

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
                    if (Ui.vibrate(this)) (getSystemService(VIBRATOR_SERVICE) as android.os.Vibrator).vibrate(30)
                    if (t == null) Toast.makeText(this, "Auto-type is OFF. Open the Ellery app > Open accessibility settings > turn on Ellery Finder auto-type. The name is copied, so you can paste it now.", Toast.LENGTH_LONG).show()
                    else {
                        val ok = if (moved) t.typeAt(e.rawX.toInt(), e.rawY.toInt(), name) else t.type(name)
                        if (ok) { Toast.makeText(this, "Typed", Toast.LENGTH_SHORT).show(); hideChip() }
                        else Toast.makeText(this, "Could not find a text box. Tap the search bar so the cursor shows, then drop it again (the name is copied).", Toast.LENGTH_LONG).show()
                    }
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
        val resp = Api.get(this, "action=admins"); val a = resp.getJSONArray("admins")
        ui.post {
            adminRow.removeAllViews()
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                val n = o.getInt("orders")
                adminRow.addView(TextView(this).apply { text = "${o.getString("label")} ($n)"; textSize = 14f; setTextColor(Color.WHITE); setPadding(dp(14), dp(8), dp(14), dp(8)); background = round(Ui.accent(this@FloatService), 40)
                    alpha = if (n == 0) 0.45f else 1f; setOnClickListener { pick(o.getString("key")) } }, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(8); topMargin = dp(4); bottomMargin = dp(4) })
            }
            title.text = if (resp.optBoolean("ready", true)) "Pick an admin" else "Run Distribute to admins on the PC first"
        }
    }, { title.text = it })

    private fun pick(key: String) { admin = key; title.text = "Loading…"
        bg({ val c = Api.customers(this, key); ui.post { customers = c; render() } }, { title.text = it }) }

    private fun done() = prefs.getStringSet(admin, emptySet()) ?: emptySet()

    /** Type the name into the search box and copy the order message. Used by a tap on a name and by a scanned waybill QR. */
    private fun use(c: Customer, key: String?) {
        current = c
                val term = Ui.term(this@FloatService, c.search)
                val t = AutoType.me
                val msg = Ui.flag(this@FloatService, "msg", true)
                if (Ui.vibrate(this@FloatService)) (getSystemService(VIBRATOR_SERVICE) as android.os.Vibrator).vibrate(30)
                // the order message goes on the clipboard; the name is typed straight into the search box (no dragging)
                if (t != null && Ui.flag(this@FloatService, "auto", true)) {
                    if (msg) clip(Ui.message(this@FloatService, c.total))
                    if (t.type(term)) Toast.makeText(this@FloatService, if (msg) "Typed. Order message copied." else "Typed", Toast.LENGTH_SHORT).show()
                    else { showChip(term); panel.visibility = View.GONE; Toast.makeText(this@FloatService, "Tap the search bar first, or drop the blue box on it.", Toast.LENGTH_LONG).show() }
                } else {
                    clip(term)
                    Toast.makeText(this@FloatService, if (t == null) "Auto-type is off: name copied. Paste it in the search box." else "Name copied. Paste it in the search box.", Toast.LENGTH_LONG).show()
                }
                if (key != null) { prefs.edit().putStringSet(admin, HashSet(done()).apply { add(key) }).apply(); render() }
                }

    private fun render() {
        list.removeAllViews(); val d = done(); val pal = Ui.pal(this); val acc = Ui.accent(this)
        title.text = "$admin  ·  ${d.size} of ${customers.size} done"
        val big = Ui.big(this)
        // names still to do first, finished ones at the bottom
        customers.sortedBy { "${it.no}|${it.search}" in d }.forEach { c ->
            val key = "${c.no}|${c.search}"; val isDone = key in d
            val tile = LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL; setPadding(dp(14), dp(11), dp(14), dp(11))
                background = round(if (isDone) 0x00000000 else pal.pill, 16)
            }
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(this).apply { text = c.search; textSize = if (big) 19f else 16f; setTypeface(null, Typeface.BOLD)
                setTextColor(if (isDone) pal.sub else pal.text); maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END })
            val sub = listOf(if (c.no.isNotBlank()) "No. ${c.no}" else "", "Search: " + Ui.term(this, c.search), if (c.total > 0) "₱" + Ui.message(this, c.total).substringAfter("₱").substringBefore("\n") else "").filter { it.isNotEmpty() }.joinToString("  ·  ")
            if (sub.isNotEmpty()) col.addView(TextView(this).apply { text = sub; textSize = if (big) 14f else 12f; setTextColor(pal.sub); maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END })
            tile.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
            tile.addView(TextView(this).apply { text = "✉"; textSize = 20f; setTextColor(acc); setPadding(dp(12), dp(4), dp(12), dp(4))
                setOnClickListener { clip(Ui.message(this@FloatService, c.total)); Toast.makeText(this@FloatService, "Message copied (total ${Ui.message(this@FloatService, c.total).substringAfter("₱").substringBefore("\n")})", Toast.LENGTH_SHORT).show() } })
            tile.addView(TextView(this).apply { text = if (isDone) "✓" else "›"; textSize = 20f; setTextColor(if (isDone) acc else pal.sub); setPadding(dp(6), 0, 0, 0) })
            tile.setOnClickListener { use(c, key) }
            list.addView(tile, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) })
        }
    }

    override fun onDestroy() { me = null; hideChip(); runCatching { wm.removeView(stack); wm.removeView(panel) }; super.onDestroy() }
}
