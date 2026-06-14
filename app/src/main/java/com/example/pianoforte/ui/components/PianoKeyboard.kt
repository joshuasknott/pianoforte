package com.example.pianoforte.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pianoforte.audio.AudioSynth
import com.example.pianoforte.music.MusicEngine
import com.example.pianoforte.theme.EmeraldCorrect

// Represents a key's visual configuration
data class KeyInfo(
    val midiNote: Int,
    val noteName: String,
    val isBlack: Boolean,
    val whiteIndex: Int = -1 // Position in white key array if white
)

@Composable
fun PianoKeyboard(
    activeGuideMidis: Set<Int>,          // The notes the AI wants you to play (polyphonic!)
    audioSynth: AudioSynth?,
    onKeyPlay: (Int) -> Unit,           // Callback when user plays a key
    modifier: Modifier = Modifier,
    startOctave: Int = 4,                // Default starts at Middle C (C4)
    noteLabelsMode: String = "C-Only"    // "C-Only", "All", "None"
) {
    // Generate the notes for a 2-octave keyboard (C4 to B5, or C[octave] to B[octave+1])
    val startMidi = 12 * (startOctave + 1) // C4 is 60
    val keys = remember(startMidi) {
        val list = mutableListOf<KeyInfo>()
        val semitones = listOf(
            Pair("C", false), Pair("C#", true), Pair("D", false), Pair("D#", true),
            Pair("E", false), Pair("F", false), Pair("F#", true), Pair("G", false),
            Pair("G#", true), Pair("A", false), Pair("A#", true), Pair("B", false)
        )

        var whiteCount = 0
        // Generate 2 octaves (24 semitones) + high C (25 notes total)
        for (i in 0..24) {
            val midi = startMidi + i
            val semitoneIndex = i % 12
            val octave = startOctave + (i / 12)
            val (name, isBlack) = semitones[semitoneIndex]
            val fullNoteName = "$name$octave"

            if (isBlack) {
                list.add(KeyInfo(midi, fullNoteName, isBlack = true))
            } else {
                list.add(KeyInfo(midi, fullNoteName, isBlack = false, whiteIndex = whiteCount))
                whiteCount++
            }
        }
        list
    }

    val whiteKeys = keys.filter { !it.isBlack }
    val blackKeys = keys.filter { it.isBlack }

    // Screen dimension calculation to fit keyboard beautifully
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val density = LocalDensity.current

    // White key width dynamically scales to fit 15 white keys across the screen nicely, with a minimum size
    val paddingSpace = 32.dp
    val whiteKeyWidth = maxOf(42.dp, (screenWidth - paddingSpace) / 15)
    val blackKeyWidth = whiteKeyWidth * 0.6f

    val whiteKeyHeight = 170.dp
    val blackKeyHeight = whiteKeyHeight * 0.62f

    // Track active user pressed keys locally for visual press feedback
    val pressedKeys = remember { mutableStateMapOf<Int, Boolean>() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(whiteKeyHeight + 20.dp)
            .padding(vertical = 8.dp)
    ) {
        // 1. Render White Keys
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, shape = RoundedCornerShape(12.dp))
        ) {
            whiteKeys.forEach { key ->
                val isPressed = pressedKeys[key.midiNote] == true
                val isGuide = activeGuideMidis.contains(key.midiNote)

                WhitePianoKey(
                    key = key,
                    isPressed = isPressed,
                    isGuide = isGuide,
                    width = whiteKeyWidth,
                    height = whiteKeyHeight,
                    noteLabelsMode = noteLabelsMode,
                    onPress = {
                        pressedKeys[key.midiNote] = true
                        audioSynth?.playNote(MusicEngine.midiToFreq(key.midiNote))
                        onKeyPlay(key.midiNote)
                    },
                    onRelease = {
                        pressedKeys[key.midiNote] = false
                        audioSynth?.releaseNote(MusicEngine.midiToFreq(key.midiNote))
                    }
                )
            }
        }

        // 2. Overlap Black Keys
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 0.dp) // Offset matching start of Row
        ) {
            blackKeys.forEach { key ->
                // Calculate position based on MIDI note number relative to startMidi
                val relativeMidi = key.midiNote - startMidi
                val semitoneIndex = relativeMidi % 12
                val octaveOffset = (relativeMidi / 12) * 7 // 7 white keys per octave

                val whiteIndexOffset = octaveOffset + when (semitoneIndex) {
                    1 -> 1  // C# sits between C (0) and D (1)
                    3 -> 2  // D# sits between D (1) and E (2)
                    6 -> 4  // F# sits between F (3) and G (4)
                    8 -> 5  // G# sits between G (4) and A (5)
                    10 -> 6 // A# sits between A (5) and B (6)
                    else -> 0
                }

                // Calculate horizontal pixel offset
                val leftOffset = (whiteKeyWidth * whiteIndexOffset) - (blackKeyWidth / 2)

                val isPressed = pressedKeys[key.midiNote] == true
                val isGuide = activeGuideMidis.contains(key.midiNote)

                Box(
                    modifier = Modifier
                        .offset(x = leftOffset)
                        .width(blackKeyWidth)
                        .height(blackKeyHeight)
                ) {
                    BlackPianoKey(
                        key = key,
                        isPressed = isPressed,
                        isGuide = isGuide,
                        width = blackKeyWidth,
                        height = blackKeyHeight,
                        noteLabelsMode = noteLabelsMode,
                        onPress = {
                            pressedKeys[key.midiNote] = true
                            audioSynth?.playNote(MusicEngine.midiToFreq(key.midiNote))
                            onKeyPlay(key.midiNote)
                        },
                        onRelease = {
                            pressedKeys[key.midiNote] = false
                            audioSynth?.releaseNote(MusicEngine.midiToFreq(key.midiNote))
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun WhitePianoKey(
    key: KeyInfo,
    isPressed: Boolean,
    isGuide: Boolean,
    width: Dp,
    height: Dp,
    noteLabelsMode: String,
    onPress: () -> Unit,
    onRelease: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outline
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant

    val elevation by animateDpAsState(
        targetValue = if (isPressed) 1.dp else 4.dp,
        animationSpec = tween(durationMillis = 80)
    )

    val backgroundBrush = when {
        isPressed && isGuide -> Brush.verticalGradient(
            colors = listOf(Color(0xFFFFFFFF), EmeraldCorrect, Color(0xFF047857))
        )
        isPressed -> Brush.verticalGradient(
            colors = listOf(surfaceVariantColor, MaterialTheme.colorScheme.outline)
        )
        isGuide -> Brush.verticalGradient(
            colors = listOf(MaterialTheme.colorScheme.primaryContainer, primaryColor.copy(alpha = 0.3f))
        )
        else -> Brush.verticalGradient(
            colors = listOf(MaterialTheme.colorScheme.surface, surfaceVariantColor)
        )
    }

    val borderStrokeColor by animateColorAsState(
        targetValue = when {
            isGuide -> primaryColor
            isPressed -> outlineColor
            else -> surfaceVariantColor
        },
        animationSpec = tween(durationMillis = 100)
    )

    val borderStrokeWidth = if (isGuide) 2.5.dp else 0.5.dp

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .padding(horizontal = 0.5.dp)
            .shadow(elevation, shape = RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp))
            .background(backgroundBrush, shape = RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp))
            .border(borderStrokeWidth, borderStrokeColor, shape = RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp))
            .clip(RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp))
            .pointerInput(key.midiNote) {
                detectTapGestures(
                    onPress = {
                        onPress()
                        tryAwaitRelease()
                        onRelease()
                    }
                )
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        val shouldShowLabel = when (noteLabelsMode) {
            "All" -> true
            "C-Only" -> key.noteName.startsWith("C")
            else -> false
        }
        if (shouldShowLabel) {
            Text(
                text = key.noteName,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (isGuide) primaryColor else onSurfaceColor.copy(alpha = 0.6f),
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
    }
}

@Composable
fun BlackPianoKey(
    key: KeyInfo,
    isPressed: Boolean,
    isGuide: Boolean,
    width: Dp,
    height: Dp,
    noteLabelsMode: String,
    onPress: () -> Unit,
    onRelease: () -> Unit
) {
    val outlineColor = MaterialTheme.colorScheme.outline
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val primaryColor = MaterialTheme.colorScheme.primary

    val keyBrush = when {
        isPressed && isGuide -> Brush.verticalGradient(
            colors = listOf(outlineColor, EmeraldCorrect, Color(0xFF065F46))
        )
        isPressed -> Brush.verticalGradient(
            colors = listOf(MaterialTheme.colorScheme.surfaceVariant, outlineColor)
        )
        isGuide -> Brush.verticalGradient(
            colors = listOf(secondaryColor, secondaryColor, primaryColor)
        )
        else -> Brush.verticalGradient(
            colors = listOf(outlineColor, MaterialTheme.colorScheme.onSurface, Color.Black)
        )
    }

    val borderStrokeColor by animateColorAsState(
        targetValue = when {
            isGuide -> secondaryColor
            isPressed -> outlineColor
            else -> Color.Black
        },
        animationSpec = tween(durationMillis = 100)
    )

    val borderStrokeWidth = if (isGuide) 2.dp else 1.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .shadow(6.dp, shape = RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
            .background(keyBrush, shape = RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
            .border(borderStrokeWidth, borderStrokeColor, shape = RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
            .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
            .pointerInput(key.midiNote) {
                detectTapGestures(
                    onPress = {
                        onPress()
                        tryAwaitRelease()
                        onRelease()
                    }
                )
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        val shouldShowLabel = when (noteLabelsMode) {
            "All" -> true
            "C-Only" -> key.noteName.startsWith("C#")
            else -> false
        }
        if (shouldShowLabel) {
            Text(
                text = if (noteLabelsMode == "All") key.noteName else "♯",
                fontSize = if (noteLabelsMode == "All") 6.sp else 8.sp,
                color = if (isGuide) secondaryColor else onSurfaceColor.copy(alpha = 0.5f),
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
    }
}
