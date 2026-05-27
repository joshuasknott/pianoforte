package com.example.pianoforte.music

import org.junit.Assert.*
import org.junit.Test

class MusicEngineTest {

    @Test
    fun midiToFreq_a4_is440() {
        val freq = MusicEngine.midiToFreq(69)
        assertEquals(440f, freq, 0.01f)
    }

    @Test
    fun midiToFreq_c4_is261dot63() {
        val freq = MusicEngine.midiToFreq(60)
        assertEquals(261.63f, freq, 0.1f)
    }

    @Test
    fun nameToMidi_c4_is60() {
        assertEquals(60, MusicEngine.nameToMidi("C4"))
    }

    @Test
    fun nameToMidi_a4_is69() {
        assertEquals(69, MusicEngine.nameToMidi("A4"))
    }

    @Test
    fun nameToMidi_cSharp5_is73() {
        assertEquals(73, MusicEngine.nameToMidi("C#5"))
    }

    @Test
    fun nameToMidi_eFlat3_is51() {
        assertEquals(51, MusicEngine.nameToMidi("Eb3"))
    }

    @Test
    fun nameToMidi_emptyString_returns60() {
        assertEquals(60, MusicEngine.nameToMidi(""))
    }

    @Test
    fun nameToFreq_c4_matchesMidiToFreq() {
        assertEquals(MusicEngine.midiToFreq(60), MusicEngine.nameToFreq("C4"), 0.01f)
    }

    @Test
    fun getArrangement_furElise_returnsCorrectTitle() {
        val arrangement = MusicEngine.getArrangement("Fur Elise")
        assertEquals("Für Elise", arrangement.title)
        assertEquals("Ludwig van Beethoven", arrangement.artist)
        assertEquals("A minor", arrangement.keySignature)
    }

    @Test
    fun getArrangement_riverFlows_returnsCorrectTitle() {
        val arrangement = MusicEngine.getArrangement("River Flows in You")
        assertEquals("River Flows in You", arrangement.title)
        assertTrue(arrangement.sections.isNotEmpty())
    }

    @Test
    fun getArrangement_moonlightSonata_returnsCorrectTitle() {
        val arrangement = MusicEngine.getArrangement("Moonlight Sonata")
        assertTrue(arrangement.title.contains("Moonlight"))
    }

    @Test
    fun getArrangement_happyBirthday_hasNotes() {
        val arrangement = MusicEngine.getArrangement("Happy Birthday")
        assertTrue(arrangement.sections.first().notes.isNotEmpty())
    }

    @Test
    fun getArrangement_canonInD_hasNotes() {
        val arrangement = MusicEngine.getArrangement("Canon in D")
        assertTrue(arrangement.sections.first().notes.isNotEmpty())
    }

    @Test
    fun getArrangement_bohemianRhapsody_hasNotes() {
        val arrangement = MusicEngine.getArrangement("Bohemian Rhapsody")
        assertTrue(arrangement.sections.first().notes.isNotEmpty())
    }

    @Test
    fun getArrangement_unknownSong_generatesProcedurally() {
        val arrangement = MusicEngine.getArrangement("My Custom Song")
        assertEquals("My Custom Song", arrangement.title)
        assertEquals("AI Arrangement", arrangement.artist)
        assertTrue(arrangement.sections.first().notes.isNotEmpty())
    }

    @Test
    fun getArrangement_proceduralSong_deterministic() {
        val first = MusicEngine.getArrangement("Test Song 1")
        val second = MusicEngine.getArrangement("Test Song 1")
        assertEquals(first.sections.first().notes.size, second.sections.first().notes.size)
    }

    @Test
    fun allArrangements_notesHavePositiveFrequencies() {
        val titles = listOf("Für Elise", "River", "Moonlight", "Bohemian", "Happy Birthday", "Canon")
        titles.forEach { title ->
            val arrangement = MusicEngine.getArrangement(title)
            arrangement.sections.first().notes.forEach { note ->
                assertTrue("Note ${note.noteName} has invalid frequency ${note.frequency}", note.frequency > 0f)
            }
        }
    }

    @Test
    fun allArrangements_notesHavePositiveDurations() {
        val titles = listOf("Für Elise", "River", "Moonlight", "Bohemian", "Happy Birthday", "Canon")
        titles.forEach { title ->
            val arrangement = MusicEngine.getArrangement(title)
            arrangement.sections.first().notes.forEach { note ->
                assertTrue("Note ${note.noteName} has invalid duration ${note.durationMs}", note.durationMs > 0)
            }
        }
    }
}
