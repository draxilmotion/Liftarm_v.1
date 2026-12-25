package com.draxilmotion.liftarm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.design.LiftSwitch
import com.draxilmotion.liftarm.ui.theme.LiftTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GamepadSettingsTab(viewModel: MocInternalViewModel) {
    val c = LiftTheme.colors
    val axes = listOf(
        "GP_AXIS_LS_X" to stringResource(R.string.rc_axis_ls_x),
        "GP_AXIS_LS_Y" to stringResource(R.string.rc_axis_ls_y),
        "GP_AXIS_RS_X" to stringResource(R.string.rc_axis_rs_x),
        "GP_AXIS_RS_Y" to stringResource(R.string.rc_axis_rs_y),
        "GP_AXIS_L2" to stringResource(R.string.rc_axis_l2),
        "GP_AXIS_R2" to stringResource(R.string.rc_axis_r2)
    )
    Row(Modifier.fillMaxSize().padding(start = 4.dp, end = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            Modifier
                .width(260.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(24.dp))
                .background(c.card)
                .border(1.dp, c.rim, RoundedCornerShape(24.dp))
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(c.connected))
                Text(
                    viewModel.gamepadName.ifBlank { stringResource(R.string.rc_hubs_gamepads) },
                    style = LiftTheme.type.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            RcSectionLabel(stringResource(R.string.rc_input_tester))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                InputStick(stringResource(R.string.rc_left_stick), viewModel.unitAxis("GP_AXIS_LS_X", viewModel.leftStickX), viewModel.unitAxis("GP_AXIS_LS_Y", viewModel.leftStickY))
                InputStick(stringResource(R.string.rc_right_stick), viewModel.unitAxis("GP_AXIS_RS_X", viewModel.rightStickX), viewModel.unitAxis("GP_AXIS_RS_Y", viewModel.rightStickY))
            }
            RcSectionLabel(stringResource(R.string.rc_pressed_buttons))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (viewModel.pressedButtonLabels.isEmpty()) {
                    Text("—", style = LiftTheme.type.caption, color = c.muted, modifier = Modifier.height(28.dp))
                } else {
                    viewModel.pressedButtonLabels.forEach { RcPressedChip(it) }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InputTriggerBar("L2", viewModel.unitAxis("GP_AXIS_L2", viewModel.l2Trigger), Modifier.weight(1f))
                InputTriggerBar("R2", viewModel.unitAxis("GP_AXIS_R2", viewModel.r2Trigger), Modifier.weight(1f))
            }
        }
        Column(
            Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.rc_input_title), style = LiftTheme.type.heading, color = c.text)
                Text(stringResource(R.string.rc_input_sub), style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.muted)
            }
            axes.forEach { (id, title) -> GamepadAxisRow(viewModel, id, title) }
        }
    }
}

@Composable
private fun InputStick(title: String, x: Float, y: Float) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        RcStickView(x, y, 74.dp)
        Text(title, style = LiftTheme.type.caption.copy(fontSize = 11.sp), color = LiftTheme.colors.muted)
    }
}

@Composable
private fun InputTriggerBar(label: String, value: Float, modifier: Modifier) {
    val c = LiftTheme.colors
    val fraction = kotlin.math.abs(value).coerceIn(0f, 1f)
    var widthPx by remember { mutableIntStateOf(1) }
    val density = LocalDensity.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = LiftTheme.type.caption.copy(fontSize = 11.sp), color = c.muted)
        Box(
            Modifier.fillMaxWidth().height(18.dp).onSizeChanged { widthPx = it.width.coerceAtLeast(1) },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(c.card2))
            Box(Modifier.fillMaxWidth(fraction).height(6.dp).clip(RoundedCornerShape(3.dp)).background(LiftTheme.accent))
            val thumbX = with(density) { (fraction * widthPx).toDp() } - 9.dp
            Box(Modifier.offset(x = thumbX).size(18.dp).clip(CircleShape).background(LiftTheme.accent))
        }
    }
}

@Composable
fun GamepadAxisRow(viewModel: MocInternalViewModel, axisId: String, title: String) {
    val c = LiftTheme.colors
    val config = viewModel.axisConfigs[axisId] ?: AxisConfig()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.card)
            .border(1.dp, c.rim, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(title, style = LiftTheme.type.caption, fontWeight = FontWeight.SemiBold, color = c.text, modifier = Modifier.width(92.dp))
        RcSlider(
            label = stringResource(R.string.rc_input_deadzone_value, (config.deadzone * 100).toInt()),
            valueText = "",
            value = config.deadzone,
            range = 0f..0.5f,
            steps = 49,
            onValueChange = { viewModel.axisConfigs[axisId] = config.copy(deadzone = it) },
            onValueChangeFinished = { viewModel.saveGamepadConfigsLocally() },
            modifier = Modifier.weight(1f)
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            LiftSwitch(
                checked = config.invert,
                onCheckedChange = {
                    viewModel.axisConfigs[axisId] = config.copy(invert = it)
                    viewModel.saveGamepadConfigsLocally()
                }
            )
            Text(stringResource(R.string.rc_input_invert), style = LiftTheme.type.caption.copy(fontSize = 10.sp), color = c.muted)
        }
    }
}
