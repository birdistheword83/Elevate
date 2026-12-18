package ch.kevin.elevate

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Startet die echte App und klickt einmal durch alle Bildschirme. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h2400dp-xxhdpi")
class SmokeTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun clickThroughAllScreens() {
        rule.onNodeWithText("Willkommen bei Elevate").assertIsDisplayed()
        rule.onNodeWithText("Beispiel-Gewohnheiten laden").performClick()
        rule.onNodeWithText("1 Seite lesen").performClick()           // abhaken
        rule.onAllNodesWithText("Rückfall").onFirst().performClick()   // Rückfall melden
        rule.onNodeWithText("Tag abschliessen").performClick()
        rule.onNodeWithText("Tag abgeschlossen").assertIsDisplayed()
        rule.onNodeWithText("Kalender").performClick()
        rule.onNodeWithText("Alle").assertIsDisplayed()
        rule.onNodeWithText("Woche").performClick()
        rule.onNodeWithText("Wochen-Review").assertExists()
        rule.onNodeWithText("Statistik").performClick()
        rule.onNodeWithText("Pro Gewohnheit").assertExists()
        rule.onNodeWithText("Gewohnh.").performClick()
        rule.onNodeWithText("Glas Wasser").performClick()              // Editor
        rule.onNodeWithText("Gewohnheit bearbeiten").assertIsDisplayed()
        rule.onNodeWithText("x-mal pro Woche").performClick()
        rule.onNodeWithText("Ziel pro Woche").assertIsDisplayed()
        rule.onNodeWithText("?").performClick()
        rule.onNodeWithText("Verstanden").performClick()
        rule.onNodeWithText("Speichern").performClick()
        rule.onNodeWithText("2× pro Woche", substring = true).assertExists()
        rule.onNodeWithContentDescription("Einstellungen").performClick()
        rule.onNodeWithText("Sicherung speichern").assertExists()
        rule.onNodeWithContentDescription("Zurück").performClick()
        rule.onNodeWithText("Heute").performClick()
        rule.onNodeWithText("Diese Woche").assertExists()
    }
}
