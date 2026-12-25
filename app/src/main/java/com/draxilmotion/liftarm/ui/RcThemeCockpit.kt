package com.draxilmotion.liftarm.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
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
import com.draxilmotion.liftarm.ui.theme.Inter
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import kotlin.math.cos
import kotlin.math.sin

data class CockpitPalette(
    val panel: Color,
    val face: Color,
    val screw: Color,
    val screwLine: Color,
    val rim: Color,
    val grip: Color,
    val columnTop: Color,
    val columnLow: Color,
    val text: Color,
    val muted: Color,
    val green: Color = Color(0xFF3CFF8F),
    val amber: Color = Color(0xFFFFB020),
    val cyan: Color = Color(0xFF3FD7FF),
    val red: Color = Color(0xFFFF453A),
    val edge: Color = Color(0xFF0A0B0C)
)

private val CockpitDark = CockpitPalette(
    panel = Color(0xFF2A2E31), face = Color(0xFF1B1D20), screw = Color(0xFF1A1C1E), screwLine = Color(0xFF5A6064),
    rim = Color(0xFF3A3F44), grip = Color(0xFF1E2124), columnTop = Color(0xFF8A9096), columnLow = Color(0xFF4A4F55),
    text = Color(0xFFF2F3F5), muted = Color(0xFF9AA3A0)
)

private val CockpitLight = CockpitPalette(
    panel = Color(0xFFC3C8CC), face = Color(0xFFE2E5E8), screw = Color(0xFF9EA4A9), screwLine = Color(0xFF8A9095),
    rim = Color(0xFFA8AEB3), grip = Color(0xFFB5BABF), columnTop = Color(0xFF8A9096), columnLow = Color(0xFFE9ECEE),
    text = Color(0xFF17191C), muted = Color(0xFF5C6461)
)

@Composable
fun cockpitPalette(): CockpitPalette = if (LiftTheme.colors.isDark) CockpitDark else CockpitLight

private fun DrawScope.kText(measurer: TextMeasurer, text: String, center: Offset, sizePx: Float, color: Color, mono: Boolean = true) {
    val layout = measurer.measure(text, TextStyle(fontFamily = if (mono) FontFamily.Monospace else Inter, fontWeight = FontWeight.Bold, fontSize = sizePx.toSp(), color = color))
    drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
}

fun DrawScope.cockpitScrew(p: CockpitPalette, at: Offset, s: Float = density) {
    drawCircle(p.screw, 2.6f * s, at)
    drawLine(p.screwLine, Offset(at.x - 1.5f * s, at.y - 1.5f * s), Offset(at.x + 1.5f * s, at.y + 1.5f * s), 0.9f * s)
}

fun DrawScope.cockpitPlate(p: CockpitPalette, topLeft: Offset = Offset.Zero, plate: Size = size, radius: Float = 8f * density, screws: Boolean = true) {
    drawRoundRect(p.panel, topLeft, plate, CornerRadius(radius))
    drawRoundRect(p.edge, topLeft, plate, CornerRadius(radius), style = Stroke(1f * density))
    if (screws) {
        val i = 7f * density
        listOf(
            Offset(topLeft.x + i, topLeft.y + i), Offset(topLeft.x + plate.width - i, topLeft.y + i),
            Offset(topLeft.x + i, topLeft.y + plate.height - i), Offset(topLeft.x + plate.width - i, topLeft.y + plate.height - i)
        ).forEach { cockpitScrew(p, it) }
    }
}

fun DrawScope.cockpitJoystickBase(p: CockpitPalette, round: Boolean) {
    cockpitPlate(p)
    if (round) {
        val u = size.minDimension / 124f
        val c = center
        drawCircle(p.face.copy(red = p.face.red * 0.6f, green = p.face.green * 0.6f, blue = p.face.blue * 0.6f), 48f * u, c)
        drawCircle(Color.Black, 48f * u, c, style = Stroke(1f * u))
        listOf(Offset(0f, -1f), Offset(0f, 1f), Offset(-1f, 0f), Offset(1f, 0f)).forEach { d ->
            drawLine(p.muted, Offset(c.x + d.x * 44f * u, c.y + d.y * 44f * u), Offset(c.x + d.x * 38f * u, c.y + d.y * 38f * u), 1.5f * u)
        }
    } else {
        val horizontal = size.width > size.height
        val t = 6f * density
        if (horizontal) {
            drawRoundRect(Color.Black, Offset(14f * density, size.height / 2f - t / 2f), Size(size.width - 28f * density, t), CornerRadius(t / 2f))
            var x = 20f * density
            while (x < size.width - 14f * density) {
                drawLine(p.muted, Offset(x, size.height - 13f * density), Offset(x, size.height - 8f * density), 1.5f * density)
                x += 10f * density
            }
        } else {
            drawRoundRect(Color.Black, Offset(size.width / 2f - t / 2f, 14f * density), Size(t, size.height - 28f * density), CornerRadius(t / 2f))
            var y = 20f * density
            while (y < size.height - 14f * density) {
                drawLine(p.muted, Offset(size.width - 13f * density, y), Offset(size.width - 8f * density, y), 1.5f * density)
                y += 10f * density
            }
        }
    }
}

fun DrawScope.cockpitStick(p: CockpitPalette, round: Boolean) {
    val w = size.width
    val h = size.height
    if (round) {
        val grip = Path().apply {
            moveTo(w * 0.5f, h * 0.02f)
            quadraticBezierTo(w * 0.98f, h * 0.02f, w * 0.98f, h * 0.45f)
            lineTo(w * 0.92f, h * 0.72f)
            quadraticBezierTo(w * 0.86f, h * 0.98f, w * 0.5f, h * 0.98f)
            quadraticBezierTo(w * 0.14f, h * 0.98f, w * 0.08f, h * 0.72f)
            lineTo(w * 0.02f, h * 0.45f)
            quadraticBezierTo(w * 0.02f, h * 0.02f, w * 0.5f, h * 0.02f)
            close()
        }
        drawPath(grip, Color.Black.copy(alpha = 0.4f), style = Stroke(3f * density))
        drawPath(grip, p.face)
        drawPath(grip, p.rim, style = Stroke(1f * density))
        drawCircle(p.red, w * 0.13f, Offset(w * 0.7f, h * 0.24f))
        drawRoundRect(p.screwLine, Offset(w * 0.12f, h * 0.2f), Size(w * 0.2f, h * 0.11f), CornerRadius(h * 0.05f))
    } else {
        drawRoundRect(p.face, Offset(w * 0.1f, h * 0.1f), Size(w * 0.8f, h * 0.8f), CornerRadius(3f * density))
        drawRoundRect(p.muted, Offset(w * 0.1f, h * 0.1f), Size(w * 0.8f, h * 0.8f), CornerRadius(3f * density), style = Stroke(1f * density))
        drawLine(p.amber, Offset(w * 0.25f, h / 2f), Offset(w * 0.75f, h / 2f), 2f * density)
        drawLine(p.amber, Offset(w / 2f, h * 0.25f), Offset(w / 2f, h * 0.75f), 2f * density)
    }
}

fun DrawScope.cockpitAnnunciator(p: CockpitPalette, measurer: TextMeasurer, lit: Boolean) {
    val u = size.minDimension / 96f
    val tl = Offset(center.x - 48f * u, center.y - 48f * u)
    cockpitPlate(p, tl, Size(96f * u, 96f * u))
    if (lit) drawRoundRect(p.amber.copy(alpha = 0.5f), Offset(tl.x + 12f * u, tl.y + 12f * u), Size(72f * u, 72f * u), CornerRadius(8f * u), style = Stroke(4f * u))
    drawRoundRect(Color.Black, Offset(tl.x + 16f * u, tl.y + 16f * u), Size(64f * u, 64f * u), CornerRadius(6f * u))
    drawRoundRect(if (lit) p.amber else Color(0xFF3A2600), Offset(tl.x + 20f * u, tl.y + 20f * u), Size(56f * u, 56f * u), CornerRadius(4f * u))
    val c = if (lit) Color(0xFF121416) else Color(0xFF7A5A20)
    kText(measurer, "MASTER", Offset(center.x, center.y - 6f * u), 9f * u, c, mono = false)
    kText(measurer, "CAUTION", Offset(center.x, center.y + 8f * u), 9f * u, c, mono = false)
}

fun DrawScope.cockpitTrimPlate(p: CockpitPalette) {
    cockpitPlate(p, screws = false)
    val inset = 4f * density
    drawRoundRect(Color.Black, Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2), CornerRadius(6f * density))
}

fun DrawScope.cockpitTrimKey(p: CockpitPalette, left: Boolean, pressed: Boolean) {
    val r = CornerRadius(4f * density)
    drawRoundRect(if (pressed) p.green.copy(alpha = 0.25f) else p.face, cornerRadius = r)
    val cx = size.width / 2f
    val cy = size.height / 2f
    val s = 7f * density
    val tri = Path().apply {
        if (left) { moveTo(cx + s * 0.6f, cy - s); lineTo(cx - s * 0.9f, cy); lineTo(cx + s * 0.6f, cy + s) }
        else { moveTo(cx - s * 0.6f, cy - s); lineTo(cx + s * 0.9f, cy); lineTo(cx - s * 0.6f, cy + s) }
        close()
    }
    drawPath(tri, if (pressed) p.green else p.text)
}

fun DrawScope.cockpitGuardedSwitch(p: CockpitPalette, measurer: TextMeasurer, on: Boolean) {
    val u = size.minDimension / 100f
    val tl = Offset(center.x - 50f * u, center.y - 50f * u)
    cockpitPlate(p, tl, Size(100f * u, 100f * u))
    kText(measurer, "ARM", Offset(tl.x + 50f * u, tl.y + 15f * u), 8f * u, if (on) p.amber else p.muted, mono = false)
    val pivot = Offset(tl.x + 50f * u, tl.y + 56f * u)
    drawCircle(Color(0xFF0A0B0C), 10f * u, pivot)
    drawCircle(p.screwLine, 10f * u, pivot, style = Stroke(1f * u))
    drawRoundRect(Color(0xFFC9CFD3), Offset(tl.x + 46f * u, tl.y + (if (on) 26f else 56f) * u), Size(8f * u, 28f * u), CornerRadius(4f * u))
    if (on) {
        val guard = Path().apply {
            moveTo(tl.x + 26f * u, tl.y + 82f * u); lineTo(tl.x + 74f * u, tl.y + 82f * u)
            lineTo(tl.x + 70f * u, tl.y + 92f * u); lineTo(tl.x + 30f * u, tl.y + 92f * u); close()
        }
        drawPath(guard, p.red)
        drawPath(guard, Color(0xFF7A0E08), style = Stroke(1f * u))
    } else {
        val guard = Path().apply {
            moveTo(tl.x + 28f * u, tl.y + 34f * u); lineTo(tl.x + 72f * u, tl.y + 34f * u)
            lineTo(tl.x + 76f * u, tl.y + 80f * u); lineTo(tl.x + 24f * u, tl.y + 80f * u); close()
        }
        drawPath(guard, p.red.copy(alpha = 0.85f))
        drawPath(guard, Color(0xFF7A0E08), style = Stroke(1f * u))
        drawLine(Color.White.copy(alpha = 0.3f), Offset(tl.x + 34f * u, tl.y + 40f * u), Offset(tl.x + 66f * u, tl.y + 40f * u), 2f * u)
    }
    drawCircle(if (on) p.green else Color(0xFF1E3A28), 4f * u, Offset(tl.x + 84f * u, tl.y + 84f * u))
}

fun DrawScope.cockpitThrottle(p: CockpitPalette, measurer: TextMeasurer, frac: Float, negative: Boolean) {
    val w = size.width
    val h = size.height
    cockpitPlate(p, screws = false)
    val slotX = w * 0.4f
    drawRoundRect(Color.Black, Offset(slotX - 3f * density, 14f * density), Size(6f * density, h - 28f * density), CornerRadius(3f * density))
    val marks = if (negative) listOf("FWD" to 16f * density, "0" to h / 2f, "REV" to h - 14f * density) else listOf("TOGA" to 16f * density, "CL" to h * 0.38f, "IDLE" to h - 14f * density)
    marks.forEach { (t, y) ->
        val layout = measurer.measure(t, TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = (5.5f * density).toSp(), color = p.muted))
        drawText(layout, topLeft = Offset(w - 3f * density - layout.size.width, y - layout.size.height / 2f))
    }
    val y = h - 16f * density - (h - 32f * density) * frac
    val hw = w * 0.62f
    drawRoundRect(p.face, Offset(4f * density, y - 7f * density), Size(hw, 14f * density), CornerRadius(3f * density))
    drawRoundRect(p.cyan, Offset(4f * density, y - 7f * density), Size(hw, 14f * density), CornerRadius(3f * density), style = Stroke(1.5f * density))
    drawLine(p.cyan, Offset(8f * density, y), Offset(hw, y), 2f * density)
}

fun DrawScope.cockpitYoke(p: CockpitPalette, measurer: TextMeasurer, angle: Float) {
    val u = size.minDimension / 124f
    val o = Offset(center.x, center.y - 8f * u)
    rotate(angle, center) {
        drawRect(Brush.horizontalGradient(listOf(p.columnTop, p.columnLow), startX = o.x - 6f * u, endX = o.x + 6f * u), Offset(o.x - 6f * u, o.y + 10f * u), Size(12f * u, 40f * u))
        fun grip(sign: Float): Path = Path().apply {
            moveTo(o.x + sign * 16f * u, o.y + 4f * u)
            lineTo(o.x + sign * 38f * u, o.y + 4f * u)
            quadraticBezierTo(o.x + sign * 46f * u, o.y + 4f * u, o.x + sign * 46f * u, o.y - 4f * u)
            lineTo(o.x + sign * 46f * u, o.y - 28f * u)
        }
        listOf(-1f, 1f).forEach { s ->
            drawPath(grip(s), p.grip, style = Stroke(13f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
            for (yy in listOf(-20f, -14f, -8f)) {
                val x0 = if (s < 0) o.x - 51f * u else o.x + 41f * u
                drawLine(Color(0xFF0E1011), Offset(x0, o.y + yy * u), Offset(x0 + 10f * u, o.y + yy * u), 2f * u, cap = StrokeCap.Round)
            }
        }
        drawRoundRect(p.panel, Offset(o.x - 20f * u, o.y - 12f * u), Size(40f * u, 26f * u), CornerRadius(6f * u))
        drawRoundRect(p.edge, Offset(o.x - 20f * u, o.y - 12f * u), Size(40f * u, 26f * u), CornerRadius(6f * u), style = Stroke(1f * u))
        drawRoundRect(Color.Black, Offset(o.x - 12f * u, o.y - 7f * u), Size(24f * u, 11f * u), CornerRadius(2f * u))
        kText(measurer, "AP", Offset(o.x, o.y - 1.5f * u), 7f * u, p.green)
        drawCircle(p.screwLine, 2f * u, Offset(o.x - 14f * u, o.y + 9f * u))
        drawCircle(p.screwLine, 2f * u, Offset(o.x + 14f * u, o.y + 9f * u))
        drawCircle(p.red, 4f * u, Offset(o.x - 46f * u, o.y - 31f * u))
        drawCircle(p.amber, 4f * u, Offset(o.x + 46f * u, o.y - 31f * u))
        drawLine(p.green, Offset(o.x, o.y - 44f * u), Offset(o.x, o.y - 36f * u), 3f * u, cap = StrokeCap.Round)
    }
}

fun DrawScope.cockpitTiller(p: CockpitPalette, turn: Float) {
    val u = size.width / 160f
    val ox = 10f * u
    val oy = 11f * u
    val cx = ox + 70f * u
    val cy = oy + 108f * u
    val r = 66f * u
    val tl = Offset(cx - r, cy - r)
    val sz = Size(r * 2, r * 2)
    val c = Offset(cx, cy)
    drawArc(p.edge, 205f, 130f, false, tl, sz, style = Stroke(36f * u, cap = StrokeCap.Round))
    drawArc(p.panel, 205f, 130f, false, tl, sz, style = Stroke(34f * u, cap = StrokeCap.Round))
    drawArc(Color.Black, 208f, 124f, false, tl, sz, style = Stroke(8f * u, cap = StrokeCap.Round))
    fun pt(rr: Float, ang: Float): Offset {
        val a = Math.toRadians(ang.toDouble())
        return Offset(c.x + rr * cos(a).toFloat(), c.y + rr * sin(a).toFloat())
    }
    listOf(206f, 334f).forEach { a ->
        cockpitScrew(p, pt(r + 11f * u, a), u)
        cockpitScrew(p, pt(r - 11f * u, a), u)
    }
    for (k in 0..12) {
        val ang = 213f + k * (114f / 12f)
        val big = k == 0 || k == 6 || k == 12
        val col = if (k == 6) p.text else if (k == 0 || k == 12) p.amber else p.muted
        drawLine(col, pt(r + 8f * u, ang), pt(r + (if (big) 14f else 11f) * u, ang), (if (big) 2.2f else 1.2f) * u, cap = StrokeCap.Round)
    }
    val pos = 270f + turn.coerceIn(-1f, 1f) * 60f
    if (kotlin.math.abs(pos - 270f) > 0.5f) drawArc(p.green, 270f, pos - 270f, false, tl, sz, style = Stroke(3f * u, cap = StrokeCap.Round))
    val k = pt(r, pos)
    drawCircle(Color.Black.copy(alpha = 0.5f), 15f * u, Offset(k.x + 1.5f * u, k.y + 2f * u))
    drawCircle(Brush.verticalGradient(listOf(Color(0xFF4A4F55), Color(0xFF1B1D20)), startY = k.y - 14f * u, endY = k.y + 14f * u), 14f * u, k)
    drawCircle(p.edge, 14f * u, k, style = Stroke(1.5f * u))
    drawCircle(Color(0xFF1B1D20), 8.5f * u, k)
    drawCircle(p.screwLine, 8.5f * u, k, style = Stroke(1f * u))
    val a = Math.toRadians((pos - 90f).toDouble())
    drawLine(p.green, k, Offset(k.x + 7f * u * cos(a).toFloat(), k.y + 7f * u * sin(a).toFloat()), 2.4f * u, cap = StrokeCap.Round)
}

fun DrawScope.cockpitRudder(p: CockpitPalette, pressed: Boolean) {
    val r = CornerRadius(8f * density)
    drawRoundRect(if (pressed) p.green.copy(alpha = 0.18f) else p.face, cornerRadius = r)
    drawRoundRect(p.screwLine, cornerRadius = r, style = Stroke(1.5f * density))
    var y = 8f * density
    while (y < size.height - 8f * density) {
        drawRoundRect(p.rim, Offset(6f * density, y), Size(size.width - 12f * density, 3f * density), CornerRadius(1.5f * density))
        y += 9f * density
    }
}

fun DrawScope.cockpitGearCell(p: CockpitPalette, measurer: TextMeasurer, label: String, selected: Boolean, textPx: Float) {
    drawRoundRect(Color.Black, cornerRadius = CornerRadius(4f * density))
    val inset = 3f * density
    drawRoundRect(if (selected) Color(0xFF0E3A20) else Color(0xFF151719), Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2), CornerRadius(3f * density))
    kText(measurer, label, center, textPx, if (selected) p.green else Color(0xFF3A4A40))
}

fun DrawScope.cockpitStepKey(p: CockpitPalette, plus: Boolean, enabled: Boolean) {
    val r = size.minDimension / 2f - 1f * density
    drawCircle(p.face, r, center)
    drawCircle(p.screwLine, r, center, style = Stroke(1.5f * density))
    val col = if (enabled) p.text else p.muted
    val s = r * 0.47f
    drawLine(col, Offset(center.x - s, center.y), Offset(center.x + s, center.y), 3f * density, cap = StrokeCap.Round)
    if (plus) drawLine(col, Offset(center.x, center.y - s), Offset(center.x, center.y + s), 3f * density, cap = StrokeCap.Round)
}

fun DrawScope.cockpitAirspeed(p: CockpitPalette, measurer: TextMeasurer, value: Float, number: String, unitLabel: String) {
    val u = size.minDimension / 116f
    val c = center
    drawCircle(p.panel, 57f * u, c)
    drawCircle(Color.Black, 51f * u, c)
    val r = 44f * u
    val tl = Offset(c.x - r, c.y - r)
    val sz = Size(r * 2, r * 2)
    drawArc(Color.White, 135f, 0.3f * 270f, false, tl, sz, style = Stroke(4f * u))
    drawArc(p.green, 135f + 0.3f * 270f, 0.55f * 270f, false, tl, sz, style = Stroke(4f * u))
    drawArc(p.amber, 135f + 0.85f * 270f, 0.15f * 270f, false, tl, sz, style = Stroke(4f * u))
    for (i in 0..20) {
        val a = Math.toRadians(135.0 + i * 13.5)
        val inner = if (i % 2 == 0) 42f else 46f
        drawLine(Color.White, Offset(c.x + 50f * u * cos(a).toFloat(), c.y + 50f * u * sin(a).toFloat()), Offset(c.x + inner * u * cos(a).toFloat(), c.y + inner * u * sin(a).toFloat()), 1.2f * u)
    }
    val na = Math.toRadians(135.0 + value.coerceIn(0f, 1f) * 270.0)
    drawLine(Color.White, c, Offset(c.x + 40f * u * cos(na).toFloat(), c.y + 40f * u * sin(na).toFloat()), 3f * u, cap = StrokeCap.Round)
    drawCircle(Color.White, 4f * u, c)
    drawRoundRect(Color(0xFF0A0B0C), Offset(c.x - 22f * u, c.y + 12f * u), Size(44f * u, 18f * u), CornerRadius(2f * u))
    drawRoundRect(Color(0xFF3A3F44), Offset(c.x - 22f * u, c.y + 12f * u), Size(44f * u, 18f * u), CornerRadius(2f * u), style = Stroke(1f * u))
    kText(measurer, number, Offset(c.x, c.y + 21f * u), 12f * u, p.green)
    kText(measurer, unitLabel, Offset(c.x, c.y - 24f * u), 7f * u, Color(0xFF9AA3A0), mono = false)
}

fun DrawScope.cockpitEicas(p: CockpitPalette, measurer: TextMeasurer, level: Int, low: Boolean) {
    val u = size.width / 152f
    val col = if (low) p.amber else p.green
    drawRoundRect(Color.Black, Offset(u, u), Size(150f * u, size.height - 2f * u), CornerRadius(6f * u))
    drawRoundRect(Color(0xFF3A3F44), Offset(u, u), Size(150f * u, size.height - 2f * u), CornerRadius(6f * u), style = Stroke(1f * u))
    val bat = measurer.measure("BAT", TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = (10f * u).toSp(), color = p.cyan))
    drawText(bat, topLeft = Offset(12f * u, 18f * u - bat.size.height / 2f))
    val pct = measurer.measure("$level%", TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = (14f * u).toSp(), color = col))
    drawText(pct, topLeft = Offset(140f * u - pct.size.width, 18f * u - pct.size.height / 2f))
    drawRect(Color(0xFF151719), Offset(12f * u, 32f * u), Size(128f * u, 8f * u))
    drawRect(col, Offset(12f * u, 32f * u), Size(128f * u * level.coerceIn(0, 100) / 100f, 8f * u))
}

fun DrawScope.cockpitAdi(p: CockpitPalette, measurer: TextMeasurer, label: String, angle: Int, over: Boolean, roll: Boolean) {
    val u = size.width / 72f
    val c = Offset(36f * u, 36f * u)
    drawRoundRect(p.panel, Offset(u, u), Size(70f * u, 70f * u), CornerRadius(12f * u))
    val window = Path().apply { addRoundRect(RoundRect(8f * u, 8f * u, 64f * u, 64f * u, CornerRadius(10f * u))) }
    clipPath(window) {
        val shift = if (roll) 0f else (angle.coerceIn(-45, 45) / 45f) * 24f * u
        rotate(if (roll) -angle.toFloat() else 0f, c) {
            translate(top = shift) {
                drawRect(if (over) Color(0xFF8A2020) else Color(0xFF2A6FC2), Offset(-40f * u, -80f * u), Size(152f * u, 116f * u))
                drawRect(if (over) Color(0xFF4A1010) else Color(0xFF8A5A2A), Offset(-40f * u, 36f * u), Size(152f * u, 116f * u))
                drawLine(Color.White, Offset(-40f * u, 36f * u), Offset(112f * u, 36f * u), 1.5f * u)
                listOf(-12f to 16f, -6f to 8f, 6f to 8f, 12f to 16f).forEach { (dy, ww) ->
                    drawLine(Color.White, Offset(c.x - ww / 2f * u, c.y + dy * u), Offset(c.x + ww / 2f * u, c.y + dy * u), 1f * u)
                }
            }
        }
    }
    drawLine(p.amber, Offset(18f * u, c.y), Offset(28f * u, c.y), 2.5f * u)
    drawLine(p.amber, Offset(44f * u, c.y), Offset(54f * u, c.y), 2.5f * u)
    drawCircle(p.amber, 2f * u, c)
    kText(measurer, label, Offset(c.x, 18f * u), 7f * u, Color.White, mono = false)
    kText(measurer, "$angle°", Offset(c.x, 58f * u), 11f * u, Color.White)
    if (over) drawRoundRect(p.red, Offset(u, u), Size(70f * u, 70f * u), CornerRadius(12f * u), style = Stroke(2f * u))
}
