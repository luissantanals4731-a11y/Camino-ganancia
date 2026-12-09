package com.caminoganancia.copiloto

object OfferParser {
    private val NUM = """\d[\d.,]*"""
    private val money1 = Regex("""(?:RD\$|S/\.?|US\$|MX\$|COP|\$|€)\s*($NUM)""", RegexOption.IGNORE_CASE)
    private val money2 = Regex("""($NUM)\s*(?:RD\$|MXN|COP|USD|PEN|DOP|\$)""", RegexOption.IGNORE_CASE)
    private val minKm = Regex("""(\d+)\s*min[^\d|]{0,8}\(?\s*(\d+(?:[.,]\d+)?)\s*(km|m)\b""", RegexOption.IGNORE_CASE)
    private val kmMin = Regex("""(\d+(?:[.,]\d+)?)\s*(km|m)\b[^\d|]{0,8}\(?\s*(\d+)\s*min""", RegexOption.IGNORE_CASE)
    private val kmOnly = Regex("""(\d+(?:[.,]\d+)?)\s*(km|m)\b""", RegexOption.IGNORE_CASE)
    private val minOnly = Regex("""(\d+)\s*min""", RegexOption.IGNORE_CASE)
    private val rating = Regex("""(\d[.,]\d{1,2})\s*[★⭐]""")

    fun num(s: String): Double? {
        var t = s.trim().trimEnd('.', ',')
        val c = t.lastIndexOf(','); val d = t.lastIndexOf('.')
        t = when {
            c >= 0 && d >= 0 -> if (c > d) t.replace(".", "").replace(',', '.') else t.replace(",", "")
            c >= 0 -> if (t.length - c - 1 == 3 && c <= 3) t.replace(",", "") else t.replace(',', '.')
            d >= 0 -> if (t.length - d - 1 == 3 && d <= 3 && t.count { it == '.' } >= 1 && t.substringBefore('.').toIntOrNull() != 0) t.replace(".", "") else t
            else -> t
        }
        return t.toDoubleOrNull()
    }

    private fun km(v: String, unit: String): Double? =
        num(v)?.let { if (unit.equals("m", true)) it / 1000.0 else it }

    fun parse(texts: List<String>): Offer? {
        val all = texts.joinToString(" | ")
        val fare = texts.flatMap { t ->
            (money1.findAll(t) + money2.findAll(t)).mapNotNull { num(it.groupValues[1]) }.toList()
        }.filter { it > 0 }.maxOrNull() ?: return null

        data class P(val idx: Int, val min: Double, val km: Double)
        val pairs = mutableListOf<P>()
        minKm.findAll(all).forEach { m ->
            val k = km(m.groupValues[2], m.groupValues[3]) ?: return@forEach
            pairs += P(m.range.first, m.groupValues[1].toDouble(), k) }
        kmMin.findAll(all).forEach { m ->
            val k = km(m.groupValues[1], m.groupValues[2]) ?: return@forEach
            pairs += P(m.range.first, m.groupValues[3].toDouble(), k) }
        pairs.sortBy { it.idx }

        val rt = rating.find(all)?.let { num(it.groupValues[1]) } ?: 5.0
        if (pairs.size >= 2) return Offer(fare, pairs[0].km, pairs[0].min, pairs[1].km, pairs[1].min, rt)
        if (pairs.size == 1) return Offer(fare, 0.0, 0.0, pairs[0].km, pairs[0].min, rt)

        val kms = kmOnly.findAll(all).mapNotNull { km(it.groupValues[1], it.groupValues[2]) }.toList()
        val mins = minOnly.findAll(all).map { it.groupValues[1].toDouble() }.toList()
        if (kms.isEmpty()) return null
        return if (kms.size >= 2) Offer(fare, kms[0], mins.getOrElse(0) { 0.0 }, kms[1], mins.getOrElse(1) { 0.0 }, rt)
        else Offer(fare, 0.0, 0.0, kms[0], mins.getOrElse(0) { 0.0 }, rt)
    }
}
