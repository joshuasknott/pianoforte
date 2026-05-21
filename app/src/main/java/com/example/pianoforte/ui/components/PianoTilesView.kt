package com.example.pianoforte.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.pianoforte.music.PianoNote
import com.example.pianoforte.theme.*

@Composable
fun PianoTilesView(
    notes: List<PianoNote>,
    playElapsedTimeMs: Long,
    startOctave: Int = 4,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp

    val paddingSpace = 32.dp
    val whiteKeyWidth = maxOf(42.dp, (screenWidth - paddingSpace) / 15)
    val blackKeyWidth = whiteKeyWidth * 0.6f

    val startMidi = 12 * (startOctave + 1) // C4 is 60

    val density = LocalDensity.current
    val whiteKeyWidthPx = with(density) { whiteKeyWidth.toPx() }
    val blackKeyWidthPx = with(density) { blackKeyWidth.toPx() }

    // Constants for falling physics
    val pixelsPerMs = 0.35f // Speed of note descent
    val hitLineHeightDp = 4.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .background(Color(0x0A000000))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val hitLineY = height - 4.dp.toPx()

            // 1. Draw lane grid lines for white keys
            val laneBrush = Brush.verticalGradient(
                listOf(Color(0x05000000), Color(0x18000000))
            )
            for (i in 0..15) {
                val x = i * whiteKeyWidthPx
                drawLine(
                    brush = laneBrush,
                    start = Offset(x, 0f),
                    end = Offset(x, height),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // 2. Draw the bottom target hit line (Google AI Studio aesthetic gradient)
            drawRect(
                brush = Brush.horizontalGradient(
                    listOf(AIStudioBlue, AIStudioPurple, AIStudioPink, AIStudioTeal)
                ),
                topLeft = Offset(0f, hitLineY),
                size = Size(width, 4.dp.toPx())
            )

            // 3. Draw falling note tiles
            notes.forEach { note ->
                // Determine horizontal coordinates for the note
                val relativeMidi = note.midiNote - startMidi
                val semitoneIndex = relativeMidi % 12
                val octaveOffset = (relativeMidi / 12) * 7 // 7 white keys per octave

                val (leftPx, widthPx) = if (semitoneIndex in listOf(1, 3, 6, 8, 10)) {
                    // Black key
                    val whiteIndexOffset = when (semitoneIndex) {
                        1 -> 1
                        3 -> 2
                        6 -> 4
                        8 -> 5
                        10 -> 6
                        else -> 0
                    }
                    val left = (whiteKeyWidthPx * (octaveOffset + whiteIndexOffset)) - (blackKeyWidthPx / 2f)
                    Pair(left, blackKeyWidthPx)
                } else {
                    // White key
                    val whiteIndexOffset = when (semitoneIndex) {
                        0 -> 0
                        2 -> 1
                        4 -> 2
                        5 -> 3
                        7 -> 4
                        9 -> 5
                        11 -> 6
                        else -> 0
                    }
                    val left = whiteKeyWidthPx * (octaveOffset + whiteIndexOffset)
                    Pair(left, whiteKeyWidthPx)
                }

                // Vertical falling physics
                // The bottom of the falling tile represents the note's start time.
                // The top of the falling tile represents the note's end time.
                val timeUntilStart = note.startTimeMs - playElapsedTimeMs
                val timeUntilEnd = (note.startTimeMs + note.durationMs) - playElapsedTimeMs

                // Note is visible if it has not completely scrolled off the bottom yet,
                // and has not started too far off the top
                val tileBottomY = hitLineY - (timeUntilStart * pixelsPerMs)
                val tileTopY = hitLineY - (timeUntilEnd * pixelsPerMs)

                if (tileBottomY > 0f && tileTopY < height) {
                    val tileHeight = tileBottomY - tileTopY
                    val isActive = playElapsedTimeMs in note.startTimeMs..(note.startTimeMs + note.durationMs)

                    // Pick custom gradient brushes for premium looks
                    val tileBrush = if (isActive) {
                        if (note.isLeftHand) {
                            // Left hand active glow (Orange/Amber gradient)
                            Brush.verticalGradient(listOf(Color(0xFFFFB03A), Color(0xFFFF7E15)))
                        } else {
                            // Right hand active glow (Gemini Pink/Purple/Blue gradient)
                            Brush.verticalGradient(listOf(AIStudioPink, AIStudioPurple, AIStudioBlue))
                        }
                    } else {
                        if (note.isLeftHand) {
                            // Left hand idle (Muted Teal/Emerald gradient)
                            Brush.verticalGradient(listOf(AIStudioTeal.copy(alpha = 0.5f), Color(0x3310B981)))
                        } else {
                            // Right hand idle (Muted Blue/Purple gradient)
                            Brush.verticalGradient(listOf(AIStudioBlue.copy(alpha = 0.5f), AIStudioPurple.copy(alpha = 0.4f)))
                        }
                    }

                    // Render note tile as an elegant rounded rectangle
                    drawRoundRect(
                        brush = tileBrush,
                        topLeft = Offset(leftPx + 2.dp.toPx(), maxOf(0f, tileTopY)),
                        size = Size(widthPx - 4.dp.toPx(), minOf(height, tileHeight)),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )

                    // Draw borders for active playing tiles to pop out
                    if (isActive) {
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(leftPx + 2.dp.toPx(), maxOf(0f, tileTopY)),
                            size = Size(widthPx - 4.dp.toPx(), minOf(height, tileHeight)),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                            style = Stroke(width = 1.5.dp.toPx())
                        )

                        // Glowing hit sparks on the target hit line
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    if (note.isLeftHand) Color(0xFFFFB03A) else AIStudioPurple,
                                    Color.Transparent
                                ),
                                center = Offset(leftPx + widthPx / 2f, hitLineY),
                                radius = 24.dp.toPx()
                            ),
                            topLeft = Offset(leftPx - 8.dp.toPx(), hitLineY - 8.dp.toPx()),
                            size = Size(widthPx + 16.dp.toPx(), 16.dp.toPx())
                        )
                    }
                }
            }
        }
    }
}
