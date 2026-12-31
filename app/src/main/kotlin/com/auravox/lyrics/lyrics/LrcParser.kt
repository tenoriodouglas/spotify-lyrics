package com.auravox.lyrics.lyrics

/** Parses the LRC format: `[mm:ss.xx] text`, with optional repeated timestamps and an `[offset:ms]` tag. */
object LrcParser {
    private val TIME = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val OFFSET = Regex("""\[offset:\s*([+-]?\d+)\s*]""", RegexOption.IGNORE_CASE)
    private val WORD_TIME = Regex("""<\d{1,3}:\d{2}(?:[.:]\d{1,3})?>""")

    /** Null when no line carries a timestamp. */
    fun parse(text: String): Lyrics.Synced? {
        // A positive LRC offset makes the lyrics appear sooner.
        val offsetMs = OFFSET.find(text)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val lines = text.lineSequence().flatMap { parseLine(it.trim(), offsetMs) }.sortedBy { it.startMs }.toList()
        return if (lines.any { it.text.isNotEmpty() }) Lyrics.Synced(lines) else null
    }

    private fun parseLine(line: String, offsetMs: Long): List<SyncedLine> {
        val starts = mutableListOf<Long>()
        var end = 0
        while (true) {
            val match = TIME.matchAt(line, end) ?: break
            val (minutes, seconds, fraction) = match.destructured
            val millis = if (fraction.isEmpty()) 0L else fraction.padEnd(3, '0').toLong()
            starts += (minutes.toLong() * 60_000 + seconds.toLong() * 1_000 + millis - offsetMs).coerceAtLeast(0L)
            end = match.range.last + 1
        }
        val words = line.substring(end).replace(WORD_TIME, "").trim()
        return starts.map { SyncedLine(it, words) }
    }
}
