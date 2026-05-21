package com.example.pianoforte.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pianoforte.music.PianoNote
import com.example.pianoforte.theme.*

@Composable
fun SheetMusicView(
    notes: List<PianoNote>,
    currentNoteIndex: Int,
    noteLabelsMode: String,
    modifier: Modifier = Modifier
) {
    // Grand Staff requires more vertical room (160dp height is perfect)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp)
            .shadow(2.dp, shape = RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(12.dp))
            .border(
                1.dp,
                Brush.horizontalGradient(listOf(AIStudioPurple.copy(alpha = 0.2f), Color.Transparent)),
                shape = RoundedCornerShape(12.dp)
            )
            .clip(RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.CenterStart
    ) {
        val outlineColor = MaterialTheme.colorScheme.outline
        
        // Staff Background Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Center of staff vertically
            val centerY = height / 2f
            val lineSpacing = 7.5.dp.toPx() // Condensed spacing slightly for two staves
            
            // Treble & Bass centers
            val trebleCenterY = centerY - 32.dp.toPx()
            val bassCenterY = centerY + 32.dp.toPx()

            val lineBrush = Brush.horizontalGradient(
                colors = listOf(
                    outlineColor.copy(alpha = 0.4f),
                    outlineColor.copy(alpha = 0.2f)
                )
            )

            // 1. Draw 5 lines of the Treble Staff & 5 lines of the Bass Staff
            for (i in -2..2) {
                // Treble staff lines
                val yTreble = trebleCenterY + i * lineSpacing
                drawLine(
                    brush = lineBrush,
                    start = Offset(24.dp.toPx(), yTreble),
                    end = Offset(width - 24.dp.toPx(), yTreble),
                    strokeWidth = 1.dp.toPx()
                )

                // Bass staff lines
                val yBass = bassCenterY + i * lineSpacing
                drawLine(
                    brush = lineBrush,
                    start = Offset(24.dp.toPx(), yBass),
                    end = Offset(width - 24.dp.toPx(), yBass),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // 2. Draw standard bar line brace on the left edge (at x = 24.dp)
            drawLine(
                color = outlineColor.copy(alpha = 0.7f),
                start = Offset(24.dp.toPx(), trebleCenterY - 2 * lineSpacing),
                end = Offset(24.dp.toPx(), bassCenterY + 2 * lineSpacing),
                strokeWidth = 1.2.dp.toPx()
            )

            // 3. Draw curly Grand Staff Brace on the left
            val braceX = 18.dp.toPx()
            val bracePath = Path().apply {
                val topY = trebleCenterY - 2 * lineSpacing
                val bottomY = bassCenterY + 2 * lineSpacing
                val midY = (topY + bottomY) / 2f
                
                // Outer curved bracket
                moveTo(braceX + 6.dp.toPx(), topY)
                cubicTo(braceX - 2.dp.toPx(), topY, braceX, midY - 10.dp.toPx(), braceX - 4.dp.toPx(), midY)
                cubicTo(braceX, midY + 10.dp.toPx(), braceX - 2.dp.toPx(), bottomY, braceX + 6.dp.toPx(), bottomY)
                
                // Outer thick line back up
                lineTo(braceX + 4.dp.toPx(), bottomY - 1.dp.toPx())
                cubicTo(braceX - 1.dp.toPx(), bottomY - 3.dp.toPx(), braceX - 1.dp.toPx(), midY + 10.dp.toPx(), braceX - 3.dp.toPx(), midY)
                cubicTo(braceX - 1.dp.toPx(), midY - 10.dp.toPx(), braceX - 1.dp.toPx(), topY + 3.dp.toPx(), braceX + 4.dp.toPx(), topY + 1.dp.toPx())
                close()
            }
            drawPath(path = bracePath, color = outlineColor.copy(alpha = 0.6f))

            // 4. Draw Treble Clef (G-Clef) on top staff
            val clefX = 35.dp.toPx()
            val clefPath = Path().apply {
                moveTo(clefX, trebleCenterY + 2.5f * lineSpacing)
                cubicTo(
                    clefX - 8.dp.toPx(), trebleCenterY + 3f * lineSpacing,
                    clefX - 8.dp.toPx(), trebleCenterY + 1f * lineSpacing,
                    clefX, trebleCenterY + 1.2f * lineSpacing
                )
                lineTo(clefX + 4.dp.toPx(), trebleCenterY - 3f * lineSpacing)
                cubicTo(
                    clefX + 8.dp.toPx(), trebleCenterY - 3.8f * lineSpacing,
                    clefX - 2.dp.toPx(), trebleCenterY - 3.8f * lineSpacing,
                    clefX - 1.dp.toPx(), trebleCenterY - 2.5f * lineSpacing
                )
                lineTo(clefX - 1.dp.toPx(), trebleCenterY + 2.8f * lineSpacing)
                cubicTo(
                    clefX - 3.dp.toPx(), trebleCenterY + 3.2f * lineSpacing,
                    clefX - 7.dp.toPx(), trebleCenterY + 3.2f * lineSpacing,
                    clefX - 6.dp.toPx(), trebleCenterY + 2.8f * lineSpacing
                )
            }
            drawPath(
                path = clefPath,
                brush = Brush.linearGradient(listOf(AIStudioBlue, AIStudioPurple)),
                style = Stroke(width = 1.8.dp.toPx())
            )
            drawCircle(
                color = AIStudioPurple,
                radius = 2.5.dp.toPx(),
                center = Offset(clefX, trebleCenterY + 1.2f * lineSpacing)
            )

            // 5. Draw Bass Clef (F-Clef) on bottom staff
            val bassClefX = 35.dp.toPx()
            val bassFLineY = bassCenterY - lineSpacing
            val bassClefPath = Path().apply {
                moveTo(bassClefX, bassFLineY)
                cubicTo(
                    bassClefX + 5.dp.toPx(), bassFLineY - 8.dp.toPx(),
                    bassClefX + 11.dp.toPx(), bassFLineY + 2.dp.toPx(),
                    bassClefX + 4.dp.toPx(), bassCenterY + 1.5f * lineSpacing
                )
                cubicTo(
                    bassClefX + 2.dp.toPx(), bassCenterY + 2f * lineSpacing,
                    bassClefX - 1.dp.toPx(), bassCenterY + 2f * lineSpacing,
                    bassClefX - 1.dp.toPx(), bassCenterY + 1.2f * lineSpacing
                )
            }
            drawPath(
                path = bassClefPath,
                brush = Brush.linearGradient(listOf(AIStudioPink, AIStudioPurple)),
                style = Stroke(width = 1.8.dp.toPx())
            )
            drawCircle(
                color = AIStudioPurple,
                radius = 2.5.dp.toPx(),
                center = Offset(bassClefX, bassFLineY)
            )
            drawCircle(
                color = AIStudioPurple,
                radius = 1.2.dp.toPx(),
                center = Offset(bassClefX + 12.dp.toPx(), bassFLineY - 4.dp.toPx())
            )
            drawCircle(
                color = AIStudioPurple,
                radius = 1.2.dp.toPx(),
                center = Offset(bassClefX + 12.dp.toPx(), bassFLineY + 4.dp.toPx())
            )
        }

        // Horizontal Scrolling Notes Layer
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val constraintsWidth = maxWidth
            
            val notesToShow = remember(notes, currentNoteIndex) {
                val start = maxOf(0, currentNoteIndex - 3)
                val end = minOf(notes.size - 1, currentNoteIndex + 9)
                (start..end).map { idx -> Pair(idx, notes[idx]) }
            }

            notesToShow.forEach { (idx, note) ->
                val noteSpacing = 42.dp
                val centerOffsetFraction = 0.55f
                val horizontalPosition = constraintsWidth * centerOffsetFraction + noteSpacing * (idx - currentNoteIndex)

                if (horizontalPosition > 60.dp && horizontalPosition < constraintsWidth - 20.dp) {
                    Box(
                        modifier = Modifier
                            .offset(x = horizontalPosition, y = 0.dp)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        NoteRenderer(
                            note = note,
                            isActive = idx == currentNoteIndex,
                            isPassed = idx < currentNoteIndex,
                            noteLabelsMode = noteLabelsMode
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NoteRenderer(
    note: PianoNote,
    isActive: Boolean,
    isPassed: Boolean,
    noteLabelsMode: String
) {
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1.25f else 1.0f,
        animationSpec = tween(durationMillis = 150)
    )

    // Diatonic mapping
    val step: Int = remember(note.midiNote) {
        midiToDiatonicStep(note.midiNote)
    }

    val lineSpacing = 7.5.dp
    val halfSpacing = lineSpacing / 2f
    
    // Treble staff center line is B4 (diatonic step 6)
    // Bass staff center line is D3 (diatonic step -6)
    val isLeftHand = note.isLeftHand
    val yOffset = if (isLeftHand) {
        // Bass clef vertical positioning relative to D3 (-6) and bassCenterY (+32dp)
        32.dp + halfSpacing * -(step + 6)
    } else {
        // Treble clef vertical positioning relative to B4 (6) and trebleCenterY (-32dp)
        (-32).dp + halfSpacing * -(step - 6)
    }

    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface

    Box(
        modifier = Modifier
            .offset(y = yOffset)
            .width(28.dp)
            .height(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val cx = width / 2f
            val cy = height / 2f
            val spacingPx = lineSpacing.toPx()

            // 1. Draw Ledger Lines based on staff specific step ranges
            if (isLeftHand) {
                // Bass staff Middle C (step 0) and higher ledger lines
                if (step >= 0) {
                    var s = 0
                    while (s <= step) {
                        // step -2 is top line A3. Middle C (step 0) is one ledger line above A3.
                        // Relative offset from Middle C
                        val ledgerY = cy - (spacingPx * (s - step) / 2f)
                        drawLine(
                            color = onSurfaceColor.copy(alpha = 0.8f),
                            start = Offset(cx - 9.dp.toPx(), ledgerY),
                            end = Offset(cx + 9.dp.toPx(), ledgerY),
                            strokeWidth = 1.2.dp.toPx()
                        )
                        s += 2
                    }
                }
                // Bass staff bottom ledger lines: E2 (step -12) and lower
                if (step <= -12) {
                    var s = -12
                    while (s >= step) {
                        val ledgerY = cy + (spacingPx * (s - step) / 2f)
                        drawLine(
                            color = onSurfaceColor.copy(alpha = 0.8f),
                            start = Offset(cx - 9.dp.toPx(), ledgerY),
                            end = Offset(cx + 9.dp.toPx(), ledgerY),
                            strokeWidth = 1.2.dp.toPx()
                        )
                        s -= 2
                    }
                }
            } else {
                // Treble staff bottom ledger lines: Middle C (step 0) and lower
                if (step <= 0) {
                    var s = 0
                    while (s >= step) {
                        val ledgerY = cy + (spacingPx * (s - step) / 2f)
                        drawLine(
                            color = onSurfaceColor.copy(alpha = 0.8f),
                            start = Offset(cx - 9.dp.toPx(), ledgerY),
                            end = Offset(cx + 9.dp.toPx(), ledgerY),
                            strokeWidth = 1.2.dp.toPx()
                        )
                        s -= 2
                    }
                }
                // Treble staff top ledger lines: A5 (step 12) and higher
                if (step >= 12) {
                    var s = 12
                    while (s <= step) {
                        val ledgerY = cy - (spacingPx * (s - step) / 2f)
                        drawLine(
                            color = onSurfaceColor.copy(alpha = 0.8f),
                            start = Offset(cx - 9.dp.toPx(), ledgerY),
                            end = Offset(cx + 9.dp.toPx(), ledgerY),
                            strokeWidth = 1.2.dp.toPx()
                        )
                        s += 2
                    }
                }
            }

            // 2. Note Head tilted ellipse
            val ovalWidth = 12.dp.toPx() * scale
            val ovalHeight = 8.5.dp.toPx() * scale

            val noteBrush = when {
                isActive -> Brush.linearGradient(listOf(AIStudioTeal, AIStudioPurple, AIStudioPink))
                isPassed -> Brush.linearGradient(listOf(Color(0xFF9CA3AF), Color(0xFFD1D5DB)))
                else -> Brush.linearGradient(
                    listOf(
                        onSurfaceColor.copy(alpha = 0.8f),
                        onSurfaceColor.copy(alpha = 0.6f)
                    )
                )
            }

            drawOval(
                brush = noteBrush,
                topLeft = Offset(cx - ovalWidth / 2f, cy - ovalHeight / 2f),
                size = Size(ovalWidth, ovalHeight)
            )

            // Sharp Accidental drawing if note is sharp
            if (note.noteName.contains("#") || note.noteName.contains("♯")) {
                val accBrush = if (isActive) Brush.linearGradient(listOf(AIStudioPurple, AIStudioPink)) else Brush.linearGradient(listOf(Color(0xFF4B5563), Color(0xFF4B5563)))
                val accX = cx - ovalWidth / 1.1f
                val accY = cy - 0.5.dp.toPx()
                drawLine(brush = accBrush, start = Offset(accX - 2.5.dp.toPx(), accY - 4.dp.toPx()), end = Offset(accX - 2.5.dp.toPx(), accY + 4.dp.toPx()), strokeWidth = 1.dp.toPx())
                drawLine(brush = accBrush, start = Offset(accX + 1.dp.toPx(), accY - 4.dp.toPx()), end = Offset(accX + 1.dp.toPx(), accY + 4.dp.toPx()), strokeWidth = 1.dp.toPx())
                drawLine(brush = accBrush, start = Offset(accX - 4.5.dp.toPx(), accY - 2.dp.toPx()), end = Offset(accX + 2.5.dp.toPx(), accY - 1.5.dp.toPx()), strokeWidth = 1.dp.toPx())
                drawLine(brush = accBrush, start = Offset(accX - 4.5.dp.toPx(), accY + 1.5.dp.toPx()), end = Offset(accX + 2.5.dp.toPx(), accY + 2.dp.toPx()), strokeWidth = 1.dp.toPx())
            }

            // 3. Draw Stem
            // Stems point down for high notes, up for low notes.
            // Center of treble staff is step 6. Center of bass staff is step -6.
            val centerStep = if (isLeftHand) -6 else 6
            val stemLen = 16.dp.toPx() * scale
            val stemWidth = 1.dp.toPx()
            val stemBrush = if (isActive) Brush.linearGradient(listOf(AIStudioPurple, AIStudioPink)) else Brush.linearGradient(
                listOf(onSurfaceColor.copy(alpha = 0.6f), onSurfaceColor.copy(alpha = 0.5f))
            )

            if (step < centerStep) {
                // Stem UP on RIGHT side
                drawLine(
                    brush = stemBrush,
                    start = Offset(cx + ovalWidth / 2.2f, cy - 1.5.dp.toPx()),
                    end = Offset(cx + ovalWidth / 2.2f, cy - stemLen),
                    strokeWidth = stemWidth
                )
            } else {
                // Stem DOWN on LEFT side
                drawLine(
                    brush = stemBrush,
                    start = Offset(cx - ovalWidth / 2.2f, cy + 1.5.dp.toPx()),
                    end = Offset(cx - ovalWidth / 2.2f, cy + stemLen),
                    strokeWidth = stemWidth
                )
            }
        }

        // 4. Render Note Label
        val shouldShowLabel = when (noteLabelsMode) {
            "All" -> true
            "C-Only" -> note.noteName.startsWith("C")
            else -> false
        }

        if (shouldShowLabel) {
            val centerStep = if (isLeftHand) -6 else 6
            val labelOffset = if (step >= centerStep) (-16).dp else 16.dp
            Text(
                text = note.noteName,
                color = if (isActive) AIStudioPurple else onSurfaceVariantColor,
                fontSize = 7.5.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier
                    .offset(y = labelOffset)
                    .background(
                        surfaceColor.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(3.dp)
                    )
                    .padding(horizontal = 2.dp, vertical = 0.5.dp)
            )
        }
    }
}

// Convert MIDI number to diatonic step index (Middle C = C4 = step 0)
fun midiToDiatonicStep(midi: Int): Int {
    val baseMidi = 60 // C4
    val midiDiff = midi - baseMidi
    // Diatonic intervals in semitones: C=0, C#=0(acc), D=1, D#=1(acc), E=2, F=3, F#=3(acc), G=4, G#=4(acc), A=5, A#=5(acc), B=6
    val semitonesToSteps = listOf(0, 0, 1, 1, 2, 3, 3, 4, 4, 5, 5, 6)
    
    val octaves = midiDiff / 12
    val remainder = midiDiff % 12
    
    val adjustedRemainder = if (remainder < 0) remainder + 12 else remainder
    val adjustedOctaves = if (remainder < 0) octaves - 1 else octaves
    
    return adjustedOctaves * 7 + semitonesToSteps[adjustedRemainder]
}
