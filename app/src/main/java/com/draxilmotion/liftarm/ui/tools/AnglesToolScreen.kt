package com.draxilmotion.liftarm.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.design.LabeledSlider
import com.draxilmotion.liftarm.ui.design.LiftCard
import com.draxilmotion.liftarm.ui.design.LiftSwitch
import com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace
import com.draxilmotion.liftarm.ui.design.SegmentedTabs
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private val exactColor = Color(0xFF1196D1)
private val nearColor = Color(0xFFF2B705)
private val halfColor = Color(0xFF9AA0A6)

private enum class Fit { NONE, EXACT, NEAR, HALF }

private fun fitOf(d: Double, tol: Double, half: Boolean): Fit {
    val err = abs(d - d.roundToInt())
    return when {
        err < 1e-6 -> Fit.EXACT
        err <= tol -> Fit.NEAR
        half && abs(d * 2 - (d * 2).roundToInt()) <= tol * 2 -> Fit.HALF
        else -> Fit.NONE
    }
}

private fun fmt(v: Double, digits: Int = 2) = String.format(Locale.US, "%.${digits}f", v)

private val integerTriangles = listOf(Triple(4, 5, 6), Triple(7, 9, 11), Triple(10, 13, 16), Triple(6, 13, 14), Triple(9, 16, 18))

private fun angleOpposite(a: Int, b: Int, c: Int) = Math.toDegrees(acos((a * a + b * b - c * c).toDouble() / (2.0 * a * b)))

@Composable
fun AnglesToolScreen(onBack: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var technic by rememberSaveable { mutableStateOf(true) }
    ToolPage(stringResource(R.string.tools_angles), onBack) {
        SegmentedTabs(
            listOf(stringResource(R.string.angles_tab_grid), stringResource(R.string.angles_tab_angles)),
            tab, { tab = it },
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp + LocalBottomBarSpace.current),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SegmentedTabs(listOf(stringResource(R.string.angles_technic), stringResource(R.string.angles_system)), if (technic) 0 else 1, { technic = it == 0 })
            if (tab == 0) GridTab(technic) else AnglesTab(technic)
        }
    }
}

@Composable
private fun Legend(half: Boolean) {
    val c = LiftTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        listOfNotNull(
            exactColor to R.string.angles_exact,
            nearColor to R.string.angles_near,
            if (half) halfColor to R.string.angles_half else null
        ).forEach { (dot, label) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(dot))
                Text(stringResource(label), style = LiftTheme.type.caption, color = c.muted)
            }
        }
    }
}

private fun DrawScope.peg(center: Offset, r: Float, color: Color, technic: Boolean, hole: Color) {
    drawCircle(color, r, center)
    if (technic) drawCircle(hole, r * 0.55f, center)
}

@Composable
private fun ColumnScope.GridTab(technic: Boolean) {
    val c = LiftTheme.colors
    var size by rememberSaveable { mutableIntStateOf(15) }
    var tol by rememberSaveable { mutableFloatStateOf(0.05f) }
    var half by rememberSaveable { mutableStateOf(true) }
    var selected by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val accent = LiftTheme.accent
    val plate = c.card2
    val bg = c.card

    Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(LiftShapes.card).background(bg)) {
        Canvas(
            Modifier.fillMaxSize().padding(8.dp).pointerInput(size) {
                detectTapGestures { p ->
                    val cell = this.size.width.toFloat() / (size + 1)
                    val x = (p.x / cell - 0.5f).roundToInt().coerceIn(0, size)
                    val y = (p.y / cell - 0.5f).roundToInt().coerceIn(0, size)
                    selected = if (x == 0 && y == 0) null else x to y
                }
            }
        ) {
            val cell = this.size.width / (size + 1)
            fun pos(x: Int, y: Int) = Offset((x + 0.5f) * cell, (y + 0.5f) * cell)
            val r = cell * 0.36f
            drawLine(accent.copy(alpha = 0.55f), pos(0, 0), pos(size, 0), cell * 0.8f, StrokeCap.Round)
            drawLine(accent.copy(alpha = 0.55f), pos(0, 0), pos(0, size), cell * 0.8f, StrokeCap.Round)
            for (y in 0..size) for (x in 0..size) {
                val color = if (x == 0 || y == 0) plate else when (fitOf(sqrt((x * x + y * y).toDouble()), tol.toDouble(), half)) {
                    Fit.EXACT -> exactColor
                    Fit.NEAR -> nearColor
                    Fit.HALF -> halfColor
                    Fit.NONE -> plate
                }
                peg(pos(x, y), r, color, technic, bg)
            }
            selected?.let { (x, y) ->
                drawLine(accent, pos(0, 0), pos(x, y), cell * 0.8f, StrokeCap.Round)
                drawCircle(Color.White, r * 0.9f, pos(x, y), style = Stroke(cell * 0.12f))
            }
        }
    }
    Legend(half)
    selected?.let { (x, y) ->
        val d = sqrt((x * x + y * y).toDouble())
        val n = d.roundToInt()
        val angle = Math.toDegrees(atan2(y.toDouble(), x.toDouble()))
        LiftCard(Modifier.fillMaxWidth(), padding = 16.dp) {
            Text(stringResource(R.string.angles_point, x, y), style = LiftTheme.type.heading, color = c.text)
            Text(stringResource(R.string.angles_distance, fmt(d)), style = LiftTheme.type.body, color = c.text, modifier = Modifier.padding(top = 6.dp))
            Text(stringResource(R.string.angles_beam, n, n + 1, fmt(abs(d - n))), style = LiftTheme.type.caption, color = c.muted)
            Text(stringResource(R.string.angles_angle, fmt(angle, 1), fmt(90 - angle, 1)), style = LiftTheme.type.caption, color = c.muted)
        }
    }
    LabeledSlider(stringResource(R.string.angles_size), "$size", size.toFloat(), { size = it.roundToInt() }, valueRange = 6f..30f, steps = 23)
    LabeledSlider(stringResource(R.string.angles_tolerance), fmt(tol.toDouble()), tol, { tol = (it * 100).roundToInt() / 100f }, valueRange = 0f..0.15f)
    LiftCard(Modifier.fillMaxWidth(), onClick = { half = !half }, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.angles_half_stud), style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                Text(stringResource(R.string.angles_half_stud_sub), style = LiftTheme.type.caption, color = c.muted)
            }
            LiftSwitch(half, { half = it })
        }
    }
    Text(stringResource(R.string.angles_grid_hint), style = LiftTheme.type.caption, color = c.muted)
}

private data class AngleFit(val a: Int, val b: Int, val c: Int, val err: Double)

@Composable
private fun ColumnScope.AnglesTab(technic: Boolean) {
    val c = LiftTheme.colors
    var angle by rememberSaveable { mutableFloatStateOf(45f) }
    var size by rememberSaveable { mutableIntStateOf(15) }
    var tol by rememberSaveable { mutableFloatStateOf(0.05f) }
    var selected by remember { mutableStateOf<AngleFit?>(null) }
    val accent = LiftTheme.accent
    val plate = c.card2
    val bg = c.card

    val fits = remember(angle, size, tol) {
        val cosT = cos(Math.toRadians(angle.toDouble()))
        val list = mutableListOf<AngleFit>()
        for (a in 1..size) for (b in a..size) {
            val d = sqrt(a * a + b * b - 2.0 * a * b * cosT)
            val n = d.roundToInt()
            val err = abs(d - n)
            if (n >= 1 && err <= tol + 1e-9) list.add(AngleFit(a, b, n, err))
        }
        list.sortedWith(compareBy({ it.err > 1e-6 }, { it.a + it.b }))
    }
    val current = selected?.takeIf { it in fits }

    Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(LiftShapes.card).background(bg)) {
        Canvas(Modifier.fillMaxSize().padding(12.dp)) {
            val t = Math.toRadians(angle.toDouble())
            val dirX = cos(t).toFloat()
            val dirY = sin(t).toFloat()
            val minX = min(0f, dirX * size)
            val maxX = max(size.toFloat(), dirX * size)
            val maxY = dirY * size
            val span = max(maxX - minX, maxY).coerceAtLeast(1f)
            val unit = min(this.size.width, this.size.height) / (span + 1f)
            val origin = Offset((-minX + 0.5f) * unit, 0.5f * unit)
            fun ray1(i: Int) = origin + Offset(i * unit, 0f)
            fun ray2(i: Int) = origin + Offset(dirX * i * unit, dirY * i * unit)
            val r = unit * 0.34f
            fits.forEach { f -> drawLine(c.muted.copy(alpha = 0.18f), ray1(f.a), ray2(f.b), unit * 0.25f, StrokeCap.Round) }
            drawLine(accent.copy(alpha = 0.55f), ray1(0), ray1(size), unit * 0.8f, StrokeCap.Round)
            drawLine(accent.copy(alpha = 0.55f), ray2(0), ray2(size), unit * 0.8f, StrokeCap.Round)
            for (i in 0..size) {
                peg(ray1(i), r, plate, technic, bg)
                peg(ray2(i), r, plate, technic, bg)
            }
            fits.forEach { f ->
                val col = if (f.err < 1e-6) exactColor else nearColor
                peg(ray1(f.a), r, col, technic, bg)
                peg(ray2(f.b), r, col, technic, bg)
            }
            current?.let { f -> drawLine(Color.White.copy(alpha = 0.9f), ray1(f.a), ray2(f.b), unit * 0.7f, StrokeCap.Round) }
        }
    }
    Legend(false)
    LabeledSlider(stringResource(R.string.angles_angle_label), "${angle.roundToInt()}°", angle, { angle = it.roundToInt().toFloat() }, valueRange = 10f..170f)
    LabeledSlider(stringResource(R.string.angles_size), "$size", size.toFloat(), { size = it.roundToInt() }, valueRange = 4f..30f, steps = 25)
    LabeledSlider(stringResource(R.string.angles_tolerance), fmt(tol.toDouble()), tol, { tol = (it * 100).roundToInt() / 100f }, valueRange = 0f..0.15f)

    Text(
        if (fits.isEmpty()) stringResource(R.string.angles_no_fits) else stringResource(R.string.angles_fits_count, fits.size),
        style = LiftTheme.type.heading, color = c.text
    )
    fits.take(60).forEach { f ->
        val isSel = f == current
        LiftCard(Modifier.fillMaxWidth(), onClick = { selected = if (isSel) null else f }, padding = 12.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(if (f.err < 1e-6) exactColor else nearColor))
                Text(
                    stringResource(R.string.angles_fit_line, f.a, f.b, f.c),
                    style = LiftTheme.type.body.copy(fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold),
                    color = if (isSel) LiftTheme.accentInk else c.text,
                    modifier = Modifier.weight(1f).padding(start = 10.dp)
                )
                Text("±${fmt(f.err)}", style = LiftTheme.type.caption, color = c.muted)
            }
        }
    }

    Text(stringResource(R.string.angles_triangles), style = LiftTheme.type.heading, color = c.text, modifier = Modifier.padding(top = 8.dp))
    Text(stringResource(R.string.angles_triangles_sub), style = LiftTheme.type.caption, color = c.muted)
    integerTriangles.forEach { (a, b, cc) ->
        val angles = listOf(angleOpposite(b, cc, a), angleOpposite(a, cc, b), angleOpposite(a, b, cc))
        LiftCard(Modifier.fillMaxWidth(), padding = 12.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$a × $b × $cc", style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text, modifier = Modifier.weight(1f))
                Text(angles.joinToString(" · ") { "${fmt(it, 1)}°" }, style = LiftTheme.type.caption, color = c.muted)
            }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                angles.forEach { deg ->
                    Text(
                        "${deg.roundToInt()}°",
                        style = LiftTheme.type.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = LiftTheme.accentInk,
                        modifier = Modifier.clip(LiftShapes.pill).background(c.card2).clickable { angle = deg.roundToInt().toFloat() }.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
