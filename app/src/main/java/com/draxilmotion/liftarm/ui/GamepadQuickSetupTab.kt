package com.draxilmotion.liftarm.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.LiftSwitch
import com.draxilmotion.liftarm.ui.theme.Inter
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import com.draxilmotion.liftarm.ui.theme.SpaceGrotesk

private data class PadTarget(val id: String, val label: Int, val sub: Int = 0)

private data class PadControl(
    val key: String,
    val title: Int,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val round: Boolean,
    val targets: List<PadTarget>
) {
    val rect get() = Rect(x, y, x + w, y + h)
}

private const val PAD_W = 350f
private const val PAD_H = 250f
private const val PAD_BODY = "M95 66H255C300 66 318 98 326 140L336 192C341 222 310 238 290 220L262 192H88L60 220C40 238 9 222 14 192L24 140C32 98 50 66 95 66Z"
private const val PAD_CROSS = "M124 162h10v-10h12v10h10v8h-10v10h-12v-10h-10z"

private val padControls = listOf(
    PadControl("L2", R.string.gp_left_trigger_l2, 70f, 8f, 64f, 22f, false,
        listOf(PadTarget("GP_AXIS_L2", R.string.gp_l2_alone), PadTarget("GP_PAIR_L2R2", R.string.gp_l2_r2, R.string.gp_gas_and_brake))),
    PadControl("L1", R.string.gp_left_bumper_l1, 70f, 34f, 64f, 22f, false,
        listOf(PadTarget("GP_BTN_L1", R.string.gp_l1_alone), PadTarget("GP_PAIR_L1R1", R.string.gp_l1_r1, R.string.gp_left_and_right))),
    PadControl("R2", R.string.gp_right_trigger_r2, 216f, 8f, 64f, 22f, false,
        listOf(PadTarget("GP_AXIS_R2", R.string.gp_r2_alone), PadTarget("GP_PAIR_L2R2", R.string.gp_l2_r2, R.string.gp_gas_and_brake))),
    PadControl("R1", R.string.gp_right_bumper_r1, 216f, 34f, 64f, 22f, false,
        listOf(PadTarget("GP_BTN_R1", R.string.gp_r1_alone), PadTarget("GP_PAIR_L1R1", R.string.gp_l1_r1, R.string.gp_left_and_right))),
    PadControl("LS", R.string.gp_left_stick, 76f, 92f, 48f, 48f, true,
        listOf(PadTarget("GP_AXIS_LS_Y", R.string.gp_up_down), PadTarget("GP_AXIS_LS_X", R.string.gp_left_right))),
    PadControl("RS", R.string.gp_right_stick, 188f, 144f, 44f, 44f, true,
        listOf(PadTarget("GP_AXIS_RS_Y", R.string.gp_up_down), PadTarget("GP_AXIS_RS_X", R.string.gp_left_right))),
    PadControl("DPAD", R.string.gp_d_pad, 118f, 144f, 44f, 44f, true,
        listOf(
            PadTarget("GP_PAIR_DPAD_Y", R.string.gp_up_plus_down, R.string.gp_together),
            PadTarget("GP_PAIR_DPAD_X", R.string.gp_left_plus_right, R.string.gp_together),
            PadTarget("GP_BTN_DPAD_UP", R.string.gp_up_only),
            PadTarget("GP_BTN_DPAD_DOWN", R.string.gp_down_only),
            PadTarget("GP_BTN_DPAD_LEFT", R.string.gp_left_only),
            PadTarget("GP_BTN_DPAD_RIGHT", R.string.gp_right_only)
        )),
    PadControl("Y", R.string.gp_button_y, 237f, 81f, 26f, 26f, true, listOf(PadTarget("GP_BTN_BTN_Y", R.string.gp_button_y))),
    PadControl("X", R.string.gp_button_x, 215f, 103f, 26f, 26f, true, listOf(PadTarget("GP_BTN_BTN_X", R.string.gp_button_x))),
    PadControl("B", R.string.gp_button_b, 259f, 103f, 26f, 26f, true, listOf(PadTarget("GP_BTN_BTN_B", R.string.gp_button_b))),
    PadControl("A", R.string.gp_button_a, 237f, 125f, 26f, 26f, true, listOf(PadTarget("GP_BTN_BTN_A", R.string.gp_button_a)))
)

private val favoriteActions = listOf("Rotate", "Servo", "Servo Step", "Cruise Control", "LED")

private val allPadActions = listOf(
    Pair("Rotate", R.string.gp_desc_rotate),
    Pair("Timer Rotate", R.string.gp_desc_timer_rotate),
    Pair("Servo", R.string.gp_desc_servo),
    Pair("Servo Step", R.string.gp_desc_servo_step),
    Pair("Cruise Control", R.string.gp_desc_cruise_control),
    Pair("Emergency Stop", R.string.gp_desc_emergency_stop),
    Pair("LED", R.string.gp_desc_led),
    Pair("Shift Up", R.string.gp_desc_shift_up),
    Pair("Shift Down", R.string.gp_desc_shift_down)
)

private fun controlChip(control: PadControl, target: PadTarget): String = when (target.id) {
    "GP_PAIR_L2R2" -> "L2+R2"
    "GP_PAIR_L1R1" -> "L1+R1"
    "GP_PAIR_DPAD_Y" -> "D ↕"
    "GP_PAIR_DPAD_X" -> "D ↔"
    "GP_BTN_DPAD_UP" -> "D ▲"
    "GP_BTN_DPAD_DOWN" -> "D ▼"
    "GP_BTN_DPAD_LEFT" -> "D ◀"
    "GP_BTN_DPAD_RIGHT" -> "D ▶"
    "GP_AXIS_LS_Y", "GP_AXIS_RS_Y" -> control.key + " ↕"
    "GP_AXIS_LS_X", "GP_AXIS_RS_X" -> control.key + " ↔"
    else -> control.key
}

@Composable
fun GamepadQuickSetupTab(viewModel: MocInternalViewModel) {
    val c = LiftTheme.colors
    val rails by viewModel.logicRails.collectAsState()
    val hubs by viewModel.connectedHubs.collectAsState()
    var selectedKey by remember { mutableStateOf<String?>(null) }
    var selectedTargetId by remember { mutableStateOf<String?>(null) }
    val selected = padControls.find { it.key == selectedKey }

    Row(Modifier.fillMaxSize().padding(end = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Column(Modifier.padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.rc_pad_title), style = LiftTheme.type.heading, color = c.text)
                Text(stringResource(R.string.rc_pad_sub), style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.muted)
            }
            PadPicture(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                rails = rails,
                selectedKey = selectedKey,
                onSelect = { key ->
                    val control = padControls.find { it.key == key }
                    selectedKey = key
                    selectedTargetId = control?.targets?.firstOrNull { t -> rails.any { it.trigger?.id == t.id } }?.id
                }
            )
        }
        RcFloatingCard(Modifier.width(350.dp).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().padding(14.dp)) {
                if (selected == null) {
                    AssignedSummary(rails, hubs) { control, target ->
                        selectedKey = control.key
                        selectedTargetId = target.id
                    }
                } else {
                    ControlPanel(selected, selectedTargetId, viewModel, rails, hubs) {
                        selectedKey = null
                        selectedTargetId = null
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.AssignedSummary(rails: List<LogicRail>, hubs: List<HubInfo>, onPick: (PadControl, PadTarget) -> Unit) {
    val c = LiftTheme.colors
    val rows = ArrayList<Triple<PadControl, PadTarget, LogicRail>>()
    val seen = HashSet<String>()
    padControls.forEach { control ->
        control.targets.forEach { target ->
            val rail = rails.find { it.trigger?.id == target.id }
            if (rail != null && seen.add(target.id)) rows.add(Triple(control, target, rail))
        }
    }

    if (rows.isEmpty()) {
        Column(
            Modifier.fillMaxWidth().weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
        ) {
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(LiftTheme.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(LiftIcons.Pad, contentDescription = null, tint = LiftTheme.accent, modifier = Modifier.size(28.dp))
            }
            Text(stringResource(R.string.rc_pad_none), style = LiftTheme.type.heading.copy(fontSize = 18.sp), color = c.text, textAlign = TextAlign.Center)
            Text(stringResource(R.string.rc_pad_none_sub), style = LiftTheme.type.caption, color = c.muted, textAlign = TextAlign.Center)
        }
        return
    }

    Column(
        Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RcSectionLabel(stringResource(R.string.rc_pad_assigned))
        rows.forEach { (control, target, rail) ->
            val ports = rail.targetPorts.joinToString(", ") { it.id }
            val hubName = hubs.find { it.id == rail.targetHubId }?.name
            val where = listOfNotNull(hubName, ports.ifEmpty { null }).joinToString(" · ")
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.card2)
                    .clickable { onPick(control, target) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier
                        .height(26.dp)
                        .widthIn(min = 34.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(LiftTheme.accent.copy(alpha = 0.2f))
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(controlChip(control, target), style = LiftTheme.type.number.copy(fontSize = 12.sp), color = LiftTheme.accent, maxLines = 1)
                }
                Text(
                    rail.action?.type?.let { logicOpLabel(it) } ?: stringResource(R.string.rc_pad_no_action),
                    style = LiftTheme.type.caption,
                    fontWeight = FontWeight.SemiBold,
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (where.isNotEmpty()) {
                    Text(where, style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 130.dp))
                }
                Icon(LiftIcons.Right, contentDescription = null, tint = c.muted, modifier = Modifier.size(16.dp))
            }
        }
    }
    Text(stringResource(R.string.rc_pad_note), style = LiftTheme.type.caption.copy(fontSize = 12.sp, lineHeight = 17.sp), color = c.muted, modifier = Modifier.padding(top = 10.dp))
}

@Composable
private fun PadPicture(modifier: Modifier, rails: List<LogicRail>, selectedKey: String?, onSelect: (String) -> Unit) {
    val c = LiftTheme.colors
    val accent = LiftTheme.accent
    val measurer = rememberTextMeasurer()
    val body = remember { PathParser().parsePathString(PAD_BODY).toPath() }
    val cross = remember { PathParser().parsePathString(PAD_CROSS).toPath() }
    val controlFill = if (c.isDark) Color(0xFF3A3E45) else Color(0xFFD9DCE1)
    val edge = c.text.copy(alpha = 0.22f)
    val assigned = padControls.filter { control -> control.targets.any { t -> rails.any { it.trigger?.id == t.id } } }.map { it.key }.toSet()
    val currentSelect by rememberUpdatedState(onSelect)

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val w = minOf(maxWidth, maxHeight * (PAD_W / PAD_H))
        val h = w * (PAD_H / PAD_W)
        Canvas(
            Modifier
                .size(w, h)
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        val u = size.width / PAD_W
                        val p = Offset(pos.x / u, pos.y / u)
                        padControls
                            .filter { it.rect.grow(6f).contains(p) }
                            .minByOrNull { (it.rect.center - p).getDistance() }
                            ?.let { currentSelect(it.key) }
                    }
                }
        ) {
            val u = size.width / PAD_W
            scale(u, u, pivot = Offset.Zero) {
                drawPath(body, c.card2)
                drawPath(body, edge, style = Stroke(2f))
                drawCircle(controlFill, 5f, Offset(160f, 100f))
                drawCircle(controlFill, 5f, Offset(190f, 100f))
                padControls.forEach { control ->
                    val isSelected = control.key == selectedKey
                    val fill = if (isSelected) accent else controlFill
                    val r = control.rect
                    if (control.round) {
                        drawCircle(fill, r.width / 2f, r.center)
                        if (isSelected) drawCircle(Color.White, r.width / 2f, r.center, style = Stroke(2f))
                        else if (control.key == "LS" || control.key == "RS") drawCircle(edge, r.width / 2f, r.center, style = Stroke(1f))
                    } else {
                        drawRoundRect(fill, r.topLeft, r.size, CornerRadius(11f))
                        drawRoundRect(if (isSelected) Color.White else edge, r.topLeft, r.size, CornerRadius(11f), style = Stroke(if (isSelected) 2f else 1f))
                    }
                    val ink = if (isSelected) c.onAccent else c.text
                    if (control.key == "DPAD") {
                        drawPath(cross, if (isSelected) c.onAccent.copy(alpha = 0.5f) else c.text.copy(alpha = 0.18f))
                        padLabel(measurer, "D-pad", Offset(140f, 196f), TextStyle(fontFamily = Inter, fontSize = 10.sp, color = c.muted), u)
                    } else {
                        val fs = when {
                            !control.round -> 11.sp
                            control.w < 30f -> 13.sp
                            else -> 12.sp
                        }
                        padLabel(measurer, control.key, r.center, TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = fs, color = ink), u)
                    }
                    if (control.key in assigned && !isSelected) {
                        val dot = if (control.round) {
                            val k = r.width / 2f * 0.83f
                            Offset(r.center.x + k, r.center.y - k)
                        } else Offset(r.right - 6f, r.top + 2f)
                        drawCircle(accent, 4f, dot)
                        drawCircle(c.card, 4f, dot, style = Stroke(1.5f))
                    }
                }
            }
        }
    }
}

private fun DrawScope.padLabel(measurer: TextMeasurer, text: String, center: Offset, style: TextStyle, u: Float) {
    val layout = measurer.measure(text, style.copy(fontSize = style.fontSize / u))
    drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
}

private fun Rect.grow(d: Float) = Rect(left - d, top - d, right + d, bottom + d)

@Composable
private fun StepTitle(n: Int, text: String) {
    Text(
        buildAnnotatedString {
            pushStyle(SpanStyle(color = LiftTheme.accent))
            append("$n. ")
            pop()
            append(text)
        },
        style = LiftTheme.type.caption,
        fontWeight = FontWeight.SemiBold,
        color = LiftTheme.colors.text
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.ControlPanel(
    control: PadControl,
    initialTargetId: String?,
    viewModel: MocInternalViewModel,
    rails: List<LogicRail>,
    hubs: List<HubInfo>,
    onClose: () -> Unit
) {
    val c = LiftTheme.colors
    var targetId by remember(control.key, initialTargetId) {
        mutableStateOf(control.targets.firstOrNull { it.id == initialTargetId }?.id ?: control.targets.first().id)
    }
    val target = control.targets.find { it.id == targetId } ?: control.targets.first()
    val triggerName = viewModel.getGamepadTriggerBlocks().find { it.id == target.id }?.name ?: stringResource(target.label)

    val railIndex = rails.indexOfFirst { it.trigger?.id == target.id }
    val rail = rails.getOrNull(railIndex)
    val actionType = rail?.action?.type
    val needsMotors = actionType?.lowercase() != "emergency stop"
    val hub = hubs.find { it.id == rail?.targetHubId } ?: hubs.firstOrNull()
    val hubId = hub?.id
    val selectedPorts = rail?.targetPorts?.map { it.id } ?: emptyList()

    var showControlSettings by remember { mutableStateOf(false) }
    var showActionSettings by remember { mutableStateOf(false) }
    var showAllActions by remember { mutableStateOf(false) }

    val applyAction: (String) -> Unit = { op ->
        val noMotors = op.lowercase() == "emergency stop"
        viewModel.configureGamepadControl(
            target.id,
            triggerName,
            if (noMotors) null else hubId,
            if (noMotors) emptyList() else selectedPorts,
            op
        )
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClose).padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(LiftIcons.Left, contentDescription = null, tint = LiftTheme.accent, modifier = Modifier.size(16.dp))
            Text(stringResource(R.string.rc_pad_all), style = LiftTheme.type.caption, fontWeight = FontWeight.SemiBold, color = LiftTheme.accent)
        }
        Text(stringResource(control.title), style = LiftTheme.type.heading.copy(fontSize = 17.sp), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (target.id.startsWith("GP_AXIS")) {
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(c.card2).clickable { showControlSettings = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(LiftIcons.Gear, contentDescription = null, tint = c.text, modifier = Modifier.size(16.dp))
            }
        }
    }
    Spacer(Modifier.height(10.dp))

    Column(
        Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (control.targets.size > 1) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.card2).padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                control.targets.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        row.forEach { t ->
                            val on = t.id == targetId
                            Column(
                                Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (on) LiftTheme.accent.copy(alpha = 0.2f) else Color.Transparent)
                                    .clickable { targetId = t.id },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    stringResource(t.label),
                                    style = LiftTheme.type.caption.copy(fontSize = 11.5.sp, lineHeight = 14.sp),
                                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (on) LiftTheme.accent else c.text,
                                    maxLines = 1
                                )
                                if (t.sub != 0) {
                                    Text(stringResource(t.sub), style = LiftTheme.type.caption.copy(fontSize = 10.5.sp, lineHeight = 13.sp), color = if (on) LiftTheme.accent else c.muted, maxLines = 1)
                                }
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        if (needsMotors) {
            StepTitle(1, stringResource(R.string.rc_pad_motors) + (hub?.name?.let { " · $it" } ?: ""))
            if (hubs.isEmpty()) {
                Text(stringResource(R.string.rc_pad_no_hub), color = c.error, style = LiftTheme.type.caption)
            } else {
                if (hubs.size > 1) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        hubs.forEach { h ->
                            RcChip(h.name, selected = h.id == hubId, onClick = {
                                viewModel.configureGamepadControl(target.id, triggerName, h.id, emptyList(), actionType)
                            }, height = 32.dp)
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (hub?.availablePorts ?: emptyList()).forEach { port ->
                        RcChip(stringResource(R.string.rc_port_n, port), selected = port in selectedPorts, onClick = {
                            val newPorts = if (port in selectedPorts) selectedPorts - port else selectedPorts + port
                            viewModel.configureGamepadControl(target.id, triggerName, hubId, newPorts, actionType)
                        }, height = 34.dp)
                    }
                }
            }
        }

        StepTitle(if (needsMotors) 2 else 1, stringResource(R.string.rc_pad_what))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            favoriteActions.forEach { op ->
                RcChip(logicOpLabel(op), selected = actionType == op, onClick = { applyAction(op) }, height = 32.dp)
            }
            val otherAction = actionType != null && actionType !in favoriteActions
            RcChip(
                if (otherAction) logicOpLabel(actionType ?: "") else stringResource(R.string.rc_pad_more),
                selected = otherAction,
                onClick = { showAllActions = true },
                height = 32.dp
            )
        }
        if (actionType != null && needsMotors && selectedPorts.isEmpty() && hubs.isNotEmpty()) {
            Text(stringResource(R.string.rc_pad_pick_port), color = c.error, style = LiftTheme.type.caption)
        }
        val hint = when (actionType) {
            "Servo Step" -> stringResource(R.string.rc_pad_hint_step)
            "Cruise Control" -> stringResource(R.string.rc_pad_hint_cruise)
            "Emergency Stop" -> stringResource(R.string.rc_pad_hint_stop)
            else -> null
        }
        if (hint != null) {
            Text(hint, style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.muted)
        }

        if (rail != null && needsMotors && actionType != null && rail.targetPorts.isNotEmpty()) {
            StepTitle(3, stringResource(R.string.rc_pad_direction))
            rail.targetPorts.forEach { pc ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.rc_pad_reverse, pc.id), modifier = Modifier.weight(1f), style = LiftTheme.type.caption, color = c.text)
                    LiftSwitch(checked = pc.isReversed, onCheckedChange = { viewModel.togglePortReverse(railIndex, pc.id) })
                }
            }
        }
    }

    val hasActionSettings = actionType != null && actionType.lowercase() !in listOf("emergency stop", "cruise control", "shift up", "shift down")
    if (hasActionSettings || rail != null) {
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (hasActionSettings) {
                Row(
                    Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.5.dp, LiftTheme.accent, RoundedCornerShape(18.dp))
                        .clickable { showActionSettings = true }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(LiftIcons.Gear, contentDescription = null, tint = LiftTheme.accent, modifier = Modifier.size(16.dp))
                    Text(stringResource(R.string.rc_pad_settings, logicOpLabel(actionType ?: "")), style = LiftTheme.type.bodySmall, fontWeight = FontWeight.SemiBold, color = LiftTheme.accent, maxLines = 1)
                }
            } else {
                Spacer(Modifier.width(1.dp))
            }
            if (rail != null) {
                Row(
                    Modifier.clip(RoundedCornerShape(8.dp)).clickable { viewModel.removeGamepadControl(target.id) }.padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(LiftIcons.Trash, contentDescription = null, tint = c.error, modifier = Modifier.size(16.dp))
                    Text(stringResource(R.string.rc_pad_remove), style = LiftTheme.type.caption, fontWeight = FontWeight.SemiBold, color = c.error)
                }
            }
        }
    }

    if (showAllActions) {
        RcDialogShell(title = stringResource(R.string.rc_pad_all_actions), onDismiss = { showAllActions = false }, width = 640.dp) {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                allPadActions.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { (name, description) ->
                            val current = actionType == name
                            val shape = RoundedCornerShape(16.dp)
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(shape)
                                    .background(if (current) LiftTheme.accent.copy(alpha = 0.18f) else c.card2)
                                    .border(1.dp, if (current) LiftTheme.accent.copy(alpha = 0.6f) else Color.Transparent, shape)
                                    .clickable {
                                        applyAction(name)
                                        showAllActions = false
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(logicOpLabel(name), style = LiftTheme.type.bodySmall, fontWeight = FontWeight.SemiBold, color = if (current) LiftTheme.accent else c.text)
                                Text(stringResource(description), style = LiftTheme.type.caption.copy(fontSize = 12.sp, lineHeight = 16.sp), color = c.muted)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showControlSettings) {
        RcDialogShell(title = stringResource(control.title) + " · " + stringResource(target.label), onDismiss = { showControlSettings = false }, width = 520.dp) {
            GamepadAxisRow(viewModel, target.id, stringResource(target.label))
        }
    }

    val currentAction = rail?.action
    if (showActionSettings && currentAction != null && railIndex >= 0) {
        ActionSettingsDialog(
            action = currentAction,
            index = railIndex,
            viewModel = viewModel,
            onDismiss = {
                showActionSettings = false
                viewModel.forceSaveRails()
            },
            onUpdate = { updated -> viewModel.updateRailActionSettings(railIndex, updated) }
        )
    }
}
