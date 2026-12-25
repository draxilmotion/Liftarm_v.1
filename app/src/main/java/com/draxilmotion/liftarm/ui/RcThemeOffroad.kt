package com.draxilmotion.liftarm.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import com.draxilmotion.liftarm.ui.theme.Inter
import com.draxilmotion.liftarm.ui.theme.SpaceGrotesk
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object Ox {
    val orange = Color(0xFFFF6B1A)
    val orangeLight = Color(0xFFFFB27A)
    val orangeDark = Color(0xFFB8410A)
    val tyre = Color(0xFF1C1C1C)
    val lug = Color(0xFF2A2A2A)
    val deep = Color(0xFF0A0A0A)
    val plate = Color(0xFF4A4D52)
    val plateBump = Color(0xFF8C9197)
    val plateEdge = Color(0xFF202225)
    val bolt = Color(0xFF2B2D30)
    val boltHead = Color(0xFF9AA0A6)
    val alu = Color(0xFFE6E8EA)
    val aluMid = Color(0xFFA3A8AE)
    val aluLow = Color(0xFF61666C)
    val aluEdge = Color(0xFF3A3D42)
    val light = Color(0xFFC9CDD2)
    val dial = Color(0xFF121212)
    val red = Color(0xFFFF453A)
}

@Composable
fun rememberTreadBrush(cellDp: Float = 12f): Brush {
    val density = LocalDensity.current
    val s = (cellDp * density.density).roundToInt().coerceAtLeast(8)
    return remember(s) {
        val bmp = android.graphics.Bitmap.createBitmap(s, s, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        canvas.drawColor(Ox.plate.toArgb())
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.color = Ox.plateBump.toArgb()
        val u = s / 12f
        listOf(3f to 4f, 8f to 9f).forEach { (x, y) ->
            val path = android.graphics.Path()
            path.moveTo(x * u, y * u)
            path.lineTo((x + 3f) * u, (y - 2f) * u)
            path.lineTo((x + 4f) * u, (y - 1f) * u)
            path.lineTo((x + 1f) * u, (y + 1f) * u)
            path.close()
            canvas.drawPath(path, paint)
        }
        ShaderBrush(ImageShader(bmp.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    }
}

private fun aluBrush(top: Float, bottom: Float) = Brush.verticalGradient(0f to Ox.alu, 0.5f to Ox.aluMid, 1f to Ox.aluLow, startY = top, endY = bottom)

private fun orangeKnob(c: Offset, r: Float) = Brush.radialGradient(0f to Ox.orangeLight, 0.6f to Ox.orange, 1f to Ox.orangeDark, center = Offset(c.x - 0.2f * r, c.y - 0.3f * r), radius = r)

private fun DrawScope.oText(measurer: TextMeasurer, text: String, center: Offset, sizePx: Float, color: Color, grotesk: Boolean = true) {
    val layout = measurer.measure(text, TextStyle(fontFamily = if (grotesk) SpaceGrotesk else Inter, fontWeight = FontWeight.Bold, fontSize = sizePx.toSp(), color = color))
    drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
}

private fun DrawScope.polar(c: Offset, r: Float, deg: Float): Offset {
    val a = Math.toRadians(deg.toDouble())
    return Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat())
}

fun DrawScope.offroadBolt(at: Offset, s: Float = density) {
    val hex = Path().apply {
        for (k in 0 until 6) {
            val p = polar(at, 3.6f * s, k * 60f)
            if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        close()
    }
    drawPath(hex, Ox.boltHead)
    drawCircle(Ox.bolt, 1.4f * s, at)
}

fun DrawScope.offroadPlate(tread: Brush, topLeft: Offset = Offset.Zero, plate: Size = size, radius: Float = 16f * density, bolts: Boolean = true, edge: Color = Ox.plateEdge, edgeWidth: Float = density) {
    drawRoundRect(tread, topLeft, plate, CornerRadius(radius))
    drawRoundRect(edge, topLeft, plate, CornerRadius(radius), style = Stroke(edgeWidth))
    if (bolts) {
        val i = 10f * density
        listOf(
            Offset(topLeft.x + i, topLeft.y + i), Offset(topLeft.x + plate.width - i, topLeft.y + i),
            Offset(topLeft.x + i, topLeft.y + plate.height - i), Offset(topLeft.x + plate.width - i, topLeft.y + plate.height - i)
        ).forEach { offroadBolt(it) }
    }
}

fun DrawScope.offroadJoystickBase(tread: Brush, round: Boolean) {
    if (!round) {
        offroadPlate(tread, bolts = false)
        val t = 10f * density
        if (size.width > size.height) drawRoundRect(Ox.deep, Offset(14f * density, center.y - t / 2f), Size(size.width - 28f * density, t), CornerRadius(t / 2f))
        else drawRoundRect(Ox.deep, Offset(center.x - t / 2f, 14f * density), Size(t, size.height - 28f * density), CornerRadius(t / 2f))
        return
    }
    val u = size.minDimension / 124f
    val c = center
    drawCircle(Ox.tyre, 61f * u, c)
    for (k in 0 until 24) {
        val a = k * 15f
        val lug = Path().apply {
            val p0 = polar(c, 52f * u, a)
            val p1 = polar(c, 61f * u, a + 3.4f)
            val p2 = polar(c, 61f * u, a + 11.2f)
            val p3 = polar(c, 52f * u, a + 8.2f)
            moveTo(p0.x, p0.y); lineTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); close()
        }
        drawPath(lug, Ox.lug)
    }
    drawCircle(aluBrush(c.y - 50f * u, c.y + 50f * u), 50f * u, c)
    drawCircle(Color(0xFF26282B), 42f * u, c)
    for (k in 0 until 12) drawCircle(Ox.light, 2.6f * u, polar(c, 46f * u, k * 30f))
}

fun DrawScope.offroadKnob() {
    val r = size.minDimension / 2f
    val s = r / 19f
    drawCircle(Color.Black.copy(alpha = 0.4f), r, Offset(center.x + density, center.y + 2f * density))
    drawCircle(orangeKnob(center, r - density), r - density, center)
    listOf(-6f to -6f, -6f to 1f, 1f to -6f, 1f to 1f).forEach { (x, y) ->
        drawRoundRect(Ox.orangeDark.copy(alpha = 0.55f), Offset(center.x + x * s, center.y + y * s), Size(5f * s, 5f * s), CornerRadius(s))
    }
}

fun DrawScope.offroadButton(tread: Brush, lit: Boolean) {
    val u = size.minDimension / 96f
    val o = Offset(center.x - 48f * u, center.y - 48f * u)
    val c = center
    if (lit) drawCircle(Brush.radialGradient(0.55f to Ox.orange.copy(alpha = 0.7f), 1f to Ox.orange.copy(alpha = 0f), center = c, radius = 47f * u), 47f * u, c)
    drawRoundRect(tread, Offset(o.x + 8f * u, o.y + 8f * u), Size(80f * u, 80f * u), CornerRadius(18f * u))
    drawRoundRect(Ox.plateEdge, Offset(o.x + 8f * u, o.y + 8f * u), Size(80f * u, 80f * u), CornerRadius(18f * u), style = Stroke(u))
    listOf(18f to 18f, 78f to 18f, 18f to 78f, 78f to 78f).forEach { (x, y) -> offroadBolt(Offset(o.x + x * u, o.y + y * u), u) }
    drawCircle(Ox.tyre, 28f * u, c)
    if (lit) {
        val k = Offset(c.x, c.y + u)
        drawCircle(orangeKnob(k, 21f * u), 21f * u, k)
    } else {
        val k = Offset(c.x, c.y - u)
        drawCircle(Ox.lug, 22f * u, k)
        drawCircle(Ox.orange, 22f * u, k, style = Stroke(3f * u))
    }
}

fun DrawScope.offroadDualKey(left: Boolean, pressed: Boolean) {
    val r = CornerRadius(12f * density)
    drawRoundRect(Ox.tyre, cornerRadius = r)
    if (pressed) drawRoundRect(Ox.orange.copy(alpha = 0.2f), cornerRadius = r)
    val s = size.height / 44f
    val d = if (left) 1f else -1f
    val c = center
    val tri = Path().apply {
        moveTo(c.x + 7f * s * d, c.y - 10f * s)
        lineTo(c.x - 7f * s * d, c.y)
        lineTo(c.x + 7f * s * d, c.y + 10f * s)
        close()
    }
    drawPath(tri, Ox.orange)
    drawPath(tri, Ox.orange, style = Stroke(2f * s, join = StrokeJoin.Round))
}

fun DrawScope.offroadToggle(tread: Brush, on: Boolean) {
    val u = size.width / 100f
    drawRoundRect(tread, Offset(8f * u, 8f * u), Size(84f * u, 84f * u), CornerRadius(16f * u))
    drawRoundRect(Ox.plateEdge, Offset(8f * u, 8f * u), Size(84f * u, 84f * u), CornerRadius(16f * u), style = Stroke(u))
    listOf(18f to 18f, 82f to 18f, 18f to 82f, 82f to 82f).forEach { (x, y) -> offroadBolt(Offset(x * u, y * u), u) }
    drawRoundRect(Ox.deep, Offset(30f * u, 18f * u), Size(40f * u, 64f * u), CornerRadius(10f * u))
    val top = if (on) 22f else 26f
    drawRoundRect(Ox.lug, Offset(34f * u, top * u), Size(32f * u, 54f * u), CornerRadius(8f * u))
    drawRoundRect(if (on) Ox.orange else Color(0xFF5A3A22), Offset(38f * u, (if (on) 30f else 66f) * u), Size(24f * u, 5f * u), CornerRadius(2.5f * u))
    val gy = if (on) 48f else 52f
    val gc = if (on) Ox.alu else Color(0xFF7A7F85)
    drawLine(gc, Offset(42f * u, gy * u), Offset(58f * u, gy * u), 2f * u, cap = StrokeCap.Round)
    drawLine(gc, Offset(44f * u, (gy + 5f) * u), Offset(56f * u, (gy + 5f) * u), 2f * u, cap = StrokeCap.Round)
    if (on) drawRoundRect(Ox.orange.copy(alpha = 0.18f), Offset(30f * u, 18f * u), Size(40f * u, 22f * u), CornerRadius(10f * u))
}

fun DrawScope.offroadSlider(frac: Float, negative: Boolean) {
    val sx = size.width / 52f
    val sy = size.height / 128f
    drawRoundRect(Ox.tyre, Offset(sx, sy), Size(50f * sx, 126f * sy), CornerRadius(14f * sx))
    for (i in 0..10) {
        val y = (10f + i * 10f) * sy
        listOf(6f, 38f).forEach { x ->
            val lug = Path().apply {
                moveTo(x * sx, y)
                lineTo((x + 8f) * sx, y)
                lineTo((x + 6f) * sx, y + 4f * sy)
                lineTo(x * sx, y + 4f * sy)
                close()
            }
            drawPath(lug, Ox.lug)
        }
    }
    drawRoundRect(Ox.deep, Offset(21f * sx, 12f * sy), Size(10f * sx, 104f * sy), CornerRadius(5f * sx))
    val zeroY = (if (negative) 64f else 110f) * sy
    val y = (110f - frac.coerceIn(0f, 1f) * 92f) * sy
    drawRoundRect(Ox.orange, Offset(23f * sx, minOf(y, zeroY)), Size(6f * sx, kotlin.math.abs(zeroY - y)), CornerRadius(3f * sx))
    if (negative) drawLine(Ox.alu, Offset(8f * sx, zeroY), Offset(44f * sx, zeroY), 2f * sy)
    val hc = Offset(26f * sx, y)
    drawRoundRect(orangeKnob(hc, 19f * sx), Offset(7f * sx, y - 9f * sy), Size(38f * sx, 18f * sy), CornerRadius(7f * sy))
}

fun DrawScope.offroadWheel(angle: Float) {
    val u = size.minDimension / 124f
    val c = center
    rotate(angle, c) {
        drawCircle(Ox.tyre, 47f * u, c, style = Stroke(14f * u))
        for (k in 0 until 30) drawLine(Ox.lug, polar(c, 41f * u, k * 12f), polar(c, 53f * u, k * 12f), 3f * u)
        drawArc(Ox.orange, -98f, 16f, false, Offset(c.x - 47f * u, c.y - 47f * u), Size(94f * u, 94f * u), style = Stroke(14f * u))
        listOf(0f, 120f, 240f).forEach { a ->
            rotate(a, c) {
                drawRoundRect(aluBrush(c.y + 12f * u, c.y + 42f * u), Offset(c.x - 7f * u, c.y + 12f * u), Size(14f * u, 30f * u), CornerRadius(5f * u))
                drawRoundRect(Ox.aluEdge, Offset(c.x - 7f * u, c.y + 12f * u), Size(14f * u, 30f * u), CornerRadius(5f * u), style = Stroke(u))
            }
        }
        drawCircle(Ox.lug, 18f * u, c)
        drawCircle(aluBrush(c.y - 18f * u, c.y + 18f * u), 18f * u, c, style = Stroke(3f * u))
        for (i in 0..2) for (j in 0..2) {
            drawRoundRect(Color(0xFF3A3A3A), Offset(c.x + (-9f + i * 7f) * u, c.y + (-9f + j * 7f) * u), Size(5f * u, 5f * u), CornerRadius(u))
        }
    }
}

fun DrawScope.offroadArc(turn: Float) {
    val u = size.width / 140f
    val c = Offset(70f * u, 104f * u)
    val r = 62f * u
    val tl = Offset(c.x - r, c.y - r)
    val sz = Size(r * 2, r * 2)
    drawArc(Ox.tyre, 205f, 130f, false, tl, sz, style = Stroke(30f * u, cap = StrokeCap.Round))
    for (k in 0 until 20) {
        val a = 207f + k * 6.4f
        drawLine(Ox.lug, polar(c, 50f * u, a), polar(c, 74f * u, a + 2f), 4f * u)
    }
    val pos = 270f + turn.coerceIn(-1f, 1f) * 60f
    if (kotlin.math.abs(pos - 270f) > 0.5f) drawArc(Ox.orange.copy(alpha = 0.55f), 270f, pos - 270f, false, tl, sz, style = Stroke(10f * u))
    drawLine(Ox.alu, polar(c, 54f * u, 270f), polar(c, 70f * u, 270f), 3f * u, cap = StrokeCap.Round)
    val k = polar(c, r, pos)
    drawCircle(orangeKnob(k, 15f * u), 15f * u, k)
    drawCircle(Ox.tyre, 15f * u, k, style = Stroke(2f * u))
}

fun DrawScope.offroadPedal(gas: Boolean, pressed: Boolean) {
    val r = CornerRadius(9f * density)
    drawRoundRect(aluBrush(0f, size.height), cornerRadius = r)
    drawRoundRect(Ox.aluEdge, cornerRadius = r, style = Stroke(density))
    val step = 12f * density
    val cols = ((size.width - 10f * density) / step).toInt().coerceAtLeast(1)
    val rows = ((size.height - 10f * density) / step).toInt().coerceAtLeast(1)
    val ox = (size.width - (cols - 1) * step) / 2f
    val oy = (size.height - (rows - 1) * step) / 2f
    for (i in 0 until cols) for (j in 0 until rows) drawCircle(if (gas) Ox.orange else Ox.bolt, 2.6f * density, Offset(ox + i * step, oy + j * step))
    if (pressed) drawRoundRect(Color.Black.copy(alpha = 0.18f), cornerRadius = r)
}

fun DrawScope.offroadGearCell(measurer: TextMeasurer, label: String, selected: Boolean, first: Boolean, last: Boolean, textPx: Float) {
    val w = size.width
    val h = size.height
    val trackY = h * 0.68f
    val t = h * 0.22f
    val x0 = if (first) w / 2f else 0f
    val x1 = if (last) w / 2f else w
    drawLine(Ox.deep, Offset(x0, trackY), Offset(x1, trackY), t, cap = if (first || last) StrokeCap.Round else StrokeCap.Butt)
    oText(measurer, label, Offset(w / 2f, h * 0.26f), textPx, if (selected) Ox.orange else Ox.light)
    if (selected) {
        val kr = h * 0.22f
        val k = Offset(w / 2f, trackY)
        drawCircle(Color.Black.copy(alpha = 0.4f), kr + density, Offset(k.x + density, k.y + 2f * density))
        drawCircle(orangeKnob(k, kr), kr, k)
    }
}

fun DrawScope.offroadStepKey(plus: Boolean, enabled: Boolean) {
    val r = CornerRadius(12f * density)
    drawRoundRect(Ox.tyre, cornerRadius = r)
    val s = size.minDimension / 44f
    val c = center
    val col = if (enabled) Ox.orange else Ox.orange.copy(alpha = 0.3f)
    drawLine(col, Offset(c.x - 10f * s, c.y), Offset(c.x + 10f * s, c.y), 4f * s, cap = StrokeCap.Round)
    if (plus) drawLine(col, Offset(c.x, c.y - 10f * s), Offset(c.x, c.y + 10f * s), 4f * s, cap = StrokeCap.Round)
}

fun DrawScope.offroadGauge(measurer: TextMeasurer, value: Float, number: String) {
    val u = size.minDimension / 116f
    val c = center
    drawCircle(aluBrush(c.y - 57f * u, c.y + 57f * u), 57f * u, c)
    drawCircle(Ox.dial, 51f * u, c)
    for (k in 0 until 6) drawCircle(Color(0xFF5A5F66), 2.6f * u, polar(c, 54f * u, 15f + k * 60f))
    val v = value.coerceIn(0f, 1f)
    if (v > 0.005f) drawArc(Ox.orange, 135f, 270f * v, false, Offset(c.x - 44f * u, c.y - 44f * u), Size(88f * u, 88f * u), style = Stroke(5f * u, cap = StrokeCap.Round))
    for (k in 0..10) {
        val a = 135f + k * 27f
        drawLine(Ox.alu, polar(c, 49f * u, a), polar(c, 41f * u, a), 2f * u)
    }
    drawLine(Ox.orange, c, polar(c, 40f * u, 135f + 270f * v), 3f * u, cap = StrokeCap.Round)
    drawCircle(Ox.lug, 5f * u, c)
    oText(measurer, number, Offset(c.x, c.y + 27f * u), 15f * u, Color(0xFFF2F3F5))
}

fun DrawScope.offroadBattery(tread: Brush, measurer: TextMeasurer, level: Int, low: Boolean) {
    val u = size.width / 164f
    val h = size.height
    val col = if (low) Ox.red else Ox.orange
    offroadPlate(tread, Offset(u, u), Size(162f * u, h - 2f * u), 14f * u, bolts = false, edge = if (low) Ox.red else Ox.plateEdge, edgeWidth = if (low) 2.5f * u else u)
    drawRoundRect(Ox.tyre, Offset(10f * u, 9f * u), Size(144f * u, h - 18f * u), CornerRadius(8f * u))
    val my = h / 2f
    drawRoundRect(col, Offset(18f * u, my - 11f * u), Size(20f * u, 22f * u), CornerRadius(3f * u), style = Stroke(2f * u))
    drawLine(col, Offset(24f * u, my - 14f * u), Offset(32f * u, my - 14f * u), 2f * u)
    val lit = ceil(level.coerceIn(0, 100) / 20f).toInt()
    for (i in 0 until 5) drawRoundRect(col.copy(alpha = if (i < lit) 1f else 0.15f), Offset((46f + i * 12f) * u, my - 10f * u), Size(9f * u, 20f * u), CornerRadius(2f * u))
    val layout = measurer.measure("$level%", TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = (17f * u).toSp(), color = if (low) Ox.red else Color(0xFFF2F3F5)))
    drawText(layout, topLeft = Offset(148f * u - layout.size.width, my - layout.size.height / 2f))
}

fun DrawScope.offroadTilt(measurer: TextMeasurer, label: String, angle: Int, over: Boolean, roll: Boolean) {
    val u = size.width / 72f
    val c = Offset(36f * u, 36f * u)
    drawCircle(aluBrush(u, 71f * u), 35f * u, c)
    drawCircle(if (over) Color(0xFF2A1414) else Ox.dial, 30f * u, c)
    for (k in -4..4) {
        val long = k == 0
        listOf(180f, 0f).forEach { base ->
            val a = base + k * 15f
            drawLine(Ox.alu, polar(c, 28f * u, a), polar(c, (if (long) 21f else 24f) * u, a), 1.2f * u)
        }
    }
    val body = if (over) Ox.red else Ox.orange
    val pivot = Offset(36f * u, 38f * u)
    rotate(-angle.toFloat(), pivot) {
        if (roll) {
            val shell = Path().apply {
                moveTo(24f * u, 40f * u)
                lineTo(26f * u, 30f * u)
                quadraticBezierTo(27f * u, 27f * u, 30f * u, 27f * u)
                lineTo(42f * u, 27f * u)
                quadraticBezierTo(45f * u, 27f * u, 46f * u, 30f * u)
                lineTo(48f * u, 40f * u)
                close()
            }
            drawPath(shell, body)
            drawRoundRect(body, Offset(22f * u, 40f * u), Size(28f * u, 6f * u), CornerRadius(2f * u))
            drawRoundRect(Color.Black, Offset(22f * u, 45f * u), Size(6f * u, 5f * u), CornerRadius(1.5f * u))
            drawRoundRect(Color.Black, Offset(44f * u, 45f * u), Size(6f * u, 5f * u), CornerRadius(1.5f * u))
        } else {
            val shell = Path().apply {
                moveTo(18f * u, 40f * u)
                lineTo(22f * u, 32f * u)
                lineTo(32f * u, 31f * u)
                lineTo(38f * u, 26f * u)
                lineTo(48f * u, 26f * u)
                lineTo(52f * u, 32f * u)
                lineTo(56f * u, 34f * u)
                lineTo(56f * u, 40f * u)
                close()
            }
            drawPath(shell, body)
            listOf(25f, 48f).forEach { x ->
                drawCircle(Color.Black, 5f * u, Offset(x * u, 42f * u))
                drawCircle(body, 5f * u, Offset(x * u, 42f * u), style = Stroke(1.5f * u))
            }
        }
    }
    oText(measurer, label, Offset(c.x, 16.5f * u), 7f * u, Ox.alu, grotesk = false)
    oText(measurer, "$angle°", Offset(c.x, 56f * u), 11f * u, Color.White)
    if (over) drawCircle(Ox.red, 33f * u, c, style = Stroke(2.5f * u))
}
