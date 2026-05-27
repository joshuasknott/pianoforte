package com.example.pianoforte.tutor

import com.example.pianoforte.music.MusicEngine
import com.example.pianoforte.music.PianoNote
import com.example.pianoforte.music.SongArrangement
import java.util.Locale

// Chat message model
data class ChatMessage(
    val sender: String, // "AI" or "User"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

// Current state of the learning flow
data class TutorState(
    val song: SongArrangement,
    val messages: List<ChatMessage> = emptyList(),
    val currentNoteIndex: Int = 0,
    val practiceSpeed: Float = 1.0f,
    val practiceHand: String = "Right", // "Right", "Left", "Both"
    val learningMode: String = "Guide",  // "Guide", "Play", "FreePlay"
    val isCompleted: Boolean = false
)

object AIPianoTutor {

    // Helper to initialize standard greeting
    fun getInitialState(songTitle: String = "Für Elise"): TutorState {
        val song = MusicEngine.getArrangement(songTitle)
        val greeting = ChatMessage(
            sender = "AI",
            text = "Welcome to **Pianoforte**! 🎹\n\nI have prepared a beautiful interactive lesson for **${song.title}** by ${song.artist}.\n\n*Key*: ${song.keySignature} | *Tempo*: ${song.tempoBpm} BPM.\n\n${song.description}\n\nI have highlighted the **first note** in sparkling blue-violet on both the sheet music and the keyboard below. Try tapping it to begin our lesson! You can also ask me to **slow down**, change to **left hand only**, or **play it** to watch a play simulation."
        )
        return TutorState(
            song = song,
            messages = listOf(greeting),
            currentNoteIndex = 0,
            practiceHand = "Right",
            learningMode = "Guide"
        )
    }

    // Process a user message and returns the updated state
    fun processUserMessage(currentState: TutorState, messageText: String): TutorState {
        val cleanMsg = messageText.trim()
        val lowerMsg = cleanMsg.lowercase(Locale.getDefault())

        val userMessage = ChatMessage(sender = "User", text = cleanMsg)
        val updatedMessages = currentState.messages.toMutableList()
        updatedMessages.add(userMessage)

        var practiceSpeed = currentState.practiceSpeed
        var practiceHand = currentState.practiceHand
        var learningMode = currentState.learningMode
        var currentNoteIndex = currentState.currentNoteIndex
        var isCompleted = currentState.isCompleted
        var song = currentState.song

        val aiText: String

        // 1. Check if user is searching for a new song
        if (lowerMsg.startsWith("learn ") || (lowerMsg.startsWith("play ") && !lowerMsg.contains("mode") && !lowerMsg.contains("it"))) {
            val songName = cleanMsg.substringAfter("learn ").substringAfter("play ")
            val newSong = MusicEngine.getArrangement(songName)
            song = newSong
            currentNoteIndex = 0
            isCompleted = false
            aiText = "Wonderful choice! Let's transition to **${newSong.title}** arranged by ${newSong.artist}.\n\n*Key*: ${newSong.keySignature} | *Tempo*: ${newSong.tempoBpm} BPM.\n\n${newSong.description}\n\nLet's start in **Guide Mode** with the **Right Hand**. Whenever you are ready, press the highlighted key below to begin the first phrase!"
        }
        // 2. Command: Slower / Speed controls
        else if (lowerMsg.contains("slower") || lowerMsg.contains("slow down") || lowerMsg.contains("speed 0.5") || lowerMsg.contains("speed up")) {
            if (lowerMsg.contains("slower") || lowerMsg.contains("slow down") || lowerMsg.contains("speed 0.5")) {
                practiceSpeed = 0.7f
                aiText = "Understood. I have slowed down the playback tempo to **70%**. This will give you more breathing room to transition between chords and find the correct finger placements. Let's try that section again at our relaxed pace!"
            } else {
                practiceSpeed = 1.0f
                aiText = "Awesome! Bringing the speed back up to **100%** tempo. Practicing at full performance speed helps lock in the rhythm and muscle memory. Give it a shot!"
            }
        }
        // 3. Command: Hands controls
        else if (lowerMsg.contains("left hand") || lowerMsg.contains("bass") || lowerMsg.contains("left")) {
            practiceHand = "Left"
            currentNoteIndex = 0
            isCompleted = false
            aiText = "Switched to **Left-Hand Practice**. Focus entirely on the deep anchoring bass line. I've highlighted the bass patterns on the left side of the keyboard in glowing amber. Take it steady!"
        } else if (lowerMsg.contains("right hand") || lowerMsg.contains("melody") || lowerMsg.contains("right")) {
            practiceHand = "Right"
            currentNoteIndex = 0
            isCompleted = false
            aiText = "Switched to **Right-Hand Practice**. Let's make that beautiful main melody sing! I will highlight the melody notes in glowing violet-blue. Watch for the finger leaps!"
        } else if (lowerMsg.contains("both hands") || lowerMsg.contains("together") || lowerMsg.contains("both")) {
            practiceHand = "Both"
            currentNoteIndex = 0
            isCompleted = false
            aiText = "Magnificent choice! **Hands Together Practice** is the ultimate goal. I will highlight notes for both hands on the keyboard. Remember, you can take it slow if it feels challenging."
        }
        // 4. Command: Modes controls
        else if (lowerMsg.contains("play mode") || lowerMsg.contains("play simulation") || lowerMsg.contains("play it") || lowerMsg.contains("watch") || lowerMsg.contains("listen")) {
            learningMode = "Play"
            aiText = "🔊 **Play Simulation Mode Activated**.\n\nRelax and watch the sheet music and keyboard below. I will perform the section so you can hear the phrasing, timing, and coordinate your training. I will play the song according to the speed you set! Feel free to switch back to **Guide Mode** when you are ready to play yourself!"
        } else if (lowerMsg.contains("guide") || lowerMsg.contains("practice") || lowerMsg.contains("tutor")) {
            learningMode = "Guide"
            currentNoteIndex = 0
            isCompleted = false
            aiText = "**Guide Mode Activated**.\n\nI will highlight the next notes to play. The interactive keys will glow **emerald green** when played correctly, and I will wait for you before moving forward in the song. Happy playing! 🎹"
        } else if (lowerMsg.contains("free") || lowerMsg.contains("improvise")) {
            learningMode = "FreePlay"
            aiText = "**Free Play Mode Activated**!\n\nNo restrictions, no highlights. The virtual piano keyboard is all yours! Improvise, play your own chords, and experiment with the sound. If you want to return to the lesson, just ask me to **restart the guide**."
        }
        // 5. Interactive musical explanations
        else if (lowerMsg.contains("chord") || lowerMsg.contains("harmony")) {
            aiText = "This arrangement of **${song.title}** relies on the following chord progression: **${song.sections.firstOrNull()?.chords?.joinToString(" ➔ ") ?: "None"}**.\n\nThese chords provide the emotional foundation. The left hand outlines these roots while the right hand decorates them with melodic scales."
        } else if (lowerMsg.contains("key") || lowerMsg.contains("scale")) {
            aiText = "We are playing in the key of **${song.keySignature}**. Knowing the key signature helps you anticipate which black keys (sharps or flats) will appear. For example, in A minor there are no sharps/flats, but G Major has one sharp (F#)."
        } else if (lowerMsg.contains("hello") || lowerMsg.contains("hi") || lowerMsg.contains("help")) {
            aiText = "Hi there! I am your AI Piano Tutor. I am here to help you master any song interactive-style.\n\nHere are some things you can ask me to do:\n- **\"Learn Let It Be\"** to procedurally arrange a new song\n- **\"Slow down\"** to reduce lesson speed\n- **\"Left hand only\"** or **\"Both hands\"** to isolate hands\n- **\"Play mode\"** to watch me perform a simulation\n- **\"Explain chords\"** to learn the music theory"
        }
        // 6. Generic conversational handler
        else {
            aiText = "I see! To help you learn **${song.title}**, we are currently practicing in **$learningMode Mode** with the **$practiceHand Hand(s)**. Let me know if you would like me to **slow down the tempo**, swap to **left hand practice**, or load a **completely different song** for you!"
        }

        updatedMessages.add(ChatMessage(sender = "AI", text = aiText))

        return TutorState(
            song = song,
            messages = updatedMessages,
            currentNoteIndex = currentNoteIndex,
            practiceSpeed = practiceSpeed,
            practiceHand = practiceHand,
            learningMode = learningMode,
            isCompleted = isCompleted
        )
    }

    // Filter song notes based on selected hand
    fun getFilteredNotes(state: TutorState): List<PianoNote> {
        val allNotes = state.song.sections.firstOrNull()?.notes ?: emptyList()
        return when (state.practiceHand) {
            "Right" -> allNotes.filter { !it.isLeftHand }
            "Left" -> allNotes.filter { it.isLeftHand }
            else -> allNotes // Both
        }
    }

    // Triggered when user plays a note on the keyboard during Guide Mode
    fun onUserPlayNote(state: TutorState, playedMidi: Int): Pair<TutorState, Boolean> {
        if (state.learningMode != "Guide" || state.isCompleted) {
            return Pair(state, false)
        }

        val filteredNotes = getFilteredNotes(state)
        if (filteredNotes.isEmpty()) return Pair(state, false)

        val targetNote = filteredNotes.getOrNull(state.currentNoteIndex) ?: return Pair(state, false)

        // Standard tolerance: check if note matched (or octave equivalent if small keyboard, but exact midi is cleaner!)
        if (playedMidi == targetNote.midiNote) {
            val nextIndex = state.currentNoteIndex + 1
            var completed = false
            val messages = state.messages.toMutableList()

            if (nextIndex >= filteredNotes.size) {
                completed = true
                messages.add(
                    ChatMessage(
                        sender = "AI",
                        text = "🎉 **Spectacular Job!** You have completed this section of **${state.song.title}**! You hit every note with perfect accuracy.\n\nWould you like to try it **faster**, practice with **both hands**, or **learn a new song**? Type in any request!"
                    )
                )
            }

            return Pair(
                state.copy(
                    currentNoteIndex = nextIndex,
                    isCompleted = completed,
                    messages = messages
                ),
                true // Correct note!
            )
        }

        return Pair(state, false) // Wrong note
    }
}
