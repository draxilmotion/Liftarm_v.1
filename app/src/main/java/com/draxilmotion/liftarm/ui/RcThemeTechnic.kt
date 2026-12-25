package com.draxilmotion.liftarm.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.text.font.FontWeight
import com.draxilmotion.liftarm.ui.theme.Inter
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import com.draxilmotion.liftarm.ui.theme.SpaceGrotesk
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object Tx {
    val yellow = Color(0xFFF5C400)
    val yellowEdge = Color(0xFF9A7B00)
    val light = Color(0xFFA0A5A9)
    val dark = Color(0xFF6C6E68)
    val edge = Color(0xFF3E403C)
    val red = Color(0xFFC91A09)
    val blue = Color(0xFF0055BF)
    val black = Color(0xFF1B1B1D)
    val hole = Color(0xFF2A2B2D)
    val green = Color(0xFF3DDC97)
    val alert = Color(0xFFFF453A)
    val sky = Color(0xFF3B5F8F)
    val ground = Color(0xFF5B4A32)
}

data class TechnicInk(val face: Color, val text: Color, val muted: Color)

@Composable
fun technicInk(): TechnicInk = if (LiftTheme.colors.isDark) TechnicInk(Color(0xFF1E1F21), Color(0xFFF2F3F5), Color(0xFF9BA1AB))
else TechnicInk(Color(0xFFF4F5F7), Color(0xFF17191C), Color(0xFF5E6670))

private fun DrawScope.tText(measurer: TextMeasurer, text: String, center: Offset, sizePx: Float, color: Color, inter: Boolean = false) {
    val layout = measurer.measure(text, TextStyle(fontFamily = if (inter) Inter else SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = sizePx.toSp(), color = color))
    drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
}

fun DrawScope.technicHole(c: Offset, r: Float, axle: Boolean = false) {
    drawCircle(Tx.hole, r, c)
    if (axle) {
        drawLine(Color(0xFF111111), Offset(c.x - r + r * 0.24f, c.y), Offset(c.x + r - r * 0.24f, c.y), r * 0.52f)
        drawLine(Color(0xFF111111), Offset(c.x, c.y - r + r * 0.24f), Offset(c.x, c.y + r - r * 0.24f), r * 0.52f)
    } else {
        drawCircle(Color.Black.copy(alpha = 0.5f), r - r * 0.28f, c, style = Stroke(r * 0.22f))
    }
}

fun DrawScope.technicPin(c: Offset, color: Color, r: Float) {
    drawCircle(color, r, c)
    drawCircle(Color.Black.copy(alpha = 0.45f), r, c, style = Stroke(r * 0.2f))
    drawCircle(Color.Black.copy(alpha = 0.35f), r * 0.45f, c)
}

fun DrawScope.technicBeam(topLeft: Offset, n: Int, horizontal: Boolean, color: Color, t: Float, axleEnds: Boolean = false, roundStart: Boolean = true, roundEnd: Boolean = true) {
    val len = n * t
    val sz = if (horizontal) Size(len, t) else Size(t, len)
    drawRoundRect(color, topLeft, sz, CornerRadius(t / 2f))
    if (!roundStart) drawRect(color, topLeft, if (horizontal) Size(t / 2f, t) else Size(t, t / 2f))
    if (!roundEnd) drawRect(color, if (horizontal) Offset(topLeft.x + len - t / 2f, topLeft.y) else Offset(topLeft.x, topLeft.y + len - t / 2f), if (horizontal) Size(t / 2f, t) else Size(t, t / 2f))
    drawRoundRect(Tx.edge, topLeft, sz, CornerRadius(t / 2f), style = Stroke(t * 0.08f))
    val hl = Color.White.copy(alpha = 0.25f)
    if (horizontal) drawLine(hl, Offset(topLeft.x + t / 2f, topLeft.y + t * 0.18f), Offset(topLeft.x + len - t / 2f, topLeft.y + t * 0.18f), t * 0.14f)
    else drawLine(hl, Offset(topLeft.x + t * 0.18f, topLeft.y + t / 2f), Offset(topLeft.x + t * 0.18f, topLeft.y + len - t / 2f), t * 0.14f)
    for (i in 0 until n) {
        val c = if (horizontal) Offset(topLeft.x + t / 2f + i * t, topLeft.y + t / 2f) else Offset(topLeft.x + t / 2f, topLeft.y + t / 2f + i * t)
        technicHole(c, t * 0.3f, axleEnds && (i == 0 || i == n - 1))
    }
}

fun DrawScope.technicGear(c: Offset, r: Float, teeth: Int, color: Color) {
    val path = Path()
    val depth = r * 0.07f
    for (i in 0 until teeth * 2) {
        val a = Math.PI * 2 * i / (teeth * 2)
        val rr = if (i % 2 == 0) r else r - depth
        val a2 = a + Math.PI / (teeth * 2) * 0.6
        val p1 = Offset(c.x + rr * cos(a).toFloat(), c.y + rr * sin(a).toFloat())
        val p2 = Offset(c.x + rr * cos(a2).toFloat(), c.y + rr * sin(a2).toFloat())
        if (i == 0) path.moveTo(p1.x, p1.y) else path.lineTo(p1.x, p1.y)
        path.lineTo(p2.x, p2.y)
    }
    path.close()
    drawPath(path, color)
    drawPath(path, Tx.edge, style = Stroke(r * 0.017f))
}

fun DrawScope.technicJoystickBase(round: Boolean) {
    if (round) {
        val u = size.minDimension / 124f
        val c = center
        technicGear(c, 58f * u, 36, Tx.dark)
        drawCircle(Tx.light, 50f * u, c)
        drawCircle(Tx.edge, 50f * u, c, style = Stroke(1f * u))
        for (a in 0 until 360 step 30) {
            val r = Math.toRadians(a.toDouble())
            technicHole(Offset(c.x + 42f * u * cos(r).toFloat(), c.y + 42f * u * sin(r).toFloat()), 3.6f * u)
        }
        drawCircle(Tx.hole, 34f * u, c)
    } else {
        val horizontal = size.width > size.height
        val t = (if (horizontal) size.height else size.width) * 0.6f
        val n = ((if (horizontal) size.width else size.height) / t).toInt().coerceAtLeast(3)
        val len = n * t
        val tl = if (horizontal) Offset((size.width - len) / 2f, (size.height - t) / 2f) else Offset((size.width - t) / 2f, (size.height - len) / 2f)
        technicBeam(tl, n, horizontal, Tx.light, t)
    }
}

fun DrawScope.technicKnob() {
    val r = size.minDimension / 2f
    drawCircle(Color.Black.copy(alpha = 0.35f), r, Offset(center.x + r * 0.05f, center.y + r * 0.1f))
    drawCircle(Tx.yellow, r * 0.95f, center)
    drawCircle(Tx.yellowEdge, r * 0.95f, center, style = Stroke(r * 0.05f))
    technicHole(center, r * 0.33f, true)
}

fun DrawScope.technicButton(pressed: Boolean) {
    val u = size.minDimension / 96f
    val tl = Offset(center.x - 42f * u, center.y - 42f * u)
    drawRoundRect(Tx.dark, tl, Size(84f * u, 84f * u), CornerRadius(16f * u))
    drawRoundRect(Tx.edge, tl, Size(84f * u, 84f * u), CornerRadius(16f * u), style = Stroke(1f * u))
    listOf(Offset(-30f, -30f), Offset(30f, -30f), Offset(-30f, 30f), Offset(30f, 30f)).forEach { technicHole(Offset(center.x + it.x * u, center.y + it.y * u), 3.6f * u) }
    if (pressed) drawCircle(Tx.yellow.copy(alpha = 0.35f), 40f * u, center)
    val cc = Offset(center.x, center.y + (if (pressed) 1f else -1f) * u)
    val cr = (if (pressed) 26f else 28f) * u
    drawCircle(if (pressed) Tx.yellow else Color(0xFF3A3B3D), cr, cc)
    drawCircle(if (pressed) Tx.yellowEdge else Tx.yellow, cr, cc, style = Stroke(1.5f * u))
    technicHole(cc, 8f * u, true)
}

fun DrawScope.technicDualBeam() {
    val t = size.height * 12f / 52f
    val n = (size.width / t).toInt()
    technicBeam(Offset((size.width - n * t) / 2f, (size.height - t) / 2f), n, true, Tx.light, t)
}

fun DrawScope.technicDualKey(left: Boolean, pressed: Boolean) {
    val r = size.minDimension / 2f
    drawCircle(if (pressed) Color(0xFFD4A900) else Tx.yellow, r, center)
    drawCircle(Tx.yellowEdge, r, center, style = Stroke(1f * density))
    val s = r * 0.45f
    val chevron = Path().apply {
        if (left) { moveTo(center.x + s * 0.55f, center.y - s); lineTo(center.x - s * 0.55f, center.y); lineTo(center.x + s * 0.55f, center.y + s) }
        else { moveTo(center.x - s * 0.55f, center.y - s); lineTo(center.x + s * 0.55f, center.y); lineTo(center.x - s * 0.55f, center.y + s) }
    }
    drawPath(chevron, Tx.black, style = Stroke(r * 0.18f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

fun DrawScope.technicLever(measurer: TextMeasurer, ink: TechnicInk, angle: Float, on: Boolean) {
    val u = size.width / 104f
    val t = 12f * u
    technicBeam(Offset(4f * u, 34f * u), 8, true, Tx.dark, t)
    val pivot = Offset(52f * u, 40f * u)
    rotate(angle, pivot) {
        technicBeam(Offset(46f * u, 6f * u), 4, false, if (on) Tx.yellow else Tx.light, t, axleEnds = true)
    }
    technicPin(pivot, if (on) Tx.red else Tx.blue, 4.6f * u)
    tText(measurer, "OFF", Offset(20f * u, 63f * u), 8f * u, if (on) ink.muted else ink.text, inter = true)
    tText(measurer, "ON", Offset(86f * u, 63f * u), 8f * u, if (on) Tx.yellow else ink.muted, inter = true)
}

fun DrawScope.technicSlider(frac: Float, negative: Boolean) {
    val n = 9
    val t = minOf(size.width * 0.3f, size.height / n)
    val len = n * t
    val tl = Offset((size.width - t) / 2f, (size.height - len) / 2f)
    technicBeam(tl, n, false, Tx.light, t)
    val pos = (1f - frac) * (n - 1)
    val mid = (n - 1) / 2f
    for (i in 0 until n) {
        val lit = if (negative) i.toFloat() in minOf(mid, pos)..maxOf(mid, pos) else (n - 1 - i) <= frac * (n - 1) + 0.001f
        if (lit) technicPin(Offset(tl.x + t / 2f, tl.y + t / 2f + i * t), Tx.yellow, t * 0.33f)
    }
    if (negative) drawLine(Color.White, Offset(tl.x - t * 0.5f, tl.y + t / 2f + mid * t), Offset(tl.x + t * 1.5f, tl.y + t / 2f + mid * t), 1.5f * density)
    val y = tl.y + t / 2f + pos * t
    val hw = minOf(size.width - 4f * density, t * 2.3f)
    drawRoundRect(Tx.black, Offset(center.x - hw / 2f, y - t * 0.58f), Size(hw, t * 1.16f), CornerRadius(t * 0.4f))
    drawRoundRect(Tx.yellow, Offset(center.x - hw / 2f, y - t * 0.58f), Size(hw, t * 1.16f), CornerRadius(t * 0.4f), style = Stroke(1.5f * density))
}

fun DrawScope.technicWheel(angle: Float) {
    val u = size.minDimension / 124f
    val c = center
    rotate(angle, c) {
        drawCircle(Tx.dark, 46f * u, c, style = Stroke(9f * u))
        drawCircle(Tx.edge.copy(alpha = 0.6f), 46f * u, c, style = Stroke(1f * u))
        listOf(90f, 210f, 330f).forEach { a ->
            rotate(a, c) {
                drawRoundRect(Tx.dark, Offset(c.x - 5f * u, c.y + 10f * u), Size(10f * u, 34f * u), CornerRadius(5f * u))
                drawRoundRect(Tx.edge, Offset(c.x - 5f * u, c.y + 10f * u), Size(10f * u, 34f * u), CornerRadius(5f * u), style = Stroke(1f * u))
                technicHole(Offset(c.x, c.y + 22f * u), 3f * u)
                technicHole(Offset(c.x, c.y + 33f * u), 3f * u)
            }
        }
        drawCircle(Tx.dark, 15f * u, c)
        drawCircle(Tx.edge, 15f * u, c, style = Stroke(1f * u))
        technicHole(c, 8f * u, true)
        drawRoundRect(Tx.yellow, Offset(c.x - 3f * u, c.y - 51f * u), Size(6f * u, 10f * u), CornerRadius(2f * u))
    }
}

fun DrawScope.technicArc(turn: Float) {
    val u = size.width / 140f
    val pivot = Offset(70f * u, 104f * u)
    val r = 60f * u
    val tl = Offset(pivot.x - r, pivot.y - r)
    val sz = Size(r * 2, r * 2)
    drawArc(Tx.edge, 210f, 120f, false, tl, sz, style = Stroke(20f * u, cap = StrokeCap.Round))
    drawArc(Tx.light, 210f, 120f, false, tl, sz, style = Stroke(18f * u, cap = StrokeCap.Round))
    val pos = 270f + turn.coerceIn(-1f, 1f) * 60f
    for (i in 0..8) {
        val ang = 210f + i * 15f
        val rad = Math.toRadians(ang.toDouble())
        val p = Offset(pivot.x + r * cos(rad).toFloat(), pivot.y + r * sin(rad).toFloat())
        technicHole(p, 3.6f * u, i == 0 || i == 8)
        val lit = if (pos >= 270f) ang in 270f..pos + 0.5f else ang in pos - 0.5f..270f
        if (lit && i != 0 && i != 8) technicPin(p, Tx.yellow, 4.2f * u)
    }
    val kr = Math.toRadians(pos.toDouble())
    val k = Offset(pivot.x + r * cos(kr).toFloat(), pivot.y + r * sin(kr).toFloat())
    drawCircle(Tx.yellow, 12f * u, k)
    drawCircle(Tx.yellowEdge, 12f * u, k, style = Stroke(1f * u))
    technicHole(k, 4.5f * u, true)
}

fun DrawScope.technicPedal(gas: Boolean, pressed: Boolean) {
    val r = CornerRadius(10f * density)
    drawRoundRect(if (gas) Tx.yellow else Tx.light, cornerRadius = r)
    if (pressed) drawRoundRect(Color.Black.copy(alpha = 0.15f), cornerRadius = r)
    drawRoundRect(if (gas) Tx.yellowEdge else Tx.edge, cornerRadius = r, style = Stroke(1f * density))
    val step = 14f * density
    val hr = 4f * density
    val cols = if (gas) listOf(size.width / 2f) else listOf(size.width * 0.3f, size.width * 0.7f)
    var y = 12f * density
    while (y < size.height - 8f * density) {
        cols.forEach { x -> technicHole(Offset(x, y), hr) }
        y += step
    }
}

fun DrawScope.technicDnrCell(measurer: TextMeasurer, ink: TechnicInk, label: String, selected: Boolean, first: Boolean, last: Boolean) {
    val t = size.height * 0.42f
    val top = size.height - t - size.height * 0.08f
    val n = (size.width / t).roundToInt().coerceAtLeast(1)
    val beamT = size.width / n
    technicBeam(Offset(0f, top), n, true, Tx.dark, beamT.coerceAtMost(t), roundStart = first, roundEnd = last)
    tText(measurer, label, Offset(size.width / 2f, top / 2f), size.height * 0.27f, if (selected) Tx.yellow else ink.muted)
    if (selected) {
        val c = Offset(size.width / 2f, top + t / 2f)
        val w = t * 2f
        drawRoundRect(Tx.yellow, Offset(c.x - w / 2f, c.y - t * 0.83f), Size(w, t * 1.66f), CornerRadius(t * 0.5f))
        drawRoundRect(Tx.yellowEdge, Offset(c.x - w / 2f, c.y - t * 0.83f), Size(w, t * 1.66f), CornerRadius(t * 0.5f), style = Stroke(1f * density))
        technicHole(c, t * 0.37f, true)
    }
}

fun DrawScope.technicStepKey(plus: Boolean, enabled: Boolean) {
    val r = size.minDimension / 2f
    drawCircle(if (enabled) Tx.yellow else Tx.yellow.copy(alpha = 0.45f), r, center)
    drawCircle(Tx.yellowEdge, r, center, style = Stroke(1f * density))
    val s = r * 0.45f
    drawLine(Tx.black, Offset(center.x - s, center.y), Offset(center.x + s, center.y), r * 0.22f, cap = StrokeCap.Round)
    if (plus) drawLine(Tx.black, Offset(center.x, center.y - s), Offset(center.x, center.y + s), r * 0.22f, cap = StrokeCap.Round)
}

fun DrawScope.technicGauge(measurer: TextMeasurer, ink: TechnicInk, value: Float, number: String) {
    val u = size.minDimension / 116f
    val c = center
    technicGear(c, 56f * u, 40, Tx.dark)
    drawCircle(ink.face, 48f * u, c)
    drawCircle(Tx.edge, 48f * u, c, style = Stroke(1f * u))
    for (i in 0..10) {
        val a = Math.toRadians(135.0 + i * 27.0)
        drawLine(if (i <= 6) Tx.yellow else Tx.light, Offset(c.x + 44f * u * cos(a).toFloat(), c.y + 44f * u * sin(a).toFloat()), Offset(c.x + 38f * u * cos(a).toFloat(), c.y + 38f * u * sin(a).toFloat()), 2f * u)
    }
    val na = 135f + value.coerceIn(0f, 1f) * 270f
    rotate(na, c) { technicBeam(Offset(c.x - 6f * u, c.y - 6f * u), 4, true, Tx.yellow, 12f * u, axleEnds = true) }
    technicHole(c, 4f * u, true)
    tText(measurer, number, Offset(c.x, c.y + 31f * u), 15f * u, ink.text)
}

fun DrawScope.technicBattery(measurer: TextMeasurer, ink: TechnicInk, level: Int, low: Boolean) {
    val u = size.width / 154f
    val col = if (low) Tx.alert else Tx.green
    val tl = Offset(2f * u, 4f * u)
    val sz = Size(150f * u, size.height - 8f * u)
    if (low) drawRoundRect(Tx.alert.copy(alpha = 0.25f), Offset(-4f * u, -2f * u), Size(162f * u, size.height + 4f * u), CornerRadius(12f * u))
    drawRoundRect(Tx.dark, tl, sz, CornerRadius(8f * u))
    drawRoundRect(if (low) Tx.alert else Tx.edge, tl, sz, CornerRadius(8f * u), style = Stroke(1f * u))
    listOf(10f, 144f).forEach { x -> listOf(14f, 38f).forEach { y -> technicHole(Offset(x * u, y * size.height / 52f), 3f * u) } }
    drawRoundRect(ink.face, Offset(20f * u, 10f * u), Size(114f * u, size.height - 20f * u), CornerRadius(4f * u))
    val n = maxOf(1, (level / 100f * 4).roundToInt())
    for (i in 0 until 4) drawRoundRect(col.copy(alpha = if (i < n) 1f else 0.12f), Offset((25f + i * 14f) * u, 15f * u), Size(11f * u, size.height - 30f * u), CornerRadius(2f * u))
    val layout = measurer.measure("$level%", TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = (16f * u).toSp(), color = col))
    drawText(layout, topLeft = Offset(129f * u - layout.size.width, size.height / 2f - layout.size.height / 2f))
}

fun DrawScope.technicDial(measurer: TextMeasurer, label: String, angle: Int, over: Boolean, roll: Boolean) {
    val u = size.width / 72f
    val c = Offset(36f * u, 36f * u)
    technicGear(c, 35f * u, 24, Tx.dark)
    drawCircle(Tx.edge, 28f * u, c)
    clipPath(Path().apply { addOval(Rect(c, 26f * u)) }) {
        val shift = if (roll) 0f else (angle.coerceIn(-45, 45) / 45f) * 22f * u
        rotate(if (roll) -angle.toFloat() else 0f, c) {
            translate(top = shift) {
                drawRect(if (over) Tx.alert.copy(alpha = 0.35f) else Tx.sky, Offset(-40f * u, -80f * u), Size(152f * u, 116f * u))
                drawRect(if (over) Color(0x99701414) else Tx.ground, Offset(-40f * u, 36f * u), Size(152f * u, 116f * u))
                drawLine(if (over) Tx.alert else Tx.yellow, Offset(-40f * u, 36f * u), Offset(112f * u, 36f * u), 2.5f * u)
            }
        }
    }
    technicHole(c, 3f * u, true)
    tText(measurer, label, Offset(c.x, 20f * u), 7f * u, Color.White.copy(alpha = 0.8f), inter = true)
    tText(measurer, "$angle°", Offset(c.x, 56f * u), 12f * u, Color.White)
}

fun DrawScope.technicPlate(radius: Float) {
    drawRoundRect(Tx.dark, cornerRadius = CornerRadius(radius))
    drawRoundRect(Tx.edge, cornerRadius = CornerRadius(radius), style = Stroke(1f * density))
}

fun DrawScope.technicModePin(color: Color, selected: Boolean) {
    if (selected) drawCircle(Tx.yellow, size.minDimension * 0.46f, center, style = Stroke(2.5f * density))
    technicPin(center, color, size.minDimension * (if (selected) 0.3f else 0.25f))
}
