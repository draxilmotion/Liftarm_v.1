package com.draxilmotion.liftarm.ui.tools

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.data.LegoCable
import com.draxilmotion.liftarm.data.LegoControl
import com.draxilmotion.liftarm.data.LegoLight
import com.draxilmotion.liftarm.data.LegoSensor
import com.draxilmotion.liftarm.data.LegoHub
import com.draxilmotion.liftarm.data.LegoMotor
import com.draxilmotion.liftarm.data.standardCables
import com.draxilmotion.liftarm.data.standardControls
import com.draxilmotion.liftarm.data.standardHubs
import com.draxilmotion.liftarm.data.standardLights
import com.draxilmotion.liftarm.data.standardMotors
import com.draxilmotion.liftarm.data.standardSensors
import com.draxilmotion.liftarm.ui.design.LiftCard
import com.draxilmotion.liftarm.ui.design.LiftChip
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace
import com.draxilmotion.liftarm.ui.design.SectionLabel
import com.draxilmotion.liftarm.ui.design.SegmentedTabs
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import java.util.Locale

@Composable
fun MotorsToolScreen(onBack: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    ToolPage(stringResource(R.string.tools_motors), onBack) {
        val tabs = listOf(
            stringResource(R.string.motors_tab_motors),
            stringResource(R.string.motors_tab_hubs),
            stringResource(R.string.motors_tab_controls),
            stringResource(R.string.motors_tab_sensors),
            stringResource(R.string.motors_tab_lights),
            stringResource(R.string.motors_tab_cables)
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val tabsWidth = maxOf(maxWidth - 40.dp, 92.dp * tabs.size)
            Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                SegmentedTabs(tabs, tab, { tab = it }, modifier = Modifier.width(tabsWidth))
            }
        }
        when (tab) {
            0 -> MotorsTab()
            1 -> HubsTab()
            2 -> ControlsTab()
            3 -> SensorsTab()
            4 -> LightsTab()
            else -> CablesTab()
        }
    }
}

@Composable
private fun MotorsTab() {
    val c = LiftTheme.colors
    var ratioInput by rememberSaveable { mutableStateOf("1.0") }
    val ratio = ratioInput.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 } ?: 1.0
    var sort by rememberSaveable { mutableIntStateOf(0) }
    val sortLabels = listOf(
        stringResource(R.string.motors_sort_default),
        stringResource(R.string.motors_sort_speed),
        stringResource(R.string.motors_sort_torque),
        stringResource(R.string.electric_sort_year),
        stringResource(R.string.motors_sort_name)
    )
    val motors = when (sort) {
        1 -> standardMotors.sortedByDescending { it.rpm ?: -1 }
        2 -> standardMotors.sortedByDescending { it.torque ?: -1.0 }
        3 -> standardMotors.sortedByDescending { it.year }
        4 -> standardMotors.sortedBy { it.name.lowercase() }
        else -> standardMotors
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp + LocalBottomBarSpace.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiftCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.motors_output), style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                Text(stringResource(R.string.motors_ratio_hint), style = LiftTheme.type.caption, color = c.muted, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
                BasicTextField(
                    value = ratioInput,
                    onValueChange = { ratioInput = it },
                    singleLine = true,
                    textStyle = LiftTheme.type.body.copy(color = c.text),
                    cursorBrush = SolidColor(LiftTheme.accent),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Box(
                            Modifier.fillMaxWidth().height(48.dp).clip(LiftShapes.pill).background(c.card2)
                                .border(1.dp, LiftTheme.accent.copy(alpha = 0.5f), LiftShapes.pill).padding(horizontal = 18.dp),
                            contentAlignment = Alignment.CenterStart
                        ) { inner() }
                    }
                )
            }
        }
        item { SortChips(sortLabels, sort) { sort = it } }
        items(motors, key = { it.name }) { motor -> MotorCard(motor, ratio) }
    }
}

@Composable
private fun MotorCard(motor: LegoMotor, ratio: Double) {
    val c = LiftTheme.colors
    LiftCard(Modifier.fillMaxWidth(), padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(72.dp).clip(LiftShapes.small).background(c.picturePlate), contentAlignment = Alignment.Center) {
                val img = motor.imageRes
                if (img != null) Image(painterResource(img), contentDescription = motor.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(6.dp))
                else Icon(LiftIcons.Motor, contentDescription = null, tint = c.muted, modifier = Modifier.size(30.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(motor.name, style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                Text(motor.year.toString(), style = LiftTheme.type.caption, color = c.muted)
                val rpm = motor.rpm
                val torque = motor.torque
                if (rpm == null || torque == null) {
                    Text(stringResource(R.string.motors_no_data), style = LiftTheme.type.caption, color = c.muted)
                } else {
                    Row {
                        Column(Modifier.weight(1f)) {
                            SectionLabel(stringResource(R.string.motors_nominal))
                            Text("$rpm RPM", style = LiftTheme.type.caption, color = c.muted)
                            Text("$torque Ncm", style = LiftTheme.type.caption, color = c.muted)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.motors_result).uppercase(), style = LiftTheme.type.label, color = LiftTheme.accentInk)
                            Text(String.format(Locale.US, "%.1f RPM", rpm / ratio), style = LiftTheme.type.caption.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                            Text(String.format(Locale.US, "%.1f Ncm", torque * ratio), style = LiftTheme.type.caption.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubsTab() {
    var sort by rememberSaveable { mutableIntStateOf(0) }
    val sortLabels = listOf(
        stringResource(R.string.motors_sort_default),
        stringResource(R.string.hubs_sort_ports),
        stringResource(R.string.hubs_sort_voltage),
        stringResource(R.string.electric_sort_year),
        stringResource(R.string.motors_sort_name)
    )
    val hubs = when (sort) {
        1 -> standardHubs.sortedByDescending { it.outputs }
        2 -> standardHubs.sortedByDescending { it.volts }
        3 -> standardHubs.sortedByDescending { it.year }
        4 -> standardHubs.sortedBy { it.name.lowercase() }
        else -> standardHubs
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp + LocalBottomBarSpace.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SortChips(sortLabels, sort) { sort = it } }
        items(hubs, key = { it.name }) { hub -> HubCard(hub) }
    }
}

@Composable
private fun HubCard(hub: LegoHub) {
    val c = LiftTheme.colors
    LiftCard(Modifier.fillMaxWidth(), padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(72.dp).clip(LiftShapes.small).background(c.picturePlate), contentAlignment = Alignment.Center) {
                val img = hub.imageRes
                if (img != null) Image(painterResource(img), contentDescription = hub.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(6.dp))
                else Icon(LiftIcons.Hub, contentDescription = null, tint = c.muted, modifier = Modifier.size(30.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(hub.name, style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                Text(listOfNotNull(hub.family, hub.partNum, hub.year.toString()).joinToString(" · "), style = LiftTheme.type.caption, color = c.muted)
                Row {
                    Column(Modifier.weight(1f)) {
                        SectionLabel(stringResource(R.string.hubs_power))
                        Text(hub.power, style = LiftTheme.type.caption, color = c.text)
                        Text(String.format(Locale.US, "%.1f V", hub.volts), style = LiftTheme.type.caption, color = c.text)
                    }
                    Column(Modifier.weight(1f)) {
                        SectionLabel(stringResource(R.string.hubs_outputs))
                        Text(pluralStringResource(R.plurals.hubs_ports, hub.outputs, hub.outputs), style = LiftTheme.type.caption, color = c.text)
                        Text(stringResource(if (hub.bluetooth) R.string.hubs_bluetooth else R.string.hubs_no_bluetooth), style = LiftTheme.type.caption, color = if (hub.bluetooth) LiftTheme.accentInk else c.muted)
                    }
                }
                hub.noteRes?.let { Text(stringResource(it), style = LiftTheme.type.caption, color = c.muted) }
            }
        }
    }
}

@Composable
private fun ElectricList(content: LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp + LocalBottomBarSpace.current),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
private fun SortChips(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(labels.size) { i -> LiftChip(labels[i], selected == i, { onSelect(i) }) }
    }
}

@Composable
private fun <T> SortedElectricList(
    list: List<T>,
    year: (T) -> Int,
    name: (T) -> String,
    key: (T) -> String,
    header: Int? = null,
    card: @Composable (T) -> Unit
) {
    var sort by rememberSaveable { mutableIntStateOf(0) }
    val labels = listOf(
        stringResource(R.string.motors_sort_default),
        stringResource(R.string.electric_sort_year),
        stringResource(R.string.motors_sort_name)
    )
    val sorted = when (sort) {
        1 -> list.sortedByDescending(year)
        2 -> list.sortedBy { name(it).lowercase() }
        else -> list
    }
    ElectricList {
        if (header != null) item { Text(stringResource(header), style = LiftTheme.type.caption, color = LiftTheme.colors.muted, modifier = Modifier.padding(horizontal = 4.dp)) }
        item { SortChips(labels, sort) { sort = it } }
        items(sorted, key = key) { card(it) }
    }
}

@Composable
private fun ControlsTab() {
    SortedElectricList(standardControls, { it.year }, { it.name }, { it.partNum }) { ControlCard(it) }
}

@Composable
private fun SensorsTab() {
    SortedElectricList(standardSensors, { it.year }, { it.name }, { it.imageName }) { SensorCard(it) }
}

@Composable
private fun LightsTab() {
    SortedElectricList(standardLights, { it.year }, { it.name }, { it.imageName }) { LightCard(it) }
}

@Composable
private fun CablesTab() {
    SortedElectricList(standardCables, { it.year ?: 0 }, { it.name }, { it.imageName }, header = R.string.cables_pu_note) { CableCard(it) }
}

@Composable
private fun ElectricCard(name: String, subtitle: String, imageName: String, fallback: ImageVector, note: Int?, content: @Composable RowScope.() -> Unit) {
    val c = LiftTheme.colors
    LiftCard(Modifier.fillMaxWidth(), padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(72.dp).clip(LiftShapes.small).background(c.picturePlate), contentAlignment = Alignment.Center) {
                val res = PartRenders.named[imageName]
                if (res != null) {
                    Image(painterResource(res), contentDescription = name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(6.dp))
                } else {
                    Icon(fallback, contentDescription = null, tint = c.muted, modifier = Modifier.size(30.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(name, style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                Text(subtitle, style = LiftTheme.type.caption, color = c.muted)
                Row(content = content)
                if (note != null) Text(stringResource(note), style = LiftTheme.type.caption, color = c.muted)
            }
        }
    }
}

@Composable
private fun RowScope.InfoCell(label: String, vararg lines: String) {
    Column(Modifier.weight(1f)) {
        SectionLabel(label)
        lines.forEach { Text(it, style = LiftTheme.type.caption, color = LiftTheme.colors.text) }
    }
}

@Composable
private fun ControlCard(control: LegoControl) {
    val power = control.batteries ?: control.powerRes?.let { stringResource(it) }
    val link = stringResource(control.link.label)
    ElectricCard(control.name, listOfNotNull(control.family, control.partNum, power, control.year.toString()).joinToString(" · "), control.imageName, LiftIcons.Rc, null) {
        InfoCell(stringResource(R.string.controls_type), stringResource(control.kind.label))
        if (control.channels != null) InfoCell(stringResource(R.string.controls_link), link, pluralStringResource(R.plurals.controls_channels, control.channels, control.channels))
        else InfoCell(stringResource(R.string.controls_link), link)
    }
}

@Composable
private fun SensorCard(sensor: LegoSensor) {
    val kinds = sensor.kinds.map { stringResource(it.label) }.joinToString(", ")
    val range = listOfNotNull(sensor.colors?.let { pluralStringResource(R.plurals.sensor_colors, it, it) }, sensor.range).joinToString(" · ")
    ElectricCard(sensor.name, listOfNotNull(sensor.family, sensor.partNum, sensor.year.toString()).joinToString(" · "), sensor.imageName, LiftIcons.Radar, sensor.noteRes) {
        if (range.isEmpty()) InfoCell(stringResource(R.string.electric_measures), kinds)
        else InfoCell(stringResource(R.string.electric_measures), kinds, range)
        InfoCell(stringResource(R.string.electric_plug), sensor.plug)
    }
}

@Composable
private fun LightCard(light: LegoLight) {
    ElectricCard(light.name, listOfNotNull(light.family, light.partNum, light.year.toString()).joinToString(" · "), light.imageName, LiftIcons.Bulb, light.noteRes) {
        InfoCell(stringResource(R.string.light_source), pluralStringResource(light.sourceRes, light.count, light.count))
        InfoCell(stringResource(R.string.electric_plug), light.plug)
    }
}

@Composable
private fun CableCard(cable: LegoCable) {
    ElectricCard(cable.name, listOfNotNull(cable.family, cable.partNum, cable.year?.toString()).joinToString(" · "), cable.imageName, LiftIcons.Plug, cable.noteRes) {
        val length = cable.length
        if (length != null) InfoCell(stringResource(R.string.electric_length), length)
        cable.size?.let { InfoCell(stringResource(R.string.electric_size), it) }
        InfoCell(stringResource(R.string.electric_plug), cable.plug)
    }
}
