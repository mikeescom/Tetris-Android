package com.msmikeescom.stackfall.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.msmikeescom.stackfall.game.Controls
import com.msmikeescom.stackfall.ui.components.PixelText
import com.msmikeescom.stackfall.ui.theme.Shell
import kotlin.math.cos
import kotlin.math.sin

/**
 * The on-screen pad: a cross for moving (up rotates), two round rotate buttons, and pause and
 * sound switches. Directions act while held, so moves auto-repeat like a real pad.
 */
@Composable
fun Controller(
    controls: Controls,
    soundOn: Boolean,
    onPause: () -> Unit,
    onToggleSound: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DirectionPad(controls)
            RotateButtons(controls)
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            PillButton("PAUSE", onPause)
            Spacer(Modifier.width(28.dp))
            PillButton(if (soundOn) "SOUND ON" else "SOUND OFF", onToggleSound)
        }
    }
}

/** A button that reports press and release separately, for held directions. */
@Composable
private fun HoldButton(
    description: String,
    onPress: () -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(pressed: Boolean) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val press by rememberUpdatedState(onPress)
    val release by rememberUpdatedState(onRelease)
    val haptics = LocalHapticFeedback.current
    Box(
        modifier
            .semantics {
                contentDescription = description
                role = Role.Button
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    press()
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        pressed = false
                        release()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) { content(pressed) }
}

private enum class Arrow(val degrees: Float) { UP(270f), RIGHT(0f), DOWN(90f), LEFT(180f) }

@Composable
private fun DirectionPad(controls: Controls) {
    val arm = 54.dp
    @Composable
    fun ArmButton(arrow: Arrow, description: String, shape: Shape, onPress: () -> Unit, onRelease: () -> Unit) {
        HoldButton(description, onPress, onRelease, Modifier.size(arm)) { pressed ->
            Box(Modifier.fillMaxSize().background(if (pressed) Shell.PadPressed else Shell.Pad, shape))
            Canvas(Modifier.size(18.dp)) {
                val radians = Math.toRadians(arrow.degrees.toDouble())
                val c = center
                val r = size.minDimension / 2
                fun point(angle: Double, radius: Float) =
                    Offset(c.x + radius * cos(angle).toFloat(), c.y + radius * sin(angle).toFloat())
                val path = Path().apply {
                    val tip = point(radians, r)
                    val left = point(radians + 2.4, r)
                    val right = point(radians - 2.4, r)
                    moveTo(tip.x, tip.y); lineTo(left.x, left.y); lineTo(right.x, right.y); close()
                }
                drawPath(path, Shell.Label)
            }
        }
    }
    val corner = 8.dp
    Column {
        Row {
            Spacer(Modifier.size(arm))
            ArmButton(Arrow.UP, "Rotate clockwise", RoundedCornerShape(topStart = corner, topEnd = corner), { controls.rotateClockwise() }, {})
            Spacer(Modifier.size(arm))
        }
        Row {
            ArmButton(Arrow.LEFT, "Move left", RoundedCornerShape(topStart = corner, bottomStart = corner), { controls.left = true }, { controls.left = false })
            Box(Modifier.size(arm).background(Shell.Pad))
            ArmButton(Arrow.RIGHT, "Move right", RoundedCornerShape(topEnd = corner, bottomEnd = corner), { controls.right = true }, { controls.right = false })
        }
        Row {
            Spacer(Modifier.size(arm))
            ArmButton(Arrow.DOWN, "Drop faster", RoundedCornerShape(bottomStart = corner, bottomEnd = corner), { controls.down = true }, { controls.down = false })
            Spacer(Modifier.size(arm))
        }
    }
}

@Composable
private fun RotateButtons(controls: Controls) {
    Box(Modifier.size(width = 150.dp, height = 140.dp)) {
        RoundButton(clockwise = false, Modifier.align(Alignment.BottomStart).offset(y = (-14).dp)) { controls.rotateCounterClockwise() }
        RoundButton(clockwise = true, Modifier.align(Alignment.TopEnd).offset(y = 14.dp)) { controls.rotateClockwise() }
    }
}

@Composable
private fun RoundButton(clockwise: Boolean, modifier: Modifier, onPress: () -> Unit) {
    HoldButton(
        if (clockwise) "Rotate clockwise" else "Rotate counter-clockwise",
        onPress,
        {},
        modifier.size(70.dp),
    ) { pressed ->
        Box(Modifier.fillMaxSize().background(if (pressed) Shell.ButtonRedPressed else Shell.ButtonRed, CircleShape))
        Canvas(Modifier.size(30.dp)) {
            val stroke = size.minDimension * 0.14f
            val radius = size.minDimension / 2 - stroke
            scale(if (clockwise) 1f else -1f, 1f) {
                val start = -70f
                val sweep = 260f
                drawArc(
                    Shell.Label, start, sweep, useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2),
                    style = Stroke(stroke),
                )
                // Arrowhead at the end of the arc, pointing along it.
                val end = Math.toRadians((start + sweep).toDouble())
                val tip = Offset(center.x + radius * cos(end).toFloat(), center.y + radius * sin(end).toFloat())
                val along = Offset(-sin(end).toFloat(), cos(end).toFloat())
                val out = Offset(cos(end).toFloat(), sin(end).toFloat())
                val head = stroke * 1.8f
                val path = Path().apply {
                    moveTo(tip.x + along.x * head, tip.y + along.y * head)
                    lineTo(tip.x + out.x * head, tip.y + out.y * head)
                    lineTo(tip.x - out.x * head, tip.y - out.y * head)
                    close()
                }
                drawPath(path, Shell.Label)
            }
        }
    }
}

@Composable
private fun PillButton(label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(width = 58.dp, height = 18.dp)
                .background(Shell.BodyLight, RoundedCornerShape(9.dp))
                .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
        )
        Spacer(Modifier.height(6.dp))
        PixelText(label, color = Shell.Label, pixel = 2.dp)
    }
}
