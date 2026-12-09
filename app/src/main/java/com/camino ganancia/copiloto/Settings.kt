package com.caminoganancia.copiloto

import android.content.Context

class Settings(ctx: Context) {
    private val p = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE)
    var symbol: String
        get() = p.getString("symbol", "$") ?: "$"
        set(v) = p.edit().putString("symbol", v).apply()
    var minPerKm: Float
        get() = p.getFloat("minPerKm", 0.80f); set(v) = p.edit().putFloat("minPerKm", v).apply()
    var minPerHour: Float
        get() = p.getFloat("minPerHour", 15f); set(v) = p.edit().putFloat("minPerHour", v).apply()
    var opCostPerKm: Float
        get() = p.getFloat("opCostPerKm", 0.22f); set(v) = p.edit().putFloat("opCostPerKm", v).apply()
    var minRating: Float
        get() = p.getFloat("minRating", 4.70f); set(v) = p.edit().putFloat("minRating", v).apply()
    fun money(x: Double) = symbol + String.format("%.2f", x)
}
