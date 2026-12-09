package com.caminoganancia.copiloto

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.LinearLayout
import android.widget.TextView

class OfferService : AccessibilityService() {
    companion object {
        @Volatile var instance: OfferService? = null
        @Volatile var lastDump: String = "(aún no se ha leído nada de Uber/DiDi/InDrive/Cabify)"
        val KEYS = mapOf("ubercab" to "Uber", "didi" to "DiDi", "indriver" to "InDrive", "cabify" to "Cabify")
    }

    private val ui = Handler(Looper.getMainLooper())
    private var view: LinearLayout? = null
    private var lastRun = 0L
    private var lastSig = ""
    private val hideTask = Runnable { hide() }
    private lateinit var cfg: Settings

    override fun onServiceConnected() { instance = this; cfg = Settings(this) }
    override fun onDestroy() { hide(); instance = null; super.onDestroy() }
    override fun onInterrupt() {}

    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        val pkg = e.packageName?.toString() ?: return
        val platform = KEYS.entries.firstOrNull { pkg.lowercase().contains(it.key) }?.value
        if (platform == null) {
            if (pkg != packageName && !pkg.contains("systemui") && !pkg.contains("inputmethod")) hide()
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastRun < 300) return
        lastRun = now
        val texts = mutableListOf<String>()
        e.source?.let { collect(it, texts, 0) }
        try {
            for (w in windows) {
                val r = w.root ?: continue
                if (r.packageName?.toString() == pkg) collect(r, texts, 0)
            }
        } catch (_: Exception) {}
        if (texts.isEmpty()) return
        lastDump = "[$platform / $pkg]\n" + texts.joinToString("\n")
        val offer = OfferParser.parse(texts) ?: return
        val sig = "${offer.fare}|${offer.pickupKm}|${offer.tripKm}|${offer.pickupMin}|${offer.tripMin}"
        if (sig == lastSig && view != null) { ui.removeCallbacks(hideTask); ui.postDelayed(hideTask, 15000); return }
        lastSig = sig
        show(Evaluator.evaluate(offer, cfg), platform)
    }

    private fun collect(n: AccessibilityNodeInfo?, out: MutableList<String>, depth: Int) {
        if (n == null || depth > 40 || out.size > 400) return
        n.text?.toString()?.takeIf { it.isNotBlank() }?.let { out += it }
        n.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let { out += it }
        for (i in 0 until n.childCount) collect(n.getChild(i), out, depth + 1)
    }

    fun showTest() {
        cfg = Settings(this)
        show(Evaluator.evaluate(Offer(9.0, 1.2, 4.0, 6.5, 14.0, 4.9), cfg), "InDrive")
    }

    private fun show(v: Verdict, platform: String) {
        ui.post {
            hide()
            val d = resources.displayMetrics.density
            val bg = when (v.status) { "green" -> 0xF0047857.toInt(); "yellow" -> 0xF0B45309.toInt(); else -> 0xF0B91C1C.toInt() }
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding((14 * d).toInt(), (10 * d).toInt(), (14 * d).toInt(), (10 * d).toInt())
                background = GradientDrawable().apply { setColor(bg); cornerRadius = 16 * d }
            }
            fun tv(t: String, sp: Float, bold: Boolean = false) = TextView(this).apply {
                text = t; textSize = sp; setTextColor(Color.WHITE)
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            box.addView(tv("${v.badge} · ${v.title}", 17f, true))
            box.addView(tv("Neto/km ${cfg.money(v.netPerKm)}   Neto/h ${cfg.money(v.netPerHour)}", 14f))
            box.addView(tv("Ganancia neta: ${cfg.money(v.netProfit)}", 14f, true))
            v.reasons.firstOrNull()?.let { box.addView(tv(it, 12f)) }
            if (platform == "InDrive" && v.status != "green")
                box.addView(tv("Contraoferta ideal: ${cfg.money(v.counterFare)}", 14f, true))
            val lp = WindowManager.LayoutParams(
                (resources.displayMetrics.widthPixels - 24 * d).toInt(), WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; y = (48 * d).toInt() }
            (getSystemService(WINDOW_SERVICE) as WindowManager).addView(box, lp)
            view = box
            ui.postDelayed(hideTask, 15000)
        }
    }

    private fun hide() {
        ui.removeCallbacks(hideTask)
        view?.let { runCatching { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) } }
        view = null; lastSig = ""
    }
}
