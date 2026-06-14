package com.example.pianoforte.ui.main

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.animation.core.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pianoforte.audio.AudioSynth
import com.example.pianoforte.music.PianoNote
import com.example.pianoforte.theme.*
import com.example.pianoforte.tutor.*
import com.example.pianoforte.ui.components.PianoKeyboard
import com.example.pianoforte.ui.components.SheetMusicView
import com.example.pianoforte.ui.components.PianoTilesView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonScreen(
    songTitle: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    // Infinite transition for moving gradient prompt border
    val infiniteTransition = rememberInfiniteTransition(label = "moving_gradient")
    val gradientOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gradient_offset"
    )

    val movingGradientBrush = Brush.linearGradient(
        colors = listOf(AIStudioBlue, AIStudioPurple, AIStudioPink, AIStudioTeal, AIStudioBlue),
        start = Offset(gradientOffset, 0f),
        end = Offset(gradientOffset - 1000f, 1000f)
    )

    // Initialize the polyphonic synthesizer safely with lifecycles
    val audioSynth = remember { AudioSynth() }
    DisposableEffect(Unit) {
        audioSynth.start()
        onDispose {
            audioSynth.stop()
        }
    }

    // AI Tutor States
    var tutorState by remember { mutableStateOf(AIPianoTutor.getInitialState(songTitle)) }
    var userMessageText by remember { mutableStateOf("") }
    var noteLabelsMode by remember { mutableStateOf("C-Only") } // "C-Only", "All", "None"
    var showSheetMusic by remember { mutableStateOf(true) }

    // Visual list scrolling
    val chatListState = rememberLazyListState()
    LaunchedEffect(tutorState.messages.size) {
        if (tutorState.messages.isNotEmpty()) {
            chatListState.animateScrollToItem(tutorState.messages.size - 1)
        }
    }

    // Active keys being played by the AI in "Play Mode" (polyphonic!)
    var activePlayMidis by remember { mutableStateOf(emptySet<Int>()) }
    var playElapsedTimeMs by remember { mutableStateOf(0L) }

    // Filter notes for lesson guide highlights
    val filteredNotes = remember(tutorState) {
        AIPianoTutor.getFilteredNotes(tutorState)
    }

    val currentTargetNote = remember(tutorState, filteredNotes) {
        filteredNotes.getOrNull(tutorState.currentNoteIndex)
    }

    // Play Mode: AI performs the song automatically!
    val playModeActive = tutorState.learningMode == "Play"

    // 1. Play Mode Music Ticker (60 FPS) to drive smooth scrolling Piano Tiles
    LaunchedEffect(playModeActive, tutorState.practiceSpeed) {
        if (playModeActive) {
            val startTime = System.currentTimeMillis()
            val speedFactor = tutorState.practiceSpeed
            while (true) {
                val elapsedReal = System.currentTimeMillis() - startTime
                playElapsedTimeMs = (elapsedReal * speedFactor).toLong()
                delay(16) // ~60 FPS update
            }
        } else {
            playElapsedTimeMs = 0L
        }
    }

    // 2. Play Mode Concurrent Note Playback Scheduler (plays BOTH hands, chords simultaneously)
    LaunchedEffect(playModeActive, tutorState.practiceSpeed, tutorState.song) {
        if (playModeActive) {
            // Retrieve all notes in the song so both hands play in perfect harmony
            val notesToPlay = tutorState.song.sections.firstOrNull()?.notes ?: emptyList()
            val speedFactor = tutorState.practiceSpeed

            try {
                // Launch concurrent coroutine for each note in the song
                notesToPlay.forEach { note ->
                    launch {
                        delay((note.startTimeMs / speedFactor).toLong())
                        
                        // Thread-safe update of active keys on the main thread
                        activePlayMidis = activePlayMidis + note.midiNote
                        audioSynth.playNote(note.frequency)

                        delay((note.durationMs / speedFactor).toLong())

                        audioSynth.releaseNote(note.frequency)
                        activePlayMidis = activePlayMidis - note.midiNote
                    }
                }

                // Wait until the entire song is completed
                val maxEndTimeMs = notesToPlay.maxOfOrNull { it.startTimeMs + it.durationMs } ?: 0L
                delay((maxEndTimeMs / speedFactor).toLong() + 300L) // Add padding for final decay

                // Once finished, switch back to guide mode with tutor message
                if (tutorState.learningMode == "Play") {
                    tutorState = tutorState.copy(
                        learningMode = "Guide",
                        messages = tutorState.messages + ChatMessage(
                            sender = "AI",
                            text = "I hope you enjoyed the play-along simulation! 🎵\n\nI've returned us to **Guide Mode** so you can practice it yourself. The first note is ready for you on the keyboard."
                        )
                    )
                }
            } finally {
                // Guaranteed cleanup of all sounding notes when playback completes or is exited/cancelled
                audioSynth.releaseAll()
                activePlayMidis = emptySet()
            }
        }
    }

    // Helper functions for chip cycling
    val cycleMode = {
        val nextMode = when (tutorState.learningMode) {
            "Guide" -> "Play"
            "Play" -> "FreePlay"
            else -> "Guide"
        }
        val commandText = "Switch to $nextMode mode"
        tutorState = AIPianoTutor.processUserMessage(tutorState, commandText)
    }

    val cycleHand = {
        val nextHand = when (tutorState.practiceHand) {
            "Right" -> "Left"
            "Left" -> "Both"
            else -> "Right"
        }
        val commandText = "Practice $nextHand hand"
        tutorState = AIPianoTutor.processUserMessage(tutorState, commandText)
    }

    val cycleSpeed = {
        val nextSpeed = when (tutorState.practiceSpeed) {
            1.0f -> 0.5f
            0.5f -> 0.7f
            0.7f -> 1.2f
            1.2f -> 1.5f
            else -> 1.0f
        }
        val speedLabel = when (nextSpeed) {
            0.5f -> "Very Slow (50%)"
            0.7f -> "Slow (70%)"
            1.0f -> "Normal (100%)"
            1.2f -> "Fast (120%)"
            else -> "Performance (150%)"
        }
        tutorState = tutorState.copy(
            practiceSpeed = nextSpeed,
            messages = tutorState.messages + ChatMessage(
                sender = "AI",
                text = "Adjusted playback and guidance speed to **$speedLabel**. Let's practice at this tempo!"
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // 1. Header Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(0.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = tutorState.song.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${tutorState.song.artist} • Key: ${tutorState.song.keySignature}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 2. Control chips row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Sheet Music Toggle Chip
                LessonControlChip(
                    label = "Sheet Music: ${if (showSheetMusic) "On" else "Off"}",
                    glowColor = AIStudioBlue,
                    onClick = { showSheetMusic = !showSheetMusic }
                )

                // Mode Chip
                LessonControlChip(
                    label = "Mode: ${tutorState.learningMode}",
                    glowColor = AIStudioPurple,
                    onClick = cycleMode
                )

                // Hand Chip
                LessonControlChip(
                    label = "Hand: ${tutorState.practiceHand}",
                    glowColor = AIStudioBlue,
                    onClick = cycleHand
                )

                // Speed Chip
                val speedText = when (tutorState.practiceSpeed) {
                    0.5f -> "Speed: 0.5x"
                    0.7f -> "Speed: 0.7x"
                    1.2f -> "Speed: 1.2x"
                    1.5f -> "Speed: 1.5x"
                    else -> "Speed: 1.0x"
                }
                LessonControlChip(
                    label = speedText,
                    glowColor = AIStudioPink,
                    onClick = cycleSpeed
                )

                // Labels Chip
                LessonControlChip(
                    label = "Labels: $noteLabelsMode",
                    glowColor = AIStudioTeal,
                    onClick = {
                        noteLabelsMode = when (noteLabelsMode) {
                            "C-Only" -> "All"
                            "All" -> "None"
                            else -> "C-Only"
                        }
                    }
                )
            }

            // 3. Scrollable chat area
            LazyColumn(
                state = chatListState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(tutorState.messages) { message ->
                    ChatBubble(message = message)
                }
            }

            // 4. Text Input field with glowing send border
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = userMessageText,
                    onValueChange = { userMessageText = it },
                    placeholder = {
                        Text(
                            "Ask AI Tutor... (e.g. explain chords, play it)",
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            fontSize = 13.sp
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (userMessageText.isNotEmpty()) {
                                val text = userMessageText
                                userMessageText = ""
                                focusManager.clearFocus()
                                tutorState = AIPianoTutor.processUserMessage(tutorState, text)
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .shadow(2.dp, shape = RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(20.dp))
                        .border(1.5.dp, movingGradientBrush, shape = RoundedCornerShape(20.dp))
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = {
                        if (userMessageText.isNotEmpty()) {
                            val text = userMessageText
                            userMessageText = ""
                            focusManager.clearFocus()
                            tutorState = AIPianoTutor.processUserMessage(tutorState, text)
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(AIStudioPurple, AIStudioPink))
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Send",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // 4.5. Sheet Music View (Animated in/out)
            AnimatedVisibility(
                visible = showSheetMusic,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                SheetMusicView(
                    notes = filteredNotes,
                    currentNoteIndex = tutorState.currentNoteIndex,
                    noteLabelsMode = noteLabelsMode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            // 5. Interactive Piano Keyboard
            val activeGuideMidis = when (tutorState.learningMode) {
                "Guide" -> currentTargetNote?.midiNote?.let { setOf(it) } ?: emptySet()
                "Play" -> activePlayMidis
                else -> emptySet() // Free play
            }

            // Keyboard octave offset chosen based on the range of notes being practiced in the
            // current hand mode. Basing this on the filtered set (rather than only right-hand
            // notes) ensures left-hand bass notes are reachable when practicing "Left" or "Both".
            val keyboardOctave = remember(tutorState.song, tutorState.practiceHand) {
                val notesToCover = AIPianoTutor.getFilteredNotes(tutorState)
                val midis = notesToCover.map { it.midiNote }.ifEmpty { listOf(60) }
                val avgMidi = midis.average()
                // The keyboard spans C[startOctave] to C[startOctave+2] (MIDI 12*(oct+1) .. +24).
                // Pick the start octave so the average note sits comfortably in the middle.
                val idealStartMidi = avgMidi - 12.0
                val idealOctave = (idealStartMidi / 12.0 - 1.0).toInt()
                idealOctave.coerceIn(1, 5)
            }

            // 4.7. Piano Tiles view (animated falling notes, visible ONLY in Play simulation mode)
            AnimatedVisibility(
                visible = playModeActive,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                val allNotes = remember(tutorState.song) {
                    tutorState.song.sections.firstOrNull()?.notes ?: emptyList()
                }
                PianoTilesView(
                    notes = allNotes,
                    playElapsedTimeMs = playElapsedTimeMs,
                    startOctave = keyboardOctave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            PianoKeyboard(
                activeGuideMidis = activeGuideMidis,
                audioSynth = audioSynth,
                onKeyPlay = { midiNote ->
                    val (updatedState, isCorrect) = AIPianoTutor.onUserPlayNote(tutorState, midiNote)
                    tutorState = updatedState
                },
                startOctave = keyboardOctave,
                noteLabelsMode = noteLabelsMode,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            )
        }
    }
}

// Sleek light theme control chip
@Composable
fun LessonControlChip(
    label: String,
    glowColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                Brush.horizontalGradient(listOf(glowColor.copy(alpha = 0.5f), Color.Transparent)),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

// Beautiful AI/User Chat Bubbles
@Composable
fun ChatBubble(message: ChatMessage) {
    val isAI = message.sender == "AI"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = if (isAI) Arrangement.Start else Arrangement.End,
        verticalAlignment = Alignment.Top
    ) {
        if (isAI) {
            // AI Icon / Avatar using premium sparkle gradient
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(AIStudioBlue, AIStudioPurple, AIStudioPink))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("✦", color = MaterialTheme.colorScheme.onPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.width(8.dp))

            // AI bubble (elegant light surface with outline glow)
            Box(
                modifier = Modifier
                    .weight(0.85f, fill = false)
                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        1.dp,
                        Brush.horizontalGradient(listOf(AIStudioPurple.copy(alpha = 0.25f), Color.Transparent)),
                        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
                    )
                    .shadow(1.dp, shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = parseSimpleMarkdown(message.text),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 18.sp
                )
            }
        } else {
            // User bubble (AI Studio violet-blue gradient)
            Box(
                modifier = Modifier
                    .weight(0.8f, fill = false)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
                    .background(
                        Brush.linearGradient(listOf(AIStudioPurple, AIStudioBlue))
                    )
                    .shadow(1.dp, shape = RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = message.text,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onPrimary,
                    lineHeight = 18.sp
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // User Icon / Avatar
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(0.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("U", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

fun parseSimpleMarkdown(input: String): AnnotatedString {
    val boldStyle = SpanStyle(fontWeight = FontWeight.Bold)
    val italicStyle = SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)

    return buildAnnotatedString {
        var remaining = input

        while (remaining.isNotEmpty()) {
            val boldStart = remaining.indexOf("**")
            val italicStart = remaining.indexOf("*")

            when {
                boldStart != -1 && (italicStart == -1 || boldStart <= italicStart) -> {
                    append(remaining.substring(0, boldStart))
                    remaining = remaining.substring(boldStart + 2)
                    val boldEnd = remaining.indexOf("**")
                    if (boldEnd != -1) {
                        withStyle(boldStyle) { append(remaining.substring(0, boldEnd)) }
                        remaining = remaining.substring(boldEnd + 2)
                    } else {
                        append(remaining)
                        break
                    }
                }
                italicStart != -1 -> {
                    append(remaining.substring(0, italicStart))
                    remaining = remaining.substring(italicStart + 1)
                    val italicEnd = remaining.indexOf("*")
                    if (italicEnd != -1) {
                        withStyle(italicStyle) { append(remaining.substring(0, italicEnd)) }
                        remaining = remaining.substring(italicEnd + 1)
                    } else {
                        append(remaining)
                        break
                    }
                }
                else -> {
                    append(remaining)
                    break
                }
            }
        }
    }
}

