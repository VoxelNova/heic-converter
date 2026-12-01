package com.voxelnova.heicconverter

import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.activity.ComponentActivity
import com.voxelnova.heicconverter.ui.HeicTheme
import com.voxelnova.heicconverter.ui.MainScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h914dp-xxhdpi")
class MainScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun emptyScreenShowsPickButton() {
        var picked = false
        rule.setContent {
            HeicTheme {
                MainScreen(
                    state = UiState(),
                    settings = ConvertSettings(),
                    onPick = { picked = true },
                    onConvert = {}, onClear = {}, onShare = {}, onQuality = {}, onKeepExif = {},
                )
            }
        }
        rule.onNodeWithText("Select HEIC photos").assertIsDisplayed()
        rule.onNodeWithText("JPG quality: 92%").assertIsDisplayed()
        rule.onNodeWithTag("pick").performClick()
        assertTrue(picked)
    }

    @Test
    fun pendingItemsShowConvertButton() {
        var converted = false
        val items = listOf(
            ConvertItem(1, Uri.parse("content://x/1"), "IMG_1.HEIC"),
            ConvertItem(2, Uri.parse("content://x/2"), "IMG_2.HEIC"),
        )
        rule.setContent {
            HeicTheme {
                MainScreen(
                    state = UiState(items = items),
                    settings = ConvertSettings(),
                    onPick = {}, onConvert = { converted = true },
                    onClear = {}, onShare = {}, onQuality = {}, onKeepExif = {},
                )
            }
        }
        rule.onNodeWithText("Convert 2 photos").assertIsDisplayed()
        rule.onNodeWithText("IMG_1.HEIC").assertIsDisplayed()
        rule.onNodeWithTag("convert").performClick()
        assertTrue(converted)
    }

    @Test
    fun finishedBatchShowsShareAndSummary() {
        val items = listOf(
            ConvertItem(1, Uri.parse("content://x/1"), "IMG_1.HEIC",
                status = ItemStatus.DONE, output = Uri.parse("content://media/1")),
            ConvertItem(2, Uri.parse("content://x/2"), "IMG_2.HEIC",
                status = ItemStatus.ERROR, error = "bad"),
        )
        rule.setContent {
            HeicTheme {
                MainScreen(
                    state = UiState(items = items),
                    settings = ConvertSettings(),
                    onPick = {}, onConvert = {}, onClear = {}, onShare = {}, onQuality = {}, onKeepExif = {},
                )
            }
        }
        rule.onNodeWithText("Done: 1 saved, 1 failed").assertIsDisplayed()
        rule.onNodeWithTag("share").assertIsDisplayed()
        rule.onNodeWithText("Saved as IMG_1.jpg").assertIsDisplayed()
    }
}
