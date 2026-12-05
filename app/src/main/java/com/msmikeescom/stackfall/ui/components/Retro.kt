package com.msmikeescom.stackfall.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.msmikeescom.stackfall.ui.components.PixelFont.drawPixelText
import com.msmikeescom.stackfall.ui.theme.Lcd
import com.msmikeescom.stackfall.ui.theme.Shell

/** Text in the LCD pixel font. [pixel] is the size of one font pixel. */
@Composable
fun PixelText(text: String, modifier: Modifier = Modifier, color: Color = Lcd.Darkest, pixel: Dp = 3.dp) {
    val width = pixel * PixelFont.width(text).coerceAtLeast(1)
    val height = pixel * PixelFont.GLYPH_HEIGHT
    val px = with(LocalDensity.current) { pixel.toPx() }
    Canvas(modifier.size(width, height).semantics { contentDescription = text }) {
        drawPixelText(text, Offset.Zero, px, color)
    }
}

/** A light green LCD panel inside a dark bezel. */
@Composable
fun LcdPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier
            .background(Shell.Bezel, RoundedCornerShape(10.dp))
            .padding(10.dp)
            .background(Lcd.Lightest, RoundedCornerShape(3.dp))
            .padding(12.dp)
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, content = content)
    }
}

/** A button drawn on the LCD: a dark frame with pixel text that inverts while pressed. */
@Composable
fun LcdButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    pixel: Dp = 3.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val inverted = pressed && enabled
    Box(
        modifier
            .border(3.dp, if (enabled) Lcd.Darkest else Lcd.Light)
            .background(if (inverted) Lcd.Darkest else Lcd.Lightest)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        PixelText(
            text,
            color = when {
                !enabled -> Lcd.Light
                inverted -> Lcd.Lightest
                else -> Lcd.Darkest
            },
            pixel = pixel,
        )
    }
}

/** Finds the Activity behind a Compose context, which Credential Manager needs. */
fun android.content.Context.findActivity(): android.app.Activity {
    var context = this
    while (context is android.content.ContextWrapper) {
        if (context is android.app.Activity) return context
        context = context.baseContext
    }
    error("No Activity for $this")
}

/** A "< VALUE >" selector for the menu. */
@Composable
fun LcdSelector(
    label: String,
    value: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.layout.Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PixelText(label, pixel = 2.5.dp)
        Box(Modifier.weight(1f))
        Box(
            Modifier
                .clickable(onClickLabel = "Previous", onClick = onPrevious)
                .padding(8.dp)
        ) { PixelText("<", pixel = 2.5.dp) }
        Box(Modifier.size(width = 120.dp, height = 18.dp), contentAlignment = Alignment.Center) {
            PixelText(value, pixel = 2.5.dp)
        }
        Box(
            Modifier
                .clickable(onClickLabel = "Next", onClick = onNext)
                .padding(8.dp)
        ) { PixelText(">", pixel = 2.5.dp) }
    }
}
