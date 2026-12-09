package com.caminoganancia.copiloto

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import android.text.InputType
import android.widget.*

class MainActivity : Activity() {
    private lateinit var cfg: Settings
    private val fields = linkedMapOf<String, EditText>()
    private lateinit var dump: TextView

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        cfg = Settings(this)
        val d = resources.displayMetrics.density
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding((16 * d).toInt(), (24 * d).toInt(), (16 * d).toInt(), (24 * d).toInt()) }
        fun label(t: String) = TextView(this).apply { text = t; textSize = 14f; setPadding(0, (10 * d).toInt(), 0, 0) }
        fun field(key: String, title: String, value: String, number: Boolean = true) {
            col.addView(label(title))
            val e = EditText(this).apply { setText(value); if (number) inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL }
            fields[key] = e; col.addView(e)
        }
        col.addView(TextView(this).apply { text = "Camino a La ganancia"; textSize = 22f })
        col.addView(TextView(this).apply { text = "Copiloto de rentabilidad flotante para Uber, DiDi, InDrive y Cabify" ; textSize = 13f })
        field("symbol", "Símbolo de moneda", cfg.symbol, false)
        field("minPerKm", "Meta neta por km", cfg.minPerKm.toString())
        field("minPerHour", "Meta neta por hora", cfg.minPerHour.toString())
        field("opCostPerKm", "Costo operativo por km", cfg.opCostPerKm.toString())
        field("minRating", "Calificación mínima del pasajero", cfg.minRating.toString())
        fun btn(t: String, a: () -> Unit) = Button(this).apply { text = t; setOnClickListener { a() } }.also { col.addView(it) }
        btn("Guardar metas") { save(); toast("Guardado") }
        btn("1. Activar servicio (Accesibilidad)") { startActivity(Intent(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS)) }
        btn("2. Probar semáforo flotante") {
            save()
            val s = OfferService.instance
            if (s == null) toast("Primero activa el servicio en Accesibilidad") else s.showTest()
        }
        btn("Ver lo que lee la app") { dump.text = OfferService.lastDump }
        dump = TextView(this).apply { textSize = 11f; setTextIsSelectable(true) }
        col.addView(dump)
        setContentView(ScrollView(this).apply { addView(col) })
    }

    private fun save() {
        fun f(k: String, def: Float) = fields[k]!!.text.toString().replace(',', '.').toFloatOrNull() ?: def
        cfg.symbol = fields["symbol"]!!.text.toString().ifBlank { "$" }
        cfg.minPerKm = f("minPerKm", cfg.minPerKm); cfg.minPerHour = f("minPerHour", cfg.minPerHour)
        cfg.opCostPerKm = f("opCostPerKm", cfg.opCostPerKm); cfg.minRating = f("minRating", cfg.minRating)
    }
    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_SHORT).show()
}
