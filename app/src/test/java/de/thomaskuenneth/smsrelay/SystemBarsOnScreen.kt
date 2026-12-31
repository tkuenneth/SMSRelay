package de.thomaskuenneth.smsrelay

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onRoot
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.rules.ActivityScenarioRule
import kotlin.math.abs

const val STATUS_BAR = 64
const val NAVIGATION_BAR = 48

typealias ActivityComposeRule<A> = AndroidComposeTestRule<ActivityScenarioRule<A>, A>

fun <A : ComponentActivity> ActivityComposeRule<A>.drawBehindTheSystemBars() {
    activityRule.scenario.onActivity { activity ->
        WindowCompat.setDecorFitsSystemWindows(activity.window, false)
    }
}

fun <A : ComponentActivity> ActivityComposeRule<A>.applySystemBars(
    statusBar: Int = 0,
    navigationBar: Int = 0
) {
    activityRule.scenario.onActivity { activity ->
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, statusBar, 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, navigationBar))
            .build()
        ViewCompat.dispatchApplyWindowInsets(activity.window.decorView, insets)
    }
    waitForIdle()
}

fun Bitmap.colorAt(y: Int): Int = getPixel(width / 2, y)

fun distance(pixel: Int, reference: Int): Int = listOf(16, 8, 0).sumOf { shift ->
    abs(((pixel shr shift) and 255) - ((reference shr shift) and 255))
}

fun <A : ComponentActivity> ActivityComposeRule<A>.screen(): Bitmap =
    onRoot().captureToImage().asAndroidBitmap()
