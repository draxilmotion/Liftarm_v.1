package com.draxilmotion.liftarm.ui.tools

import android.content.Context
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.data.LegoGear
import com.draxilmotion.liftarm.data.standardGears
import com.draxilmotion.liftarm.data.measuredMotors
import com.draxilmotion.liftarm.ui.design.LiftCard
import com.draxilmotion.liftarm.ui.label
import com.draxilmotion.liftarm.ui.design.LiftDialog
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.LiftMotion
import com.draxilmotion.liftarm.ui.design.LiftSwitch
import com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace
import com.draxilmotion.liftarm.ui.design.PillButton
import com.draxilmotion.liftarm.ui.design.PillStyle
import com.draxilmotion.liftarm.ui.design.RoundIconButton
import com.draxilmotion.liftarm.ui.design.SectionLabel
import com.draxilmotion.liftarm.ui.design.SegmentedTabs
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

data class GearPair(
    val id: Long,
    var driver: LegoGear,
    var follower: LegoGear
)

@Composable
fun GearsToolScreen(onBack: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val context = LocalContext.current
    val allGears = remember { mutableStateListOf<LegoGear>().apply { addAll(standardGears); addAll(loadCustomGears(context)) } }
    ToolPage(stringResource(R.string.tools_gears), onBack) {
        SegmentedTabs(
            listOf(stringResource(R.string.gears_tab_calc), stringResource(R.string.gears_tab_planetary), stringResource(R.string.gears_tab_custom), stringResource(R.string.gears_tab_coupler)),
            tab, { tab = it },
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Crossfade(targetState = tab, animationSpec = tween(LiftMotion.FAST), label = "gearsTab") { t ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp + LocalBottomBarSpace.current),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (t) {
                    0 -> CalculatorTab(allGears)
                    1 -> PlanetaryTab(allGears)
                    2 -> CustomTab(allGears)
                    else -> CouplerTab(allGears)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.CalculatorTab(gears: List<LegoGear>) {
    var nextId by remember { mutableLongStateOf(1L) }
    val start = gears.firstOrNull { it.teeth == 16 } ?: gears[0]
    val end = gears.firstOrNull { it.teeth == 24 } ?: gears[0]
    val pairs = remember { mutableStateListOf(GearPair(0L, start, end)) }
    var planetary by remember { mutableStateOf(false) }

    pairs.forEachIndexed { index, pair ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = if (index == 0) 0.dp else 8.dp)) {
            Text(stringResource(R.string.gears_stage, index + 1), style = LiftTheme.type.heading, color = LiftTheme.colors.text, modifier = Modifier.weight(1f))
            if (pairs.size > 1) {
                Box(Modifier.size(36.dp).clip(CircleShape).clickable { pairs.removeAt(index) }, contentAlignment = Alignment.Center) {
                    Icon(LiftIcons.X, contentDescription = stringResource(R.string.gears_remove_stage), tint = LiftTheme.colors.muted, modifier = Modifier.size(18.dp))
                }
            }
        }
        GearPicker(stringResource(R.string.gears_driver), pair.driver, gears) { pairs[index] = pairs[index].copy(driver = it) }
        GearPicker(stringResource(R.string.gears_follower), pair.follower, gears) { pairs[index] = pairs[index].copy(follower = it) }
    }

    OutlinePill(stringResource(R.string.gears_add_pair)) { pairs.add(GearPair(nextId++, start, end)) }

    LiftCard(Modifier.fillMaxWidth(), onClick = { planetary = !planetary }, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.gears_planetary_hub), style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = LiftTheme.colors.text)
                Text(stringResource(R.string.gears_planetary_hub_sub), style = LiftTheme.type.caption, color = LiftTheme.colors.muted)
            }
            LiftSwitch(planetary, { planetary = it })
        }
    }

    var total = pairs.fold(1.0) { acc, p -> acc * (p.follower.teeth.toDouble() / p.driver.teeth.toDouble()) }
    if (planetary) total *= 5.4
    RatioResult(stringResource(R.string.gears_combined), total, withTorque = true)
    DriveSpeedCard(total)
}

@Composable
private fun ColumnScope.PlanetaryTab(gears: List<LegoGear>) {
    var sun by remember { mutableStateOf(gears.firstOrNull { it.teeth == 12 } ?: gears[0]) }
    var ring by remember { mutableStateOf(gears.firstOrNull { it.teeth == 20 } ?: gears[0]) }
    var fixed by remember { mutableStateOf("Ring") }
    val c = LiftTheme.colors

    Box(Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 260.dp).clip(LiftShapes.card).background(c.picturePlate), contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.render_planetary), contentDescription = stringResource(R.string.gears_planetary_picture), contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().padding(12.dp))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        listOf(
            androidx.compose.ui.graphics.Color(0xFF1B1B1B) to R.string.gears_legend_sun,
            androidx.compose.ui.graphics.Color(0xFF1E3A8A) to R.string.gears_legend_planets,
            androidx.compose.ui.graphics.Color(0xFF8A8D91) to R.string.gears_legend_ring
        ).forEach { (dot, label) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(10.dp).clip(androidx.compose.foundation.shape.CircleShape).background(dot).border(1.dp, c.rim, androidx.compose.foundation.shape.CircleShape))
                Text(stringResource(label), style = LiftTheme.type.caption, color = c.muted)
            }
        }
    }
    GearPicker(stringResource(R.string.gears_sun), sun, gears) { sun = it }
    GearPicker(stringResource(R.string.gears_ring), ring, gears) { ring = it }
    SectionLabel(stringResource(R.string.gears_stationary), Modifier.padding(top = 4.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Ring" to R.string.gears_fixed_ring, "Sun" to R.string.gears_fixed_sun, "Carrier" to R.string.gears_fixed_carrier).forEach { (key, label) ->
            PillButton(
                stringResource(label), { fixed = key },
                style = if (fixed == key) PillStyle.Primary else PillStyle.Secondary,
                modifier = Modifier.weight(1f), height = 44.dp
            )
        }
    }
    val zs = sun.teeth.toDouble()
    val zr = ring.teeth.toDouble()
    val ratio = when (fixed) {
        "Ring" -> zr / zs + 1.0
        "Sun" -> zs / zr + 1.0
        else -> zr / zs
    }
    RatioResult(stringResource(R.string.gears_resulting), ratio, withTorque = false, reversed = fixed == "Carrier")
}

private const val CUSTOM_GEARS_PREFS = "gear_prefs"
private const val CUSTOM_GEARS_KEY = "custom_gears"

private fun customGear(teeth: Int) = LegoGear(name = "$teeth tooth (Custom)", teeth = teeth, imageRes = R.drawable.ic_gear_custom)

private fun LegoGear.isCustom() = name.endsWith("(Custom)")

private fun loadCustomGears(context: Context): List<LegoGear> =
    context.getSharedPreferences(CUSTOM_GEARS_PREFS, Context.MODE_PRIVATE)
        .getString(CUSTOM_GEARS_KEY, "").orEmpty()
        .split(',').mapNotNull { it.trim().toIntOrNull()?.takeIf { n -> n > 0 } }
        .distinct().map(::customGear)

private fun saveCustomGears(context: Context, gears: List<LegoGear>) {
    context.getSharedPreferences(CUSTOM_GEARS_PREFS, Context.MODE_PRIVATE).edit()
        .putString(CUSTOM_GEARS_KEY, gears.filter { it.isCustom() }.joinToString(",") { it.teeth.toString() })
        .apply()
}

@Composable
private fun TeethField(value: String, onValueChange: (String) -> Unit) {
    val c = LiftTheme.colors
    BasicTextField(
        value = value,
        onValueChange = { if (it.all(Char::isDigit) && it.length <= 4) onValueChange(it) },
        singleLine = true,
        textStyle = LiftTheme.type.body.copy(color = c.text),
        cursorBrush = SolidColor(LiftTheme.accent),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth().height(52.dp).clip(LiftShapes.pill).background(c.card2).padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(stringResource(R.string.gears_teeth_hint), style = LiftTheme.type.body, color = c.muted)
                inner()
            }
        }
    )
}

@Composable
private fun ColumnScope.CustomTab(gears: MutableList<LegoGear>) {
    val c = LiftTheme.colors
    val context = LocalContext.current
    var teeth by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<LegoGear?>(null) }
    var deleting by remember { mutableStateOf<LegoGear?>(null) }
    val customs = gears.filter { it.isCustom() }

    fun tryPut(n: Int?, replacing: LegoGear?): Boolean {
        if (n == null || n <= 0) {
            com.draxilmotion.liftarm.ui.design.LiftNotice.show(context.getString(R.string.gears_custom_invalid), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.ERROR)
            return false
        }
        if (gears.any { it.isCustom() && it.teeth == n && it != replacing }) {
            com.draxilmotion.liftarm.ui.design.LiftNotice.show(context.getString(R.string.gears_custom_exists, n), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.WARNING)
            return false
        }
        val index = replacing?.let { gears.indexOf(it) } ?: -1
        if (index >= 0) gears[index] = customGear(n) else gears.add(customGear(n))
        saveCustomGears(context, gears)
        return true
    }

    LiftCard(Modifier.fillMaxWidth(), padding = 18.dp) {
        Text(stringResource(R.string.gears_custom_title), style = LiftTheme.type.heading, color = c.text)
        Spacer(Modifier.height(12.dp))
        TeethField(teeth) { teeth = it }
        Spacer(Modifier.height(12.dp))
        PillButton(stringResource(R.string.gears_custom_add), {
            val n = teeth.toIntOrNull()
            if (tryPut(n, null)) {
                teeth = ""
                com.draxilmotion.liftarm.ui.design.LiftNotice.show(context.getString(R.string.gears_custom_added, n), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.SUCCESS)
            }
        }, icon = LiftIcons.Plus, modifier = Modifier.fillMaxWidth(), height = 52.dp)
    }
    Text(stringResource(R.string.gears_custom_note), style = LiftTheme.type.caption, color = c.muted, modifier = Modifier.padding(horizontal = 4.dp))

    if (customs.isNotEmpty()) {
        SectionLabel(stringResource(R.string.gears_custom_list), Modifier.padding(top = 4.dp))
        customs.forEach { g ->
            LiftCard(Modifier.fillMaxWidth(), padding = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GearThumb(g, 44)
                    Text(g.label(), style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text, modifier = Modifier.weight(1f))
                    RoundIconButton(LiftIcons.Pencil, contentDescription = stringResource(R.string.gears_custom_edit), onClick = { editing = g }, size = 40.dp)
                    RoundIconButton(LiftIcons.Trash, contentDescription = stringResource(R.string.gears_custom_delete), onClick = { deleting = g }, size = 40.dp, tint = c.error)
                }
            }
        }
    }

    deleting?.let { g ->
        LiftDialog(title = stringResource(R.string.gears_custom_delete), onDismiss = { deleting = null }) {
            Text(stringResource(R.string.gears_custom_delete_confirm, g.teeth), style = LiftTheme.type.body, color = c.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton(stringResource(R.string.gears_custom_cancel), { deleting = null }, style = PillStyle.Secondary, modifier = Modifier.weight(1f), height = 48.dp)
                PillButton(stringResource(R.string.gears_custom_delete_action), {
                    gears.remove(g)
                    saveCustomGears(context, gears)
                    deleting = null
                }, style = PillStyle.Danger, icon = LiftIcons.Trash, modifier = Modifier.weight(1f), height = 48.dp)
            }
        }
    }

    editing?.let { g ->
        var value by remember(g) { mutableStateOf(g.teeth.toString()) }
        LiftDialog(title = stringResource(R.string.gears_custom_edit), onDismiss = { editing = null }) {
            TeethField(value) { value = it }
            PillButton(stringResource(R.string.gears_custom_save), {
                if (tryPut(value.toIntOrNull(), g)) editing = null
            }, modifier = Modifier.fillMaxWidth(), height = 48.dp)
        }
    }
}

@Composable
private fun ColumnScope.CouplerTab(gears: List<LegoGear>) {
    val c = LiftTheme.colors
    var beams by rememberSaveable { mutableStateOf(true) }
    var sx by rememberSaveable { mutableIntStateOf(1) }
    var sy by rememberSaveable { mutableIntStateOf(0) }
    val dx = abs(sx)
    val dy = abs(sy)

    val matches = remember(dx, dy, beams, gears.size) {
        val combos = if (beams) com.draxilmotion.liftarm.ui.liftarmCombos[Pair(maxOf(dx, dy), minOf(dx, dy))]
        else com.draxilmotion.liftarm.ui.brickCombos[Pair(dx, dy)]
        val allowed = gears.filter { g ->
            if (g.isCustom()) return@filter true
            if (g.teeth in setOf(1, 4, 9, 22, 60, 140)) return@filter false
            when (g.teeth) {
                14 -> g.imageRes == R.drawable.render_gear_14_c
                8 -> !g.name.contains("Variant") && !g.name.contains("8b")
                28 -> g.imageRes == R.drawable.render_gear_28_b
                else -> true
            }
        }
        combos.orEmpty().mapNotNull { (t1, t2) ->
            val g1 = allowed.find { it.teeth == t1 }
            val g2 = allowed.find { it.teeth == t2 }
            if (g1 != null && g2 != null) g1 to g2 else null
        }
    }
    val distance = if (beams) sqrt((dx * dx + dy * dy).toDouble()) else sqrt(dx.toDouble() * dx + (dy * 1.2) * (dy * 1.2))

    SegmentedTabs(listOf(stringResource(R.string.gears_beams), stringResource(R.string.gears_bricks)), if (beams) 0 else 1, { beams = it == 0 })
    HoleGrid(beams, sx, sy) { x, y -> sx = x; sy = y }
    Text(
        String.format(Locale.US, stringResource(R.string.gears_stud_distance), distance),
        style = LiftTheme.type.heading, color = c.text, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
    )
    SectionLabel(
        if (matches.isEmpty()) stringResource(R.string.gears_no_combos_title)
        else androidx.compose.ui.res.pluralStringResource(R.plurals.gears_combos, matches.size, matches.size)
    )
    if (matches.isEmpty()) {
        Text(stringResource(R.string.gears_no_combos), style = LiftTheme.type.body, color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))
    }
    matches.forEach { (g1, g2) -> CouplerResult(g1, g2) }
}

@Composable
private fun HoleGrid(beams: Boolean, sx: Int, sy: Int, onPick: (Int, Int) -> Unit) {
    val c = LiftTheme.colors
    val plate = LiftTheme.accent.copy(alpha = if (c.isDark) 0.55f else 0.75f)

    val hole = c.bg
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.clip(LiftShapes.card).background(c.card).border(1.dp, c.rim, LiftShapes.card).padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!beams) {
                Row(Modifier.width((6 * 40 + 8).dp).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    repeat(7) { Box(Modifier.size(width = 16.dp, height = 5.dp).clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp)).background(plate)) }
                }
            }
            Column(
                Modifier.then(if (beams) Modifier else Modifier.clip(RoundedCornerShape(6.dp)).background(plate).padding(vertical = 4.dp, horizontal = 4.dp)),
                verticalArrangement = Arrangement.spacedBy(if (beams) 4.dp else 0.dp)
            ) {
                for (y in 0 until 6) {
                    Row(
                        Modifier.then(if (beams) Modifier.clip(LiftShapes.pill).background(plate).padding(horizontal = 4.dp) else Modifier)
                            .height(if (beams) 40.dp else 44.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (x in 0 until 6) {
                            val isInput = x == 0 && y == 0
                            val isOutput = x == sx && y == sy
                            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                Box(
                                    Modifier.size(28.dp).clip(CircleShape)
                                        .background(when { isInput -> c.error; isOutput -> LiftTheme.accent; else -> hole })
                                        .then(if (isOutput) Modifier.border(2.dp, Color.White, CircleShape) else Modifier)
                                        .clickable(enabled = !isInput) { onPick(x, y) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isInput || isOutput) Text(
                                        if (isInput) "I" else "O",
                                        style = LiftTheme.type.caption.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                        color = if (isInput) Color.White else c.onAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CouplerResult(driver: LegoGear, follower: LegoGear) {
    val c = LiftTheme.colors
    val ratio = follower.teeth.toDouble() / driver.teeth.toDouble()
    LiftCard(Modifier.fillMaxWidth(), padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GearThumb(driver, 44)
            Text(driver.label(), style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text, modifier = Modifier.weight(1f).padding(start = 10.dp))
            Icon(LiftIcons.Plus, contentDescription = null, tint = c.muted, modifier = Modifier.size(16.dp))
            Text(follower.label(), style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text, textAlign = TextAlign.End, modifier = Modifier.weight(1f).padding(end = 10.dp))
            GearThumb(follower, 44)
        }
        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp).height(1.dp).background(c.rim))
        Text(stringResource(R.string.gears_ratio_line, formatRatio(ratio)), style = LiftTheme.type.heading, color = c.text, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(stringResource(kindOf(ratio)), style = LiftTheme.type.caption, color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

internal fun formatRatio(ratio: Double): String {
    fun n(v: Double) = String.format(Locale.US, "%.3f", v).trimEnd('0').trimEnd('.')
    return if (ratio >= 1.0) "${n(ratio)} : 1" else "1 : ${n(1.0 / ratio)}"
}

private val driveVoltages = listOf(7.2, 7.4, 9.0, 12.0)
private val wheelPresets = listOf(43.2, 56.0, 68.8, 81.6, 94.3, 107.0)

@Composable
private fun DriveSpeedCard(ratio: Double) {
    val c = LiftTheme.colors
    var motor by remember { mutableStateOf(measuredMotors.first()) }
    var count by rememberSaveable { mutableIntStateOf(1) }
    var volts by rememberSaveable { mutableStateOf(9.0) }
    var wheelInput by rememberSaveable { mutableStateOf("81.6") }
    var open by remember { mutableStateOf(false) }
    val wheel = wheelInput.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 } ?: 0.0
    val rpm = (motor.rpm ?: 0) * volts / 9.0 / ratio
    val kmh = rpm * Math.PI * wheel * 60.0 / 1_000_000.0
    val torque = (motor.torque ?: 0.0) * count * ratio

    LiftCard(Modifier.fillMaxWidth(), padding = 16.dp) {
        Text(stringResource(R.string.gears_drive_title), style = LiftTheme.type.heading, color = c.text)
        Text(stringResource(R.string.gears_drive_hint), style = LiftTheme.type.caption, color = c.muted, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
        SectionLabel(stringResource(R.string.gears_drive_motor))
        Box(Modifier.padding(top = 6.dp)) {
            Row(
                Modifier.fillMaxWidth().clip(LiftShapes.small).background(c.card2).clickable { open = true }.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(40.dp).clip(LiftShapes.small).background(c.picturePlate), contentAlignment = Alignment.Center) {
                    motor.imageRes?.let { Image(painterResource(it), contentDescription = motor.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(3.dp)) }
                }
                Text(motor.name, style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text, modifier = Modifier.weight(1f).padding(start = 10.dp))
                Icon(LiftIcons.Down, contentDescription = null, tint = c.muted, modifier = Modifier.size(20.dp))
            }
            DropdownMenu(
                expanded = open, onDismissRequest = { open = false },
                shape = RoundedCornerShape(20.dp), containerColor = c.card,
                modifier = Modifier.width(280.dp).heightIn(max = 380.dp)
            ) {
                measuredMotors.forEach { m ->
                    DropdownMenuItem(
                        text = { Text(m.name, style = LiftTheme.type.body, color = c.text) },
                        trailingIcon = { if (m == motor) Icon(LiftIcons.Check, null, tint = LiftTheme.accentInk, modifier = Modifier.size(18.dp)) },
                        onClick = { motor = m; open = false }
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.gears_drive_count), style = LiftTheme.type.body, color = c.text, modifier = Modifier.weight(1f))
            com.draxilmotion.liftarm.ui.design.StepperPill(count, { if (count > 1) count-- }, { if (count < 8) count++ }, minusEnabled = count > 1)
        }
        SectionLabel(stringResource(R.string.gears_drive_voltage), Modifier.padding(top = 12.dp))
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            driveVoltages.forEach { v ->
                PillButton(String.format(Locale.US, "%.1f V", v), { volts = v }, style = if (volts == v) PillStyle.Primary else PillStyle.Secondary, height = 36.dp, modifier = Modifier.weight(1f))
            }
        }
        SectionLabel(stringResource(R.string.gears_drive_wheel), Modifier.padding(top = 12.dp))
        BasicTextField(
            value = wheelInput, onValueChange = { wheelInput = it }, singleLine = true,
            textStyle = LiftTheme.type.body.copy(color = c.text),
            cursorBrush = SolidColor(LiftTheme.accent),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            decorationBox = { inner ->
                Box(
                    Modifier.fillMaxWidth().height(44.dp).clip(LiftShapes.pill).background(c.card2)
                        .border(1.dp, LiftTheme.accent.copy(alpha = 0.5f), LiftShapes.pill).padding(horizontal = 18.dp),
                    contentAlignment = Alignment.CenterStart
                ) { inner() }
            }
        )
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            wheelPresets.forEach { d ->
                val label = String.format(Locale.US, "%.1f", d).removeSuffix(".0")
                Box(
                    Modifier.weight(1f).height(30.dp).clip(LiftShapes.pill).background(if (wheel == d) LiftTheme.accent.copy(alpha = 0.25f) else c.card2)
                        .clickable { wheelInput = label },
                    contentAlignment = Alignment.Center
                ) { Text(label, style = LiftTheme.type.caption, color = c.text, maxLines = 1) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                (if (wheel > 0) String.format(Locale.US, "%.1f", kmh) else "—") to R.string.gears_drive_kmh,
                String.format(Locale.US, "%.0f", rpm) to R.string.gears_drive_rpm,
                String.format(Locale.US, "%.1f", torque) to R.string.gears_drive_ncm
            ).forEach { (value, unit) ->
                Column(
                    Modifier.weight(1f).clip(LiftShapes.small).background(LiftTheme.accent.copy(alpha = 0.12f)).padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(value, style = LiftTheme.type.heading, color = c.text, maxLines = 1)
                    Text(stringResource(unit), style = LiftTheme.type.caption, color = c.muted, maxLines = 1)
                }
            }
        }
        Text(stringResource(R.string.gears_drive_note), style = LiftTheme.type.caption, color = c.muted, modifier = Modifier.padding(top = 8.dp))
    }
}

private fun kindOf(ratio: Double): Int = when {
    ratio > 1.0 -> R.string.gears_reduction
    ratio < 1.0 -> R.string.gears_overdrive
    else -> R.string.gears_direct
}

@Composable
private fun RatioResult(label: String, ratio: Double, withTorque: Boolean, reversed: Boolean = false) {
    val c = LiftTheme.colors
    val r = String.format(Locale.US, "%.3f", ratio)
    val inv = String.format(Locale.US, "%.3f", 1.0 / ratio)
    val text = when {
        ratio > 1.0 -> stringResource(if (withTorque) R.string.gears_reduction_text_torque else R.string.gears_reduction_text, r)
        ratio < 1.0 -> stringResource(if (withTorque) R.string.gears_overdrive_text_torque else R.string.gears_overdrive_text, inv)
        else -> stringResource(if (withTorque) R.string.gears_direct_text_torque else R.string.gears_direct_text)
    }
    Column(
        Modifier.fillMaxWidth().clip(LiftShapes.card).background(LiftTheme.accent.copy(alpha = 0.12f))
            .border(1.dp, LiftTheme.accent.copy(alpha = 0.45f), LiftShapes.card).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, style = LiftTheme.type.caption, color = c.muted)
        Text(formatRatio(ratio), style = LiftTheme.type.title.copy(fontSize = 40.sp), color = c.text, maxLines = 1)
        Text(stringResource(kindOf(ratio)), style = LiftTheme.type.heading, color = LiftTheme.accentInk)
        Text(text, style = LiftTheme.type.caption, color = c.muted, textAlign = TextAlign.Center)
        if (reversed) Text(stringResource(R.string.gears_reversed), style = LiftTheme.type.caption.copy(fontWeight = FontWeight.SemiBold), color = Color(0xFFFF9F43), textAlign = TextAlign.Center)
    }
}

@Composable
private fun GearPicker(label: String, selected: LegoGear, gears: List<LegoGear>, onSelect: (LegoGear) -> Unit) {
    val c = LiftTheme.colors
    var open by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionLabel(label)
        Box {
            LiftCard(Modifier.fillMaxWidth(), onClick = { open = true }, padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GearThumb(selected, 48)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(selected.label(), style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                        Text(stringResource(R.string.gears_teeth, selected.teeth), style = LiftTheme.type.caption, color = c.muted)
                    }
                    Icon(LiftIcons.Down, contentDescription = null, tint = c.muted, modifier = Modifier.padding(end = 6.dp).size(20.dp))
                }
            }
            DropdownMenu(
                expanded = open, onDismissRequest = { open = false },
                shape = RoundedCornerShape(20.dp), containerColor = c.card,
                modifier = Modifier.width(260.dp).heightIn(max = 380.dp)
            ) {
                gears.forEach { g ->
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                GearThumb(g, 34)
                                Text(g.label(), style = LiftTheme.type.body, color = c.text, modifier = Modifier.padding(start = 10.dp))
                            }
                        },
                        trailingIcon = { if (g == selected) Icon(LiftIcons.Check, null, tint = LiftTheme.accentInk, modifier = Modifier.size(18.dp)) },
                        onClick = { onSelect(g); open = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun GearThumb(gear: LegoGear, sizeDp: Int) {
    Box(Modifier.size(sizeDp.dp).clip(LiftShapes.small).background(LiftTheme.colors.picturePlate), contentAlignment = Alignment.Center) {
        Image(painterResource(gear.imageRes), contentDescription = gear.label(), contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(4.dp))
    }
}

@Composable
private fun OutlinePill(text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(52.dp).clip(LiftShapes.pill).border(1.5.dp, LiftTheme.accent.copy(alpha = 0.7f), LiftShapes.pill).clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(LiftIcons.Plus, contentDescription = null, tint = LiftTheme.accentInk, modifier = Modifier.size(18.dp))
        Text(text, style = LiftTheme.type.button, color = LiftTheme.accentInk, modifier = Modifier.padding(start = 8.dp))
    }
}
