package au.edu.jcu.cppsteps

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Run on a clean API 26+ emulator/device; host results do not imply this test was run. */
@RunWith(AndroidJUnit4::class)
class DeviceSmokeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun opensCoreScreensAndChangesLanguage() {
        compose.waitUntil(15_000) { compose.onAllNodesWithTag("home_start").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("nav_learn").performClick()
        compose.onNodeWithTag("topic_search").assertExists()
        compose.onNodeWithTag("nav_stats").performClick()
        compose.onNodeWithTag("statistics_screen").assertExists()
        compose.onNodeWithTag("nav_settings").performClick()
        compose.onNodeWithTag("language_zh").performScrollTo().performClick()
        compose.onNodeWithText("语言").assertExists()
        compose.onNodeWithTag("language_en").performScrollTo().performClick()
        compose.onNodeWithText("Language").assertExists()
        compose.onNodeWithTag("nav_home").performClick()
        compose.onNodeWithTag("home_start").assertExists()
    }
}
