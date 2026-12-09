package com.caminoganancia.copiloto

object OfferParser {
    private val NUM = """\d[\d.,]*"""
    private val money1 = Regex("""(?:RD\$|DOP|S/\.?|US\$|MX\$|COP|\$|€)\s*($NUM)""", RegexOption.IGNORE_CASE)
    private val money2 = Regex("""($NUM)\s*(?:RD\$|MXN|COP|USD|PEN|DOP|\$)""", RegexOption.IGNORE_CASE)
    private val accept = Regex("""aceptar[^\d]{0,12}($NUM)""", RegexOption.IGNORE_CASE)
    private val minKm = Regex("""(\d+)\s*min[^\d]{0,8}(\d+(?:[.,]\d+)?)\s*(km|m)\b""", RegexOption.IGNORE_CASE)
    private val kmMin = Regex("""(\d+(?:[.,]\d+)?)\s*(km|m)\b[^\d]{0,8}(\d+)\s*min""", RegexOption.IGNORE_CASE)
    private val kmOnly = Regex("""(\d+(?:[.,]\d+)?)\s*(km|m)\b""", RegexOption.IGNORE_CASE)
    private val minOnly = Regex("""(\d+)\s*min""", RegexOption.IGNORE_CASE)
    private val rating = Regex("""(\d[.,]\d{1,2})\s*[★⭐]""")
    private val ratingOnly = Regex("""\d[.,]\d{1,2}""")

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
        val fare = texts.firstNotNullOfOrNull { t -> accept.find(t)?.let { num(it.groupValues[1]) } }
            ?: texts.flatMap { t ->
                (money1.findAll(t) + money2.findAll(t)).mapNotNull { num(it.groupValues[1]) }.toList()
            }.firstOrNull { it > 0 }
            ?: return null

        var pairs = minKm.findAll(all).mapNotNull { m ->
            km(m.groupValues[2], m.groupValues[3])?.let { Pair(m.groupValues[1].toDouble(), it) }
        }.toList()
        if (pairs.size < 2) {
            val alt = kmMin.findAll(all).mapNotNull { m ->
                km(m.groupValues[1], m.groupValues[2])?.let { Pair(m.groupValues[3].toDouble(), it) }
            }.toList()
            if (alt.size > pairs.size) pairs = alt
        }

        val rt = rating.find(all)?.let { num(it.groupValues[1]) }
            ?: texts.firstNotNullOfOrNull { t ->
                val s = t.trim()
                if (ratingOnly.matches(s)) num(s) else null
            }?.takeIf { it in 1.0..5.0 }
            ?: 5.0

        if (pairs.size >= 2) return Offer(fare, pairs[0].second, pairs[0].first, pairs[1].second, pairs[1].first, rt)
        if (pairs.size == 1) return Offer(fare, 0.0, 0.0, pairs[0].second, pairs[0].first, rt)

        val kms = kmOnly.findAll(all).mapNotNull { km(it.groupValues[1], it.groupValues[2]) }.toList()
        val mins = minOnly.findAll(all).map { it.groupValues[1].toDouble() }.toList()
        if (kms.isEmpty()) return null
        return if (kms.size >= 2) Offer(fare, kms[0], mins.getOrElse(0) { 0.0 }, kms[1], mins.getOrElse(1) { 0.0 }, rt)
        else Offer(fare, 0.0, 0.0, kms[0], mins.getOrElse(0) { 0.0 }, rt)
    }
}
