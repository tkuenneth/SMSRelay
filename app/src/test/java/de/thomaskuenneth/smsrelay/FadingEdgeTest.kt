package de.thomaskuenneth.smsrelay

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val LIST = "list"
private val ITEM = Color.Magenta

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class FadingEdgeTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var background: Int = 0

    private fun list(fading: Boolean) {
        composeTestRule.drawBehindTheSystemBars()
        composeTestRule.setContent {
            background = MaterialTheme.colorScheme.background.toArgb()
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag(LIST)
                    .then(
                        if (fading) {
                            Modifier.fadingEdgeForScreens(reachesNavigationBar = true)
                        } else {
                            Modifier
                        }
                    )
            ) {
                items(40) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .height(40.dp)
                            .background(ITEM)
                    )
                }
            }
        }
        composeTestRule.applySystemBars(statusBar = STATUS_BAR, navigationBar = NAVIGATION_BAR)
    }

    private fun capture(): Bitmap =
        composeTestRule.onNodeWithTag(LIST).captureToImage().asAndroidBitmap()

    private fun distanceToItem(pixel: Int) = distance(pixel, ITEM.toArgb())

    private fun distanceToBackground(pixel: Int) = distance(pixel, background)

    @Test
    fun theTopFadeIsAsTallAsTheStatusBar() {
        list(fading = true)

        val pixels = capture()

        assertThat(distanceToBackground(pixels.colorAt(0))).isAtMost(8)
        assertThat(distanceToItem(pixels.colorAt(STATUS_BAR / 2))).isGreaterThan(60)
        assertThat(distanceToItem(pixels.colorAt(STATUS_BAR + 4))).isAtMost(8)
    }

    @Test
    fun theBottomFadeIsAsTallAsTheNavigationBar() {
        list(fading = true)

        val pixels = capture()
        val bottom = pixels.height - 1

        assertThat(distanceToBackground(pixels.colorAt(bottom))).isAtMost(8)
        assertThat(distanceToItem(pixels.colorAt(bottom - NAVIGATION_BAR / 2))).isGreaterThan(60)
        assertThat(distanceToItem(pixels.colorAt(bottom - NAVIGATION_BAR - 4))).isAtMost(8)
    }

    @Test
    fun withoutTheModifierTheListReachesBothEdges() {
        list(fading = false)

        val pixels = capture()

        assertThat(distanceToItem(pixels.colorAt(0))).isAtMost(8)
        assertThat(distanceToItem(pixels.colorAt(pixels.height - 1))).isAtMost(8)
    }
}
