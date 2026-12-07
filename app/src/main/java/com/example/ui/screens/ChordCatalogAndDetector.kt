package com.example.ui.screens

import com.example.data.model.LyricLine
import com.example.data.model.Track
import kotlin.math.abs

data class ChordAnchor(
    val chord: String,
    val label: String = chord
)

data class ChordLyricLine(
    val timestampMs: Long,
    val lyricText: String,
    val chords: List<ChordAnchor>
)

/**
 * 6-string guitar fingering diagram from low E (index 0) to high e (index 5).
 * fret: -1 = muted (X), 0 = open string (O), 1..15 = pressed fret number.
 */
data class GuitarChordDiagramSpec(
    val displayName: String,
    val frets: List<Int>,
    val fingers: List<Int>,
    val barreFret: Int? = null,
    val baseFret: Int = 1
)

private val CHROMATIC_SHARP = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
private val ENHARMONIC_TO_INDEX = mapOf(
    "C" to 0, "B#" to 0,
    "C#" to 1, "DB" to 1,
    "D" to 2,
    "D#" to 3, "EB" to 3,
    "E" to 4, "FB" to 4,
    "F" to 5, "E#" to 5,
    "F#" to 6, "GB" to 6,
    "G" to 7,
    "G#" to 8, "AB" to 8,
    "A" to 9,
    "A#" to 10, "BB" to 10,
    "B" to 11, "CB" to 11
)

fun transposeChordSymbol(chord: String, semitones: Int): String {
    if (semitones == 0 || chord.isBlank()) return chord
    val slashIdx = chord.indexOf('/')
    if (slashIdx > 0) {
        val main = transposeSingleRoot(chord.substring(0, slashIdx), semitones)
        val bass = transposeSingleRoot(chord.substring(slashIdx + 1), semitones)
        return "$main/$bass"
    }
    return transposeSingleRoot(chord, semitones)
}

private fun transposeSingleRoot(token: String, semitones: Int): String {
    val trimmed = token.trim()
    if (trimmed.isEmpty()) return trimmed
    val rootLen = if (trimmed.length >= 2 && (trimmed[1] == '#' || trimmed[1] == 'b')) 2 else 1
    val rawRoot = trimmed.substring(0, rootLen).uppercase()
    val suffix = trimmed.substring(rootLen)
    val idx = ENHARMONIC_TO_INDEX[rawRoot] ?: return trimmed
    val targetIdx = ((idx + semitones) % 12 + 12) % 12
    return "${CHROMATIC_SHARP[targetIdx]}$suffix"
}

private data class ProgressionTemplate(
    val keyLabel: String,
    val bars: List<List<String>>
)

private val PROGRESSION_TEMPLATES = listOf(
    ProgressionTemplate(
        keyLabel = "C Major",
        bars = listOf(
            listOf("C", "G"),
            listOf("Am", "F"),
            listOf("C", "G"),
            listOf("Fmaj7", "G")
        )
    ),
    ProgressionTemplate(
        keyLabel = "G Major",
        bars = listOf(
            listOf("G", "D"),
            listOf("Em", "C"),
            listOf("G", "D"),
            listOf("Am7", "D")
        )
    ),
    ProgressionTemplate(
        keyLabel = "A Minor",
        bars = listOf(
            listOf("Am", "F"),
            listOf("C", "G"),
            listOf("Dm", "Am"),
            listOf("Fmaj7", "E7")
        )
    ),
    ProgressionTemplate(
        keyLabel = "E Minor",
        bars = listOf(
            listOf("Em", "C"),
            listOf("G", "D"),
            listOf("Am", "Bm"),
            listOf("C", "D")
        )
    ),
    ProgressionTemplate(
        keyLabel = "D Major",
        bars = listOf(
            listOf("D", "A"),
            listOf("Bm", "G"),
            listOf("D", "Asus2"),
            listOf("G", "A")
        )
    ),
    ProgressionTemplate(
        keyLabel = "F Major",
        bars = listOf(
            listOf("Fmaj7", "C"),
            listOf("Dm", "A#"),
            listOf("Gm", "C"),
            listOf("F", "C")
        )
    )
)

fun detectTrackBaseKey(track: Track): String {
    val seed = abs((track.title + track.artist + track.moodTag).hashCode())
    return PROGRESSION_TEMPLATES[seed % PROGRESSION_TEMPLATES.size].keyLabel
}

fun buildSyncedChordsAndLyrics(
    track: Track,
    lyrics: List<LyricLine>,
    transposeSemitones: Int
): List<ChordLyricLine> {
    val seed = abs((track.title + "|" + track.artist).hashCode())
    val template = PROGRESSION_TEMPLATES[seed % PROGRESSION_TEMPLATES.size]
    val sourceLines = if (lyrics.isNotEmpty()) {
        lyrics
    } else {
        // Generate timed structural bars if track has instrumental or uncached lyrics
        val step = (track.durationMs.coerceAtLeast(60_000L) / 8L).coerceIn(4_500L, 18_000L)
        listOf(
            LyricLine(0L, "Intro • ${track.title}"),
            LyricLine(step, "Verse 1 • ${track.artist}"),
            LyricLine(step * 2, "Pre-Chorus"),
            LyricLine(step * 3, "Chorus • Main Progression"),
            LyricLine(step * 4, "Verse 2"),
            LyricLine(step * 5, "Bridge / Solo"),
            LyricLine(step * 6, "Final Chorus"),
            LyricLine(step * 7, "Outro • Fade")
        )
    }

    return sourceLines.mapIndexed { idx, line ->
        val rawBar = template.bars[idx % template.bars.size]
        val transposed = rawBar.map { rawChord ->
            val t = transposeChordSymbol(rawChord, transposeSemitones)
            ChordAnchor(chord = t)
        }
        ChordLyricLine(
            timestampMs = line.timestampMs,
            lyricText = line.text,
            chords = transposed
        )
    }
}

private val BASE_CHORD_SHAPES: Map<String, GuitarChordDiagramSpec> = mapOf(
    "C" to GuitarChordDiagramSpec("C", listOf(-1, 3, 2, 0, 1, 0), listOf(0, 3, 2, 0, 1, 0)),
    "CMAJ7" to GuitarChordDiagramSpec("Cmaj7", listOf(-1, 3, 2, 0, 0, 0), listOf(0, 3, 2, 0, 0, 0)),
    "CM" to GuitarChordDiagramSpec("Cm", listOf(-1, 3, 5, 5, 4, 3), listOf(0, 1, 3, 4, 2, 1), barreFret = 3, baseFret = 3),
    "C#" to GuitarChordDiagramSpec("C#", listOf(-1, 4, 6, 6, 6, 4), listOf(0, 1, 2, 3, 4, 1), barreFret = 4, baseFret = 4),
    "C#M" to GuitarChordDiagramSpec("C#m", listOf(-1, 4, 6, 6, 5, 4), listOf(0, 1, 3, 4, 2, 1), barreFret = 4, baseFret = 4),
    "D" to GuitarChordDiagramSpec("D", listOf(-1, -1, 0, 2, 3, 2), listOf(0, 0, 0, 1, 3, 2)),
    "DM" to GuitarChordDiagramSpec("Dm", listOf(-1, -1, 0, 2, 3, 1), listOf(0, 0, 0, 2, 3, 1)),
    "DM7" to GuitarChordDiagramSpec("Dm7", listOf(-1, -1, 0, 2, 1, 1), listOf(0, 0, 0, 2, 1, 1)),
    "D#" to GuitarChordDiagramSpec("D#", listOf(-1, 6, 8, 8, 8, 6), listOf(0, 1, 2, 3, 4, 1), barreFret = 6, baseFret = 6),
    "D#M" to GuitarChordDiagramSpec("D#m", listOf(-1, 6, 8, 8, 7, 6), listOf(0, 1, 3, 4, 2, 1), barreFret = 6, baseFret = 6),
    "E" to GuitarChordDiagramSpec("E", listOf(0, 2, 2, 1, 0, 0), listOf(0, 2, 3, 1, 0, 0)),
    "EM" to GuitarChordDiagramSpec("Em", listOf(0, 2, 2, 0, 0, 0), listOf(0, 2, 3, 0, 0, 0)),
    "E7" to GuitarChordDiagramSpec("E7", listOf(0, 2, 0, 1, 0, 0), listOf(0, 2, 0, 1, 0, 0)),
    "EM7" to GuitarChordDiagramSpec("Em7", listOf(0, 2, 2, 0, 3, 0), listOf(0, 1, 2, 0, 4, 0)),
    "F" to GuitarChordDiagramSpec("F", listOf(1, 3, 3, 2, 1, 1), listOf(1, 3, 4, 2, 1, 1), barreFret = 1),
    "FM" to GuitarChordDiagramSpec("Fm", listOf(1, 3, 3, 1, 1, 1), listOf(1, 3, 4, 1, 1, 1), barreFret = 1),
    "FMAJ7" to GuitarChordDiagramSpec("Fmaj7", listOf(-1, -1, 3, 2, 1, 0), listOf(0, 0, 3, 2, 1, 0)),
    "F#" to GuitarChordDiagramSpec("F#", listOf(2, 4, 4, 3, 2, 2), listOf(1, 3, 4, 2, 1, 1), barreFret = 2, baseFret = 2),
    "F#M" to GuitarChordDiagramSpec("F#m", listOf(2, 4, 4, 2, 2, 2), listOf(1, 3, 4, 1, 1, 1), barreFret = 2, baseFret = 2),
    "G" to GuitarChordDiagramSpec("G", listOf(3, 2, 0, 0, 0, 3), listOf(2, 1, 0, 0, 0, 3)),
    "GM" to GuitarChordDiagramSpec("Gm", listOf(3, 5, 5, 3, 3, 3), listOf(1, 3, 4, 1, 1, 1), barreFret = 3, baseFret = 3),
    "G7" to GuitarChordDiagramSpec("G7", listOf(3, 2, 0, 0, 0, 1), listOf(3, 2, 0, 0, 0, 1)),
    "G#" to GuitarChordDiagramSpec("G#", listOf(4, 6, 6, 5, 4, 4), listOf(1, 3, 4, 2, 1, 1), barreFret = 4, baseFret = 4),
    "G#M" to GuitarChordDiagramSpec("G#m", listOf(4, 6, 6, 4, 4, 4), listOf(1, 3, 4, 1, 1, 1), barreFret = 4, baseFret = 4),
    "A" to GuitarChordDiagramSpec("A", listOf(-1, 0, 2, 2, 2, 0), listOf(0, 0, 1, 2, 3, 0)),
    "AM" to GuitarChordDiagramSpec("Am", listOf(-1, 0, 2, 2, 1, 0), listOf(0, 0, 2, 3, 1, 0)),
    "AM7" to GuitarChordDiagramSpec("Am7", listOf(-1, 0, 2, 0, 1, 0), listOf(0, 0, 2, 0, 1, 0)),
    "ASUS2" to GuitarChordDiagramSpec("Asus2", listOf(-1, 0, 2, 2, 0, 0), listOf(0, 0, 1, 2, 0, 0)),
    "A#" to GuitarChordDiagramSpec("A# / Bb", listOf(-1, 1, 3, 3, 3, 1), listOf(0, 1, 2, 3, 4, 1), barreFret = 1),
    "A#M" to GuitarChordDiagramSpec("A#m / Bbm", listOf(-1, 1, 3, 3, 2, 1), listOf(0, 1, 3, 4, 2, 1), barreFret = 1),
    "B" to GuitarChordDiagramSpec("B", listOf(-1, 2, 4, 4, 4, 2), listOf(0, 1, 2, 3, 4, 1), barreFret = 2, baseFret = 2),
    "BM" to GuitarChordDiagramSpec("Bm", listOf(-1, 2, 4, 4, 3, 2), listOf(0, 1, 3, 4, 2, 1), barreFret = 2, baseFret = 2)
)

fun lookupGuitarChordDiagram(rawChord: String): GuitarChordDiagramSpec {
    val clean = rawChord.substringBefore('/').trim()
    val upper = clean.uppercase()
    BASE_CHORD_SHAPES[upper]?.let { return it }
    // Fallback to minor or major base shape
    val rootLen = if (upper.length >= 2 && (upper[1] == '#' || upper[1] == 'B')) 2 else 1
    val root = upper.take(rootLen)
    val isMinor = upper.drop(rootLen).startsWith("M") && !upper.drop(rootLen).startsWith("MAJ")
    val fallbackKey = if (isMinor) "${root}M" else root
    return BASE_CHORD_SHAPES[fallbackKey]?.copy(displayName = clean)
        ?: GuitarChordDiagramSpec(clean, listOf(0, 2, 2, 1, 0, 0), listOf(0, 2, 3, 1, 0, 0))
}
