package com.draxilmotion.liftarm.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

data class TrainPalette(val ironTop: Color)

object Tr {
    val brassLight = Color(0xFFF6E2A0)
    val brass = Color(0xFFC9A24A)
    val brassLow = Color(0xFF7D5E1C)
    val brassLine = Color(0xFFD9B45A)
    val brassDark = Color(0xFF8A6A22)
    val brassDeep = Color(0xFF5A4512)
    val ironLow = Color(0xFF1C1E21)
    val well = Color(0xFF24262A)
    val cream = Color(0xFFF1E6C8)
    val ink = Color(0xFF1B1B1B)
    val red = Color(0xFFB3261E)
    val amber = Color(0xFFFFB547)
    val green = Color(0xFF1F4A36)
    val tread = Color(0xFF4A4E54)
    val ground = Color(0xFFB99A6A)
}

private val TrainDark = TrainPalette(Color(0xFF3C4046))
private val TrainLight = TrainPalette(Color(0xFF5A5F66))

@Composable
fun trainPalette(): TrainPalette = if (LiftTheme.colors.isDark) TrainDark else TrainLight

private fun brassBrush(top: Float, bottom: Float) = Brush.verticalGradient(0f to Tr.brassLight, 0.45f to Tr.brass, 1f to Tr.brassLow, startY = top, endY = bottom)

private fun ironBrush(p: TrainPalette, top: Float, bottom: Float) = Brush.verticalGradient(listOf(p.ironTop, Tr.ironLow), startY = top, endY = bottom)

private fun knobBrush(c: Offset, r: Float) = Brush.radialGradient(0f to Color(0xFFFFF0BC), 0.6f to Tr.brass, 1f to Tr.brassLow, center = Offset(c.x - 0.24f * r, c.y - 0.36f * r), radius = r)

private fun DrawScope.trText(measurer: TextMeasurer, text: String, center: Offset, sizePx: Float, color: Color) {
    val layout = measurer.measure(text, TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = sizePx.toSp(), color = color))
    drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
}

fun DrawScope.trainRivet(at: Offset, s: Float = density) {
    drawCircle(Tr.brassDark, 2.6f * s, at)
    drawCircle(Tr.brassLight, 1.4f * s, Offset(at.x - 0.6f * s, at.y - 0.6f * s))
}

fun DrawScope.trainPlate(p: TrainPalette, topLeft: Offset = Offset.Zero, plate: Size = size, radius: Float = 14f * density, rivets: Boolean = true, brassEdge: Boolean = false) {
    val half = density
    val tl = Offset(topLeft.x + half, topLeft.y + half)
    val sz = Size(plate.width - half * 2, plate.height - half * 2)
    drawRoundRect(ironBrush(p, tl.y, tl.y + sz.height), tl, sz, CornerRadius(radius))
    if (brassEdge) drawRoundRect(brassBrush(tl.y, tl.y + sz.height), tl, sz, CornerRadius(radius), style = Stroke(3f * density))
    else drawRoundRect(Tr.brassLine, tl, sz, CornerRadius(radius), style = Stroke(2f * density))
    if (rivets) {
        val i = 8f * density
        listOf(
            Offset(topLeft.x + i, topLeft.y + i), Offset(topLeft.x + plate.width - i, topLeft.y + i),
            Offset(topLeft.x + i, topLeft.y + plate.height - i), Offset(topLeft.x + plate.width - i, topLeft.y + plate.height - i)
        ).forEach { trainRivet(it) }
    }
}

fun DrawScope.trainJoystickBase(p: TrainPalette, round: Boolean) {
    if (!round) {
        trainPlate(p, rivets = false)
        val t = 8f * density
        if (size.width > size.height) drawRoundRect(Color(0xFF0E0F10), Offset(14f * density, center.y - t / 2f), Size(size.width - 28f * density, t), CornerRadius(t / 2f))
        else drawRoundRect(Color(0xFF0E0F10), Offset(center.x - t / 2f, 14f * density), Size(t, size.height - 28f * density), CornerRadius(t / 2f))
        return
    }
    val u = size.minDimension / 124f
    val c = center
    drawCircle(brassBrush(c.y - 60f * u, c.y + 60f * u), 60f * u, c)
    drawCircle(ironBrush(p, c.y - 54f * u, c.y + 54f * u), 54f * u, c)
    for (k in 0 until 16) {
        val a = Math.toRadians(k * 22.5).toFloat()
        drawLine(Tr.brassLine, Offset(c.x + 52f * u * cos(a), c.y + 52f * u * sin(a)), Offset(c.x + 42f * u * cos(a), c.y + 42f * u * sin(a)), 2f * u)
    }
    drawCircle(Color.Black.copy(alpha = 0.5f), 34f * u, c, style = Stroke(2f * u))
}

fun DrawScope.trainKnob() {
    val r = size.minDimension / 2f
    drawCircle(Color.Black.copy(alpha = 0.35f), r, Offset(center.x + 1f * density, center.y + 2f * density))
    drawCircle(knobBrush(center, r - density), r - density, center)
}

fun DrawScope.trainButton(lit: Boolean) {
    val u = size.minDimension / 96f
    val c = center
    if (lit) drawCircle(Brush.radialGradient(0.5f to Tr.amber.copy(alpha = 0.75f), 1f to Tr.amber.copy(alpha = 0f), center = c, radius = 47f * u), 47f * u, c)
    drawCircle(brassBrush(c.y - 40f * u, c.y + 40f * u), 40f * u, c)
    drawCircle(Tr.well, 34f * u, c)
    val fc = Offset(c.x, c.y + (if (lit) 1f else -1f) * u)
    drawCircle(brassBrush(fc.y - 27f * u, fc.y + 27f * u), 27f * u, fc)
    val face = if (lit) Brush.radialGradient(listOf(Color(0xFFFFE08A), Tr.amber), center = Offset(fc.x - 1.6f * u, fc.y - 2.4f * u), radius = 20f * u)
    else Brush.radialGradient(listOf(Color(0xFFFFF6DD), Tr.cream), center = Offset(fc.x - 1.7f * u, fc.y - 2.5f * u), radius = 21f * u)
    drawCircle(face, if (lit) 20f * u else 21f * u, fc)
    drawCircle(Tr.brassDark, 14f * u, fc, style = Stroke(1.2f * u))
}

fun DrawScope.trainDualKey(left: Boolean, pressed: Boolean) {
    val r = size.minDimension / 2f
    val c = center
    val s = r / 22f
    drawCircle(brassBrush(c.y - r, c.y + r), r, c)
    drawCircle(if (pressed) Color(0xFFFFD27A) else Tr.cream, 17f * s, c)
    val d = if (left) 1f else -1f
    val chevron = Path().apply {
        moveTo(c.x + 6f * s * d, c.y - 10f * s)
        lineTo(c.x - 6f * s * d, c.y)
        lineTo(c.x + 6f * s * d, c.y + 10f * s)
    }
    drawPath(chevron, Tr.ink, style = Stroke(4f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

fun DrawScope.trainToggle(angle: Float, on: Boolean) {
    val u = size.width / 100f
    drawRoundRect(Tr.cream, Offset(8f * u, 14f * u), Size(84f * u, 70f * u), CornerRadius(12f * u))
    drawRoundRect(Color(0xFFB9AC8A), Offset(8f * u, 14f * u), Size(84f * u, 70f * u), CornerRadius(12f * u), style = Stroke(u))
    drawRoundRect(brassBrush(62f * u, 72f * u), Offset(20f * u, 62f * u), Size(60f * u, 10f * u), CornerRadius(3f * u))
    rotate(angle, Offset(50f * u, 67f * u)) {
        drawRoundRect(brassBrush(22f * u, 68f * u), Offset(46f * u, 22f * u), Size(8f * u, 46f * u), CornerRadius(3f * u))
        drawRoundRect(Tr.ink, Offset(40f * u, 16f * u), Size(20f * u, 10f * u), CornerRadius(5f * u))
    }
    val lamp = Offset(80f * u, 26f * u)
    if (on) {
        drawCircle(Tr.amber.copy(alpha = 0.35f), 11f * u, lamp)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE08A), Color(0xFFFF9F1C)), center = lamp, radius = 6f * u), 6f * u, lamp)
    } else drawCircle(Color(0xFF7A6A50), 6f * u, lamp)
    drawCircle(Tr.brassDark, 6f * u, lamp, style = Stroke(u))
}

fun DrawScope.trainNotch(p: TrainPalette, frac: Float, negative: Boolean) {
    val sx = size.width / 52f
    val sy = size.height / 128f
    drawRoundRect(ironBrush(p, sy, size.height - sy), Offset(sx, sy), Size(50f * sx, 126f * sy), CornerRadius(12f * sx))
    drawRoundRect(Tr.brassLine, Offset(sx, sy), Size(50f * sx, 126f * sy), CornerRadius(12f * sx), style = Stroke(2f * sx))
    drawRoundRect(Color(0xFF0E0F10), Offset(22f * sx, 14f * sy), Size(8f * sx, 100f * sy), CornerRadius(4f * sx))
    val zero = if (negative) 4 else 8
    for (i in 0..8) {
        val y = (18f + i * 11.5f) * sy
        val col = if (i == zero) Tr.red else Tr.brassLine
        val w = (if (i == zero) 3f else 2f) * sy
        drawLine(col, Offset(6f * sx, y), Offset(14f * sx, y), w)
        drawLine(col, Offset(38f * sx, y), Offset(46f * sx, y), w)
    }
    val zeroY = (18f + zero * 11.5f) * sy
    val y = (110f - frac.coerceIn(0f, 1f) * 92f) * sy
    drawRoundRect(Tr.amber, Offset(24f * sx, minOf(y, zeroY)), Size(4f * sx, kotlin.math.abs(zeroY - y)), CornerRadius(2f * sx))
    val hc = Offset(26f * sx, y)
    drawRoundRect(Color.Black.copy(alpha = 0.3f), Offset(8f * sx, y - 7f * sy), Size(36f * sx, 16f * sy), CornerRadius(8f * sy))
    drawRoundRect(knobBrush(hc, 18f * sx), Offset(8f * sx, y - 8f * sy), Size(36f * sx, 16f * sy), CornerRadius(8f * sy))
}

fun DrawScope.trainWheel(angle: Float) {
    val u = size.minDimension / 124f
    val c = center
    rotate(angle, c) {
        drawCircle(brassBrush(c.y - 54f * u, c.y + 54f * u), 50f * u, c, style = Stroke(8f * u))
        drawCircle(Tr.brassDeep, 50f * u, c, style = Stroke(u))
        for (k in 0 until 6) {
            rotate(k * 60f, c) {
                val spoke = Path().apply {
                    moveTo(c.x - 3f * u, c.y + 12f * u)
                    lineTo(c.x - 2.4f * u, c.y + 46f * u)
                    lineTo(c.x + 2.4f * u, c.y + 46f * u)
                    lineTo(c.x + 3f * u, c.y + 12f * u)
                    close()
                }
                drawPath(spoke, Color(0xFF33363B))
                drawPath(spoke, Color.Black.copy(alpha = 0.4f), style = Stroke(u))
            }
        }
        drawCircle(brassBrush(c.y - 15f * u, c.y + 15f * u), 15f * u, c)
        drawCircle(Tr.well, 7f * u, c)
        val k = Offset(c.x, c.y - 50f * u)
        drawCircle(Tr.red, 8f * u, k)
        drawCircle(Color(0xFF5A1010), 8f * u, k, style = Stroke(u))
        drawLine(Color.White.copy(alpha = 0.4f), Offset(k.x - 3f * u, k.y), Offset(k.x + 3f * u, k.y), u)
    }
}

fun DrawScope.trainArc(p: TrainPalette, turn: Float) {
    val u = size.width / 140f
    val c = Offset(70f * u, 104f * u)
    fun box(r: Float) = Offset(c.x - r, c.y - r) to Size(r * 2, r * 2)
    fun pt(r: Float, ang: Float): Offset {
        val a = Math.toRadians(ang.toDouble())
        return Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat())
    }
    val (b60, s60) = box(60f * u)
    drawArc(ironBrush(p, 29f * u, 93f * u), 205f, 130f, false, b60, s60, style = Stroke(30f * u, cap = StrokeCap.Round))
    val (b74, s74) = box(74f * u)
    drawArc(brassBrush(30f * u, 73f * u), 205f, 130f, false, b74, s74, style = Stroke(3f * u))
    val (b46, s46) = box(46f * u)
    drawArc(brassBrush(58f * u, 85f * u), 205f, 130f, false, b46, s46, style = Stroke(3f * u))
    for (k in 0..12) {
        val ang = 210f + k * 10f
        val mid = k == 6
        drawLine(if (mid) Tr.red else Tr.brassLine, pt(72f * u, ang), pt(64f * u, ang), (if (mid) 3f else 2f) * u)
    }
    val pos = 270f + turn.coerceIn(-1f, 1f) * 60f
    val k = pt(56f * u, pos)
    drawLine(Tr.brassDeep, c, k, 5f * u, cap = StrokeCap.Round)
    drawCircle(Color.Black.copy(alpha = 0.3f), 13f * u, Offset(k.x + u, k.y + 2f * u))
    drawCircle(knobBrush(k, 13f * u), 13f * u, k)
}

fun DrawScope.trainPedal(p: TrainPalette, gas: Boolean, pressed: Boolean) {
    val r = CornerRadius(8f * density)
    drawRoundRect(ironBrush(p, 0f, size.height), cornerRadius = r)
    if (gas) drawRoundRect(Tr.brassLine, Offset(density, density), Size(size.width - 2f * density, size.height - 2f * density), r, style = Stroke(2f * density))
    else drawRoundRect(Color.Black, cornerRadius = r, style = Stroke(density))
    val step = 10f * density
    val d = 3f * density
    val cols = ((size.width - 12f * density) / step).toInt().coerceAtLeast(1)
    val rows = ((size.height - 14f * density) / step).toInt().coerceAtLeast(1)
    val ox = (size.width - (cols - 1) * step) / 2f
    val oy = (size.height - (rows - 1) * step) / 2f
    for (i in 0 until cols) for (j in 0 until rows) {
        val x = ox + i * step
        val y = oy + j * step
        val diamond = Path().apply {
            moveTo(x - d, y)
            lineTo(x, y - d)
            lineTo(x + d, y)
            lineTo(x, y + d)
            close()
        }
        drawPath(diamond, Tr.tread)
    }
    if (pressed) drawRoundRect(Color.Black.copy(alpha = 0.18f), cornerRadius = r)
}

fun DrawScope.trainDnrPlate(p: TrainPalette) = trainPlate(p, rivets = false, brassEdge = true)

fun DrawScope.trainGearCell(measurer: TextMeasurer, label: String, selected: Boolean, textPx: Float) {
    val r = size.minDimension / 2f
    val s = r / 19f
    if (selected) {
        drawCircle(brassBrush(center.y - r, center.y + r), r, center)
        drawCircle(Tr.cream, 16f * s, center)
    } else {
        drawCircle(Tr.brassDeep, r, center)
        drawCircle(Color(0xFF3A3D42), 16f * s, center)
    }
    trText(measurer, label, center, textPx, if (selected) Tr.red else Color(0xFF8E8A80))
}

fun DrawScope.trainStepKey(plus: Boolean, enabled: Boolean) {
    val r = size.minDimension / 2f
    val s = r / 19f
    val c = center
    drawCircle(brassBrush(c.y - r, c.y + r), r, c)
    drawLine(Tr.ink, Offset(c.x - 8f * s, c.y), Offset(c.x + 8f * s, c.y), 4f * s, cap = StrokeCap.Round)
    if (plus) drawLine(Tr.ink, Offset(c.x, c.y - 8f * s), Offset(c.x, c.y + 8f * s), 4f * s, cap = StrokeCap.Round)
    if (!enabled) drawCircle(Color.Black.copy(alpha = 0.45f), r, c)
}

fun DrawScope.trainStepWindow() {
    val r = CornerRadius(4f * density)
    drawRoundRect(Brush.verticalGradient(0f to Color.Black, 0.5f to Color(0xFF2C2C2C), 1f to Color.Black), cornerRadius = r)
    drawRoundRect(brassBrush(0f, size.height), Offset(density, density), Size(size.width - 2f * density, size.height - 2f * density), r, style = Stroke(2f * density))
}

fun DrawScope.trainGauge(measurer: TextMeasurer, value: Float, number: String) {
    val u = size.minDimension / 116f
    val c = center
    drawCircle(brassBrush(c.y - 57f * u, c.y + 57f * u), 57f * u, c)
    drawCircle(Tr.cream, 51f * u, c)
    fun pt(r: Float, ang: Float): Offset {
        val a = Math.toRadians(ang.toDouble())
        return Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat())
    }
    drawArc(Tr.red, 351f, 54f, false, Offset(c.x - 44f * u, c.y - 44f * u), Size(88f * u, 88f * u), style = Stroke(5f * u))
    for (k in 0..10) {
        val ang = 135f + k * 27f
        drawLine(Tr.ink, pt(48f * u, ang), pt(41f * u, ang), 2f * u)
        trText(measurer, k.toString(), pt(34f * u, ang), 8f * u, Tr.ink)
    }
    val ang = 135f + 270f * value.coerceIn(0f, 1f)
    drawLine(Tr.red, c, pt(42f * u, ang), 2.5f * u, cap = StrokeCap.Round)
    drawCircle(brassBrush(c.y - 5f * u, c.y + 5f * u), 5f * u, c)
    drawRoundRect(Tr.ink, Offset(c.x - 16f * u, c.y + 16f * u), Size(32f * u, 16f * u), CornerRadius(2f * u))
    trText(measurer, number, Offset(c.x, c.y + 24f * u), 12f * u, Tr.cream)
}

fun DrawScope.trainBattery(measurer: TextMeasurer, level: Int, low: Boolean) {
    val u = size.width / 158f
    val h = size.height
    drawRoundRect(brassBrush(u, h - u), Offset(u, u), Size(156f * u, h - 2f * u), CornerRadius(12f * u))
    drawRoundRect(Tr.cream, Offset(6f * u, 6f * u), Size(146f * u, h - 12f * u), CornerRadius(8f * u))
    val col = if (low) Tr.red else Tr.green
    val lit = ceil(level.coerceIn(0, 100) / 100f * 6f).toInt()
    for (i in 0 until 6) {
        drawRoundRect(col.copy(alpha = if (i < lit) 1f else 0.15f), Offset((14f + i * 14f) * u, 13f * u), Size(11f * u, h - 26f * u), CornerRadius(2f * u))
    }
    val layout = measurer.measure("$level%", TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = (18f * u).toSp(), color = if (low) Tr.red else Tr.ink))
    drawText(layout, topLeft = Offset(146f * u - layout.size.width, h / 2f - layout.size.height / 2f))
    if (low) drawRoundRect(Tr.red, Offset(u, u), Size(156f * u, h - 2f * u), CornerRadius(12f * u), style = Stroke(2.5f * u))
}

fun DrawScope.trainTilt(measurer: TextMeasurer, label: String, angle: Int, over: Boolean, roll: Boolean) {
    val u = size.width / 72f
    val c = Offset(36f * u, 36f * u)
    drawCircle(brassBrush(u, 71f * u), 35f * u, c)
    val window = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, 30f * u)) }
    clipPath(window) {
        val shift = if (roll) 0f else (angle.coerceIn(-40, 40) * 0.6f) * u
        rotate(if (roll) -angle.toFloat() else 0f, c) {
            translate(top = shift) {
                drawRect(if (over) Color(0xFFF6D9D2) else Tr.cream, Offset(-40f * u, -80f * u), Size(152f * u, 116f * u))
                drawRect(if (over) Color(0xFFC77A6E) else Tr.ground, Offset(-40f * u, 36f * u), Size(152f * u, 116f * u))
                drawLine(if (over) Tr.red else Tr.ink, Offset(-40f * u, 36f * u), Offset(112f * u, 36f * u), 2.5f * u)
            }
        }
    }
    if (over) drawCircle(Tr.red, 30f * u, c, style = Stroke(2.5f * u)) else drawCircle(Tr.brassDark, 30f * u, c, style = Stroke(u))
    drawLine(Tr.red, Offset(22f * u, c.y), Offset(31f * u, c.y), 2f * u)
    drawLine(Tr.red, Offset(41f * u, c.y), Offset(50f * u, c.y), 2f * u)
    trText(measurer, label, Offset(c.x, 17.5f * u), 7f * u, Tr.ink)
    trText(measurer, "$angle°", Offset(c.x, 54f * u), 12f * u, Tr.ink)
}
