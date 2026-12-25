package com.draxilmotion.liftarm.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import com.draxilmotion.liftarm.ui.theme.SpaceGrotesk
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object Cx {
    val yellow = Color(0xFFF5B800)
    val ink = Color(0xFF151515)
    val red = Color(0xFFFF453A)
    val orange = Color(0xFFFF7A00)
    val steelTop = Color(0xFF8C9196)
    val steelMid = Color(0xFF5B6066)
    val steelLow = Color(0xFF3A3E43)
    val edge = Color(0xFF202225)
    val slot = Color(0xFF0E0F10)
    val rubber = Color(0xFF1A1B1D)
    val rubberPressed = Color(0xFF2E3034)
    val black = Color(0xFF111111)
    val lcd = Color(0xFF0E1A0E)
    val lcdText = Color(0xFFB8F060)
    val lcdLow = Color(0xFFFF7A70)
    val knobTop = Color(0xFFFFD34D)
    val knobLow = Color(0xFFC98F00)
    val knobEdge = Color(0xFF7A5800)
    val green = Color(0xFF3DDC97)
}

@Composable
fun constructionMuted(): Color = if (LiftTheme.colors.isDark) Color(0xFFADA48F) else Color(0xFF6E6550)

@Composable
fun rememberHazardBrush(cellDp: Float = 10f): Brush {
    val density = LocalDensity.current
    val s = (cellDp * density.density).roundToInt().coerceAtLeast(4)
    return remember(s) {
        val bmp = android.graphics.Bitmap.createBitmap(s, s, android.graphics.Bitmap.Config.ARGB_8888)
        val y = Cx.yellow.toArgb()
        val k = Cx.ink.toArgb()
        for (px in 0 until s) for (py in 0 until s) {
            bmp.setPixel(px, py, if ((px + py) % s < s / 2) y else k)
        }
        ShaderBrush(ImageShader(bmp.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    }
}

@Composable
fun rememberCheckerBrush(cellDp: Float = 10f): Brush {
    val density = LocalDensity.current
    val s = (cellDp * density.density).roundToInt().coerceAtLeast(6)
    return remember(s) {
        val bmp = android.graphics.Bitmap.createBitmap(s, s, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        canvas.drawColor(Cx.steelMid.toArgb())
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.color = Cx.steelTop.toArgb()
        val u = s / 10f
        canvas.save()
        canvas.rotate(35f, 5f * u, 2f * u)
        canvas.drawRoundRect(2f * u, 1f * u, 8f * u, 3f * u, u, u, paint)
        canvas.restore()
        canvas.save()
        canvas.rotate(-35f, 5f * u, 7f * u)
        canvas.drawRoundRect(2f * u, 6f * u, 8f * u, 8f * u, u, u, paint)
        canvas.restore()
        ShaderBrush(ImageShader(bmp.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    }
}

fun steelBrush(top: Float, bottom: Float): Brush =
    Brush.verticalGradient(0f to Cx.steelTop, 0.5f to Cx.steelMid, 1f to Cx.steelLow, startY = top, endY = bottom)

fun yellowKnobBrush(c: Offset, r: Float): Brush =
    Brush.radialGradient(listOf(Cx.knobTop, Cx.knobLow), center = Offset(c.x - r * 0.2f, c.y - r * 0.3f), radius = r * 1.3f)

private fun DrawScope.cText(measurer: TextMeasurer, text: String, center: Offset, sizePx: Float, color: Color, mono: Boolean = false) {
    val layout = measurer.measure(text, TextStyle(fontFamily = if (mono) FontFamily.Monospace else SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = sizePx.toSp(), color = color))
    drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
}

fun DrawScope.bolt(at: Offset, scale: Float = density) {
    drawCircle(Color(0xFF2A2D31), 3.4f * scale, at)
    drawCircle(Color(0xFF9AA0A6), 2.2f * scale, at)
    drawLine(Color(0xFF2A2D31), Offset(at.x - 1.5f * scale, at.y), Offset(at.x + 1.5f * scale, at.y), 0.9f * scale)
}

fun DrawScope.steelPlate(radius: Float, topLeft: Offset = Offset.Zero, plate: Size = size, bolts: Boolean = true, border: Color = Cx.edge, borderWidth: Float = 1f) {
    drawRoundRect(steelBrush(topLeft.y, topLeft.y + plate.height), topLeft, plate, CornerRadius(radius))
    drawRoundRect(border, topLeft, plate, CornerRadius(radius), style = Stroke(borderWidth * density))
    if (bolts) {
        val i = 8.5f * density
        listOf(
            Offset(topLeft.x + i, topLeft.y + i), Offset(topLeft.x + plate.width - i, topLeft.y + i),
            Offset(topLeft.x + i, topLeft.y + plate.height - i), Offset(topLeft.x + plate.width - i, topLeft.y + plate.height - i)
        ).forEach { bolt(it) }
    }
}

fun DrawScope.constructionJoystickBase(round: Boolean) {
    if (round) {
        steelPlate(16f * density)
        val c = center
        val u = size.minDimension / 124f
        listOf(46f, 38f, 30f).forEach { r ->
            drawCircle(Color(0xFF111214), r * u, c, style = Stroke(5f * u))
            drawCircle(Color(0xFF2B2D30), (r - 2.5f) * u, c, style = Stroke(2f * u))
        }
        drawCircle(Color(0xFF0E0F10), 49f * u, c, style = Stroke(2f * u))
    } else {
        steelPlate(10f * density)
        val horizontal = size.width > size.height
        val t = 10f * density
        if (horizontal) {
            drawRoundRect(Cx.slot, Offset(14f * density, size.height / 2f - t / 2f), Size(size.width - 28f * density, t), CornerRadius(t / 2f))
            var x = 22f * density
            while (x < size.width - 18f * density) {
                drawLine(Cx.yellow, Offset(x, size.height - 12f * density), Offset(x, size.height - 7f * density), 2f * density)
                x += 12f * density
            }
        } else {
            drawRoundRect(Cx.slot, Offset(size.width / 2f - t / 2f, 14f * density), Size(t, size.height - 28f * density), CornerRadius(t / 2f))
            var y = 22f * density
            while (y < size.height - 18f * density) {
                drawLine(Cx.yellow, Offset(size.width - 12f * density, y), Offset(size.width - 7f * density, y), 2f * density)
                y += 12f * density
            }
        }
    }
}

fun DrawScope.constructionKnob() {
    val r = size.minDimension / 2f
    drawCircle(Color.Black.copy(alpha = 0.45f), r, Offset(center.x + r * 0.05f, center.y + r * 0.15f))
    drawCircle(yellowKnobBrush(center, r), r * 0.93f, center)
    drawCircle(Cx.knobEdge, r * 0.93f, center, style = Stroke(1f * density))
}

fun DrawScope.constructionMushroom(hazard: Brush, pressed: Boolean) {
    val u = size.minDimension / 96f
    val c = center
    if (pressed) drawCircle(Brush.radialGradient(0.55f to Cx.yellow.copy(alpha = 0.7f), 1f to Cx.yellow.copy(alpha = 0f), center = c, radius = 47f * u), 47f * u, c)
    drawCircle(hazard, 40f * u, c)
    drawCircle(Cx.black, 40f * u, c, style = Stroke(1f * u))
    drawCircle(Cx.black, 30f * u, c)
    val capC = Offset(c.x, c.y + (if (pressed) 1f else -1f) * u)
    val capR = (if (pressed) 23f else 25f) * u
    val capBrush = Brush.radialGradient(
        listOf(if (pressed) Color(0xFFFFE07A) else Color(0xFF3A3A3A), if (pressed) Color(0xFFE0A000) else Cx.ink),
        center = Offset(capC.x - capR * 0.16f, capC.y - capR * 0.24f), radius = capR * 1.3f
    )
    drawCircle(capBrush, capR, capC)
    drawCircle(if (pressed) Cx.knobEdge else Cx.yellow, capR, capC, style = Stroke(2f * u))
    drawCircle((if (pressed) Cx.knobEdge else Cx.yellow).copy(alpha = 0.6f), 9f * u, capC, style = Stroke(2f * u))
}

fun DrawScope.constructionJogKey(left: Boolean, pressed: Boolean) {
    val r = CornerRadius(8f * density)
    drawRoundRect(if (pressed) Cx.rubberPressed else Cx.rubber, cornerRadius = r)
    drawRoundRect(Color.Black, cornerRadius = r, style = Stroke(1f * density))
    val cx = size.width / 2f
    val cy = size.height / 2f
    val s = 10f * density
    val tri = Path().apply {
        if (left) { moveTo(cx + s * 0.7f, cy - s); lineTo(cx - s * 0.7f, cy); lineTo(cx + s * 0.7f, cy + s) }
        else { moveTo(cx - s * 0.7f, cy - s); lineTo(cx + s * 0.7f, cy); lineTo(cx - s * 0.7f, cy + s) }
        close()
    }
    drawPath(tri, if (pressed) Cx.knobTop else Cx.yellow)
}

fun DrawScope.constructionRotary(measurer: TextMeasurer, muted: Color, angle: Float, on: Boolean) {
    val u = size.minDimension / 96f
    val tl = Offset((size.width - 92f * u) / 2f, (size.height - 92f * u) / 2f)
    steelPlate(14f * u, tl, Size(92f * u, 92f * u))
    val c = Offset(tl.x + 46f * u, tl.y + 50f * u)
    cText(measurer, "I", Offset(c.x, tl.y + 16f * u), 11f * u, if (on) Cx.yellow else muted)
    cText(measurer, "0", Offset(tl.x + 23f * u, c.y), 11f * u, if (on) muted else Cx.yellow)
    drawCircle(Brush.radialGradient(listOf(Color(0xFF3A3A3A), Color(0xFF0E0E0E)), center = Offset(c.x - 5f * u, c.y - 7f * u), radius = 30f * u), 24f * u, c)
    drawCircle(Color.Black, 24f * u, c, style = Stroke(1f * u))
    rotate(angle, c) {
        drawRoundRect(Cx.yellow, Offset(c.x - 6f * u, c.y - 24f * u), Size(12f * u, 48f * u), CornerRadius(6f * u))
        drawLine(Cx.ink, Offset(c.x, c.y - 20f * u), Offset(c.x, c.y - 12f * u), 3f * u, cap = StrokeCap.Round)
    }
    drawCircle(if (on) Cx.green else Color(0xFF2A2D31), 5f * u, Offset(tl.x + 76f * u, tl.y + 76f * u))
}

fun DrawScope.constructionLever(hazard: Brush, frac: Float, negative: Boolean) {
    val w = size.width
    val h = size.height
    steelPlate(10f * density, bolts = false)
    val pad = 14f * density
    val t = 8f * density
    drawRoundRect(Cx.slot, Offset(w / 2f - t / 2f, 12f * density), Size(t, h - 24f * density), CornerRadius(t / 2f))
    val y = h - pad - (h - pad * 2) * frac
    val y0 = if (negative) h / 2f else h - pad
    val top = minOf(y0, y)
    val len = kotlin.math.abs(y - y0)
    if (len > 0.5f) drawRoundRect(hazard, Offset(w / 2f - t / 2f, top), Size(t, len), CornerRadius(t / 2f))
    if (negative) drawLine(Color.White, Offset(6f * density, h / 2f), Offset(w - 6f * density, h / 2f), 2f * density)
    drawRoundRect(Cx.black, Offset(5f * density, y - 8f * density), Size(w - 10f * density, 16f * density), CornerRadius(4f * density))
    drawRoundRect(Cx.yellow, Offset(5f * density, y - 8f * density), Size(w - 10f * density, 16f * density), CornerRadius(4f * density), style = Stroke(2f * density))
}

fun DrawScope.constructionWheel(angle: Float) {
    val u = size.minDimension / 124f
    val c = center
    rotate(angle, c) {
        drawCircle(Cx.black, 45f * u, c, style = Stroke(10f * u))
        drawCircle(Color(0xFF2A2A2A), 45f * u, c, style = Stroke(10f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f * u, 3f * u))))
        listOf(0f, 120f, 240f).forEach { a ->
            rotate(a, c) {
                drawRoundRect(steelBrush(c.y + 12f * u, c.y + 42f * u), Offset(c.x - 4f * u, c.y + 12f * u), Size(8f * u, 30f * u), CornerRadius(3f * u))
                drawRoundRect(Cx.edge, Offset(c.x - 4f * u, c.y + 12f * u), Size(8f * u, 30f * u), CornerRadius(3f * u), style = Stroke(1f * u))
            }
        }
        drawCircle(steelBrush(c.y - 16f * u, c.y + 16f * u), 16f * u, c)
        drawCircle(Cx.edge, 16f * u, c, style = Stroke(1f * u))
        drawCircle(Cx.black, 9f * u, c)
        drawLine(Cx.yellow, Offset(c.x - 5f * u, c.y), Offset(c.x + 5f * u, c.y), 2f * u)
        drawLine(Cx.yellow, Offset(c.x, c.y - 5f * u), Offset(c.x, c.y + 5f * u), 2f * u)
        val rad = Math.toRadians(-50.0 - 90.0)
        val k = Offset(c.x + 45f * u * cos(rad).toFloat(), c.y + 45f * u * sin(rad).toFloat())
        drawCircle(Color.Black.copy(alpha = 0.4f), 10f * u, Offset(k.x, k.y + 1f * u))
        drawCircle(yellowKnobBrush(k, 9f * u), 9f * u, k)
        drawCircle(Cx.knobEdge, 9f * u, k, style = Stroke(1f * u))
    }
}

fun DrawScope.constructionArc(hazard: Brush, turn: Float) {
    val u = size.width / 140f
    val pivot = Offset(70f * u, 104f * u)
    val r = 60f * u
    val tl = Offset(pivot.x - r, pivot.y - r)
    val sz = Size(r * 2, r * 2)
    drawArc(Color(0xFF2A2D31), 210f, 120f, false, tl, sz, style = Stroke(28f * u, cap = StrokeCap.Round))
    drawArc(hazard, 213f, 114f, false, tl, sz, style = Stroke(22f * u))
    drawArc(Cx.black, 266f, 8f, false, tl, sz, style = Stroke(24f * u))
    val pos = 270f + turn.coerceIn(-1f, 1f) * 60f
    val kr = Math.toRadians(pos.toDouble())
    val k = Offset(pivot.x + r * cos(kr).toFloat(), pivot.y + r * sin(kr).toFloat())
    drawCircle(Cx.black, 15f * u, k)
    drawCircle(Cx.yellow, 15f * u, k, style = Stroke(3f * u))
    rotate(pos + 90f, k) {
        drawLine(Cx.yellow, Offset(k.x, k.y - 4f * u), Offset(k.x, k.y + 4f * u), 3f * u, cap = StrokeCap.Round)
    }
}

fun DrawScope.constructionPedal(checker: Brush, hazard: Brush, gas: Boolean, pressed: Boolean) {
    val r = CornerRadius(6f * density)
    drawRoundRect(checker, cornerRadius = r)
    if (pressed) drawRoundRect(Color.Black.copy(alpha = 0.2f), cornerRadius = r)
    drawRoundRect(Cx.edge, cornerRadius = r, style = Stroke(1.5f * density))
    if (gas) drawRect(hazard, Offset(3f * density, size.height - 10f * density), Size(size.width - 6f * density, 6f * density))
}

fun DrawScope.constructionShuttleCell(measurer: TextMeasurer, muted: Color, label: String, selected: Boolean, first: Boolean, last: Boolean) {
    val u = density
    val slotY = size.height * 0.72f
    val left = if (first) size.width / 2f else 0f
    val right = if (last) size.width / 2f else size.width
    drawLine(Cx.slot, Offset(left, slotY), Offset(right, slotY), 10f * u, cap = if (first || last) StrokeCap.Round else StrokeCap.Butt)
    cText(measurer, label, Offset(size.width / 2f, size.height * 0.28f), 15f * u, if (selected) Cx.yellow else muted)
    if (selected) {
        val k = Offset(size.width / 2f, slotY)
        drawCircle(Color.Black.copy(alpha = 0.4f), 13f * u, Offset(k.x + u, k.y + 2f * u))
        drawCircle(yellowKnobBrush(k, 12f * u), 12f * u, k)
        drawCircle(Cx.knobEdge, 12f * u, k, style = Stroke(1f * u))
    }
}

fun DrawScope.constructionRubberKey(plus: Boolean, enabled: Boolean) {
    val r = CornerRadius(8f * density)
    drawRoundRect(Cx.rubber, cornerRadius = r)
    drawRoundRect(Color.Black, cornerRadius = r, style = Stroke(1f * density))
    val col = if (enabled) Cx.yellow else Cx.yellow.copy(alpha = 0.35f)
    val s = size.minDimension * 0.22f
    drawLine(col, Offset(center.x - s, center.y), Offset(center.x + s, center.y), 4f * density, cap = StrokeCap.Round)
    if (plus) drawLine(col, Offset(center.x, center.y - s), Offset(center.x, center.y + s), 4f * density, cap = StrokeCap.Round)
}

fun DrawScope.constructionGauge(measurer: TextMeasurer, value: Float, number: String, unit: String, scale: Int) {
    val u = size.minDimension / 116f
    val c = center
    drawCircle(steelBrush(c.y - 57f * u, c.y + 57f * u), 57f * u, c)
    drawCircle(Color(0xFF141414), 50f * u, c)
    val r = 44f * u
    drawArc(Cx.red, 351f, 54f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(5f * u))
    for (i in 0..10) {
        val a = Math.toRadians(135.0 + i * 27.0)
        drawLine(Cx.yellow, Offset(c.x + 46f * u * cos(a).toFloat(), c.y + 46f * u * sin(a).toFloat()), Offset(c.x + 38f * u * cos(a).toFloat(), c.y + 38f * u * sin(a).toFloat()), 2.5f * u)
        if (i % 2 == 0) cText(measurer, (i * scale / 10).toString(), Offset(c.x + 30f * u * cos(a).toFloat(), c.y + 30f * u * sin(a).toFloat()), 7f * u, Color.White)
    }
    val na = Math.toRadians(135.0 + value.coerceIn(0f, 1f) * 270.0)
    drawLine(Cx.orange, c, Offset(c.x + 42f * u * cos(na).toFloat(), c.y + 42f * u * sin(na).toFloat()), 3.5f * u, cap = StrokeCap.Round)
    drawCircle(Color(0xFF2A2D31), 6f * u, c)
    drawCircle(Cx.orange, 6f * u, c, style = Stroke(2f * u))
    cText(measurer, "$number $unit", Offset(c.x, c.y + 32f * u), 11f * u, Cx.yellow)
}

fun DrawScope.constructionVolt(measurer: TextMeasurer, level: Int, low: Boolean) {
    val u = size.width / 164f
    steelPlate(10f * u, border = if (low) Cx.red else Cx.edge, borderWidth = if (low) 2f else 1f)
    drawRoundRect(Cx.lcd, Offset(18f * u, 9f * u), Size(128f * u, size.height - 18f * u), CornerRadius(4f * u))
    drawRoundRect(Color.Black, Offset(18f * u, 9f * u), Size(128f * u, size.height - 18f * u), CornerRadius(4f * u), style = Stroke(1f * u))
    val col = if (low) Cx.red else Cx.yellow
    val n = maxOf(1, (level / 100f * 5).roundToInt())
    for (i in 0 until 5) drawRect(col.copy(alpha = if (i < n) 1f else 0.12f), Offset((24f + i * 12f) * u, 15f * u), Size(9f * u, size.height - 30f * u))
    val layout = measurer.measure("$level%", TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = (17f * u).toSp(), color = if (low) Cx.lcdLow else Cx.lcdText))
    drawText(layout, topLeft = Offset(140f * u - layout.size.width, size.height / 2f - layout.size.height / 2f))
}

fun DrawScope.constructionBubble(measurer: TextMeasurer, label: String, angle: Int, over: Boolean) {
    val u = size.width / 72f
    val c = Offset(36f * u, 36f * u)
    drawCircle(steelBrush(0f, size.height), 35f * u, c)
    drawCircle(if (over) Color(0xFF3A1010) else Color(0xFF1A2410), 29f * u, c)
    drawCircle(Color.White.copy(alpha = 0.5f), 10f * u, c, style = Stroke(1f * u))
    drawLine(Color.White.copy(alpha = 0.25f), Offset(10f * u, c.y), Offset(62f * u, c.y), 1f * u)
    listOf(-20f, -14f, 14f, 20f).forEach { k -> drawLine(Color.White.copy(alpha = 0.45f), Offset(c.x + k * u, c.y - 3f * u), Offset(c.x + k * u, c.y + 3f * u), 1f * u) }
    val bx = (angle.coerceIn(-45, 45) / 45f) * 20f * u
    clipPath(Path().apply { addOval(Rect(c, 29f * u)) }) {
        drawOval(if (over) Color(0xFFFF7A70).copy(alpha = 0.85f) else Color(0xFFC8F060).copy(alpha = 0.85f), Offset(c.x + bx - 8f * u, c.y - 7f * u), Size(16f * u, 14f * u))
        drawOval(Color.White.copy(alpha = 0.7f), Offset(c.x + bx - 5f * u, c.y - 5f * u), Size(6f * u, 4f * u))
    }
    cText(measurer, label, Offset(c.x, 20f * u), 7f * u, if (over) Cx.red else Cx.yellow)
    cText(measurer, "$angle°", Offset(c.x, 59f * u), 12f * u, Color.White)
}
