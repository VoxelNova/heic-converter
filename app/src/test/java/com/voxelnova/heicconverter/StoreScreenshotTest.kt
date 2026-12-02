package com.voxelnova.heicconverter

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.voxelnova.heicconverter.ui.HeicTheme
import com.voxelnova.heicconverter.ui.MainScreen
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders the real UI in English for Google Play screenshots.
 * Runs only with: ./gradlew testDebugUnitTest -PstoreShots=true --tests '*StoreScreenshotTest*'
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w400dp-h780dp-xxhdpi")
class StoreScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val names = listOf(
        "IMG_2041.HEIC", "IMG_2042.HEIC", "IMG_2047.HEIC",
        "Beach_sunset.heic", "IMG_2053.HEIC", "Birthday_cake.heic",
    )

    @Before
    fun onlyWhenAsked() {
        assumeTrue(System.getProperty("storeShots") == "true")
    }

    private fun items(statuses: List<ItemStatus>) = names.zip(statuses).mapIndexed { i, (n, st) ->
        ConvertItem(
            id = i.toLong(),
            source = Uri.parse("content://demo/$i"),
            name = n,
            status = st,
            output = if (st == ItemStatus.DONE) Uri.parse("content://media/$i") else null,
        )
    }

    private fun shoot(file: String, state: UiState, settings: ConvertSettings, dark: Boolean = false) {
        rule.mainClock.autoAdvance = false // spinners animate forever
        rule.setContent {
            HeicTheme(dark = dark, dynamicColor = false) {
                MainScreen(
                    state = state, settings = settings,
                    onPick = {}, onConvert = {}, onClear = {}, onShare = {}, onQuality = {}, onKeepExif = {},
                )
            }
        }
        rule.mainClock.advanceTimeBy(700)
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File(System.getProperty("storeShotsDir") ?: "build/store-shots").apply { mkdirs() }
        File(dir, file).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun s1_ready() = shoot(
        "1_ready.png",
        UiState(items = items(List(6) { ItemStatus.WAITING })),
        ConvertSettings(quality = 92, keepExif = true),
    )

    @Test
    fun s2_converting() = shoot(
        "2_converting.png",
        UiState(
            items = items(
                listOf(
                    ItemStatus.DONE, ItemStatus.DONE, ItemStatus.DONE,
                    ItemStatus.CONVERTING, ItemStatus.WAITING, ItemStatus.WAITING,
                )
            ),
            running = true,
        ),
        ConvertSettings(quality = 92, keepExif = true),
    )

    @Test
    fun s3_done() = shoot(
        "3_done.png",
        UiState(items = items(List(6) { ItemStatus.DONE })),
        ConvertSettings(quality = 95, keepExif = true),
    )

    @Test
    fun s4_done_dark() = shoot(
        "4_done_dark.png",
        UiState(items = items(List(6) { ItemStatus.DONE })),
        ConvertSettings(quality = 95, keepExif = true),
        dark = true,
    )

    @Test
    fun s5_empty() = shoot(
        "5_empty.png",
        UiState(),
        ConvertSettings(quality = 90, keepExif = true),
    )
}
