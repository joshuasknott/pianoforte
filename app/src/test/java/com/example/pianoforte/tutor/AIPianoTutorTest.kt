package com.example.pianoforte.tutor

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class AIPianoTutorTest {

    private lateinit var initialState: TutorState

    @Before
    fun setup() {
        initialState = AIPianoTutor.getInitialState("Für Elise")
    }

    @Test
    fun initialState_hasGreetingMessage() {
        assertTrue(initialState.messages.isNotEmpty())
        assertEquals("AI", initialState.messages.first().sender)
    }

    @Test
    fun initialState_hasSong() {
        assertEquals("Für Elise", initialState.song.title)
    }

    @Test
    fun initialState_guideMode() {
        assertEquals("Guide", initialState.learningMode)
    }

    @Test
    fun initialState_rightHand() {
        assertEquals("Right", initialState.practiceHand)
    }

    @Test
    fun processUserMessage_addsUserAndAIMessage() {
        val result = AIPianoTutor.processUserMessage(initialState, "hello")
        val userMsgs = result.messages.filter { it.sender == "User" }
        val aiMsgs = result.messages.filter { it.sender == "AI" }
        assertEquals(1, userMsgs.size)
        assertTrue(aiMsgs.size >= 2)
    }

    @Test
    fun processUserMessage_slowDown_adjustsSpeed() {
        val result = AIPianoTutor.processUserMessage(initialState, "slow down")
        assertEquals(0.7f, result.practiceSpeed, 0.01f)
    }

    @Test
    fun processUserMessage_speedUp_restoresSpeed() {
        val result = AIPianoTutor.processUserMessage(initialState, "speed up")
        assertEquals(1.0f, result.practiceSpeed, 0.01f)
    }

    @Test
    fun processUserMessage_leftHand_switchesHand() {
        val result = AIPianoTutor.processUserMessage(initialState, "left hand")
        assertEquals("Left", result.practiceHand)
    }

    @Test
    fun processUserMessage_rightHand_switchesHand() {
        val leftState = AIPianoTutor.processUserMessage(initialState, "left hand")
        val result = AIPianoTutor.processUserMessage(leftState, "right hand")
        assertEquals("Right", result.practiceHand)
    }

    @Test
    fun processUserMessage_bothHands_switchesHand() {
        val result = AIPianoTutor.processUserMessage(initialState, "both hands")
        assertEquals("Both", result.practiceHand)
    }

    @Test
    fun processUserMessage_playMode_switchesMode() {
        val result = AIPianoTutor.processUserMessage(initialState, "play mode")
        assertEquals("Play", result.learningMode)
    }

    @Test
    fun processUserMessage_guideMode_switchesMode() {
        val playState = AIPianoTutor.processUserMessage(initialState, "play mode")
        val result = AIPianoTutor.processUserMessage(playState, "guide")
        assertEquals("Guide", result.learningMode)
    }

    @Test
    fun processUserMessage_freePlay_switchesMode() {
        val result = AIPianoTutor.processUserMessage(initialState, "free play")
        assertEquals("FreePlay", result.learningMode)
    }

    @Test
    fun processUserMessage_learnNewSong_changesSong() {
        val result = AIPianoTutor.processUserMessage(initialState, "learn Canon in D")
        assertTrue(result.song.title.contains("Canon"))
    }

    @Test
    fun processUserMessage_learnMode_notTriggeredByModeCommand() {
        val result = AIPianoTutor.processUserMessage(initialState, "learn mode")
        assertNotEquals("Canon in D", result.song.title)
    }

    @Test
    fun onUserPlayNote_correctNote_advancesIndex() {
        val filteredNotes = AIPianoTutor.getFilteredNotes(initialState)
        val targetNote = filteredNotes[initialState.currentNoteIndex]
        val (newState, correct) = AIPianoTutor.onUserPlayNote(initialState, targetNote.midiNote)
        assertTrue(correct)
        assertEquals(1, newState.currentNoteIndex)
    }

    @Test
    fun onUserPlayNote_wrongNote_doesNotAdvance() {
        val (newState, correct) = AIPianoTutor.onUserPlayNote(initialState, 0)
        assertFalse(correct)
        assertEquals(0, newState.currentNoteIndex)
    }

    @Test
    fun onUserPlayNote_wrongNote_inWrongMode_returnsFalse() {
        val playState = initialState.copy(learningMode = "Play")
        val filteredNotes = AIPianoTutor.getFilteredNotes(playState)
        val targetNote = filteredNotes[playState.currentNoteIndex]
        val (_, correct) = AIPianoTutor.onUserPlayNote(playState, targetNote.midiNote)
        assertFalse(correct)
    }

    @Test
    fun getFilteredNotes_rightHand_returnsOnlyRightHandNotes() {
        val notes = AIPianoTutor.getFilteredNotes(initialState)
        notes.forEach { note ->
            assertFalse(note.isLeftHand)
        }
    }

    @Test
    fun getFilteredNotes_leftHand_returnsOnlyLeftHandNotes() {
        val leftState = initialState.copy(practiceHand = "Left")
        val notes = AIPianoTutor.getFilteredNotes(leftState)
        notes.forEach { note ->
            assertTrue(note.isLeftHand)
        }
    }

    @Test
    fun onUserPlayNote_completesSection_triggersCompletionMessage() {
        var state = initialState.copy(currentNoteIndex = 0)
        val notes = AIPianoTutor.getFilteredNotes(state)
        for (i in notes.indices) {
            val targetNote = notes[state.currentNoteIndex]
            val (newState, _) = AIPianoTutor.onUserPlayNote(state, targetNote.midiNote)
            state = newState
        }
        assertTrue(state.isCompleted)
        val lastMsg = state.messages.last()
        assertTrue(lastMsg.text.contains("Spectacular Job"))
    }

    @Test
    fun onUserPlayNote_afterCompletion_isIgnored() {
        var state = initialState.copy(currentNoteIndex = 0, isCompleted = true)
        val notes = AIPianoTutor.getFilteredNotes(state)
        val targetNote = notes[0]
        val (newState, correct) = AIPianoTutor.onUserPlayNote(state, targetNote.midiNote)
        assertFalse(correct)
        assertEquals(0, newState.currentNoteIndex)
    }

    @Test
    fun processUserMessage_chordExplanation_referencesSong() {
        val result = AIPianoTutor.processUserMessage(initialState, "explain the chords")
        val aiText = result.messages.last().text
        assertTrue(aiText.contains("chord progression"))
        assertTrue(aiText.contains("Für Elise"))
    }

    @Test
    fun processUserMessage_keyExplanation_mentionsKey() {
        val result = AIPianoTutor.processUserMessage(initialState, "what key are we in")
        val aiText = result.messages.last().text
        assertTrue(aiText.contains("A minor"))
    }

    @Test
    fun processUserMessage_help_providesGuidance() {
        val result = AIPianoTutor.processUserMessage(initialState, "help")
        val aiText = result.messages.last().text
        assertTrue(aiText.contains("AI Piano Tutor"))
    }

    @Test
    fun processUserMessage_genericMessage_returnsConversationalReply() {
        val result = AIPianoTutor.processUserMessage(initialState, "what is the weather")
        val aiText = result.messages.last().text
        assertTrue(aiText.contains("Für Elise"))
    }

    @Test
    fun getFilteredNotes_bothHands_returnsAllNotes() {
        val bothState = initialState.copy(practiceHand = "Both")
        val notes = AIPianoTutor.getFilteredNotes(bothState)
        val allNotes = initialState.song.sections.first().notes
        assertEquals(allNotes.size, notes.size)
    }
}
