package com.example.pianoforte.music

import java.util.Locale
import kotlin.math.pow
import kotlin.random.Random

// Represents a musical note to be played
data class PianoNote(
    val noteName: String,     // e.g. "C4", "D#5"
    val midiNote: Int,        // MIDI note number (C4 = 60)
    val frequency: Float,     // Hertz (e.g. 440.0f)
    val startTimeMs: Long,    // Offset in milliseconds
    val durationMs: Long,     // Duration in milliseconds
    val isLeftHand: Boolean = false // Left hand (bass) vs Right hand (melody)
)

// A musical section, e.g., Intro, Chorus, Verse
data class SongSection(
    val name: String,         // "Intro", "Chorus", "Verse"
    val notes: List<PianoNote>,
    val chords: List<String>  // Chord symbols for visualization
)

// Full song arrangement
data class SongArrangement(
    val title: String,
    val artist: String,
    val keySignature: String,
    val tempoBpm: Int,
    val description: String,
    val sections: List<SongSection>
)

object MusicEngine {

    // Helper to calculate frequency from MIDI number
    fun midiToFreq(midi: Int): Float {
        return 440f * 2f.pow((midi - 69f) / 12f)
    }

    // Map note names to MIDI numbers (Middle C = C4 = 60)
    private val NOTE_TO_SEMITONE = mapOf(
        "C" to 0, "C#" to 1, "Db" to 1, "D" to 2, "D#" to 3, "Eb" to 3,
        "E" to 4, "F" to 5, "F#" to 6, "Gb" to 6, "G" to 7, "G#" to 8,
        "Ab" to 8, "A" to 9, "A#" to 10, "Bb" to 10, "B" to 11
    )

    fun nameToMidi(name: String): Int {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) return 60
        val octaveChar = cleaned.last()
        val octave = octaveChar.digitToIntOrNull() ?: 4
        val notePart = cleaned.dropLast(1)
        val semitone = NOTE_TO_SEMITONE[notePart] ?: 0
        return 12 * (octave + 1) + semitone
    }

    fun nameToFreq(name: String): Float {
        return midiToFreq(nameToMidi(name))
    }

    // Helper builder for notes
    private fun note(name: String, startMs: Long, durationMs: Long, isLeft: Boolean = false): PianoNote {
        val midi = nameToMidi(name)
        return PianoNote(name, midi, midiToFreq(midi), startMs, durationMs, isLeft)
    }

    // Get arrangement for a song (checks database, otherwise generates procedurally)
    fun getArrangement(title: String): SongArrangement {
        val query = title.trim().lowercase(Locale.getDefault())

        if (query.contains("elise")) {
            return getFurElise()
        } else if (query.contains("river") || query.contains("yiruma")) {
            return getRiverFlowsInYou()
        } else if (query.contains("moonlight") || query.contains("sonata")) {
            return getMoonlightSonata()
        } else if (query.contains("bohemian") || query.contains("rhapsody") || query.contains("queen")) {
            return getBohemianRhapsody()
        } else if (query.contains("happy") || query.contains("birthday")) {
            return getHappyBirthday()
        } else if (query.contains("canon") || query.contains("pachelbel")) {
            return getCanonInD()
        }

        // Generate dynamic custom song!
        return generateProceduralSong(title)
    }

    // --- Hardcoded Full Arrangements for Classics ---

    private fun getFurElise(): SongArrangement {
        val notes = mutableListOf<PianoNote>()
        
        // Right hand theme
        val melody = listOf(
            "E5" to 0L, "D#5" to 200L, "E5" to 400L, "D#5" to 600L, "E5" to 800L, "B4" to 1000L, "D5" to 1200L, "C5" to 1400L, "A4" to 1600L,
            "C4" to 1800L, "E4" to 2000L, "A4" to 2200L, "B4" to 2400L,
            "E4" to 2600L, "G#4" to 2800L, "B4" to 3000L, "C5" to 3200L,
            "E4" to 3400L, "E5" to 3600L, "D#5" to 3800L, "E5" to 4000L, "D#5" to 4200L, "E5" to 4400L, "B4" to 4600L, "D5" to 4800L, "C5" to 5000L, "A4" to 5200L,
            "C4" to 5400L, "E4" to 5600L, "A4" to 5800L, "B4" to 6000L,
            "E4" to 6200L, "C5" to 6400L, "B4" to 6600L, "A4" to 6800L
        )

        // Left hand arpeggios
        val bass = listOf(
            "A2" to 1400L, "E3" to 1600L, "A3" to 1800L,
            "E2" to 2200L, "B2" to 2400L, "E3" to 2600L,
            "A2" to 3000L, "E3" to 3200L, "A3" to 3400L,
            "A2" to 5000L, "E3" to 5200L, "A3" to 5400L,
            "E2" to 5800L, "B2" to 6000L, "E3" to 6200L,
            "A2" to 6400L, "E3" to 6600L, "A3" to 6800L
        )

        melody.forEach { (n, t) ->
            notes.add(note(n, t, 180L, isLeft = false))
        }

        bass.forEach { (n, t) ->
            notes.add(note(n, t, 350L, isLeft = true))
        }

        val section = SongSection("Main Theme", notes.sortedBy { it.startTimeMs }, listOf("Am", "E7", "Am", "E7", "Am"))

        return SongArrangement(
            title = "Für Elise",
            artist = "Ludwig van Beethoven",
            keySignature = "A minor",
            tempoBpm = 130,
            description = "This classical masterpiece features a delicate right-hand chromatic melody weaving back and forth, supported by wide, flowing left-hand arpeggios in A minor. It's excellent for building hand independence.",
            sections = listOf(section)
        )
    }

    private fun getRiverFlowsInYou(): SongArrangement {
        val notes = mutableListOf<PianoNote>()
        
        // Right hand complete intro & transition to verse
        val melody = listOf(
            "A4" to 0L, "B4" to 200L, "C#5" to 400L, "D5" to 600L, "C#5" to 800L, "C#5" to 1000L, "B4" to 1200L, "A4" to 1400L,
            "A4" to 1600L, "G#4" to 1800L, "A4" to 2000L, "B4" to 2200L, "B4" to 2400L, "A4" to 2600L, "G#4" to 2800L, "F#4" to 3000L,
            "F#4" to 3200L, "G#4" to 3400L, "A4" to 3600L, "B4" to 3800L, "A4" to 4000L, "A4" to 4200L, "G#4" to 4400L, "F#4" to 4600L,
            "E4" to 4800L, "F#4" to 5000L, "G#4" to 5200L, "A4" to 5400L, "B4" to 5600L, "C#5" to 5800L, "D5" to 6000L, "E5" to 6200L
        )

        // Left hand full harmonic guide chords
        val bass = listOf(
            "F#2" to 0L, "C#3" to 400L, 
            "D2" to 800L, "A2" to 1200L, 
            "E2" to 1600L, "B2" to 2000L,
            "F#2" to 2400L, "C#3" to 2800L, 
            "D2" to 3200L, "A2" to 3600L, 
            "E2" to 4000L, "B2" to 4400L,
            "F#2" to 4800L, "D2" to 5600L
        )

        melody.forEach { (n, t) ->
            notes.add(note(n, t, 180L, isLeft = false))
        }

        bass.forEach { (n, t) ->
            notes.add(note(n, t, 350L, isLeft = true))
        }

        val section = SongSection("Intro Hook", notes.sortedBy { it.startTimeMs }, listOf("F#m", "D", "A", "E"))

        return SongArrangement(
            title = "River Flows in You",
            artist = "Yiruma",
            keySignature = "A Major",
            tempoBpm = 75,
            description = "A gorgeous contemporary neoclassical piece. It relies heavily on a syncopated, lyrical melody in F# natural minor / A Major. It has a modern, ambient, peaceful vibe.",
            sections = listOf(section)
        )
    }

    private fun getMoonlightSonata(): SongArrangement {
        val notes = mutableListOf<PianoNote>()
        
        // Right hand flowing triplets
        val melody = listOf(
            // Bar 1
            "G#3" to 0L, "C#4" to 200L, "E4" to 400L,
            "G#3" to 600L, "C#4" to 800L, "E4" to 1000L,
            "G#3" to 1200L, "C#4" to 1400L, "E4" to 1600L,
            "G#3" to 1800L, "C#4" to 2000L, "E4" to 2200L,
            // Bar 2
            "A3" to 2400L, "C#4" to 2600L, "E4" to 2800L,
            "A3" to 3000L, "C#4" to 3200L, "E4" to 3400L,
            "A3" to 3600L, "D4" to 3800L, "F#4" to 4000L,
            "A3" to 4200L, "D4" to 4400L, "F#4" to 4600L,
            // Bar 3
            "G#3" to 4800L, "D4" to 5000L, "F#4" to 5200L,
            "G#3" to 5400L, "C#4" to 5600L, "E4" to 5800L,
            "G#3" to 6000L, "C#4" to 6200L, "D#4" to 6400L,
            "F#3" to 6600L, "C#4" to 6800L, "D#4" to 7000L
        ).map { (n, t) ->
            val noteName = if (n.endsWith("ER")) n.dropLast(2) else n
            noteName to t
        }

        // Left hand slow bass octaves
        val bass = listOf(
            "C#2" to 0L, "C#3" to 50L,
            "B1" to 2400L, "B2" to 2450L,
            "A1" to 4800L, "A2" to 4850L,
            "G#1" to 6000L, "G#2" to 6050L
        )

        melody.forEach { (n, t) ->
            notes.add(note(n, t, 180L, isLeft = false))
        }

        bass.forEach { (n, t) ->
            notes.add(note(n, t, 2200L, isLeft = true))
        }

        val section = SongSection("Adagio Sostenuto", notes.sortedBy { it.startTimeMs }, listOf("C#m", "B", "A", "G#"))

        return SongArrangement(
            title = "Moonlight Sonata (1st Mov)",
            artist = "Ludwig van Beethoven",
            keySignature = "C# minor",
            tempoBpm = 54,
            description = "One of the most famous piano pieces in history. The first movement consists of slow, expressive triplets in C# minor that create an intense, melancholic atmosphere. Keep your touch very light and smooth.",
            sections = listOf(section)
        )
    }

    private fun getBohemianRhapsody(): SongArrangement {
        val notes = mutableListOf<PianoNote>()
        
        // Right hand iconic pop-rock melody
        val melody = listOf(
            "G4" to 0L, "Bb4" to 200L, "D5" to 400L, "G5" to 600L, "F5" to 800L, "Eb5" to 1000L, "D5" to 1200L, "C5" to 1400L,
            "Bb4" to 1600L, "C5" to 1800L, "D5" to 2000L, "Eb5" to 2200L, "D5" to 2400L, "C5" to 2600L, "Bb4" to 2800L, "A4" to 3000L,
            "Bb4" to 3200L, "Bb4" to 3400L, "C5" to 3600L, "D5" to 3800L, "C5" to 4000L, "Bb4" to 4200L, "A4" to 4400L, "G4" to 4600L
        )

        // Left hand rocking pop chords
        val bass = listOf(
            "G2" to 0L, "D3" to 200L, "G3" to 400L,
            "Eb2" to 800L, "Bb2" to 1000L, "Eb3" to 1200L,
            "Bb2" to 1600L, "F3" to 1800L, "Bb3" to 2000L,
            "C2" to 2400L, "G2" to 2600L, "C3" to 2800L,
            "F2" to 3200L, "C3" to 3400L, "F3" to 3600L,
            "Eb2" to 4000L, "Bb2" to 4200L, "Eb3" to 4400L
        )

        melody.forEach { (n, t) ->
            notes.add(note(n, t, 200L, isLeft = false))
        }

        bass.forEach { (n, t) ->
            notes.add(note(n, t, 350L, isLeft = true))
        }

        val section = SongSection("Intro", notes.sortedBy { it.startTimeMs }, listOf("Gm", "Eb", "Bb", "Cm", "F"))

        return SongArrangement(
            title = "Bohemian Rhapsody",
            artist = "Queen",
            keySignature = "Bb Major",
            tempoBpm = 72,
            description = "This epic rock anthem features Freddie Mercury's legendary piano style. It uses beautiful pop-jazz chord shapes, including G minor and Eb Major, with an incredibly emotional vocal-like melody.",
            sections = listOf(section)
        )
    }

    private fun getHappyBirthday(): SongArrangement {
        val notes = mutableListOf<PianoNote>()
        
        // Full complete song melody
        val melody = listOf(
            "C4" to 0L, "C4" to 200L, "D4" to 400L, "C4" to 800L, "F4" to 1200L, "E4" to 1600L,
            "C4" to 2400L, "C4" to 2600L, "D4" to 2800L, "C4" to 3200L, "G4" to 3600L, "F4" to 4000L,
            "C4" to 4800L, "C4" to 5000L, "C5" to 5200L, "A4" to 5600L, "F4" to 6000L, "E4" to 6400L, "D4" to 6800L,
            "Bb4" to 7600L, "Bb4" to 7800L, "A4" to 8000L, "F4" to 8400L, "G4" to 8800L, "F4" to 9200L
        )

        // Standard left hand backing
        val bass = listOf(
            "F3" to 0L, "C3" to 1200L,
            "C3" to 2400L, "F3" to 3600L,
            "F3" to 4800L, "Bb3" to 5600L, "F3" to 6400L,
            "G3" to 7600L, "C3" to 8400L, "F3" to 9200L
        )

        melody.forEach { (n, t) ->
            notes.add(note(n, t, 350L, isLeft = false))
        }

        val segmentDuration = 1000L
        bass.forEach { (n, t) ->
            notes.add(note(n, t, segmentDuration, isLeft = true))
        }

        val section = SongSection("Celebration", notes.sortedBy { it.startTimeMs }, listOf("F", "C", "F", "Bb", "C", "F"))

        return SongArrangement(
            title = "Happy Birthday",
            artist = "Traditional",
            keySignature = "F Major",
            tempoBpm = 95,
            description = "The classic celebration tune. Simple and direct, it utilizes basic major scale movements and primary triad chords. Excellent for beginners starting to coordinate both hands.",
            sections = listOf(section)
        )
    }

    private fun getCanonInD(): SongArrangement {
        val notes = mutableListOf<PianoNote>()
        
        // Full classic sequence (8 bars)
        val melody = listOf(
            "F#4" to 0L, "E4" to 400L, "D4" to 800L, "C#4" to 1200L, "B3" to 1600L, "A3" to 2000L, "B3" to 2400L, "C#4" to 2800L,
            "D4" to 3200L, "C#4" to 3600L, "B3" to 4000L, "A3" to 4400L, "G3" to 4800L, "F#3" to 5200L, "G3" to 5600L, "A3" to 6000L,
            "F#4" to 6400L, "G4" to 6600L, "A4" to 6800L, "F#4" to 7200L, "G4" to 7400L, "A4" to 7600L, "D5" to 7800L, "C#5" to 8000L, "D5" to 8200L, "E5" to 8400L, "F#5" to 8600L
        )

        // Standard ground bass arpeggios
        val bass = listOf(
            "D3" to 0L, "A2" to 400L, "B2" to 800L, "F#2" to 1200L, "G2" to 1600L, "D2" to 2000L, "G2" to 2400L, "A2" to 2800L,
            "D3" to 3200L, "A2" to 3600L, "B2" to 4000L, "F#2" to 4400L, "G2" to 4800L, "D2" to 5200L, "G2" to 5600L, "A2" to 6000L,
            "D3" to 6400L, "A2" to 6800L, "B2" to 7200L, "F#2" to 7600L, "G2" to 8000L, "D2" to 8400L
        )

        melody.forEach { (n, t) ->
            notes.add(note(n, t, 350L, isLeft = false))
        }

        bass.forEach { (n, t) ->
            notes.add(note(n, t, 380L, isLeft = true))
        }

        val section = SongSection("Ground Theme", notes.sortedBy { it.startTimeMs }, listOf("D", "A", "Bm", "F#m", "G", "D", "G", "A"))

        return SongArrangement(
            title = "Canon in D",
            artist = "Johann Pachelbel",
            keySignature = "D Major",
            tempoBpm = 80,
            description = "Pachelbel's timeless wedding standard features one of the most famous harmonic progressions in musical history (I - V - vi - iii - IV - I - IV - V). Very soothing and satisfying to play.",
            sections = listOf(section)
        )
    }

    // --- Procedural Generation Engine ---

    private fun generateProceduralSong(title: String): SongArrangement {
        // Clean Title
        val cleanTitle = title.trim()
        val seed = cleanTitle.lowercase(Locale.getDefault()).hashCode().toLong()
        val random = Random(seed)

        // Choose a key signature
        val keys = listOf("C Major", "G Major", "F Major", "A Minor", "E Minor")
        val key = keys[random.nextInt(keys.size)]

        // Major scale degrees relative to C
        val scaleNotes = when (key) {
            "G Major" -> listOf("G4", "A4", "B4", "C5", "D5", "E5", "F#5", "G5")
            "F Major" -> listOf("F4", "G4", "A4", "Bb4", "C5", "D5", "E5", "F5")
            "A Minor" -> listOf("A4", "B4", "C5", "D5", "E5", "F5", "G5", "A5")
            "E Minor" -> listOf("E4", "F#4", "G4", "A4", "B4", "C5", "D5", "E5")
            else -> listOf("C4", "D4", "E4", "F4", "G4", "A4", "B4", "C5") // C Major
        }

        // Corresponding bass notes (octave 2 or 3)
        val bassRoots = when (key) {
            "G Major" -> listOf("G2", "D2", "E2", "C2")
            "F Major" -> listOf("F2", "C2", "D2", "Bb1")
            "A Minor" -> listOf("A2", "F2", "C2", "G2")
            "E Minor" -> listOf("E2", "C2", "G2", "D2")
            else -> listOf("C2", "G2", "A2", "F2") // C Major
        }

        val chordNames = when (key) {
            "G Major" -> listOf("G", "D", "Em", "C")
            "F Major" -> listOf("F", "C", "Dm", "Bb")
            "A Minor" -> listOf("Am", "F", "C", "G")
            "E Minor" -> listOf("Em", "C", "G", "D")
            else -> listOf("C", "G", "Am", "F")
        }

        val tempo = random.nextInt(75, 115)
        val notes = mutableListOf<PianoNote>()

        // Generate 4 bars of notes. Each bar is 1200ms (at ~100bpm, let's just make it absolute timing for ease)
        val barDuration = 1600L // 1.6 seconds per chord

        for (bar in 0..3) {
            val bassRoot = bassRoots[bar]
            val chordName = chordNames[bar]
            val barStart = bar * barDuration

            // Play bass note
            notes.add(note(bassRoot, barStart, barDuration - 100L, isLeft = true))

            // Procedurally generate a pretty melody in this bar using scale degrees matching the chord
            // Bar chord notes to pull from
            val chordPitches = when (bar) {
                0 -> listOf(scaleNotes[0], scaleNotes[2], scaleNotes[4], scaleNotes[7]) // I chord (e.g. C, E, G, C)
                1 -> listOf(scaleNotes[4], scaleNotes[6], scaleNotes[1], scaleNotes[7]) // V chord (e.g. G, B, D, G)
                2 -> listOf(scaleNotes[5], scaleNotes[7], scaleNotes[2], scaleNotes[0]) // vi chord (e.g. A, C, E, A)
                3 -> listOf(scaleNotes[3], scaleNotes[5], scaleNotes[0], scaleNotes[7]) // IV chord (e.g. F, A, C, F)
                else -> listOf(scaleNotes[0])
            }

            // Decide on a rhythm structure for the melody in this bar:
            // Mode 0: Quarter notes. Mode 1: Syncopated pop rhythm. Mode 2: Flowing eighth notes.
            val rhythmMode = random.nextInt(3)
            val stepSize = barDuration / 4

            when (rhythmMode) {
                0 -> {
                    // Simple four beats
                    for (step in 0..3) {
                        val pitch = chordPitches[random.nextInt(chordPitches.size)]
                        notes.add(note(pitch, barStart + (step * stepSize), stepSize - 50L, isLeft = false))
                    }
                }
                1 -> {
                    // Syncopated: beat 1, beat 2.5, beat 3
                    notes.add(note(chordPitches[0], barStart, stepSize * 2 - 50L, isLeft = false))
                    notes.add(note(chordPitches[1], barStart + (stepSize * 1.5).toLong(), (stepSize * 0.8).toLong(), isLeft = false))
                    notes.add(note(chordPitches[2], barStart + (stepSize * 3), stepSize - 50L, isLeft = false))
                }
                2 -> {
                    // Dynamic flows: eighth notes on beat 1 and 2, hold on 3 and 4
                    val eighth = stepSize / 2
                    notes.add(note(chordPitches[0], barStart, eighth - 20L, isLeft = false))
                    notes.add(note(chordPitches[1], barStart + eighth, eighth - 20L, isLeft = false))
                    notes.add(note(chordPitches[2], barStart + stepSize, eighth - 20L, isLeft = false))
                    notes.add(note(chordPitches[3], barStart + stepSize + eighth, eighth - 20L, isLeft = false))
                    // Long ending note
                    notes.add(note(chordPitches[0], barStart + (stepSize * 2), (stepSize * 2) - 50L, isLeft = false))
                }
            }
        }

        val section = SongSection("Main Theme", notes.sortedBy { it.startTimeMs }, chordNames)

        val generatedDescription = "This is a custom interactive arrangement of '$cleanTitle', procedurally generated by our music theory engine in the key of $key. It uses an incredibly popular ${chordNames.joinToString(" - ")} chord progression that underpins many historic hits. The arrangement provides a flowing, melodic right hand over solid left-hand bass supports. Let's learn it step by step!"

        return SongArrangement(
            title = cleanTitle,
            artist = "AI Arrangement",
            keySignature = key,
            tempoBpm = tempo,
            description = generatedDescription,
            sections = listOf(section)
        )
    }
}
