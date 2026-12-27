package com.headunit.launcher

import kotlin.math.sqrt

/** Road numbers: which sign they get, and where a road's text holds one. */
internal object RoadSigns {
    enum class Kind { MOTORWAY, FEDERAL, OTHER }

    private val alone = Regex("^\\p{Lu}{1,3}\\.? ?[0-9]{1,5}\\p{L}?$")

    /** "L 353", "A81", "E 41" on their own; not a street name with a number in it. */
    fun isRef(s: String): Boolean = alone.matches(s.trim())

    /** [cls]: the map's own word for the kind of road ("" when not known: then the letter decides). */
    fun kind(ref: String, cls: String = ""): Kind {
        val r = ref.trim()
        val digit = r.drop(1).trimStart().firstOrNull()?.isDigit() == true
        return when {
            cls.startsWith("motorway") -> Kind.MOTORWAY
            // (Britain's A and B roads are ordinary roads)
            r.startsWith("A") && digit && cls.isEmpty() -> Kind.MOTORWAY
            r.startsWith("B") && digit && (cls.isEmpty() || cls.startsWith("trunk") || cls.startsWith("primary")) -> Kind.FEDERAL
            else -> Kind.OTHER
        }
    }

    // Mapbox's road data gives the bare number in some countries ("81"); the road's kind says which letter belongs before it.
    val aLands = listOf("DE", "AT", "CH", "FR", "NL", "LU", "IT", "PL")
    val bLands = listOf("DE", "AT")
    /** "81" on a German motorway: "A 81"; "28" on a trunk or main road: "B 28". Anything else as it is. */
    fun full(ref: String, cls: String, country: String): String {
        val r = ref.trim()
        if (r.isEmpty() || !r.all { it.isDigit() }) return r
        return if (cls.startsWith("motorway") && country in aLands) "A $r" else if ((cls.startsWith("trunk") || cls.startsWith("primary")) && country in bLands) "B $r" else r
    }
    private val tight = Regex("^(\\p{Lu}{1,3})([0-9].*)$")
    /** "K4725" with the gap road signs have: "K 4725". (Not in Britain, where it's M25.) */
    fun spaced(ref: String, uk: Boolean): String = if (uk) ref else tight.find(ref.trim())?.let { it.groupValues[1] + " " + it.groupValues[2] } ?: ref

    /** What goes on one line: the number for the sign, and the words after it. */
    class Line(val ref: String, val name: String)

    /** [street] as the route gives it (a name, a number, or both), its [ref] if that came apart from it, and what the road [sign] says. */
    fun line(street: String, ref: String = "", sign: String = ""): Line {
        var r = ref.split(';', '/', ',').first().trim()
        val rest = ArrayList<String>()
        for (p in street.split(" / ", ";", " · ").map { it.trim() }.filter { it.isNotEmpty() }) {
            if (isRef(p)) { if (r.isEmpty()) r = p } else rest += p
        }
        if (r.isNotEmpty() && !isRef(r)) { if (rest.isEmpty()) rest += r; r = "" }
        val name = rest.firstOrNull() ?: towards(sign)
        return Line(r, name)
    }

    /** The first place a sign names, without the road numbers on it. */
    fun towards(sign: String): String =
        sign.split(',', ';', '/', ':').map { it.trim() }.firstOrNull { it.isNotEmpty() && !isRef(it) }.orEmpty()
}

/** The whole route put short: one line for each longer road it takes, for the overview. */
internal object RouteLegs {
    /** From one turn to the next: the road's number and name, where its sign points, and how long it is (m). */
    class Part(val ref: String, val name: String, val towards: String, val len: Double)
    class Leg(val ref: String, val name: String, val len: Double)

    fun of(parts: List<Part>, most: Int = 9): List<Leg> {
        class Run(var ref: String, var name: String, var towards: String, var len: Double, var longest: Double)
        val total = parts.sumOf { it.len }
        if (total <= 0) return emptyList()
        val runs = ArrayList<Run>()
        fun add(r: Run) {
            val last = runs.lastOrNull()
            if (last != null && last.ref == r.ref && (r.ref.isNotEmpty() || last.name == r.name)) {
                last.len += r.len; last.longest = maxOf(last.longest, r.longest)
                if (r.towards.isNotEmpty()) last.towards = r.towards
            } else runs += r
        }
        for (p in parts) if (p.len > 0) add(Run(p.ref, p.name, p.towards, p.len, p.len))
        // the small bits between longer roads go to the road before them, until what's left is worth a line and fits
        val small = maxOf(400.0, total * 0.008)
        while (runs.size > 1) {
            val i = runs.indices.minByOrNull { runs[it].len } ?: break
            if (runs[i].len >= small && runs.size <= most) break
            val r = runs.removeAt(i)
            val to = if (i > 0) runs[i - 1] else runs[0]
            to.len += r.len
            // (the same road on both sides of what went: one again)
            if (i > 0 && i < runs.size && runs[i - 1].ref == runs[i].ref && (runs[i].ref.isNotEmpty() || runs[i - 1].name == runs[i].name)) {
                val b = runs.removeAt(i); runs[i - 1].len += b.len
                if (b.towards.isNotEmpty()) runs[i - 1].towards = b.towards
            }
        }
        return runs.map { Leg(it.ref, if (it.ref.isEmpty()) it.name else it.towards.ifEmpty { it.name }, it.len) }
    }

    /** How tall each leg is drawn, from [min] to [max]: longer is taller, but not in proportion, or the short ones would vanish. */
    fun heights(legs: List<Leg>, min: Float, max: Float): List<Float> {
        val top = legs.maxOfOrNull { it.len } ?: return emptyList()
        return legs.map { min + (max - min) * sqrt(it.len / top).toFloat() }
    }
}
