package de.thomaskuenneth.smsrelay

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
fun defaultColorScheme(): ColorScheme {
    val context = LocalContext.current
    return when (isSystemInDarkTheme()) {
        true -> dynamicDarkColorScheme(context)
        false -> dynamicLightColorScheme(context)
    }
}
