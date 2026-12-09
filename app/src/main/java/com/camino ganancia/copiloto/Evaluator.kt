package com.caminoganancia.copiloto

data class Offer(val fare: Double, val pickupKm: Double, val pickupMin: Double,
                 val tripKm: Double, val tripMin: Double, val rating: Double)

data class Verdict(val status: String, val badge: String, val title: String,
                   val netPerKm: Double, val netPerHour: Double, val netProfit: Double,
                   val counterFare: Double, val reasons: List<String>)

object Evaluator {
    fun evaluate(o: Offer, s: Settings): Verdict {
        val totalKm = maxOf(0.1, o.pickupKm + o.tripKm)
        val totalHours = maxOf(1.0, o.pickupMin + o.tripMin) / 60.0
        val opCost = totalKm * s.opCostPerKm
        val net = o.fare - opCost
        val nKm = net / totalKm
        val nHour = net / totalHours
        val counter = maxOf(o.fare, s.minPerKm * totalKm + opCost, s.minPerHour * totalHours + opCost)
        val okKm = nKm >= s.minPerKm
        val okHour = nHour >= s.minPerHour
        val okRating = o.rating >= s.minRating
        val longPickup = o.pickupKm > o.tripKm && o.pickupKm > 2.5
        val r = mutableListOf<String>()
        val st: String; val badge: String; val title: String
        when {
            net <= 0 -> { st = "red"; badge = "¡PELIGRO! PÉRDIDA"; title = "Pierdes dinero"
                r += "El costo (${s.money(opCost)}) supera la tarifa." }
            !okRating -> { st = "red"; badge = "RECHAZAR"; title = "Calificación baja"
                r += "Pasajero ${"%.2f".format(o.rating)}★ (mínimo ${"%.2f".format(s.minRating)}★)." }
            !okKm && !okHour -> { st = "red"; badge = "RECHAZAR"; title = "No cumple tus metas"
                r += "${s.money(nKm)}/km (meta ${s.money(s.minPerKm.toDouble())})."
                r += "${s.money(nHour)}/h (meta ${s.money(s.minPerHour.toDouble())})." }
            !okKm || !okHour || longPickup -> { st = "yellow"; badge = "ZONA GRIS"; title = "Aceptable con reservas"
                if (!okKm) r += "Km bajo: ${s.money(nKm)}/km." else r += "Km ok: ${s.money(nKm)}/km."
                if (!okHour) r += "Hora justa: ${s.money(nHour)}/h." else r += "Hora ok: ${s.money(nHour)}/h."
                if (longPickup) r += "Recogida larga (${"%.1f".format(o.pickupKm)} km)." }
            else -> { st = "green"; badge = "¡ACEPTAR!"; title = "Viaje rentable"
                r += "Supera tus metas por km y por hora." }
        }
        return Verdict(st, badge, title, nKm, nHour, net, counter, r)
    }
}
