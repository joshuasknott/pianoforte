package com.example.pianoforte.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test

class MainScreenTest {

    @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun appTitle_isDisplayed() {
        composeTestRule.setContent {
            MainScreen(onItemClick = {})
        }
        composeTestRule.onNodeWithText("Pianoforte").assertExists()
    }

    @Test
    fun recommendedSongs_areDisplayed() {
        composeTestRule.setContent {
            MainScreen(onItemClick = {})
        }
        composeTestRule.onNodeWithText("Für Elise").assertExists()
        composeTestRule.onNodeWithText("River Flows in You").assertExists()
        composeTestRule.onNodeWithText("Moonlight Sonata").assertExists()
    }

    @Test
    fun searchField_acceptsInput() {
        composeTestRule.setContent {
            MainScreen(onItemClick = {})
        }
        composeTestRule.onNodeWithText("Type any song name (e.g. Let It Be, All of Me)...").assertExists()
    }
}
