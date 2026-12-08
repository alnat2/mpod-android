package com.paab.app.ui.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.paab.app.ui.theme.PaabTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ShowNotesMobileTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tappingShowNotesLinkDispatchesExternalUrl() {
        var openedUrl: String? = null
        composeRule.setContent {
            PaabTheme {
                ShowNotesMobile(
                    podcastTitle = "Podcast - Episode",
                    notes = "https://example.com/episode",
                    onOpenLink = { openedUrl = it }
                )
            }
        }

        composeRule.onNodeWithText("https://example.com/episode").performClick()

        composeRule.runOnIdle {
            assertEquals("https://example.com/episode", openedUrl)
        }
    }
}
