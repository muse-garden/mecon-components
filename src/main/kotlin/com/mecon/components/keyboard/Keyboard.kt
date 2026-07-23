package com.mecon.components.keyboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val BLACK_CLASSES = setOf(1, 3, 6, 8, 10)
private fun isBlack(midi: Int) = (midi % 12) in BLACK_CLASSES
private fun octaveLabel(midi: Int) = "C${midi / 12 - 1}"

/**
 * Shared palette for the Mecon family piano keyboard.
 *
 * Keeping these values with the component makes the Rhody instrument dock and
 * Mecon's piano roll use exactly the same visual language.
 */
object PianoKeyboardColors {
    val HeaderBar = Color(0xFF10161F)
    val BorderSoft = Color(0xFF1D2739)
    val TextSecondary = Color(0xFFAAB6C6)
    val TextMuted = Color(0xFF6D7A8E)
    val Gold = Color(0xFFCBA45A)
    val GoldDim = Color(0xFF6E5E38)
}

/**
 * Playable keyboard dock modelled after a hardware instrument panel: range
 * legend on top, performance wheels at the left, and a recessed full keyboard.
 * Pressing a key calls the real note-on/note-off path.
 */
@Composable
fun Keyboard(
    lowMidi: Int,
    highMidi: Int,
    heldNote: Int?,
    playable: IntRange,
    onNoteOn: (Int) -> Unit,
    onNoteOff: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visiblePlayable = maxOf(lowMidi, playable.first)..minOf(highMidi, playable.last)

    Column(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(PianoKeyboardColors.HeaderBar)
            .border(1.dp, PianoKeyboardColors.BorderSoft, RoundedCornerShape(8.dp)),
    ) {
        RangeStrip(visiblePlayable)
        Row(
            Modifier.fillMaxSize().background(Color(0xFF070A0F)),
            verticalAlignment = Alignment.Bottom,
        ) {
            PerformanceWheels(Modifier.width(112.dp).fillMaxHeight())
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(top = 6.dp, end = 6.dp, bottom = 6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF030508))
                    .border(1.dp, Color(0xFF252B34), RoundedCornerShape(3.dp))
                    .padding(horizontal = 2.dp, vertical = 1.dp),
            ) {
                PianoKeys(
                    lowMidi = lowMidi,
                    highMidi = highMidi,
                    heldNote = heldNote,
                    playable = playable,
                    onNoteOn = onNoteOn,
                    onNoteOff = onNoteOff,
                )
            }
        }
    }
}

@Composable
private fun RangeStrip(playable: IntRange) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF171E28), Color(0xFF10161E))))
            .border(0.5.dp, Color(0xFF2A3340))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("RANGE", color = PianoKeyboardColors.TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.4.sp)
        Spacer(Modifier.width(22.dp))
        LegendSwatch(Color(0xFF9DCBE7))
        Spacer(Modifier.width(6.dp))
        Text("Playable", color = PianoKeyboardColors.TextMuted, fontSize = 9.sp)
        Spacer(Modifier.width(18.dp))
        HatchedLegend()
        Spacer(Modifier.width(6.dp))
        Text("Extended", color = PianoKeyboardColors.TextMuted, fontSize = 9.sp)
        Spacer(Modifier.weight(1f))
        Text(
            "${noteLabel(playable.first)}  -  ${noteLabel(playable.last)}",
            color = Color(0xFF9ED7F2),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.6.sp,
        )
        Spacer(Modifier.weight(1f))
        Text("CLICK KEYS TO PLAY", color = PianoKeyboardColors.TextMuted, fontSize = 8.sp, letterSpacing = 1.sp)
    }
}

private fun noteLabel(midi: Int): String {
    val names = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    return names[midi.mod(12)] + (midi / 12 - 1)
}

@Composable
private fun LegendSwatch(color: Color) {
    Box(Modifier.size(12.dp).clip(RoundedCornerShape(2.dp)).background(color).border(1.dp, Color(0x55000000), RoundedCornerShape(2.dp)))
}

@Composable
private fun HatchedLegend() {
    Canvas(
        Modifier.size(12.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF242C36)).border(1.dp, Color(0xFF45505D), RoundedCornerShape(2.dp))
    ) {
        var x = -size.height
        while (x < size.width) {
            drawLine(Color(0xFF56616D), Offset(x, size.height), Offset(x + size.height, 0f), 1f)
            x += 5f
        }
    }
}

@Composable
private fun PerformanceWheels(modifier: Modifier = Modifier) {
    Row(
        modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Wheel("PITCH", 0.55f)
        Wheel("MOD", 0.32f)
    }
}

@Composable
private fun Wheel(label: String, highlight: Float) {
    Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.width(22.dp).weight(1f)) {
            drawRoundRect(color = Color(0xFF030507), cornerRadius = CornerRadius(5f))
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFF11161D), Color(0xFF59616A), Color(0xFF161B22))),
                topLeft = Offset(4f, 4f),
                size = Size(size.width - 8f, size.height - 8f),
                cornerRadius = CornerRadius(4f),
            )
            val centerY = size.height * highlight
            drawLine(PianoKeyboardColors.GoldDim, Offset(5f, centerY), Offset(size.width - 5f, centerY), 2f)
            var y = 10f
            while (y < size.height - 8f) {
                drawLine(Color(0x55000000), Offset(5f, y), Offset(size.width - 5f, y), 1f)
                y += 6f
            }
            drawRoundRect(
                color = Color(0xFF5E6874),
                topLeft = Offset(4f, 4f),
                size = Size(size.width - 8f, size.height - 8f),
                cornerRadius = CornerRadius(4f),
                style = Stroke(1f),
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(label, color = PianoKeyboardColors.TextMuted, fontSize = 8.sp, letterSpacing = 0.8.sp)
    }
}

@Composable
private fun PianoKeys(
    lowMidi: Int,
    highMidi: Int,
    heldNote: Int?,
    playable: IntRange,
    onNoteOn: (Int) -> Unit,
    onNoteOff: () -> Unit,
) {
    val whiteMidis = remember(lowMidi, highMidi) { (lowMidi..highMidi).filter { !isBlack(it) } }
    val blackMidis = remember(lowMidi, highMidi) { (lowMidi..highMidi).filter { isBlack(it) } }
    val whiteIndex = remember(whiteMidis) { whiteMidis.withIndex().associate { (i, m) -> m to i } }
    val widthPx = remember { mutableStateOf(0) }
    val density = LocalDensity.current

    Box(Modifier.fillMaxSize().onSizeChanged { widthPx.value = it.width }) {
        val whiteWidth = with(density) {
            if (whiteMidis.isEmpty()) 0.dp else (widthPx.value.toFloat() / whiteMidis.size).toDp()
        }
        val whiteShape = RoundedCornerShape(bottomStart = 3.5.dp, bottomEnd = 3.5.dp)

        whiteMidis.forEachIndexed { index, midi ->
            val inRange = midi in playable
            val held = midi == heldNote
            // Adjacent keys share the exact same integer-pixel boundary. Key
            // widths may differ by one pixel, but gaps and corner radii remain
            // visually identical instead of accumulating fractional-dp error.
            val leftPx = (widthPx.value.toFloat() * index / whiteMidis.size).roundToInt()
            val rightPx = (widthPx.value.toFloat() * (index + 1) / whiteMidis.size).roundToInt()
            val left = with(density) { leftPx.toDp() }
            val keyWidth = with(density) { (rightPx - leftPx).toDp() }
            Box(
                Modifier
                    .offset(x = left)
                    .width(keyWidth)
                    .fillMaxHeight()
                    .clip(whiteShape)
                    .background(
                        when {
                            held -> Color(0xFFD9B76C)
                            inRange -> Color(0xFFB8D9EA)
                            else -> Color(0xFFE1E4E6)
                        }
                    )
                    .pointerInput(midi) {
                        detectTapGestures(onPress = {
                            onNoteOn(midi)
                            tryAwaitRelease()
                            onNoteOff()
                        })
                    },
            ) {
                if (!inRange && !held) DisabledHatch()
                WhiteKeyFinish(held)
                if (midi % 12 == 0) {
                    Text(
                        octaveLabel(midi),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
                        color = Color(0xFF46515C),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Draw every separator in one pass, snapped to physical pixels. This
        // avoids doubled borders and fractional-dp rounding differences between
        // independently laid-out keys.
        WhiteKeySeparators(whiteMidis.size)

        val blackWidth = whiteWidth * 0.52f
        val blackShape = RoundedCornerShape(bottomStart = 2.dp, bottomEnd = 2.dp)
        blackMidis.forEach { midi ->
            val leftWhite = whiteIndex[midi - 1] ?: return@forEach
            val held = midi == heldNote
            val inRange = midi in playable
            val keyCenterPx = (widthPx.value.toFloat() * (leftWhite + 1) / whiteMidis.size).roundToInt()
            val keyCenter = with(density) { keyCenterPx.toDp() }
            val slotWidth = blackWidth + 2.dp

            // Explicit blurred silhouette: Compose Desktop's elevation shadow
            // is not reliably visible inside this layered keybed.
            Box(
                Modifier
                    .offset(x = keyCenter - blackWidth / 2f, y = 5.dp)
                    .width(blackWidth)
                    .fillMaxHeight(0.615f)
                    .blur(4.dp, BlurredEdgeTreatment.Unbounded)
                    .clip(blackShape)
                    .background(Color(0xA0000000))
            )
            // A single near-black silhouette supplies the narrow physical gap.
            Box(
                Modifier
                    .offset(x = keyCenter - slotWidth / 2f, y = 1.dp)
                    .width(slotWidth)
                    .fillMaxHeight(0.622f)
                    .clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                    .background(Color(0xFF010205))
            )
            Box(
                Modifier
                    .offset(x = keyCenter - blackWidth / 2f)
                    .width(blackWidth)
                    .fillMaxHeight(0.615f)
                    .clip(blackShape)
                    .background(
                        if (held) {
                            Brush.verticalGradient(listOf(Color(0xFF7E5D27), PianoKeyboardColors.Gold, Color(0xFFE1BD6F)))
                        } else {
                            Brush.verticalGradient(
                                listOf(Color(0xFF080A0D), Color(0xFF10141A), Color(0xFF282E35)),
                                startY = 0f,
                            )
                        }
                    )
                    .pointerInput(midi) {
                        detectTapGestures(onPress = {
                            onNoteOn(midi)
                            tryAwaitRelease()
                            onNoteOff()
                        })
                    },
            ) {
                if (inRange && !held) {
                    // Range colour is a uniform tint; the material lighting is
                    // supplied independently by the key finish below.
                    Box(Modifier.fillMaxSize().background(Color(0x241F7CA8)))
                }
                BlackKeyFinish(held)
            }
        }
    }
}

@Composable
private fun WhiteKeySeparators(keyCount: Int) {
    if (keyCount < 2) return
    Canvas(Modifier.fillMaxSize()) {
        for (i in 1 until keyCount) {
            val x = (size.width * i / keyCount).toInt() + 0.5f
            drawLine(
                color = Color(0xFF0B1118),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1f,
            )
        }
    }
}

@Composable
private fun WhiteKeyFinish(held: Boolean) {
    // The range colour underneath stays flat. These neutral overlays describe
    // the physical keyboard: a deep fall-off under the black-key rail and a
    // brighter front lip at the player's edge.
    Canvas(Modifier.fillMaxSize()) {
        val topDepth = size.height * 0.2f
        val frontLip = size.height * 0.2f
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color(if (held) 0x3A3B250CL else 0x52030A10L),
                    Color(0x18000000),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = topDepth,
            ),
            size = Size(size.width, topDepth),
        )
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color.Transparent, Color(0x38FFFFFF), Color(0xA8FFFFFF)),
                startY = size.height - frontLip,
                endY = size.height,
            ),
            topLeft = Offset(0f, size.height - frontLip),
            size = Size(size.width, frontLip),
        )
        drawLine(Color(0xCCFFFFFF), Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1f)

        // Narrow side fall-offs give each white key its own subtly rounded
        // cross-section without turning the blue range colour into a gradient.
        val edgeWidth = minOf(2.5f, size.width * 0.13f)
        val edgeShade = if (held) Color(0x2031240F) else Color(0x2C14212A)
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(edgeShade, Color.Transparent),
                startX = 0f,
                endX = edgeWidth,
            ),
            size = Size(edgeWidth, size.height),
        )
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, edgeShade),
                startX = size.width - edgeWidth,
                endX = size.width,
            ),
            topLeft = Offset(size.width - edgeWidth, 0f),
            size = Size(edgeWidth, size.height),
        )
    }
}

@Composable
private fun BlackKeyFinish(held: Boolean) {
    if (held) return
    Canvas(Modifier.fillMaxSize()) {
        val inset = 1.6f
        val curve = 3.2f
        val startY = 3f
        val bottomY = size.height * 0.875f

        // The central top surface now owns most of the key length. Its broad
        // steel-grey fall-off is brighter than the front face, while the narrow
        // uncovered strips at both sides retain the darkest body colour.
        val topSurface = Path().apply {
            moveTo(inset, 0f)
            lineTo(size.width - inset, 0f)
            lineTo(size.width - inset, bottomY - curve)
            quadraticBezierTo(size.width - inset, bottomY, size.width - inset - curve, bottomY)
            lineTo(inset + curve, bottomY)
            quadraticBezierTo(inset, bottomY, inset, bottomY - curve)
            close()
        }
        drawPath(
            path = topSurface,
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0f to Color(0xFF151D24),
                    0.28f to Color(0xFF1E282F),
                    0.68f to Color(0xFF2C353D),
                    1f to Color(0xFF363F46),
                ),
                startY = 0f,
                endY = bottomY,
            ),
        )

        // The short front face is still lighter than the exposed side rails,
        // but remains clearly below the top surface in value.
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF303840), Color(0xFF272E35)),
                startY = bottomY,
                endY = size.height,
            ),
            topLeft = Offset(inset, bottomY),
            size = Size(size.width - inset * 2f, size.height - bottomY),
        )
        // One continuous U-shaped reflection follows the curved front edge;
        // the side and bottom highlights are no longer separate segments.
        val reflection = Path().apply {
            moveTo(inset, startY)
            lineTo(inset, bottomY - curve)
            quadraticBezierTo(inset, bottomY, inset + curve, bottomY)
            lineTo(size.width - inset - curve, bottomY)
            quadraticBezierTo(size.width - inset, bottomY, size.width - inset, bottomY - curve)
            lineTo(size.width - inset, startY)
        }
        drawPath(
            path = reflection,
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0f to Color(0x2CDDE4E7),
                    0.3f to Color(0x0EDDE3E6),
                    0.68f to Color(0x24E0E6E9),
                    1f to Color(0x68E7ECEE),
                ),
                startY = 0f,
                endY = bottomY,
            ),
            style = Stroke(width = 1f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // A second, very soft horizontal gradient strengthens both corners
        // continuously while leaving the lower centre quieter.
        drawPath(
            path = reflection,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0f to Color(0x26F2F5F6),
                    0.22f to Color(0x0AF2F5F6),
                    0.5f to Color.Transparent,
                    0.78f to Color(0x0AF2F5F6),
                    1f to Color(0x26F2F5F6),
                ),
                startX = 0f,
                endX = size.width,
            ),
            style = Stroke(width = 1f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
private fun DisabledHatch() {
    Canvas(Modifier.fillMaxSize()) {
        var x = -size.height
        while (x < size.width) {
            drawLine(Color(0x263A4650), Offset(x, size.height), Offset(x + size.height, 0f), 1.2f)
            x += 8f
        }
    }
}
