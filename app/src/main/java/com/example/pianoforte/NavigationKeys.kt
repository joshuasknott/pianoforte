package com.example.pianoforte

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object Main : NavKey

@Serializable
data class Lesson(val songTitle: String) : NavKey
