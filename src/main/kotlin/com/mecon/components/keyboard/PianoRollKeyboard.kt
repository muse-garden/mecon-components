package com.mecon.components.keyboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.floor

private val STANDARD_BLACK_PITCH_CLASSES = setOf(1, 3, 6, 8, 10)

/**
 * Direction of the pitch axis in a piano roll.
 *
 * [HORIZONTAL] places the keyboard above the roll, with pitch increasing from
 * left to right. [VERTICAL] places it at the left, with pitch increasing from
 * bottom to top.
 */
enum class PianoRollKeyboardOrientation {
    HORIZONTAL,
    VERTICAL,
}

/**
 * Piano-roll keybed using the same material finish and palette as [Keyboard].
 *
 * [semitoneSizePx] and [pitchOffsetPx] intentionally use pixels: they plug
 * directly into a Canvas-based roll without density conversions, so keys remain
 * locked to the roll's pitch viewport while zooming and dragging.
 */
@Composable
fun PianoRollKeyboard(
    semitoneSizePx: Float,
    pitchOffsetPx: Float,
    modifier: Modifier = Modifier,
    orientation: PianoRollKeyboardOrientation = PianoRollKeyboardOrientation.VERTICAL,
    lowMidi: Int = 0,
    highMidi: Int = 127,
    blackPitchClasses: Set<Int> = STANDARD_BLACK_PITCH_CLASSES,
    heldNotes: Set<Int> = emptySet(),
) {
    val normalizedBlackPitchClasses = remember(blackPitchClasses) {
        blackPitchClasses.mapTo(linkedSetOf()) { it.mod(12) }
    }
    Box(modifier) {
        Canvas(
            Modifier
                .fillMaxSize()
                .blur(4.dp, BlurredEdgeTreatment.Unbounded),
        ) {
            drawPianoRollKeyboard(
                semitoneSizePx = semitoneSizePx,
                pitchOffsetPx = pitchOffsetPx,
                orientation = orientation,
                lowMidi = lowMidi,
                highMidi = highMidi,
                blackPitchClasses = normalizedBlackPitchClasses,
                heldNotes = heldNotes,
                shadowsOnly = true,
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            drawPianoRollKeyboard(
                semitoneSizePx = semitoneSizePx,
                pitchOffsetPx = pitchOffsetPx,
                orientation = orientation,
                lowMidi = lowMidi,
                highMidi = highMidi,
                blackPitchClasses = normalizedBlackPitchClasses,
                heldNotes = heldNotes,
                shadowsOnly = false,
            )
        }
    }
}

private fun DrawScope.drawPianoRollKeyboard(
    semitoneSizePx: Float,
    pitchOffsetPx: Float,
    orientation: PianoRollKeyboardOrientation,
    lowMidi: Int,
    highMidi: Int,
    blackPitchClasses: Set<Int>,
    heldNotes: Set<Int>,
    shadowsOnly: Boolean,
) {
    if (semitoneSizePx <= 0f || lowMidi > highMidi) return

    val pitchExtent = if (orientation == PianoRollKeyboardOrientation.HORIZONTAL) size.width else size.height
    val keyDepth = if (orientation == PianoRollKeyboardOrientation.HORIZONTAL) size.height else size.width
    val whitePitchClasses = (0..11).filterNot(blackPitchClasses::contains)
    if (whitePitchClasses.isEmpty()) return

    val octaveExtent = semitoneSizePx * 12f
    val whiteKeyExtent = octaveExtent / whitePitchClasses.size
    val firstOctave = floor(lowMidi / 12.0).toInt()
    val lastOctave = floor(highMidi / 12.0).toInt()

    if (!shadowsOnly) drawRect(Color(0xFF030508))

    if (!shadowsOnly) {
        for (octave in firstOctave..lastOctave) {
            val baseMidi = octave * 12
            whitePitchClasses.forEachIndexed { whiteIndex, pitchClass ->
                val midi = baseMidi + pitchClass
                if (midi !in lowMidi..highMidi) return@forEachIndexed
                val axisStart = when (orientation) {
                    PianoRollKeyboardOrientation.HORIZONTAL ->
                        baseMidi * semitoneSizePx - pitchOffsetPx + whiteIndex * whiteKeyExtent
                    PianoRollKeyboardOrientation.VERTICAL ->
                        pitchExtent - (baseMidi * semitoneSizePx - pitchOffsetPx) - (whiteIndex + 1) * whiteKeyExtent
                }
                val rect = keyRect(axisStart, whiteKeyExtent, keyDepth, orientation)
                if (!rect.overlaps(Rect(Offset.Zero, size))) return@forEachIndexed
                drawWhitePianoKey(
                    rect = rect,
                    held = midi in heldNotes,
                    direction = orientation.keyDirection,
                )
            }
        }
    }

    for (octave in firstOctave..lastOctave) {
        val baseMidi = octave * 12
        for (pitchClass in blackPitchClasses.sorted()) {
            val midi = baseMidi + pitchClass
            if (midi !in lowMidi..highMidi) continue
            // Keep the black-key centre locked to its equal-semitone piano-roll
            // row. The surrounding white keys retain physical piano spacing,
            // but the pressed/note correspondence must remain exact.
            val center = when (orientation) {
                PianoRollKeyboardOrientation.HORIZONTAL ->
                    (midi + 0.5f) * semitoneSizePx - pitchOffsetPx
                PianoRollKeyboardOrientation.VERTICAL ->
                    pitchExtent - ((midi + 0.5f) * semitoneSizePx - pitchOffsetPx)
            }
            val blackExtent = whiteKeyExtent * 0.52f
            val rect = keyRect(center - blackExtent / 2f, blackExtent, keyDepth * 0.615f, orientation)
            if (!rect.overlaps(Rect(Offset.Zero, size))) continue
            if (shadowsOnly) {
                drawBlackPianoKeyShadow(rect, orientation.keyDirection)
            } else {
                drawBlackPianoKey(
                    rect = rect,
                    held = midi in heldNotes,
                    direction = orientation.keyDirection,
                )
            }
        }
    }

    if (!shadowsOnly) {
        when (orientation) {
            PianoRollKeyboardOrientation.HORIZONTAL ->
                drawLine(Color(0xFF252B34), Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f))
            PianoRollKeyboardOrientation.VERTICAL ->
                drawLine(Color(0xFF252B34), Offset(size.width - 0.5f, 0f), Offset(size.width - 0.5f, size.height))
        }
    }
}

private val PianoRollKeyboardOrientation.keyDirection: PianoKeyDirection
    get() = when (this) {
        PianoRollKeyboardOrientation.HORIZONTAL -> PianoKeyDirection.DOWN
        PianoRollKeyboardOrientation.VERTICAL -> PianoKeyDirection.RIGHT
    }

private fun keyRect(
    axisStart: Float,
    axisExtent: Float,
    depth: Float,
    orientation: PianoRollKeyboardOrientation,
): Rect = when (orientation) {
    PianoRollKeyboardOrientation.HORIZONTAL -> Rect(axisStart, 0f, axisStart + axisExtent, depth)
    PianoRollKeyboardOrientation.VERTICAL -> Rect(0f, axisStart, depth, axisStart + axisExtent)
}

internal enum class PianoKeyDirection {
    DOWN,
    RIGHT,
}

internal fun DrawScope.drawWhitePianoKey(
    rect: Rect,
    held: Boolean,
    direction: PianoKeyDirection,
) {
    val base = if (held) Color(0xFFD9B76C) else Color(0xFFEEEEEE)
    drawRoundRect(
        color = base,
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.5f),
    )

    drawWhiteKeyFinish(rect, held, direction)

    when (direction) {
        PianoKeyDirection.DOWN ->
            drawLine(Color(0xFF0B1118), Offset(rect.right - 0.5f, rect.top), Offset(rect.right - 0.5f, rect.bottom))
        PianoKeyDirection.RIGHT ->
            drawLine(Color(0xFF0B1118), Offset(rect.left, rect.bottom - 0.5f), Offset(rect.right, rect.bottom - 0.5f))
    }
}

private fun DrawScope.drawBlackPianoKeyShadow(
    rect: Rect,
    direction: PianoKeyDirection,
) {
    val shadowOffset = if (direction == PianoKeyDirection.DOWN) Offset(0f, 5f) else Offset(5f, 0f)
    drawRoundRect(
        color = Color(0xA0000000),
        topLeft = rect.topLeft + shadowOffset,
        size = rect.size,
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f),
    )
}

internal fun DrawScope.drawBlackPianoKey(
    rect: Rect,
    held: Boolean,
    direction: PianoKeyDirection,
) {
    val slotTopLeft = rect.topLeft + if (direction == PianoKeyDirection.DOWN) Offset(-1f, 1f) else Offset(1f, -1f)
    val slotSize = if (direction == PianoKeyDirection.DOWN) {
        Size(rect.width + 2f, rect.height * (0.622f / 0.615f))
    } else {
        Size(rect.width * (0.622f / 0.615f), rect.height + 2f)
    }
    drawRoundRect(
        color = Color(0xFF010205),
        topLeft = slotTopLeft,
        size = slotSize,
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f),
    )
    drawRoundRect(
        brush = if (held) {
            depthGradient(
                listOf(Color(0xFF7E5D27), PianoKeyboardColors.Gold, Color(0xFFE1BD6F)),
                rect,
                direction,
            )
        } else {
            depthGradient(
                listOf(Color(0xFF080A0D), Color(0xFF10141A), Color(0xFF282E35)),
                rect,
                direction,
            )
        },
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f),
    )
    drawBlackKeyFinish(rect, held, direction)
}

internal fun DrawScope.drawWhiteKeyFinish(
    rect: Rect,
    held: Boolean,
    direction: PianoKeyDirection,
) {
    val depth = if (direction == PianoKeyDirection.DOWN) rect.height else rect.width
    val backDepth = depth * 0.2f
    val frontDepth = depth * 0.2f
    val backRect = when (direction) {
        PianoKeyDirection.DOWN -> Rect(rect.left, rect.top, rect.right, rect.top + backDepth)
        PianoKeyDirection.RIGHT -> Rect(rect.left, rect.top, rect.left + backDepth, rect.bottom)
    }
    val frontRect = when (direction) {
        PianoKeyDirection.DOWN -> Rect(rect.left, rect.bottom - frontDepth, rect.right, rect.bottom)
        PianoKeyDirection.RIGHT -> Rect(rect.right - frontDepth, rect.top, rect.right, rect.bottom)
    }
    drawRect(
        brush = depthGradient(
            listOf(Color(if (held) 0x3A3B250CL else 0x52030A10L), Color(0x18000000), Color.Transparent),
            backRect,
            direction,
        ),
        topLeft = backRect.topLeft,
        size = backRect.size,
    )
    drawRect(
        brush = depthGradient(
            listOf(Color.Transparent, Color(0x38FFFFFF), Color(0xA8FFFFFF)),
            frontRect,
            direction,
        ),
        topLeft = frontRect.topLeft,
        size = frontRect.size,
    )
    when (direction) {
        PianoKeyDirection.DOWN ->
            drawLine(Color(0xCCFFFFFF), Offset(rect.left, rect.bottom - 0.5f), Offset(rect.right, rect.bottom - 0.5f))
        PianoKeyDirection.RIGHT ->
            drawLine(Color(0xCCFFFFFF), Offset(rect.right - 0.5f, rect.top), Offset(rect.right - 0.5f, rect.bottom))
    }

    val pitchExtent = if (direction == PianoKeyDirection.DOWN) rect.width else rect.height
    val edgeWidth = minOf(2.5f, pitchExtent * 0.13f)
    val edgeShade = if (held) Color(0x2031240F) else Color(0x2C14212A)
    when (direction) {
        PianoKeyDirection.DOWN -> {
            drawRect(
                brush = Brush.horizontalGradient(
                    listOf(edgeShade, Color.Transparent),
                    startX = rect.left,
                    endX = rect.left + edgeWidth,
                ),
                topLeft = rect.topLeft,
                size = Size(edgeWidth, rect.height),
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, edgeShade),
                    startX = rect.right - edgeWidth,
                    endX = rect.right,
                ),
                topLeft = Offset(rect.right - edgeWidth, rect.top),
                size = Size(edgeWidth, rect.height),
            )
        }
        PianoKeyDirection.RIGHT -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(edgeShade, Color.Transparent),
                    startY = rect.top,
                    endY = rect.top + edgeWidth,
                ),
                topLeft = rect.topLeft,
                size = Size(rect.width, edgeWidth),
            )
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, edgeShade),
                    startY = rect.bottom - edgeWidth,
                    endY = rect.bottom,
                ),
                topLeft = Offset(rect.left, rect.bottom - edgeWidth),
                size = Size(rect.width, edgeWidth),
            )
        }
    }
}

internal fun DrawScope.drawBlackKeyFinish(
    rect: Rect,
    held: Boolean,
    direction: PianoKeyDirection,
) {
    if (held) return
    val localWidth = if (direction == PianoKeyDirection.DOWN) rect.width else rect.height
    val localHeight = if (direction == PianoKeyDirection.DOWN) rect.height else rect.width
    val inset = 1.6f
    val curve = 3.2f
    val startY = 3f
    val bottomY = localHeight * 0.875f

    fun point(x: Float, y: Float): Offset = when (direction) {
        PianoKeyDirection.DOWN -> Offset(rect.left + x, rect.top + y)
        PianoKeyDirection.RIGHT -> Offset(rect.left + y, rect.bottom - x)
    }

    val topSurface = Path().apply {
        point(inset, 0f).also { moveTo(it.x, it.y) }
        point(localWidth - inset, 0f).also { lineTo(it.x, it.y) }
        point(localWidth - inset, bottomY - curve).also { lineTo(it.x, it.y) }
        val firstControl = point(localWidth - inset, bottomY)
        val firstEnd = point(localWidth - inset - curve, bottomY)
        quadraticBezierTo(firstControl.x, firstControl.y, firstEnd.x, firstEnd.y)
        point(inset + curve, bottomY).also { lineTo(it.x, it.y) }
        val secondControl = point(inset, bottomY)
        val secondEnd = point(inset, bottomY - curve)
        quadraticBezierTo(secondControl.x, secondControl.y, secondEnd.x, secondEnd.y)
        close()
    }
    drawPath(
        path = topSurface,
        brush = depthGradient(
            listOf(
                Color(0xFF151D24),
                Color(0xFF1E282F),
                Color(0xFF2C353D),
                Color(0xFF363F46),
            ),
            Rect(
                rect.left,
                rect.top,
                if (direction == PianoKeyDirection.DOWN) rect.right else rect.left + bottomY,
                if (direction == PianoKeyDirection.DOWN) rect.top + bottomY else rect.bottom,
            ),
            direction,
            colorStops = floatArrayOf(0f, 0.28f, 0.68f, 1f),
        ),
    )

    val frontRect = when (direction) {
        PianoKeyDirection.DOWN ->
            Rect(rect.left + inset, rect.top + bottomY, rect.right - inset, rect.bottom)
        PianoKeyDirection.RIGHT ->
            Rect(rect.left + bottomY, rect.top + inset, rect.right, rect.bottom - inset)
    }
    drawRect(
        brush = depthGradient(
            listOf(Color(0xFF303840), Color(0xFF272E35)),
            frontRect,
            direction,
        ),
        topLeft = frontRect.topLeft,
        size = frontRect.size,
    )

    val reflection = Path().apply {
        point(inset, startY).also { moveTo(it.x, it.y) }
        point(inset, bottomY - curve).also { lineTo(it.x, it.y) }
        val firstControl = point(inset, bottomY)
        val firstEnd = point(inset + curve, bottomY)
        quadraticBezierTo(firstControl.x, firstControl.y, firstEnd.x, firstEnd.y)
        point(localWidth - inset - curve, bottomY).also { lineTo(it.x, it.y) }
        val secondControl = point(localWidth - inset, bottomY)
        val secondEnd = point(localWidth - inset, bottomY - curve)
        quadraticBezierTo(secondControl.x, secondControl.y, secondEnd.x, secondEnd.y)
        point(localWidth - inset, startY).also { lineTo(it.x, it.y) }
    }
    val reflectionDepthRect = when (direction) {
        PianoKeyDirection.DOWN -> Rect(rect.left, rect.top, rect.right, rect.top + bottomY)
        PianoKeyDirection.RIGHT -> Rect(rect.left, rect.top, rect.left + bottomY, rect.bottom)
    }
    drawPath(
        path = reflection,
        brush = depthGradient(
            listOf(
                Color(0x2CDDE4E7),
                Color(0x0EDDE3E6),
                Color(0x24E0E6E9),
                Color(0x68E7ECEE),
            ),
            reflectionDepthRect,
            direction,
            colorStops = floatArrayOf(0f, 0.3f, 0.68f, 1f),
        ),
        style = Stroke(width = 1f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
        path = reflection,
        brush = pitchGradient(
            colors = listOf(
                Color(0x26F2F5F6),
                Color(0x0AF2F5F6),
                Color.Transparent,
                Color(0x0AF2F5F6),
                Color(0x26F2F5F6),
            ),
            colorStops = floatArrayOf(0f, 0.22f, 0.5f, 0.78f, 1f),
            rect = rect,
            direction = direction,
        ),
        style = Stroke(width = 1f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun depthGradient(
    colors: List<Color>,
    rect: Rect,
    direction: PianoKeyDirection,
    colorStops: FloatArray? = null,
): Brush {
    val stops = colorStops?.let { positions ->
        Array(colors.size) { index -> positions[index] to colors[index] }
    }
    return when (direction) {
        PianoKeyDirection.DOWN -> if (stops == null) {
            Brush.verticalGradient(colors, startY = rect.top, endY = rect.bottom)
        } else {
            Brush.verticalGradient(colorStops = stops, startY = rect.top, endY = rect.bottom)
        }
        PianoKeyDirection.RIGHT -> if (stops == null) {
            Brush.horizontalGradient(colors, startX = rect.left, endX = rect.right)
        } else {
            Brush.horizontalGradient(colorStops = stops, startX = rect.left, endX = rect.right)
        }
    }
}

private fun pitchGradient(
    colors: List<Color>,
    colorStops: FloatArray,
    rect: Rect,
    direction: PianoKeyDirection,
): Brush {
    val stops = Array(colors.size) { index -> colorStops[index] to colors[index] }
    return when (direction) {
        PianoKeyDirection.DOWN ->
            Brush.horizontalGradient(colorStops = stops, startX = rect.left, endX = rect.right)
        PianoKeyDirection.RIGHT ->
            Brush.verticalGradient(colorStops = stops, startY = rect.bottom, endY = rect.top)
    }
}
