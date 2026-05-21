package com.example.pianoforte.ui.main

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.runtime.NavKey
import com.example.pianoforte.Lesson
import com.example.pianoforte.R
import com.example.pianoforte.theme.*


// Data class representing a recommended song card
data class RecommendedSong(
    val title: String,
    val artist: String,
    val description: String,
    val difficulty: String,
    val startGradient: Color,
    val endGradient: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onItemClick: (NavKey) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }

    // Infinite transition for moving gradient border & brand text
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

    val recommendedSongs = remember {
        listOf(
            RecommendedSong(
                "Für Elise", "L. Beethoven",
                "Delicate classical chromatic theme.", "Medium",
                GeminiBlue, GeminiPurple
            ),
            RecommendedSong(
                "River Flows in You", "Yiruma",
                "Soothing modern ambient melody.", "Medium",
                GeminiPurple, GeminiPink
            ),
            RecommendedSong(
                "Moonlight Sonata", "L. Beethoven",
                "Melancholic, flowing triplets.", "Hard",
                GeminiBlue, GeminiCyan
            ),
            RecommendedSong(
                "Bohemian Rhapsody", "Queen",
                "Epic rock ballad piano intro.", "Hard",
                GeminiPink, GeminiPurple
            ),
            RecommendedSong(
                "Canon in D", "J. Pachelbel",
                "Timeless harmonic progression.", "Easy",
                GeminiCyan, GeminiBlue
            ),
            RecommendedSong(
                "Happy Birthday", "Traditional",
                "Simple festive celebration tune.", "Easy",
                EmeraldCorrect, GeminiBlue
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // 1. Sleek Logo/Icon using custom generated brand image!
            GeminiSparkleLogo(modifier = Modifier.size(72.dp))

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Google AI Studio Palette Gradient Title Text
            Text(
                text = "Pianoforte",
                fontSize = 42.sp,
                fontWeight = FontWeight.ExtraBold,
                style = TextStyle(
                    brush = movingGradientBrush,
                    drawStyle = Stroke(width = 3.5f, join = StrokeJoin.Round)
                ),
                letterSpacing = 1.sp
            )

            Text(
                text = "Learn your favorite songs interactively with an AI piano guide.",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 6.dp)
                    .fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(28.dp))

            // 3. Glowing Google AI Studio Prompt Gradient Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        "Type any song name (e.g. Let It Be, All of Me)...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        fontSize = 13.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onItemClick(Lesson(searchQuery)) }
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Start Lesson",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(
                    onGo = {
                        if (searchQuery.isNotEmpty()) {
                            onItemClick(Lesson(searchQuery))
                        }
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = Color.Transparent, // Drawn by gradient border modifier
                    unfocusedBorderColor = Color.Transparent,
                    cursorColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(3.dp, shape = RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(14.dp))
                    .border(
                        1.5.dp,
                        movingGradientBrush,
                        shape = RoundedCornerShape(14.dp)
                    )
            )

            Spacer(modifier = Modifier.height(32.dp))

            // 4. Grid header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                Text(
                    text = "Recommended Lessons",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5. Grid list of recommended songs
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(recommendedSongs) { song ->
                    RecommendedSongCard(
                        song = song,
                        onClick = { onItemClick(Lesson(song.title)) }
                    )
                }
            }
        }
    }
}

// Sleek App Logo using custom generated PNG brand asset
@Composable
fun GeminiSparkleLogo(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.pianoforte_logo),
            contentDescription = "Pianoforte Brand Logo",
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .border(1.5.dp, MaterialTheme.colorScheme.outline, shape = RoundedCornerShape(16.dp))
        )
    }
}

// Dynamic Recommended Song Card
@Composable
fun RecommendedSongCard(
    song: RecommendedSong,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .shadow(2.dp, shape = RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, shape = RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.05f), Color.Transparent)
                    )
                )
                .padding(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Title and Artist
                Text(
                    text = song.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = song.artist,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.weight(1f))

                // Short Description
                Text(
                    text = song.description,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 2,
                    lineHeight = 11.sp
                )

                Spacer(modifier = Modifier.weight(1f))

                // Bottom row with glowing difficulty tag
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val difficultyColor = when (song.difficulty) {
                        "Easy" -> EmeraldCorrect
                        "Medium" -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.tertiary
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(difficultyColor.copy(alpha = 0.1f))
                            .border(0.5.dp, difficultyColor.copy(alpha = 0.4f), shape = RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = song.difficulty,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = difficultyColor
                        )
                    }

                    // Interactive arrow glow
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Start",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

