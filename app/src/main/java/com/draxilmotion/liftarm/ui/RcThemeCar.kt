package com.draxilmotion.liftarm.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import com.draxilmotion.liftarm.ui.theme.SpaceGrotesk
import kotlin.math.cos
import kotlin.math.sin

data class CarPalette(
    val glossTop: Color,
    val glossMid: Color,
    val glossLow: Color,
    val disc: Color,
    val well: Color,
    val spoke: Color,
    val leatherTop: Color,
    val leatherLow: Color,
    val pedalTop: Color,
    val pedalLow: Color,
    val rib: Color,
    val dialTop: Color,
    val dialLow: Color,
    val sky: Color,
    val ground: Color,
    val text: Color,
    val muted: Color,
    val line: Color,
    val off: Color,
    val accent: Color = Color(0xFF5CC8FF),
    val accent2: Color = Color(0xFF2E8BFF),
    val red: Color = Color(0xFFFF453A),
    val ink: Color = Color(0xFF07090C)
)

private val CarDark = CarPalette(
    glossTop = Color(0xFF2A3140),
    glossMid = Color(0xFF0D1118),
    glossLow = Color(0xFF05070A),
    disc = Color(0xFF0A0D13),
    well = Color(0xFF0D1118),
    spoke = Color(0xFF161A21),
    leatherTop = Color(0xFF2B2F37),
    leatherLow = Color(0xFF111419),
    pedalTop = Color(0xFF3A404C),
    pedalLow = Color(0xFF1A1E26),
    rib = Color(0xFF0A0C10),
    dialTop = Color(0xFF13213A),
    dialLow = Color(0xFF07090C),
    sky = Color(0xFF173055),
    ground = Color(0xFF0B1220),
    text = Color(0xFFF2F3F5),
    muted = Color(0xFF97A3B6),
    line = Color.White.copy(alpha = 0.15f),
    off = Color.White.copy(alpha = 0.08f)
)

private val CarLight = CarPalette(
    glossTop = Color(0xFFFFFFFF),
    glossMid = Color(0xFFEEF1F5),
    glossLow = Color(0xFFD9DEE5),
    disc = Color(0xFFF4F6F9),
    well = Color(0xFFEEF1F5),
    spoke = Color(0xFFE3E7EC),
    leatherTop = Color(0xFFDCE0E6),
    leatherLow = Color(0xFFC9CED6),
    pedalTop = Color(0xFFF2F4F7),
    pedalLow = Color(0xFFCDD3DB),
    rib = Color(0xFFC5CBD3),
    dialTop = Color(0xFFE6EEF9),
    dialLow = Color(0xFFF4F6F9),
    sky = Color(0xFFBFD8F5),
    ground = Color(0xFFDDE3EB),
    text = Color(0xFF17191C),
    muted = Color(0xFF5E6A7C),
    line = Color.Black.copy(alpha = 0.15f),
    off = Color.Black.copy(alpha = 0.08f)
)

@Composable
fun carPalette(): CarPalette = if (LiftTheme.colors.isDark) CarDark else CarLight

fun carChrome(top: Float, bottom: Float): Brush = Brush.verticalGradient(
    0f to Color.White, 0.35f to Color(0xFFC9CFD8), 0.55f to Color(0xFF7D8592), 1f to Color(0xFFE6EAF0),
    startY = top, endY = bottom
)

fun CarPalette.gloss(top: Float, bottom: Float): Brush = Brush.verticalGradient(
    0f to glossTop, 0.5f to glossMid, 1f to glossLow, startY = top, endY = bottom
)

fun CarPalette.fill(start: Offset, end: Offset): Brush = Brush.linearGradient(listOf(accent2, accent), start, end)

private fun DrawScope.carText(measurer: TextMeasurer, text: String, center: Offset, sizePx: Float, color: Color, weight: FontWeight = FontWeight.Bold, inter: Boolean = false) {
    val layout = measurer.measure(text, TextStyle(fontFamily = if (inter) com.draxilmotion.liftarm.ui.theme.Inter else SpaceGrotesk, fontWeight = weight, fontSize = sizePx.toSp(), color = color))
    drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
}

private fun DrawScope.carPillPlate(p: CarPalette, topLeft: Offset = Offset.Zero, plate: Size = size) {
    val r = CornerRadius(minOf(plate.width, plate.height) / 2f)
    drawRoundRect(p.gloss(topLeft.y, topLeft.y + plate.height), topLeft, plate, r)
    drawRoundRect(carChrome(topLeft.y, topLeft.y + plate.height), topLeft, plate, r, style = Stroke(1.5f * density))
}

fun DrawScope.carJoystickBase(p: CarPalette, round: Boolean) {
    if (round) {
        val r = size.minDimension / 2f
        drawCircle(Brush.radialGradient(0.7f to p.accent.copy(alpha = 0f), 0.86f to p.accent.copy(alpha = 0.55f), 1f to p.accent.copy(alpha = 0f), center = center, radius = r), r, center)
        drawCircle(p.disc, r * 54f / 62f, center)
        drawCircle(p.line, r * 54f / 62f, center, style = Stroke(1f * density))
        val inner = r * 54f / 62f
        listOf(Offset(0f, -1f), Offset(0f, 1f), Offset(-1f, 0f), Offset(1f, 0f)).forEach { d ->
            drawLine(p.accent.copy(alpha = 0.5f), Offset(center.x + d.x * inner * 0.9f, center.y + d.y * inner * 0.9f), Offset(center.x + d.x * inner * 0.68f, center.y + d.y * inner * 0.68f), 2f * density, cap = StrokeCap.Round)
        }
    } else {
        carPillPlate(p)
        val horizontal = size.width > size.height
        val t = 3f * density
        if (horizontal) drawRoundRect(p.accent.copy(alpha = 0.85f), Offset(size.height * 0.3f, size.height / 2f - t / 2f), Size(size.width - size.height * 0.6f, t), CornerRadius(t / 2f))
        else drawRoundRect(p.accent.copy(alpha = 0.85f), Offset(size.width / 2f - t / 2f, size.width * 0.3f), Size(t, size.height - size.width * 0.6f), CornerRadius(t / 2f))
    }
}

fun DrawScope.carJoystickKnob(p: CarPalette) {
    val r = size.minDimension / 2f
    drawCircle(carChrome(center.y - r, center.y + r), r, center)
    drawCircle(p.gloss(center.y - r, center.y + r), r * 21f / 26f, center)
    for (k in -1..1) {
        val y = center.y + k * r * 0.19f
        drawLine(p.line.copy(alpha = 0.12f), Offset(center.x - r * 0.31f, y), Offset(center.x + r * 0.31f, y), 1f * density)
    }
    drawCircle(p.accent.copy(alpha = 0.7f), r * 21f / 26f, center, style = Stroke(1.2f * density))
}

fun DrawScope.carPushButton(p: CarPalette, measurer: TextMeasurer, pressed: Boolean) {
    val u = size.minDimension / 96f
    if (pressed) drawCircle(Brush.radialGradient(0.6f to p.accent.copy(alpha = 0.7f), 1f to p.accent.copy(alpha = 0f), center = center, radius = 47f * u), 47f * u, center)
    drawCircle(carChrome(center.y - 38f * u, center.y + 38f * u), 38f * u, center)
    drawCircle(p.gloss(center.y - 34f * u, center.y + 34f * u), 34f * u, center)
    val ic = if (pressed) p.accent else Color(0xFFC9CFD8)
    val r = 13f * u
    val c = Offset(center.x, center.y - 3f * u)
    drawArc(ic, -50f, 280f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(3f * u, cap = StrokeCap.Round))
    drawLine(ic, Offset(center.x, center.y - 17f * u), Offset(center.x, center.y - 2f * u), 3f * u, cap = StrokeCap.Round)
    carText(measurer, "START", Offset(center.x, center.y + 23f * u), 8f * u, ic, FontWeight.SemiBold, inter = true)
}

fun DrawScope.carRockerPlate(p: CarPalette) {
    val r = CornerRadius(18f * density)
    drawRoundRect(carChrome(0f, size.height), cornerRadius = r)
    val inset = 3f * density
    drawRoundRect(p.gloss(inset, size.height - inset), Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2), CornerRadius(15f * density))
    drawLine(p.line, Offset(size.width / 2f, size.height * 0.16f), Offset(size.width / 2f, size.height * 0.84f), 1f * density)
}

fun DrawScope.carRockerKey(p: CarPalette, left: Boolean, pressed: Boolean) {
    if (pressed) drawRoundRect(p.accent.copy(alpha = 0.28f), cornerRadius = CornerRadius(12f * density))
    val cx = size.width / 2f
    val cy = size.height / 2f
    val s = 8f * density
    val chevron = Path().apply {
        if (left) { moveTo(cx + s * 0.6f, cy - s); lineTo(cx - s * 0.6f, cy); lineTo(cx + s * 0.6f, cy + s) }
        else { moveTo(cx - s * 0.6f, cy - s); lineTo(cx + s * 0.6f, cy); lineTo(cx - s * 0.6f, cy + s) }
    }
    drawPath(chevron, if (pressed) p.accent else p.text, style = Stroke(3f * density, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

fun DrawScope.carCapsule(p: CarPalette, measurer: TextMeasurer, knobFrac: Float, on: Boolean) {
    val u = size.width / 108f
    val r = CornerRadius(27f * u)
    drawRoundRect(carChrome(0f, size.height), cornerRadius = r)
    val inTl = Offset(4f * u, 4f * u)
    val inSz = Size(100f * u, size.height - 8f * u)
    if (on) {
        drawRoundRect(p.accent2, inTl, inSz, CornerRadius(24f * u))
        drawRoundRect(p.accent.copy(alpha = 0.35f), inTl, inSz, CornerRadius(24f * u))
    } else {
        drawRoundRect(p.gloss(inTl.y, inTl.y + inSz.height), inTl, inSz, CornerRadius(24f * u))
    }
    val kx = (28f + 52f * knobFrac) * u
    val k = Offset(kx, size.height / 2f)
    drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFAEB6C2)), center = Offset(k.x - 4f * u, k.y - 4f * u), radius = 24f * u), 20f * u, k)
    carText(measurer, if (on) "ON" else "OFF", Offset((if (on) 46f else 66f) * u, size.height / 2f), 10f * u, if (on) Color.White else p.muted, inter = true)
}

fun DrawScope.carSlider(p: CarPalette, frac: Float, negative: Boolean) {
    val w = size.width
    val h = size.height
    carPillPlate(p)
    val pad = 6f * density
    val y = h - pad - (h - pad * 2) * frac
    val y0 = if (negative) h / 2f else h - pad
    val top = minOf(y0, y)
    val height = kotlin.math.abs(y - y0)
    if (height > 0.5f) drawRoundRect(p.fill(Offset(0f, h), Offset(0f, 0f)), Offset(pad, top), Size(w - pad * 2, height), CornerRadius(if (negative) pad else (w - pad * 2) / 2f))
    if (negative) drawLine(p.text.copy(alpha = 0.6f), Offset(8f * density, h / 2f), Offset(w - 8f * density, h / 2f), 1.5f * density)
    drawRoundRect(Color.White, Offset(3f * density, y - 3f * density), Size(w - 6f * density, 6f * density), CornerRadius(3f * density))
}

fun DrawScope.carWheel(p: CarPalette, angle: Float) {
    val u = size.minDimension / 124f
    val c = center
    rotate(angle, c) {
        drawCircle(p.accent.copy(alpha = 0.35f), 52.5f * u, c, style = Stroke(1f * u))
        drawCircle(Brush.verticalGradient(listOf(p.leatherTop, p.leatherLow), startY = c.y - 52f * u, endY = c.y + 52f * u), 47f * u, c, style = Stroke(11f * u))
        drawCircle(p.line.copy(alpha = 0.08f), 47f * u, c, style = Stroke(11f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.6f * u, 2.4f * u))))
        val spoke = Path().apply {
            moveTo(c.x - 41f * u, c.y + 4f * u)
            quadraticBezierTo(c.x - 24f * u, c.y + 8f * u, c.x - 14f * u, c.y + 8f * u)
            lineTo(c.x + 14f * u, c.y + 8f * u)
            quadraticBezierTo(c.x + 24f * u, c.y + 8f * u, c.x + 41f * u, c.y + 4f * u)
            lineTo(c.x + 41f * u, c.y + 14f * u)
            quadraticBezierTo(c.x + 22f * u, c.y + 20f * u, c.x + 10f * u, c.y + 22f * u)
            lineTo(c.x + 4f * u, c.y + 40f * u)
            lineTo(c.x - 4f * u, c.y + 40f * u)
            lineTo(c.x - 10f * u, c.y + 22f * u)
            quadraticBezierTo(c.x - 22f * u, c.y + 20f * u, c.x - 41f * u, c.y + 14f * u)
            close()
        }
        drawPath(spoke, p.spoke)
        drawPath(spoke, carChrome(c.y, c.y + 40f * u), style = Stroke(1.2f * u))
        drawRoundRect(p.well, Offset(c.x - 17f * u, c.y - 14f * u), Size(34f * u, 30f * u), CornerRadius(12f * u))
        drawRoundRect(carChrome(c.y - 14f * u, c.y + 16f * u), Offset(c.x - 17f * u, c.y - 14f * u), Size(34f * u, 30f * u), CornerRadius(12f * u), style = Stroke(1.5f * u))
        drawCircle(carChrome(c.y - 7f * u, c.y + 7f * u), 7f * u, c, style = Stroke(2f * u))
        drawCircle(p.accent, 2.5f * u, Offset(c.x - 28f * u, c.y + 11f * u))
        drawCircle(p.accent, 2.5f * u, Offset(c.x + 28f * u, c.y + 11f * u))
        drawLine(carChrome(c.y - 53f * u, c.y - 41f * u), Offset(c.x - 2f * u, c.y - 47f * u), Offset(c.x + 2f * u, c.y - 47f * u), 12f * u)
    }
}

fun DrawScope.carArc(p: CarPalette, turn: Float) {
    val u = size.width / 140f
    val pivot = Offset(70f * u, 104f * u)
    val r = 60f * u
    val tl = Offset(pivot.x - r, pivot.y - r)
    val sz = Size(r * 2, r * 2)
    drawArc(p.gloss(pivot.y - r - 13f * u, pivot.y - r + 13f * u), 210f, 120f, false, tl, sz, style = Stroke(26f * u, cap = StrokeCap.Round))
    drawArc(p.line.copy(alpha = 0.18f), 210f, 120f, false, tl, sz, style = Stroke(27f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.5f * u, 7.6f * u))))
    val pos = 270f + turn.coerceIn(-1f, 1f) * 60f
    drawArc(p.fill(Offset(pivot.x - r, 0f), Offset(pivot.x + r, 0f)), 270f, pos - 270f, false, tl, sz, style = Stroke(20f * u))
    drawLine(p.text, Offset(70f * u, 34f * u), Offset(70f * u, 54f * u), 2.5f * u, cap = StrokeCap.Round)
    val kr = Math.toRadians(pos.toDouble())
    val k = Offset(pivot.x + r * cos(kr).toFloat(), pivot.y + r * sin(kr).toFloat())
    drawCircle(Color.White, 13f * u, k)
    drawCircle(p.accent, 5f * u, k)
}

fun DrawScope.carPedal(p: CarPalette, gas: Boolean, pressed: Boolean) {
    val w = size.width
    val h = size.height
    val r = CornerRadius(12f * density)
    drawRoundRect(Brush.verticalGradient(listOf(p.pedalTop, p.pedalLow)), cornerRadius = r)
    drawRoundRect(carChrome(0f, h), cornerRadius = r, style = Stroke(1.5f * density))
    if (pressed) drawRoundRect(Color.Black.copy(alpha = 0.15f), cornerRadius = r)
    val ribH = 3f * density
    var y = 10f * density
    while (y < h - (if (gas) 14f else 8f) * density) {
        drawRoundRect(p.rib, Offset(7f * density, y), Size(w - 14f * density, ribH), CornerRadius(ribH / 2f))
        y += 9f * density
    }
    if (gas) drawRoundRect(p.accent, Offset(8f * density, h - 7f * density), Size(w - 16f * density, ribH), CornerRadius(ribH / 2f))
}

fun DrawScope.carDnrPlate(p: CarPalette) = carPillPlate(p)

fun DrawScope.carGearCell(p: CarPalette, measurer: TextMeasurer, label: String, selected: Boolean, textPx: Float) {
    if (selected) drawCircle(Brush.radialGradient(listOf(p.accent.copy(alpha = 0.45f), p.accent.copy(alpha = 0f)), center = center, radius = size.minDimension * 0.7f), size.minDimension * 0.7f, center)
    carText(measurer, label, Offset(center.x, center.y - (if (selected) 2f * density else 0f)), textPx * 1.2f, if (selected) p.accent else p.muted)
    if (selected) drawRoundRect(p.accent, Offset(center.x - 8f * density, size.height - 4f * density), Size(16f * density, 3f * density), CornerRadius(1.5f * density))
}

fun DrawScope.carStepKey(p: CarPalette, plus: Boolean, enabled: Boolean) {
    val r = size.minDimension / 2f
    drawCircle(carChrome(center.y - r, center.y + r), r, center)
    drawCircle(p.well, r * 0.8f, center)
    val col = if (enabled) p.text else p.muted
    val s = r * 0.4f
    drawLine(col, Offset(center.x - s, center.y), Offset(center.x + s, center.y), 3f * density, cap = StrokeCap.Round)
    if (plus) drawLine(col, Offset(center.x, center.y - s), Offset(center.x, center.y + s), 3f * density, cap = StrokeCap.Round)
}

fun DrawScope.carCluster(p: CarPalette, measurer: TextMeasurer, value: Float, number: String, unitLabel: String) {
    val u = size.minDimension / 116f
    val c = center
    drawCircle(Brush.radialGradient(listOf(p.dialTop, p.dialLow), center = c, radius = 57f * u), 57f * u, c)
    drawCircle(p.line, 57f * u, c, style = Stroke(1f * u))
    val r = 48f * u
    val tl = Offset(c.x - r, c.y - r)
    val sz = Size(r * 2, r * 2)
    drawArc(p.off, 135f, 270f, false, tl, sz, style = Stroke(8f * u, cap = StrokeCap.Round))
    if (value > 0.005f) drawArc(p.fill(Offset(c.x - r, 0f), Offset(c.x + r, 0f)), 135f, 270f * value.coerceIn(0f, 1f), false, tl, sz, style = Stroke(8f * u, cap = StrokeCap.Round))
    for (i in 0..40) {
        val a = Math.toRadians(135.0 + i * 6.75)
        val inner = if (i % 5 == 0) 33f else 36f
        drawLine(p.text.copy(alpha = if (i % 5 == 0) 0.5f else 0.2f), Offset(c.x + 40f * u * cos(a).toFloat(), c.y + 40f * u * sin(a).toFloat()), Offset(c.x + inner * u * cos(a).toFloat(), c.y + inner * u * sin(a).toFloat()), 1f * u)
    }
    carText(measurer, number, Offset(c.x, c.y + 0f * u), 26f * u, p.text)
    carText(measurer, unitLabel, Offset(c.x, c.y + 20f * u), 7f * u, p.muted, FontWeight.SemiBold, inter = true)
}

fun DrawScope.carEvBattery(p: CarPalette, measurer: TextMeasurer, level: Int, low: Boolean) {
    val u = size.width / 156f
    if (low) drawRoundRect(p.red.copy(alpha = 0.25f), Offset(-6f * u, -6f * u), Size(158f * u, size.height + 12f * u), CornerRadius(20f * u))
    val body = Size(146f * u, size.height - 2f * u)
    val r = CornerRadius(14f * u)
    drawRoundRect(p.gloss(0f, size.height), Offset(u, u), body, r)
    drawRoundRect(carChrome(0f, size.height), Offset(u, u), body, r, style = Stroke(1.5f * u))
    drawRoundRect(carChrome(0f, size.height), Offset(147f * u, size.height / 2f - 9f * u), Size(7f * u, 18f * u), CornerRadius(2f * u))
    val fillW = maxOf(16f, 136f * level / 100f) * u
    val fillTl = Offset(6f * u, 6f * u)
    val fillSz = Size(fillW, size.height - 12f * u)
    if (low) drawRoundRect(p.red.copy(alpha = 0.9f), fillTl, fillSz, CornerRadius(10f * u))
    else drawRoundRect(p.fill(Offset(0f, 0f), Offset(146f * u, 0f)), fillTl, fillSz, CornerRadius(10f * u), alpha = 0.55f)
    carText(measurer, "$level%", Offset(74f * u, size.height / 2f), 20f * u, if (low) Color.White else p.text)
    if (!low) {
        val bolt = Path().apply {
            moveTo(22f * u, 15f * u); lineTo(14f * u, 28f * u); lineTo(20f * u, 28f * u); lineTo(17f * u, 38f * u); lineTo(26f * u, 24f * u); lineTo(20f * u, 24f * u); close()
        }
        drawPath(bolt, Color.White)
    }
}
