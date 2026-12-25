package com.draxilmotion.liftarm.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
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

object RcThemeIds {
    const val STANDARD = "standard"
    const val SPORT = "sport"
    const val CAR = "car"
    const val CONSTRUCTION = "construction"
    const val TECHNIC = "technic"
    const val COCKPIT = "cockpit"
    const val TRAIN = "train"
    const val OFFROAD = "offroad"
}

val LocalRcTheme = staticCompositionLocalOf { RcThemeIds.STANDARD }

data class SportPalette(
    val carbonA: Color,
    val carbonB: Color,
    val metalTop: Color,
    val metalMid: Color,
    val metalLow: Color,
    val well: Color,
    val face: Color,
    val text: Color,
    val muted: Color,
    val line: Color,
    val off: Color,
    val red: Color = Color(0xFFE10600),
    val red2: Color = Color(0xFFFF3B30),
    val orange: Color = Color(0xFFFF6A3D)
)

private val SportDark = SportPalette(
    carbonA = Color(0xFF1A1A1C),
    carbonB = Color(0xFF26262A),
    metalTop = Color(0xFFE4E7EB),
    metalMid = Color(0xFF9AA0A8),
    metalLow = Color(0xFF5E636B),
    well = Color(0xFF0B0B0C),
    face = Color(0xFF1C1C1F),
    text = Color(0xFFF2F3F5),
    muted = Color(0xFFA99E9E),
    line = Color.White.copy(alpha = 0.25f),
    off = Color.White.copy(alpha = 0.10f)
)

private val SportLight = SportPalette(
    carbonA = Color(0xFFCDD0D5),
    carbonB = Color(0xFFDEE1E5),
    metalTop = Color(0xFFE4E7EB),
    metalMid = Color(0xFF9AA0A8),
    metalLow = Color(0xFF5E636B),
    well = Color(0xFFF4F5F7),
    face = Color(0xFFE4E6E9),
    text = Color(0xFF17191C),
    muted = Color(0xFF6E6262),
    line = Color.Black.copy(alpha = 0.25f),
    off = Color.Black.copy(alpha = 0.10f)
)

@Composable
fun sportPalette(): SportPalette = if (LiftTheme.colors.isDark) SportDark else SportLight

@Composable
fun rememberCarbonBrush(p: SportPalette, cellDp: Float = 6f): Brush {
    val density = LocalDensity.current
    val cell = (cellDp * density.density).roundToInt().coerceAtLeast(2)
    return remember(p.carbonA, p.carbonB, cell) {
        val bmp = android.graphics.Bitmap.createBitmap(cell, cell, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val paint = android.graphics.Paint()
        paint.color = p.carbonA.toArgb()
        canvas.drawRect(0f, 0f, cell.toFloat(), cell.toFloat(), paint)
        paint.color = p.carbonB.toArgb()
        val h = cell / 2f
        canvas.drawRect(0f, 0f, h, h, paint)
        canvas.drawRect(h, h, cell.toFloat(), cell.toFloat(), paint)
        ShaderBrush(ImageShader(bmp.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    }
}

fun SportPalette.metal(top: Float, bottom: Float): Brush =
    Brush.verticalGradient(0f to metalTop, 0.5f to metalMid, 1f to metalLow, startY = top, endY = bottom)

fun SportPalette.knobBrush(center: Offset, radius: Float): Brush =
    Brush.radialGradient(listOf(Color(0xFFFF5A4F), Color(0xFF9E0400)), center = Offset(center.x - radius * 0.2f, center.y - radius * 0.3f), radius = radius * 1.3f)

fun DrawScope.sportText(measurer: TextMeasurer, text: String, center: Offset, sizePx: Float, color: Color, inter: Boolean = false, weight: FontWeight = FontWeight.Bold) {
    val layout = measurer.measure(text, TextStyle(fontFamily = if (inter) Inter else SpaceGrotesk, fontWeight = weight, fontSize = sizePx.toSp(), color = color))
    drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
}

fun DrawScope.sportJoystickBase(p: SportPalette, carbon: Brush, round: Boolean) {
    val u = size.minDimension
    if (round) {
        val r = size.minDimension / 2f
        drawCircle(p.metal(0f, size.height), r, center)
        drawCircle(carbon, r * 52f / 59f, center)
        for (i in 0 until 48) {
            val a = i * Math.PI / 24
            val o = Offset(center.x + r * 0.95f * cos(a).toFloat(), center.y + r * 0.95f * sin(a).toFloat())
            val n = Offset(center.x + r * 0.865f * cos(a).toFloat(), center.y + r * 0.865f * sin(a).toFloat())
            drawLine(p.line, o, n, u * 0.01f)
        }
        val inner = r * 52f / 59f
        drawLine(p.red.copy(alpha = 0.35f), Offset(center.x, center.y - inner * 0.85f), Offset(center.x, center.y + inner * 0.85f), u * 0.008f)
        drawLine(p.red.copy(alpha = 0.35f), Offset(center.x - inner * 0.85f, center.y), Offset(center.x + inner * 0.85f, center.y), u * 0.008f)
        drawCircle(Color.Black.copy(alpha = 0.5f), inner, center, style = Stroke(u * 0.016f))
    } else {
        val rad = CornerRadius(size.minDimension / 2f)
        drawRoundRect(p.metal(0f, size.height), cornerRadius = rad)
        val inset = size.minDimension * 0.11f
        drawRoundRect(carbon, Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2), CornerRadius(rad.x - inset))
        val horizontal = size.width > size.height
        if (horizontal) {
            drawRoundRect(Color.Black.copy(alpha = 0.6f), Offset(size.width * 0.12f, size.height / 2f - 2f), Size(size.width * 0.76f, 4f), CornerRadius(2f))
        } else {
            drawRoundRect(Color.Black.copy(alpha = 0.6f), Offset(size.width / 2f - 2f, size.height * 0.12f), Size(4f, size.height * 0.76f), CornerRadius(2f))
        }
    }
}

fun DrawScope.sportJoystickKnob(p: SportPalette) {
    val r = size.minDimension / 2f
    drawCircle(Color.Black.copy(alpha = 0.4f), r, Offset(center.x + r * 0.05f, center.y + r * 0.1f))
    drawCircle(p.knobBrush(center, r), r * 0.95f, center)
    val step = r * 0.29f
    for (dx in -1..1) for (dy in -1..1) drawCircle(Color.Black.copy(alpha = 0.35f), r * 0.075f, Offset(center.x + dx * step, center.y + dy * step))
    drawCircle(Color.White.copy(alpha = 0.35f), r * 0.95f, center, style = Stroke(r * 0.05f))
}

fun DrawScope.sportStartButton(p: SportPalette, measurer: TextMeasurer, pressed: Boolean) {
    val u = size.minDimension / 96f
    if (pressed) {
        drawCircle(Brush.radialGradient(0.55f to p.red.copy(alpha = 0.65f), 1f to Color.Transparent, center = center, radius = 46f * u), 46f * u, center)
    }
    drawCircle(p.metal(center.y - 40f * u, center.y + 40f * u), 40f * u, center)
    drawCircle(Color(0xFF0E0E10), 33f * u, center)
    if (pressed) {
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFF4A3F), Color(0xFFA30400)), center = Offset(center.x - 3f * u, center.y - 6f * u), radius = 36f * u), 29f * u, center)
        drawCircle(Color.White.copy(alpha = 0.5f), 30f * u, center, style = Stroke(2f * u))
    } else {
        drawCircle(p.face, 30f * u, center)
        drawCircle(p.red2, 30f * u, center, style = Stroke(2f * u))
    }
    val t = if (pressed) Color.White else p.red2
    sportText(measurer, "ENGINE", Offset(center.x, center.y - 7f * u), 7f * u, t, inter = true, weight = FontWeight.SemiBold)
    sportText(measurer, "START", Offset(center.x, center.y + 4f * u), 12f * u, t)
    sportText(measurer, "STOP", Offset(center.x, center.y + 15f * u), 7f * u, t, inter = true, weight = FontWeight.SemiBold)
}

fun DrawScope.sportPaddle(p: SportPalette, carbon: Brush, left: Boolean, pressed: Boolean) {
    val w = size.width
    val h = size.height
    val r = h * 0.18f
    val path = Path().apply {
        if (left) {
            moveTo(r, 0f); lineTo(w - r * 0.6f, 0f)
            quadraticBezierTo(w, 0f, w, r * 0.6f); lineTo(w, h - r * 0.6f)
            quadraticBezierTo(w, h, w - r * 0.6f, h); lineTo(r * 1.6f, h)
            quadraticBezierTo(0f, h, 0f, h - r * 1.6f); lineTo(0f, r)
            quadraticBezierTo(0f, 0f, r, 0f)
        } else {
            moveTo(w - r, 0f); lineTo(r * 0.6f, 0f)
            quadraticBezierTo(0f, 0f, 0f, r * 0.6f); lineTo(0f, h - r * 0.6f)
            quadraticBezierTo(0f, h, r * 0.6f, h); lineTo(w - r * 1.6f, h)
            quadraticBezierTo(w, h, w, h - r * 1.6f); lineTo(w, r)
            quadraticBezierTo(w, 0f, w - r, 0f)
        }
        close()
    }
    drawPath(path, carbon)
    if (pressed) drawPath(path, p.red.copy(alpha = 0.55f))
    drawPath(path, p.line.copy(alpha = 0.3f), style = Stroke(1.2f))
    val cx = w / 2f
    val cy = h / 2f
    val s = h * 0.22f
    val chevron = Path().apply {
        if (left) {
            moveTo(cx + s * 0.5f, cy - s); lineTo(cx - s * 0.5f, cy); lineTo(cx + s * 0.5f, cy + s)
        } else {
            moveTo(cx - s * 0.5f, cy - s); lineTo(cx + s * 0.5f, cy); lineTo(cx - s * 0.5f, cy + s)
        }
    }
    drawPath(chevron, if (pressed) Color.White else p.text, style = Stroke(h * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

fun DrawScope.sportFlipSwitch(p: SportPalette, carbon: Brush, measurer: TextMeasurer, on: Boolean) {
    val u = size.width / 100f
    val top = (size.height - 56f * u) / 2f
    drawRoundRect(carbon, Offset(10f * u, top), Size(80f * u, 56f * u), CornerRadius(14f * u))
    drawRoundRect(p.line, Offset(10f * u, top), Size(80f * u, 56f * u), CornerRadius(14f * u), style = Stroke(1f * u))
    val pivot = Offset(50f * u, top + 28f * u)
    drawCircle(Color(0xFF0E0E10), 12f * u, pivot)
    drawCircle(p.line, 12f * u, pivot, style = Stroke(1f * u))
    val leverTop = if (on) pivot.y - 34f * u else pivot.y - 6f * u
    drawRoundRect(p.metal(leverTop, leverTop + 40f * u), Offset(pivot.x - 6f * u, leverTop), Size(12f * u, 40f * u), CornerRadius(6f * u))
    val lamp = Offset(78f * u, top + 10f * u)
    if (on) drawCircle(p.red.copy(alpha = 0.35f), 8f * u, lamp)
    drawCircle(if (on) p.red2 else Color(0xFF3A2A2A), 4f * u, lamp)
    sportText(measurer, "ON", Offset(24f * u, top + 14f * u), 8f * u, if (on) p.text else p.muted, inter = true)
    sportText(measurer, "OFF", Offset(25f * u, top + 44f * u), 8f * u, if (on) p.muted else p.text, inter = true)
}

fun DrawScope.sportSlider(p: SportPalette, carbon: Brush, frac: Float, negative: Boolean) {
    val w = size.width
    val h = size.height
    val rad = CornerRadius(w * 0.26f)
    drawRoundRect(carbon, cornerRadius = rad)
    drawRoundRect(p.line.copy(alpha = 0.22f), cornerRadius = rad, style = Stroke(1.2f))
    val top = h * 0.065f
    val bottom = h * 0.935f
    val thumbY = bottom - (bottom - top) * frac
    val mid = h / 2f
    val count = 14
    val step = (bottom - top - 8f) / count
    for (i in 0 until count) {
        val sy = bottom - 4f - i * step - step / 2f
        val lit = if (negative) (sy >= minOf(thumbY, mid) && sy <= maxOf(thumbY, mid)) else sy >= thumbY
        val color = when {
            !lit -> p.off
            negative -> p.red
            i >= 11 -> p.red
            else -> p.orange
        }
        drawRoundRect(color, Offset(w * 0.25f, sy - step * 0.33f), Size(w * 0.5f, step * 0.66f), CornerRadius(1.5f))
    }
    if (negative) drawLine(p.text.copy(alpha = 0.6f), Offset(w * 0.12f, mid), Offset(w * 0.88f, mid), 1.5f)
    drawRoundRect(p.metalTop, Offset(w * 0.08f, thumbY - h * 0.04f), Size(w * 0.84f, h * 0.08f), CornerRadius(3f))
    drawLine(p.red, Offset(w * 0.2f, thumbY), Offset(w * 0.8f, thumbY), 2f)
}

fun DrawScope.sportWheel(p: SportPalette, carbon: Brush, measurer: TextMeasurer, angle: Float) {
    val u = size.minDimension / 120f
    val c = center
    rotate(angle, c) {
        val rim = Path().apply {
            val r = 46f * u
            val sx = c.x - 44f * u
            val sy = c.y + 18f * u
            moveTo(sx, sy)
            arcTo(androidx.compose.ui.geometry.Rect(c, r), 157f, 226f, false)
            lineTo(c.x + 36f * u, c.y + 34f * u)
            quadraticBezierTo(c.x + 30f * u, c.y + 40f * u, c.x + 22f * u, c.y + 40f * u)
            lineTo(c.x - 22f * u, c.y + 40f * u)
            quadraticBezierTo(c.x - 30f * u, c.y + 40f * u, c.x - 36f * u, c.y + 34f * u)
            close()
        }
        drawPath(rim, Color(0xFF1E1E21), style = Stroke(12f * u, join = StrokeJoin.Round))
        drawPath(rim, Color.White.copy(alpha = 0.10f), style = Stroke(12f * u, join = StrokeJoin.Round, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(1f * u, 3f * u))))
        drawLine(p.red, Offset(c.x - 4f * u, c.y - 46f * u), Offset(c.x + 4f * u, c.y - 46f * u), 13f * u)
        listOf(
            Offset(-38f, 6f) to Offset(-30f, 2f), Offset(38f, 6f) to Offset(30f, 2f),
            Offset(-8f, 22f) to Offset(-12f, 36f), Offset(8f, 22f) to Offset(12f, 36f)
        ).forEach { (a, b) -> drawLine(Color(0xFF1E1E21), Offset(c.x + a.x * u, c.y + a.y * u), Offset(c.x + b.x * u, c.y + b.y * u), 6f * u, cap = StrokeCap.Round) }
        val hub = Path().apply {
            moveTo(c.x - 30f * u, c.y - 4f * u)
            quadraticBezierTo(c.x - 14f * u, c.y - 18f * u, c.x, c.y - 18f * u)
            quadraticBezierTo(c.x + 14f * u, c.y - 18f * u, c.x + 30f * u, c.y - 4f * u)
            lineTo(c.x + 30f * u, c.y + 14f * u)
            quadraticBezierTo(c.x + 14f * u, c.y + 22f * u, c.x, c.y + 22f * u)
            quadraticBezierTo(c.x - 14f * u, c.y + 22f * u, c.x - 30f * u, c.y + 14f * u)
            close()
        }
        drawPath(hub, carbon)
        drawPath(hub, Color.White.copy(alpha = 0.25f), style = Stroke(1f * u))
        drawCircle(p.red, 4.5f * u, Offset(c.x - 18f * u, c.y))
        drawCircle(p.metalTop, 4.5f * u, Offset(c.x + 18f * u, c.y))
        drawCircle(Color(0xFF3A3A40), 3.5f * u, Offset(c.x - 18f * u, c.y + 11f * u))
        drawCircle(Color(0xFF3A3A40), 3.5f * u, Offset(c.x + 18f * u, c.y + 11f * u))
        drawRoundRect(Color(0xFF0B0B0C), Offset(c.x - 9f * u, c.y - 12f * u), Size(18f * u, 10f * u), CornerRadius(2f * u))
        sportText(measurer, "3", Offset(c.x, c.y - 7f * u), 8f * u, p.red2)
        listOf(-26f to Color(0xFF3DDC97), -21f to Color(0xFF3DDC97), 21f to p.red2, 26f to p.red2).forEach { (x, col) ->
            drawCircle(col, 1.6f * u, Offset(c.x + x * u, c.y - 7f * u))
        }
    }
}

fun DrawScope.sportArc(p: SportPalette, carbon: Brush, turn: Float) {
    val u = size.width / 140f
    val pivot = Offset(70f * u, 104f * u)
    val r = 62f * u
    val tl = Offset(pivot.x - r, pivot.y - r)
    val sz = Size(r * 2, r * 2)
    drawArc(p.metal(pivot.y - r - 16f * u, pivot.y - r + 16f * u), 205f, 130f, false, tl, sz, style = Stroke(32f * u, cap = StrokeCap.Round))
    drawArc(carbon, 205f, 130f, false, tl, sz, style = Stroke(26f * u, cap = StrokeCap.Round))
    val pos = 270f + turn.coerceIn(-1f, 1f) * 60f
    for (i in 0 until 14) {
        val ang = 207f + i * 9.5f
        val lit = if (pos >= 270f) ang in 270f..pos else ang in pos..270f
        val rad = Math.toRadians(ang.toDouble())
        drawCircle(if (lit) p.red2 else p.off.copy(alpha = 0.14f), 3.2f * u, Offset(pivot.x + r * cos(rad).toFloat(), pivot.y + r * sin(rad).toFloat()))
    }
    drawArc(p.red.copy(alpha = 0.35f), 270f, pos - 270f, false, tl, sz, style = Stroke(10f * u, cap = StrokeCap.Round))
    drawLine(p.text, Offset(70f * u, 36f * u), Offset(70f * u, 52f * u), 3f * u, cap = StrokeCap.Round)
    val kr = Math.toRadians(pos.toDouble())
    val k = Offset(pivot.x + r * cos(kr).toFloat(), pivot.y + r * sin(kr).toFloat())
    drawCircle(p.metal(k.y - 15f * u, k.y + 15f * u), 15f * u, k)
    drawCircle(p.red, 10f * u, k)
}

fun DrawScope.sportPedal(p: SportPalette, gas: Boolean, pressed: Boolean) {
    val w = size.width
    val h = size.height
    drawRoundRect(p.metal(0f, h), cornerRadius = CornerRadius(9f * w / 50f))
    if (pressed) drawRoundRect(Color.Black.copy(alpha = 0.18f), cornerRadius = CornerRadius(9f * w / 50f))
    val holeR = w * 0.06f
    val cols = if (w > 44f * density) listOf(-0.16f, 0f, 0.16f) else listOf(-0.15f, 0.15f)
    var y = h * 0.14f
    val stepY = holeR * 3.6f
    while (y < h - (if (gas) h * 0.2f else h * 0.1f)) {
        cols.forEach { dx -> drawCircle(Color(0xFF121213), holeR, Offset(w / 2f + dx * w, y)) }
        y += stepY
    }
    if (gas) drawRoundRect(p.red, Offset(w * 0.1f, h - h * 0.1f), Size(w * 0.8f, h * 0.045f), CornerRadius(2f))
}

fun DrawScope.sportGearCell(p: SportPalette, measurer: TextMeasurer, label: String, selected: Boolean, textSp: Float) {
    val rad = CornerRadius(size.minDimension * 0.22f)
    drawRoundRect(if (selected) p.red else p.well, cornerRadius = rad)
    if (!selected) drawRoundRect(p.line.copy(alpha = 0.2f), cornerRadius = rad, style = Stroke(1f))
    sportText(measurer, label, center, textSp, if (selected) Color.White else p.muted)
}

fun DrawScope.sportCarbonPlate(p: SportPalette, carbon: Brush, radius: Float) {
    drawRoundRect(carbon, cornerRadius = CornerRadius(radius))
    drawRoundRect(p.line.copy(alpha = 0.22f), cornerRadius = CornerRadius(radius), style = Stroke(1.2f))
}

fun DrawScope.sportStepKey(p: SportPalette, carbon: Brush, measurer: TextMeasurer, plus: Boolean, enabled: Boolean) {
    val w = size.width
    val h = size.height
    val rad = CornerRadius(h * 0.14f)
    drawRoundRect(carbon, cornerRadius = rad)
    drawRoundRect(p.line.copy(alpha = 0.3f), cornerRadius = rad, style = Stroke(1.2f))
    val edgeX = if (plus) w - 2f else 2f
    drawLine(p.red, Offset(edgeX, h * 0.06f), Offset(edgeX, h * 0.94f), 3f)
    sportText(measurer, if (plus) "+" else "−", center, 22f * h / 52f, if (enabled) p.text else p.muted)
}

fun DrawScope.sportTacho(p: SportPalette, carbon: Brush, measurer: TextMeasurer, value: Float, number: String) {
    val u = size.minDimension / 116f
    val c = center
    drawCircle(p.metal(c.y - 57f * u, c.y + 57f * u), 57f * u, c)
    drawCircle(carbon, 53f * u, c)
    val r = 50f * u
    drawArc(p.red.copy(alpha = 0.5f), 351f, 54f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(6f * u))
    for (i in 0..10) {
        val a = Math.toRadians(135.0 + i * 27.0)
        val col = if (i >= 8) p.red2 else p.text
        drawLine(col, Offset(c.x + 50f * u * cos(a).toFloat(), c.y + 50f * u * sin(a).toFloat()), Offset(c.x + 42f * u * cos(a).toFloat(), c.y + 42f * u * sin(a).toFloat()), 2.4f * u)
        sportText(measurer, i.toString(), Offset(c.x + 34f * u * cos(a).toFloat(), c.y + 34f * u * sin(a).toFloat()), 8f * u, col, inter = true, weight = FontWeight.SemiBold)
    }
    for (i in 0 until 50) {
        val a = Math.toRadians(135.0 + i * 5.4 + 2.7)
        drawLine(if (i < 40) p.text.copy(alpha = 0.45f) else p.red2, Offset(c.x + 50f * u * cos(a).toFloat(), c.y + 50f * u * sin(a).toFloat()), Offset(c.x + 46f * u * cos(a).toFloat(), c.y + 46f * u * sin(a).toFloat()), 1f * u)
    }
    val na = Math.toRadians(135.0 + value.coerceIn(0f, 1f) * 270.0)
    drawLine(p.red2, c, Offset(c.x + 44f * u * cos(na).toFloat(), c.y + 44f * u * sin(na).toFloat()), 3f * u, cap = StrokeCap.Round)
    drawCircle(p.face, 6f * u, c)
    drawCircle(p.red2, 6f * u, c, style = Stroke(2f * u))
    drawRoundRect(p.well, Offset(c.x - 18f * u, c.y + 18f * u), Size(36f * u, 18f * u), CornerRadius(4f * u))
    sportText(measurer, number, Offset(c.x, c.y + 27f * u), 14f * u, p.text)
}

fun DrawScope.sportFuel(p: SportPalette, carbon: Brush, measurer: TextMeasurer, level: Int, low: Boolean) {
    val u = size.width / 166f
    val col = if (low) p.red2 else p.text
    val rad = CornerRadius(14f * u)
    if (low) drawRoundRect(p.red2.copy(alpha = 0.25f), Offset(-6f * u, -6f * u), Size(size.width + 12f * u, size.height + 12f * u), CornerRadius(20f * u))
    drawRoundRect(carbon, cornerRadius = rad)
    drawRoundRect(if (low) p.red2 else p.line.copy(alpha = 0.22f), cornerRadius = rad, style = Stroke(if (low) 2f * u else 1.2f))
    val iconCol = if (low) p.red2 else p.muted
    val cy = size.height / 2f
    drawRect(iconCol, Offset(14f * u, cy - 9f * u), Size(11f * u, 18f * u), style = Stroke(2f * u))
    drawLine(iconCol, Offset(25f * u, cy - 5f * u), Offset(28f * u, cy - 5f * u), 2f * u)
    drawLine(iconCol, Offset(28f * u, cy - 5f * u), Offset(28f * u, cy + 3f * u), 2f * u)
    val n = maxOf(1, (level / 100f * 6).roundToInt())
    for (i in 0 until 6) {
        drawRoundRect(col.copy(alpha = if (i < n) 1f else 0.12f), Offset((38f + i * 12f) * u, cy - 11f * u), Size(9f * u, 22f * u), CornerRadius(2f * u))
    }
    val layout = measurer.measure("$level%", TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = (18f * u).toSp(), color = col))
    drawText(layout, topLeft = Offset(154f * u - layout.size.width, cy - layout.size.height / 2f))
}

@Composable
fun RcThemeBackground(theme: String, modifier: Modifier = Modifier) {
    val dark = LiftTheme.colors.isDark
    when (theme) {
        RcThemeIds.SPORT -> {
            val base = if (dark) Color(0xFF120D0D) else Color(0xFFF1EDED)
            val a = if (dark) Color.White.copy(alpha = 0.025f) else Color.Black.copy(alpha = 0.025f)
            val b = if (dark) Color.Black.copy(alpha = 0.12f) else Color.Transparent
            Canvas(modifier.fillMaxSize()) {
                drawRect(base)
                val step = 12f * density
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(a, Offset(x, 0f), Offset(x + size.height, size.height), step / 2f)
                    drawLine(b, Offset(x + step / 2f, 0f), Offset(x + step / 2f + size.height, size.height), step / 2f)
                    drawLine(a.copy(alpha = a.alpha * 0.8f), Offset(x, size.height), Offset(x + size.height, 0f), step / 2f)
                    x += step
                }
            }
        }
        RcThemeIds.CONSTRUCTION -> {
            val base = if (dark) Color(0xFF15130E) else Color(0xFFF4F0E4)
            val stripe = Color(0xFFF5B800).copy(alpha = if (dark) 0.035f else 0.07f)
            Canvas(modifier.fillMaxSize()) {
                drawRect(base)
                val step = 28f * density
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(stripe, Offset(x, size.height), Offset(x + size.height, 0f), step / 2f)
                    x += step
                }
            }
        }
        RcThemeIds.TECHNIC -> {
            val base = if (dark) Color(0xFF16181B) else Color(0xFFE9EBEE)
            val dot = if (dark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.07f)
            Canvas(modifier.fillMaxSize()) {
                drawRect(base)
                val step = 24f * density
                val r = 2.2f * density
                var y = step / 2f
                while (y < size.height) {
                    var x = step / 2f
                    while (x < size.width) {
                        drawCircle(dot, r, Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }
        }
        RcThemeIds.OFFROAD -> {
            val base = if (dark) Color(0xFF14120E) else Color(0xFFF3EFE8)
            val glow = Color(0xFF6B4E2E).copy(alpha = if (dark) 0.25f else 0.14f)
            val dot = if (dark) Color.White.copy(alpha = 0.045f) else Color.Black.copy(alpha = 0.05f)
            Canvas(modifier.fillMaxSize()) {
                drawRect(base)
                drawRect(Brush.radialGradient(listOf(glow, Color.Transparent), center = Offset(size.width * 0.8f, size.height), radius = maxOf(size.width, size.height) * 0.6f))
                val step = 24f * density
                var y = step / 2f
                while (y < size.height) {
                    var x = step / 2f
                    while (x < size.width) {
                        drawCircle(dot, 1.2f * density, Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }
        }
        RcThemeIds.TRAIN -> {
            val base = if (dark) Color(0xFF0F1512) else Color(0xFFEEF0EA)
            val rail = if (dark) Color(0xFFD9B45A).copy(alpha = 0.035f) else Color(0xFF7D5E1C).copy(alpha = 0.06f)
            val dot = if (dark) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.05f)
            Canvas(modifier.fillMaxSize()) {
                drawRect(base)
                val step = 24f * density
                var x = 0f
                while (x < size.width) {
                    drawRect(rail, Offset(x, 0f), Size(2f * density, size.height))
                    x += step * 2f
                }
                var y = step / 2f
                while (y < size.height) {
                    var dx = step / 2f
                    while (dx < size.width) {
                        drawCircle(dot, 1.2f * density, Offset(dx, y))
                        dx += step
                    }
                    y += step
                }
            }
        }
        RcThemeIds.COCKPIT -> {
            val base = if (dark) Color(0xFF0E1011) else Color(0xFFE6E9EB)
            val line = if (dark) Color.White.copy(alpha = 0.025f) else Color.Black.copy(alpha = 0.04f)
            Canvas(modifier.fillMaxSize()) {
                drawRect(base)
                val step = 24f * density
                var x = step
                while (x < size.width) {
                    drawLine(line, Offset(x, 0f), Offset(x, size.height), density)
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(line, Offset(0f, y), Offset(size.width, y), density)
                    y += step
                }
            }
        }
        RcThemeIds.CAR -> {
            val base = if (dark) Color(0xFF0B1018) else Color(0xFFEEF2F7)
            Canvas(modifier.fillMaxSize()) {
                drawRect(base)
                val glowCenter = Offset(size.width * 0.2f, 0f)
                val radius = maxOf(size.width, size.height) * 0.6f
                drawRect(Brush.radialGradient(listOf(Color(0xFF5CC8FF).copy(alpha = 0.10f), Color.Transparent), center = glowCenter, radius = radius))
            }
        }
    }
}

@Composable
fun RcThemeSwatch(theme: String, modifier: Modifier) {
    val card = LiftTheme.colors.card
    val accent = LiftTheme.accent
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        fun band(color: Color, from: Float, to: Float) {
            val p = Path().apply {
                moveTo(w * from, h)
                lineTo(w * (from + 0.25f), 0f)
                lineTo(w * (to + 0.25f), 0f)
                lineTo(w * to, h)
                close()
            }
            drawPath(p, color)
        }
        when (theme) {
            RcThemeIds.SPORT -> {
                drawRect(Color(0xFF151515))
                band(Color(0xFFD7261E), 0.5f, 0.68f)
                band(Color.White, 0.74f, 0.79f)
            }
            RcThemeIds.CAR -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF1A2638), Color(0xFF0B1018))))
                drawCircle(Color(0xFF5CC8FF), h * 0.28f, Offset(w * 0.72f, h * 0.5f), style = Stroke(h * 0.08f))
                drawLine(Color(0xFF5CC8FF), Offset(w * 0.72f, h * 0.5f), Offset(w * 0.82f, h * 0.36f), h * 0.06f, cap = StrokeCap.Round)
            }
            RcThemeIds.CONSTRUCTION -> {
                drawRect(Color(0xFF1A1A1A))
                var x = -0.25f
                while (x < 1.1f) {
                    band(Color(0xFFF5B800), x, x + 0.12f)
                    x += 0.24f
                }
            }
            RcThemeIds.TECHNIC -> {
                drawRect(Color(0xFF3A3F45))
                drawRoundRect(Color(0xFFFFCD03), Offset(w * 0.1f, h * 0.32f), Size(w * 0.8f, h * 0.36f), CornerRadius(h * 0.18f))
                for (i in 0 until 5) drawCircle(Color(0xFF8A6A00), h * 0.08f, Offset(w * (0.2f + i * 0.15f), h * 0.5f))
            }
            RcThemeIds.COCKPIT -> {
                drawRect(Color(0xFF0E1011))
                drawLine(Color(0xFF3CFF8F), Offset(0f, h * 0.62f), Offset(w, h * 0.62f), h * 0.05f)
                drawLine(Color(0xFFFFB020), Offset(w * 0.42f, h * 0.5f), Offset(w * 0.58f, h * 0.5f), h * 0.07f, cap = StrokeCap.Round)
                drawRect(Color(0xFF3FD7FF).copy(alpha = 0.25f), Offset(0f, 0f), Size(w, h * 0.62f))
            }
            RcThemeIds.TRAIN -> {
                drawRect(Color(0xFF16201B))
                drawCircle(Color(0xFFD9B45A), h * 0.3f, Offset(w * 0.68f, h * 0.5f))
                drawCircle(Color(0xFFF1E6C8), h * 0.22f, Offset(w * 0.68f, h * 0.5f))
                drawLine(Color(0xFFB3261E), Offset(w * 0.68f, h * 0.5f), Offset(w * 0.74f, h * 0.36f), h * 0.05f, cap = StrokeCap.Round)
            }
            RcThemeIds.OFFROAD -> {
                drawRect(Color(0xFF4A4D52))
                drawRect(Color(0xFF8C9197).copy(alpha = 0.35f), Offset(0f, 0f), Size(w, h * 0.5f))
                drawCircle(Color(0xFF1C1C1C), h * 0.34f, Offset(w * 0.7f, h * 0.5f))
                drawCircle(Color(0xFFFF6B1A), h * 0.18f, Offset(w * 0.7f, h * 0.5f))
            }
            else -> {
                drawRect(card)
                drawCircle(accent, h * 0.16f, Offset(w * 0.72f, h * 0.5f))
            }
        }
    }
}
