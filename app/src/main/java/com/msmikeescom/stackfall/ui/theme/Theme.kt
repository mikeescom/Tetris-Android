package com.msmikeescom.stackfall.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** The four shades of the green LCD, lightest first. */
object Lcd {
    val Lightest = Color(0xFFCADC9F)
    val Light = Color(0xFF8BAC5A)
    val Dark = Color(0xFF3E6B3A)
    val Darkest = Color(0xFF152B1A)
}

/** The plastic around the screen. */
object Shell {
    val Body = Color(0xFF2E3138)
    val BodyLight = Color(0xFF41454F)
    val Bezel = Color(0xFF1B1D22)
    val ButtonRed = Color(0xFFB0304F)
    val ButtonRedPressed = Color(0xFF7D2038)
    val Pad = Color(0xFF15161A)
    val PadPressed = Color(0xFF34363D)
    val Label = Color(0xFF9EA3B0)
}

private val Colors = darkColorScheme(
    primary = Lcd.Light,
    onPrimary = Lcd.Darkest,
    secondary = Lcd.Dark,
    background = Shell.Body,
    onBackground = Lcd.Lightest,
    surface = Shell.Bezel,
    onSurface = Lcd.Lightest,
    error = Color(0xFFE5787A),
)

@Composable
fun StackfallTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, content = content)
}
