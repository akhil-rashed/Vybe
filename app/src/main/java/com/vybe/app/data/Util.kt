package com.vybe.app.data

import java.text.Normalizer
import java.util.Locale

/** Index letters shown on the right edge: # (numbers/symbols), A-Z, and one Bengali bucket. */
val ALPHA_INDEX: List<String> = listOf("#") + ('A'..'Z').map { it.toString() } + "অ"

fun bucketOf(title: String): String {
    val c = title.trim().firstOrNull() ?: return "#"
    if (c.code in 0x0980..0x09FF) return if (Character.isLetter(c)) "অ" else "#"
    val base = Normalizer.normalize(c.toString(), Normalizer.Form.NFD).firstOrNull() ?: return "#"
    val u = base.uppercaseChar()
    return if (u in 'A'..'Z') u.toString() else "#"
}

/** Numbers/symbols first, then English, then Bengali. */
fun rankOf(title: String): Int = when (bucketOf(title)) {
    "#" -> 0
    "অ" -> 2
    else -> 1
}

fun fmtTime(ms: Long): String {
    val t = (ms / 1000).coerceAtLeast(0)
    val h = t / 3600
    val m = (t % 3600) / 60
    val s = t % 60
    return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.ROOT, "%d:%02d", m, s)
}

object Lrc {
    private val tag = Regex("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]")

    fun parse(text: String): List<LrcLine> {
        val out = ArrayList<LrcLine>()
        val plain = ArrayList<LrcLine>()
        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            val matches = tag.findAll(line).toList()
            if (matches.isEmpty()) {
                if (!line.startsWith("[")) plain.add(LrcLine(-1, line))
                continue
            }
            val content = line.substring(matches.last().range.last + 1).trim()
            for (m in matches) {
                val min = m.groupValues[1].toLong()
                val sec = m.groupValues[2].toLong()
                val frac = m.groupValues[3]
                val ms = when (frac.length) {
                    0 -> 0L
                    1 -> frac.toLong() * 100
                    2 -> frac.toLong() * 10
                    else -> frac.take(3).toLong()
                }
                out.add(LrcLine(min * 60_000 + sec * 1000 + ms, content))
            }
        }
        return if (out.isNotEmpty()) out.sortedBy { it.timeMs } else plain
    }
}
