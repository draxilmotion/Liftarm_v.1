package com.draxilmotion.liftarm.ui

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.data.LegoGear

@Composable
private fun labelResources(): Resources {
    LocalConfiguration.current
    return LocalContext.current.resources
}

private val stageLabels = mapOf(
    "Planning" to R.string.project_stage_planning,
    "In progress" to R.string.project_stage_in_progress,
    "Components ready" to R.string.project_stage_components_ready,
    "Waiting for parts" to R.string.project_stage_waiting_parts,
    "Waiting" to R.string.project_stage_waiting,
    "Blocked by other" to R.string.project_stage_blocked,
    "Completed" to R.string.project_stage_completed,
    "On display" to R.string.project_stage_on_display,
    "Stored" to R.string.project_stage_stored,
    "Waiting for disassembly" to R.string.project_stage_waiting_disassembly,
    "Instruction in progress" to R.string.project_stage_instruction,
    "3d model in progress" to R.string.project_stage_model
)

private val opLabels = mapOf(
    "rotate" to R.string.logic_op_rotate,
    "timer rotate" to R.string.logic_op_timer_rotate,
    "servo" to R.string.logic_op_servo,
    "servo step" to R.string.logic_op_servo_step,
    "emergency stop" to R.string.logic_op_emergency_stop,
    "cruise control" to R.string.logic_op_cruise_control,
    "led" to R.string.logic_op_led,
    "port speed" to R.string.logic_op_port_speed,
    "tilt" to R.string.logic_op_tilt,
    "battery" to R.string.logic_op_battery,
    "shift up" to R.string.logic_op_shift_up,
    "shift down" to R.string.logic_op_shift_down,
    "buwizz power" to R.string.logic_op_buwizz_power
)

private val gamepadLabels = mapOf(
    "GP_AXIS_LS_Y" to R.string.logic_gp_ls_y,
    "GP_AXIS_LS_X" to R.string.logic_gp_ls_x,
    "GP_AXIS_RS_Y" to R.string.logic_gp_rs_y,
    "GP_AXIS_RS_X" to R.string.logic_gp_rs_x,
    "GP_AXIS_L2" to R.string.logic_gp_l2,
    "GP_AXIS_R2" to R.string.logic_gp_r2,
    "GP_BTN_BTN_A" to R.string.logic_gp_a,
    "GP_BTN_BTN_B" to R.string.logic_gp_b,
    "GP_BTN_BTN_X" to R.string.logic_gp_x,
    "GP_BTN_BTN_Y" to R.string.logic_gp_y,
    "GP_BTN_L1" to R.string.logic_gp_l1,
    "GP_BTN_R1" to R.string.logic_gp_r1,
    "GP_BTN_DPAD_UP" to R.string.logic_gp_dpad_up,
    "GP_BTN_DPAD_DOWN" to R.string.logic_gp_dpad_down,
    "GP_BTN_DPAD_LEFT" to R.string.logic_gp_dpad_left,
    "GP_BTN_DPAD_RIGHT" to R.string.logic_gp_dpad_right,
    "GP_PAIR_L1R1" to R.string.logic_gp_pair_l1r1,
    "GP_PAIR_DPAD_X" to R.string.logic_gp_pair_dpad_x,
    "GP_PAIR_DPAD_Y" to R.string.logic_gp_pair_dpad_y,
    "GP_PAIR_L2R2" to R.string.logic_gp_pair_l2r2
)

private val widgetLabels = mapOf(
    RcWidgetType.SLIDER to R.string.rc_w_slider,
    RcWidgetType.BUTTON to R.string.rc_w_button,
    RcWidgetType.DUAL_BUTTON to R.string.rc_w_dual,
    RcWidgetType.TOGGLE to R.string.rc_w_toggle,
    RcWidgetType.STEPPER to R.string.rc_w_stepper,
    RcWidgetType.BATTERY to R.string.rc_w_battery,
    RcWidgetType.TILT_MONITOR to R.string.rc_w_tilt,
    RcWidgetType.SPEEDOMETER to R.string.rc_w_speedo,
    RcWidgetType.STEERING_WHEEL to R.string.rc_w_wheel,
    RcWidgetType.PEDALS to R.string.rc_w_pedals,
    RcWidgetType.GEARBOX to R.string.rc_w_gearbox,
    RcWidgetType.BUWIZZ_POWER to R.string.rc_w_buwizz_power
)

private fun widgetKey(type: RcWidgetType): String =
    type.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }

private fun triggerLabel(r: Resources, id: String, name: String): String {
    gamepadLabels[id]?.let { return r.getString(it) }
    val number = Regex(" #(\\d+)$").find(name)?.groupValues?.get(1) ?: return name
    val label = when (val key = name.substringBeforeLast(" #")) {
        "Joy X" -> r.getString(R.string.rc_w_joystick) + " X"
        "Joy Y" -> r.getString(R.string.rc_w_joystick) + " Y"
        "Pedals + DNR" -> r.getString(R.string.rc_w_pedals) + " + DNR"
        else -> RcWidgetType.entries.firstOrNull { widgetKey(it) == key }?.let { widgetLabels[it] }?.let { r.getString(it) } ?: return name
    }
    return "$label #$number"
}

private fun gearLabel(r: Resources, gear: LegoGear): String {
    val base = r.getQuantityString(R.plurals.gears_name_teeth, gear.teeth, gear.teeth)
    val tag = Regex("\\((.+)\\)$").find(gear.name)?.groupValues?.get(1) ?: return base
    val text = when {
        tag == "Worm" -> r.getString(R.string.gears_name_worm)
        tag == "Variant" -> r.getString(R.string.gears_name_variant)
        tag == "Custom" -> r.getString(R.string.gears_name_custom)
        tag.startsWith("Variant ") -> tag.removePrefix("Variant ").toIntOrNull()?.let { r.getString(R.string.gears_name_variant_n, it) } ?: tag
        else -> tag
    }
    return "$base ($text)"
}

@Composable
fun projectStageLabel(stage: String): String = stageLabels[stage]?.let { labelResources().getString(it) } ?: stage

@Composable
fun logicOpLabel(op: String): String = opLabels[op.lowercase()]?.let { labelResources().getString(it) } ?: op

@Composable
fun logicTriggerLabel(id: String, name: String): String = triggerLabel(labelResources(), id, name)

@Composable
fun LegoGear.label(): String = gearLabel(labelResources(), this)
