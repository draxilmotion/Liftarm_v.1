package com.draxilmotion.liftarm.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.theme.Inter
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import com.draxilmotion.liftarm.ui.theme.LiftYellow
import com.draxilmotion.liftarm.ui.theme.SpaceGrotesk
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt

private val WidgetInk = Color(0xFF121316)
private val WidgetGrey = Color(0xFFAEB3BC)
private val WidgetRed = Color(0xFFFF453A)

@Composable
private fun plateFill() = LiftTheme.colors.text.copy(alpha = 0.07f)

@Composable
private fun plateEdge() = LiftTheme.colors.text.copy(alpha = 0.22f)

@Composable
private fun Modifier.widgetPlate(shape: Shape): Modifier =
    this.clip(shape).background(plateFill(), shape).border(1.dp, plateEdge(), shape)

private fun returnMillis(widget: RcWidget) = (1500f - (widget.returnSpeed / 100f * 1400f)).toInt().coerceAtLeast(50)

@Composable
fun RealisticJoystick(widget: RcWidget? = null, isInteractive: Boolean = false, onInput: ((String, Float) -> Unit)? = null) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val axes = widget?.joystickAxes ?: "XY"
    val boxW = when (axes) { "X" -> 150.dp; "Y" -> 46.dp; else -> 120.dp }
    val boxH = when (axes) { "X" -> 46.dp; "Y" -> 120.dp; else -> 120.dp }
    val knob = when (axes) { "XY" -> 44.dp; else -> 40.dp }
    val limit = when (axes) { "X" -> 52.dp; "Y" -> 37.dp; else -> 34.dp }
    val limitPx = with(density) { limit.toPx() }
    var stickOffset by remember { mutableStateOf(Offset.Zero) }
    val shape = if (axes == "XY") CircleShape else RoundedCornerShape(23.dp)
    val line = LiftTheme.colors.text.copy(alpha = 0.08f)
    val sport = LocalRcTheme.current == RcThemeIds.SPORT
    val car = LocalRcTheme.current == RcThemeIds.CAR
    val cons = LocalRcTheme.current == RcThemeIds.CONSTRUCTION
    val tech = LocalRcTheme.current == RcThemeIds.TECHNIC
    val cock = LocalRcTheme.current == RcThemeIds.COCKPIT
    val kp = cockpitPalette()
    val train = LocalRcTheme.current == RcThemeIds.TRAIN
    val tp = trainPalette()
    val off = LocalRcTheme.current == RcThemeIds.OFFROAD
    val tread = rememberTreadBrush()
    val sp = sportPalette()
    val cp = carPalette()
    val carbon = rememberCarbonBrush(sp)

    Box(
        modifier = Modifier
            .size(boxW, boxH)
            .then(
                when {
                    sport -> Modifier.drawBehind { sportJoystickBase(sp, carbon, axes == "XY") }
                    car -> Modifier.drawBehind { carJoystickBase(cp, axes == "XY") }
                    cons -> Modifier.drawBehind { constructionJoystickBase(axes == "XY") }
                    tech -> Modifier.drawBehind { technicJoystickBase(axes == "XY") }
                    cock -> Modifier.drawBehind { cockpitJoystickBase(kp, axes == "XY") }
                    train -> Modifier.drawBehind { trainJoystickBase(tp, axes == "XY") }
                    off -> Modifier.drawBehind { offroadJoystickBase(tread, axes == "XY") }
                    else -> Modifier.widgetPlate(shape)
                }
            )
            .drawBehind {
                if (axes == "XY" && !sport && !car && !cons && !tech && !cock && !train && !off) {
                    val inset = 14f / 120f * size.width
                    drawLine(line, Offset(size.width / 2, inset), Offset(size.width / 2, size.height - inset), 1.dp.toPx())
                    drawLine(line, Offset(inset, size.height / 2), Offset(size.width - inset, size.height / 2), 1.dp.toPx())
                }
            }
            .pointerInput(isInteractive, axes) {
                if (!isInteractive) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.any { it.pressed }) {
                            val change = event.changes.first()
                            if (change.pressed && !change.previousPressed) haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val drag = change.position - center
                            val dx = if (axes == "Y") 0f else drag.x
                            val dy = if (axes == "X") 0f else drag.y
                            val dist = sqrt(dx * dx + dy * dy)
                            stickOffset = if (dist <= limitPx) Offset(dx, dy) else Offset(dx / dist * limitPx, dy / dist * limitPx)
                            onInput?.invoke("X", stickOffset.x / limitPx)
                            onInput?.invoke("Y", -(stickOffset.y / limitPx))
                        } else if (widget?.enableProportionalReturn == true) {
                            scope.launch {
                                val anim = Animatable(stickOffset, Offset.VectorConverter)
                                anim.animateTo(Offset.Zero, animationSpec = tween(returnMillis(widget))) {
                                    stickOffset = value
                                    onInput?.invoke("X", value.x / limitPx)
                                    onInput?.invoke("Y", -value.y / limitPx)
                                }
                            }
                        } else {
                            stickOffset = Offset.Zero
                            onInput?.invoke("X", 0f)
                            onInput?.invoke("Y", 0f)
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val animated by animateOffsetAsState(
            targetValue = if (isInteractive) stickOffset else Offset.Zero,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
            label = "joystick"
        )
        if (sport || car || cons || tech || cock || train || off) {
            Box(
                Modifier
                    .offset { IntOffset(animated.x.roundToInt(), animated.y.roundToInt()) }
                    .size(knob)
                    .drawBehind { if (sport) sportJoystickKnob(sp) else if (car) carJoystickKnob(cp) else if (cons) constructionKnob() else if (tech) technicKnob() else if (cock) cockpitStick(kp, axes == "XY") else if (train) trainKnob() else offroadKnob() }
            )
        } else {
            Box(
                Modifier
                    .offset { IntOffset(animated.x.roundToInt(), animated.y.roundToInt()) }
                    .size(knob)
                    .clip(CircleShape)
                    .background(LiftYellow),
                contentAlignment = Alignment.Center
            ) {
                if (axes == "XY") Box(Modifier.size(24.dp).border(2.dp, WidgetInk.copy(alpha = 0.35f), CircleShape))
            }
        }
    }
}

@Composable
fun RealisticButton(isInteractive: Boolean = false, onInput: ((Float) -> Unit)? = null) {
    val haptic = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, label = "button")
    LaunchedEffect(pressed) { onInput?.invoke(if (pressed) 1f else 0f) }
    val sport = LocalRcTheme.current == RcThemeIds.SPORT
    val car = LocalRcTheme.current == RcThemeIds.CAR
    val cons = LocalRcTheme.current == RcThemeIds.CONSTRUCTION
    val tech = LocalRcTheme.current == RcThemeIds.TECHNIC
    val cock = LocalRcTheme.current == RcThemeIds.COCKPIT
    val kp = cockpitPalette()
    val train = LocalRcTheme.current == RcThemeIds.TRAIN
    val off = LocalRcTheme.current == RcThemeIds.OFFROAD
    val tread = rememberTreadBrush()
    val sp = sportPalette()
    val cp = carPalette()
    val measurer = rememberTextMeasurer()
    val hazard = rememberHazardBrush(9f)

    Box(
        Modifier
            .size(84.dp)
            .then(
                when {
                    sport -> Modifier.drawBehind { sportStartButton(sp, measurer, pressed) }
                    car -> Modifier.drawBehind { carPushButton(cp, measurer, pressed) }
                    cons -> Modifier.drawBehind { constructionMushroom(hazard, pressed) }
                    tech -> Modifier.drawBehind { technicButton(pressed) }
                    cock -> Modifier.drawBehind { cockpitAnnunciator(kp, measurer, pressed) }
                    train -> Modifier.drawBehind { trainButton(pressed) }
                    off -> Modifier.drawBehind { offroadButton(tread, pressed) }
                    else -> Modifier.widgetPlate(CircleShape)
                }
            )
            .pointerInput(isInteractive) {
                if (isInteractive) detectTapGestures(onPress = {
                    pressed = true
                    haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    tryAwaitRelease()
                    pressed = false
                })
            },
        contentAlignment = Alignment.Center
    ) {
        if (!sport && !car && !cons && !tech && !cock && !train && !off) Box(
            Modifier
                .size(60.dp)
                .scale(scale)
                .drawBehind {
                    if (pressed) {
                        drawCircle(
                            Brush.radialGradient(listOf(LiftYellow.copy(alpha = 0.6f), Color.Transparent), radius = size.width / 2f + 18.dp.toPx()),
                            radius = size.width / 2f + 18.dp.toPx()
                        )
                        drawCircle(LiftYellow)
                    } else {
                        drawCircle(LiftYellow, radius = size.width / 2f - 1.5.dp.toPx(), style = Stroke(3.dp.toPx()))
                    }
                }
        )
    }
}

@Composable
fun RealisticDualButton(isInteractive: Boolean = false, onInput: ((Float) -> Unit)? = null) {
    val haptic = LocalHapticFeedback.current
    val sport = LocalRcTheme.current == RcThemeIds.SPORT
    val car = LocalRcTheme.current == RcThemeIds.CAR
    val cons = LocalRcTheme.current == RcThemeIds.CONSTRUCTION
    val tech = LocalRcTheme.current == RcThemeIds.TECHNIC
    val cock = LocalRcTheme.current == RcThemeIds.COCKPIT
    val kp = cockpitPalette()
    val train = LocalRcTheme.current == RcThemeIds.TRAIN
    val tp = trainPalette()
    val off = LocalRcTheme.current == RcThemeIds.OFFROAD
    val tread = rememberTreadBrush()
    val cp = carPalette()
    Row(
        Modifier
            .size(140.dp, 52.dp)
            .then(
                when {
                    sport -> Modifier
                    car -> Modifier.drawBehind { carRockerPlate(cp) }
                    cons -> Modifier.drawBehind { steelPlate(12.dp.toPx(), bolts = false) }
                    tech -> Modifier.drawBehind { technicDualBeam() }
                    cock -> Modifier.drawBehind { cockpitTrimPlate(kp) }
                    train -> Modifier.drawBehind { trainPlate(tp) }
                    off -> Modifier.drawBehind { offroadPlate(tread) }
                    else -> Modifier.widgetPlate(RoundedCornerShape(26.dp))
                }
            )
            .padding(4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        DualSubButton(LiftIcons.Left, isInteractive, haptic, { onInput?.invoke(-1f) }, { onInput?.invoke(0f) })
        DualSubButton(LiftIcons.Right, isInteractive, haptic, { onInput?.invoke(1f) }, { onInput?.invoke(0f) })
    }
}

@Composable
private fun DualSubButton(
    icon: ImageVector,
    isInteractive: Boolean,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    onPress: () -> Unit,
    onRelease: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, label = "dual")
    val sport = LocalRcTheme.current == RcThemeIds.SPORT
    val car = LocalRcTheme.current == RcThemeIds.CAR
    val cons = LocalRcTheme.current == RcThemeIds.CONSTRUCTION
    val tech = LocalRcTheme.current == RcThemeIds.TECHNIC
    val cock = LocalRcTheme.current == RcThemeIds.COCKPIT
    val kp = cockpitPalette()
    val train = LocalRcTheme.current == RcThemeIds.TRAIN
    val off = LocalRcTheme.current == RcThemeIds.OFFROAD
    val sp = sportPalette()
    val cp = carPalette()
    val carbon = rememberCarbonBrush(sp, 5f)
    val left = icon == LiftIcons.Left
    Box(
        Modifier
            .then(if (sport || car || cons || cock || train || off) Modifier.size(if (cock) 60.dp else if (off) 48.dp else 64.dp, if (cock) 38.dp else 44.dp) else Modifier.size(44.dp))
            .scale(scale)
            .then(
                when {
                    sport -> Modifier.drawBehind { sportPaddle(sp, carbon, left, pressed) }
                    car -> Modifier.drawBehind { carRockerKey(cp, left, pressed) }
                    cons -> Modifier.drawBehind { constructionJogKey(left, pressed) }
                    tech -> Modifier.drawBehind { technicDualKey(left, pressed) }
                    cock -> Modifier.drawBehind { cockpitTrimKey(kp, left, pressed) }
                    train -> Modifier.drawBehind { trainDualKey(left, pressed) }
                    off -> Modifier.drawBehind { offroadDualKey(left, pressed) }
                    else -> Modifier.clip(CircleShape).background(if (pressed) LiftYellow.copy(alpha = 0.75f) else LiftYellow)
                }
            )
            .pointerInput(isInteractive) {
                if (isInteractive) detectTapGestures(onPress = {
                    pressed = true
                    haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    onPress()
                    tryAwaitRelease()
                    pressed = false
                    onRelease()
                })
            },
        contentAlignment = Alignment.Center
    ) {
        if (!sport && !car && !cons && !tech && !cock && !train && !off) Icon(icon, contentDescription = null, tint = WidgetInk, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun RealisticToggle(isInteractive: Boolean = false, onInput: ((Float) -> Unit)? = null) {
    val haptic = LocalHapticFeedback.current
    var on by remember { mutableStateOf(false) }
    val knobX by animateDpAsState(if (on) 54.dp else 0.dp, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium), label = "toggle")
    val shape = RoundedCornerShape(26.dp)
    if (LocalRcTheme.current == RcThemeIds.SPORT) {
        val sp = sportPalette()
        val carbon = rememberCarbonBrush(sp)
        val measurer = rememberTextMeasurer()
        Box(
            Modifier
                .size(100.dp, 96.dp)
                .drawBehind { sportFlipSwitch(sp, carbon, measurer, on) }
                .clickable(enabled = isInteractive) {
                    on = !on
                    haptic.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    onInput?.invoke(if (on) 1f else 0f)
                }
        )
        return
    }
    if (LocalRcTheme.current == RcThemeIds.OFFROAD) {
        val tread = rememberTreadBrush()
        Box(
            Modifier
                .size(100.dp)
                .drawBehind { offroadToggle(tread, on) }
                .clickable(enabled = isInteractive) {
                    on = !on
                    haptic.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    onInput?.invoke(if (on) 1f else 0f)
                }
        )
        return
    }
    if (LocalRcTheme.current == RcThemeIds.TRAIN) {
        val lever by animateFloatAsState(if (on) 0f else 62f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium), label = "reverser")
        Box(
            Modifier
                .size(100.dp, 96.dp)
                .drawBehind { trainToggle(lever, on) }
                .clickable(enabled = isInteractive) {
                    on = !on
                    haptic.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    onInput?.invoke(if (on) 1f else 0f)
                }
        )
        return
    }
    if (LocalRcTheme.current == RcThemeIds.COCKPIT) {
        val kp = cockpitPalette()
        val measurer = rememberTextMeasurer()
        Box(
            Modifier
                .size(100.dp)
                .drawBehind { cockpitGuardedSwitch(kp, measurer, on) }
                .clickable(enabled = isInteractive) {
                    on = !on
                    haptic.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    onInput?.invoke(if (on) 1f else 0f)
                }
        )
        return
    }
    if (LocalRcTheme.current == RcThemeIds.TECHNIC) {
        val ink = technicInk()
        val measurer = rememberTextMeasurer()
        val tilt by animateFloatAsState(if (on) 35f else -35f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium), label = "lever")
        Box(
            Modifier
                .size(104.dp, 72.dp)
                .drawBehind { technicLever(measurer, ink, tilt, on) }
                .clickable(enabled = isInteractive) {
                    on = !on
                    haptic.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    onInput?.invoke(if (on) 1f else 0f)
                }
        )
        return
    }
    if (LocalRcTheme.current == RcThemeIds.CONSTRUCTION) {
        val muted = constructionMuted()
        val measurer = rememberTextMeasurer()
        val turn by animateFloatAsState(if (on) 0f else -90f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium), label = "rotary")
        Box(
            Modifier
                .size(96.dp)
                .drawBehind { constructionRotary(measurer, muted, turn, on) }
                .clickable(enabled = isInteractive) {
                    on = !on
                    haptic.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    onInput?.invoke(if (on) 1f else 0f)
                }
        )
        return
    }
    if (LocalRcTheme.current == RcThemeIds.CAR) {
        val cp = carPalette()
        val measurer = rememberTextMeasurer()
        Box(
            Modifier
                .size(108.dp, 56.dp)
                .drawBehind { carCapsule(cp, measurer, knobX / 54.dp, on) }
                .clickable(enabled = isInteractive) {
                    on = !on
                    haptic.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    onInput?.invoke(if (on) 1f else 0f)
                }
        )
        return
    }
    Box(
        Modifier
            .size(104.dp, 52.dp)
            .then(if (on) Modifier.clip(shape).background(LiftYellow, shape) else Modifier.widgetPlate(shape))
            .clickable(enabled = isInteractive) {
                on = !on
                haptic.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onInput?.invoke(if (on) 1f else 0f)
            }
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(Modifier.offset(x = knobX).size(42.dp).clip(CircleShape).background(if (on) WidgetInk else WidgetGrey))
    }
}

@Composable
fun RealisticSlider(widget: RcWidget? = null, isInteractive: Boolean = false, onInput: ((Float) -> Unit)? = null) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val negative = widget?.sliderNegative == true
    val springBack = widget?.sliderSpring == true
    val limit = with(density) { 48.dp.toPx() }
    val resting = if (negative && springBack) 0f else limit
    var raw by remember(widget?.sliderNegative, widget?.sliderSpring) { mutableFloatStateOf(resting) }

    fun valueOf(r: Float) = if (negative) -(r / limit) else 1f - ((r + limit) / (limit * 2))

    val shown = if (widget?.sliderDiscrete == true) {
        val step = (limit * 2) / 10f
        (raw / step).roundToInt() * step
    } else raw
    val animatedRaw by animateFloatAsState(shown, spring(stiffness = Spring.StiffnessMediumLow), label = "slider")
    val value = valueOf(animatedRaw)
    val frac = if (negative) (value + 1f) / 2f else value.coerceIn(0f, 1f)
    val centreLine = LiftTheme.colors.text.copy(alpha = 0.5f)
    val sport = LocalRcTheme.current == RcThemeIds.SPORT
    val car = LocalRcTheme.current == RcThemeIds.CAR
    val cons = LocalRcTheme.current == RcThemeIds.CONSTRUCTION
    val tech = LocalRcTheme.current == RcThemeIds.TECHNIC
    val cock = LocalRcTheme.current == RcThemeIds.COCKPIT
    val kp = cockpitPalette()
    val train = LocalRcTheme.current == RcThemeIds.TRAIN
    val tp = trainPalette()
    val off = LocalRcTheme.current == RcThemeIds.OFFROAD
    val sp = sportPalette()
    val cp = carPalette()
    val carbon = rememberCarbonBrush(sp)
    val hazard = rememberHazardBrush(8f)
    val sliderMeasurer = rememberTextMeasurer()

    Box(
        Modifier
            .size(if (cock) 56.dp else if (train || off) 52.dp else 44.dp, if (train || off) 128.dp else 124.dp)
            .then(if (sport || car || cons || tech || cock || train || off) Modifier else Modifier.widgetPlate(RoundedCornerShape(22.dp)))
            .pointerInput(widget?.id, negative, springBack, isInteractive) {
                if (!isInteractive) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    var released = false
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull()
                        if (change != null && change.pressed) {
                            raw = (raw + change.positionChange().y).coerceIn(-limit, limit)
                            onInput?.invoke(valueOf(raw))
                            change.consume()
                        } else if (change != null) {
                            released = true
                        }
                    } while (!released && event.changes.any { it.pressed })
                    if (widget?.sliderSpring == true) {
                        if (widget.enableProportionalReturn) {
                            scope.launch {
                                val anim = Animatable(raw)
                                anim.animateTo(resting, tween(returnMillis(widget))) {
                                    raw = this.value
                                    onInput?.invoke(valueOf(this.value))
                                }
                            }
                        } else {
                            raw = resting
                            onInput?.invoke(0f)
                        }
                    }
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (sport) {
                sportSlider(sp, carbon, frac, negative)
                return@Canvas
            }
            if (car) {
                carSlider(cp, frac, negative)
                return@Canvas
            }
            if (cons) {
                constructionLever(hazard, frac, negative)
                return@Canvas
            }
            if (tech) {
                technicSlider(frac, negative)
                return@Canvas
            }
            if (cock) {
                cockpitThrottle(kp, sliderMeasurer, frac, negative)
                return@Canvas
            }
            if (train) {
                trainNotch(tp, frac, negative)
                return@Canvas
            }
            if (off) {
                offroadSlider(frac, negative)
                return@Canvas
            }
            val h = size.height
            val thumbY = (h * (1f - frac)).coerceIn(14.dp.toPx(), h - 14.dp.toPx())
            if (negative) {
                val mid = h / 2f
                val top = minOf(mid, h * (1f - frac))
                val bottom = maxOf(mid, h * (1f - frac))
                drawRect(LiftYellow.copy(alpha = 0.35f), Offset(0f, top), Size(size.width, bottom - top))
                drawRect(centreLine, Offset(6.dp.toPx(), mid - 1.dp.toPx()), Size(size.width - 12.dp.toPx(), 2.dp.toPx()))
            } else {
                drawRect(LiftYellow.copy(alpha = 0.35f), Offset(0f, h * (1f - frac)), Size(size.width, h * frac))
            }
            drawRoundRect(
                LiftYellow,
                Offset(4.dp.toPx(), thumbY - 10.dp.toPx()),
                Size(size.width - 8.dp.toPx(), 20.dp.toPx()),
                androidx.compose.ui.geometry.CornerRadius(10.dp.toPx())
            )
        }
    }
}

@Composable
fun RealisticSteeringWheel(widget: RcWidget? = null, isInteractive: Boolean = false, onInput: ((Float) -> Unit)? = null) {
    val haptic = LocalHapticFeedback.current
    val angle = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val maxAngle = (widget?.wheelAngle ?: 1080) / 2f
    var lastTouch by remember { mutableFloatStateOf(0f) }
    val isArc = widget?.wheelStyle == "arc"
    val c = LiftTheme.colors
    val sport = LocalRcTheme.current == RcThemeIds.SPORT
    val car = LocalRcTheme.current == RcThemeIds.CAR
    val cons = LocalRcTheme.current == RcThemeIds.CONSTRUCTION
    val tech = LocalRcTheme.current == RcThemeIds.TECHNIC
    val cock = LocalRcTheme.current == RcThemeIds.COCKPIT
    val kp = cockpitPalette()
    val train = LocalRcTheme.current == RcThemeIds.TRAIN
    val tp = trainPalette()
    val off = LocalRcTheme.current == RcThemeIds.OFFROAD
    val sp = sportPalette()
    val cp = carPalette()
    val carbon = rememberCarbonBrush(sp, 4f)
    val hazard = rememberHazardBrush(10f)
    val measurer = rememberTextMeasurer()

    LaunchedEffect(angle.value) { onInput?.invoke(angle.value / maxAngle) }

    Box(
        Modifier
            .size(if (isArc) 140.dp else 124.dp, if (isArc) 100.dp else 124.dp)
            .pointerInput(widget?.id, isInteractive, widget?.wheelStyle) {
                if (!isInteractive) return@pointerInput
                fun arcAngleFor(p: Offset): Float {
                    val u = size.width / 140f
                    val pivot = Offset(70f * u, 104f * u)
                    val fromTop = Math.toDegrees(atan2((p.x - pivot.x).toDouble(), (pivot.y - p.y).toDouble())).toFloat()
                    return (fromTop / 60f).coerceIn(-1f, 1f) * maxAngle
                }
                detectDragGestures(
                    onDragStart = { o ->
                        haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                        scope.launch {
                            angle.stop()
                            if (isArc) angle.snapTo(arcAngleFor(o))
                        }
                        lastTouch = Math.toDegrees(atan2((o.y - size.height / 2f).toDouble(), (o.x - size.width / 2f).toDouble())).toFloat()
                    },
                    onDragEnd = {
                        if (widget?.wheelSpring == true) {
                            scope.launch {
                                when {
                                    widget.enableProportionalReturn -> angle.animateTo(0f, tween(returnMillis(widget)))
                                    widget.wheelSpringSmooth -> angle.animateTo(0f, spring(stiffness = Spring.StiffnessLow))
                                    else -> angle.snapTo(0f)
                                }
                            }
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        if (isArc) {
                            val a = arcAngleFor(change.position)
                            scope.launch { angle.snapTo(a) }
                            return@detectDragGestures
                        }
                        val now = Math.toDegrees(atan2((change.position.y - size.height / 2f).toDouble(), (change.position.x - size.width / 2f).toDouble())).toFloat()
                        var delta = now - lastTouch
                        if (delta > 180f) delta -= 360f else if (delta < -180f) delta += 360f
                        val next = (angle.value + delta).coerceIn(-maxAngle, maxAngle)
                        scope.launch { angle.snapTo(next) }
                        lastTouch = now
                    }
                )
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (sport) {
                if (isArc) sportArc(sp, carbon, angle.value / maxAngle) else sportWheel(sp, carbon, measurer, angle.value)
                return@Canvas
            }
            if (car) {
                if (isArc) carArc(cp, angle.value / maxAngle) else carWheel(cp, angle.value)
                return@Canvas
            }
            if (cons) {
                if (isArc) constructionArc(hazard, angle.value / maxAngle) else constructionWheel(angle.value)
                return@Canvas
            }
            if (tech) {
                if (isArc) technicArc(angle.value / maxAngle) else technicWheel(angle.value)
                return@Canvas
            }
            if (cock) {
                if (isArc) cockpitTiller(kp, angle.value / maxAngle) else cockpitYoke(kp, measurer, angle.value)
                return@Canvas
            }
            if (train) {
                if (isArc) trainArc(tp, angle.value / maxAngle) else trainWheel(angle.value)
                return@Canvas
            }
            if (off) {
                if (isArc) offroadArc(angle.value / maxAngle) else offroadWheel(angle.value)
                return@Canvas
            }
            if (isArc) {
                val u = size.width / 140f
                val pivot = Offset(70f * u, 104f * u)
                val r = 60f * u
                val tl = Offset(pivot.x - r, pivot.y - r)
                val sz = Size(r * 2, r * 2)
                val turn = (angle.value / maxAngle).coerceIn(-1f, 1f)
                drawArc(c.text.copy(alpha = 0.12f), 210f, 120f, false, tl, sz, style = Stroke(26f * u, cap = StrokeCap.Round))
                drawArc(LiftYellow.copy(alpha = 0.5f), 270f, turn * 60f, false, tl, sz, style = Stroke(26f * u))
                drawLine(c.text, Offset(70f * u, 32f * u), Offset(70f * u, 56f * u), 3f * u, cap = StrokeCap.Round)
                val rad = Math.toRadians((turn * 60f - 90f).toDouble())
                drawCircle(LiftYellow, 15f * u, Offset(pivot.x + r * kotlin.math.cos(rad).toFloat(), pivot.y + r * kotlin.math.sin(rad).toFloat()))
            } else {
                val u = size.width / 100f
                val ctr = center
                val rimMid = 41.5f * u
                val rimW = 9f * u
                val rimDark = Color(0xFF2B2E34)
                val edge = Color(0xFF9AA0AA)
                val rimTl = Offset(ctr.x - rimMid, ctr.y - rimMid)
                val rimSz = Size(rimMid * 2, rimMid * 2)
                drawCircle(c.text.copy(alpha = 0.08f), 49f * u, ctr)
                drawCircle(c.text.copy(alpha = 0.25f), 49f * u, ctr, style = Stroke(0.6f * u))
                rotate(angle.value, ctr) {
                    val spoke = Path().apply {
                        moveTo(ctr.x + 8f * u, ctr.y - 9f * u)
                        quadraticBezierTo(ctr.x + 24f * u, ctr.y - 5f * u, ctr.x + 38f * u, ctr.y - 5f * u)
                        lineTo(ctr.x + 38f * u, ctr.y + 5f * u)
                        quadraticBezierTo(ctr.x + 24f * u, ctr.y + 5f * u, ctr.x + 8f * u, ctr.y + 9f * u)
                        close()
                    }
                    listOf(0f, 180f, 90f).forEach { a -> rotate(a, ctr) { drawPath(spoke, WidgetGrey) } }
                    drawCircle(rimDark, rimMid, ctr, style = Stroke(rimW))
                    drawCircle(edge, 46f * u, ctr, style = Stroke(0.8f * u))
                    drawCircle(edge, 37f * u, ctr, style = Stroke(0.8f * u))
                    drawArc(LiftYellow, -32f, 64f, false, rimTl, rimSz, style = Stroke(rimW))
                    drawArc(LiftYellow, 148f, 64f, false, rimTl, rimSz, style = Stroke(rimW))
                    drawArc(Color.White, -94f, 8f, false, rimTl, rimSz, style = Stroke(rimW))
                    drawCircle(rimDark, 14f * u, ctr)
                    drawCircle(edge, 14f * u, ctr, style = Stroke(1f * u))
                    drawCircle(LiftYellow, 7.5f * u, ctr, style = Stroke(2.2f * u))
                }
            }
        }
    }
}

@Composable
private fun PedalShape(width: Int, height: Int, gas: Boolean, bars: Int, pressed: Boolean, modifier: Modifier) {
    val c = LiftTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val base = if (gas) LiftYellow else c.text
    val squash by animateFloatAsState(if (pressed) 0.9f else 1f, label = "pedal")
    if (LocalRcTheme.current == RcThemeIds.SPORT) {
        val sp = sportPalette()
        Box(
            modifier
                .size(width.dp, height.dp)
                .graphicsLayer { scaleY = squash; transformOrigin = TransformOrigin(0.5f, 1f) }
                .drawBehind { sportPedal(sp, gas, pressed) }
        )
        return
    }
    if (LocalRcTheme.current == RcThemeIds.OFFROAD) {
        Box(
            modifier
                .size(width.dp, height.dp)
                .graphicsLayer { scaleY = squash; transformOrigin = TransformOrigin(0.5f, 1f) }
                .drawBehind { offroadPedal(gas, pressed) }
        )
        return
    }
    if (LocalRcTheme.current == RcThemeIds.TRAIN) {
        val tp = trainPalette()
        Box(
            modifier
                .size(width.dp, height.dp)
                .graphicsLayer { scaleY = squash; transformOrigin = TransformOrigin(0.5f, 1f) }
                .drawBehind { trainPedal(tp, gas, pressed) }
        )
        return
    }
    if (LocalRcTheme.current == RcThemeIds.COCKPIT) {
        val kp = cockpitPalette()
        Box(
            modifier
                .size(width.dp, height.dp)
                .graphicsLayer { scaleY = squash; transformOrigin = TransformOrigin(0.5f, 1f) }
                .drawBehind { cockpitRudder(kp, pressed) }
        )
        return
    }
    if (LocalRcTheme.current == RcThemeIds.TECHNIC) {
        Box(
            modifier
                .size(width.dp, height.dp)
                .graphicsLayer { scaleY = squash; transformOrigin = TransformOrigin(0.5f, 1f) }
                .drawBehind { technicPedal(gas, pressed) }
        )
        return
    }
    if (LocalRcTheme.current == RcThemeIds.CONSTRUCTION) {
        val checker = rememberCheckerBrush()
        val hazard = rememberHazardBrush(6f)
        Box(
            modifier
                .size(width.dp, height.dp)
                .graphicsLayer { scaleY = squash; transformOrigin = TransformOrigin(0.5f, 1f) }
                .drawBehind { constructionPedal(checker, hazard, gas, pressed) }
        )
        return
    }
    if (LocalRcTheme.current == RcThemeIds.CAR) {
        val cp = carPalette()
        Box(
            modifier
                .size(width.dp, height.dp)
                .graphicsLayer { scaleY = squash; transformOrigin = TransformOrigin(0.5f, 1f) }
                .drawBehind { carPedal(cp, gas, pressed) }
        )
        return
    }
    Column(
        modifier
            .size(width.dp, height.dp)
            .graphicsLayer { scaleY = squash; transformOrigin = TransformOrigin(0.5f, 1f) }
            .clip(shape)
            .background(Brush.verticalGradient(listOf(base.copy(alpha = if (gas) (if (pressed) 0.5f else 0.3f) else (if (pressed) 0.28f else 0.16f)), base.copy(alpha = if (gas) 0.08f else 0.05f))), shape)
            .border(1.dp, if (gas) LiftYellow.copy(alpha = 0.7f) else c.text.copy(alpha = 0.25f), shape)
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        repeat(bars) {
            Box(
                Modifier
                    .width(if (gas) 22.dp else 28.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (gas) LiftYellow.copy(alpha = 0.8f) else c.text.copy(alpha = 0.35f))
            )
        }
    }
}

@Composable
fun RealisticPedals(widget: RcWidget, isInteractive: Boolean = false, viewModel: MocInternalViewModel, onInput: ((String, Float) -> Unit)? = null) {
    val haptic = LocalHapticFeedback.current
    val gear = widget.pedalsGear
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (gear) DnrSelector(widget, isInteractive, viewModel, compact = true)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
            listOf(0, 1).forEach { index ->
                var pressed by remember { mutableStateOf(false) }
                val sub = if (index == 0) "LEFT" else "RIGHT"
                PedalShape(
                    width = if (index == 0) 50 else 40,
                    height = if (index == 0) (if (gear) 54 else 66) else (if (gear) 78 else 96),
                    gas = index == 1,
                    bars = if (index == 0) 4 else 5,
                    pressed = pressed,
                    modifier = Modifier.pointerInput(isInteractive) {
                        if (isInteractive) detectTapGestures(onPress = {
                            pressed = true
                            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            onInput?.invoke(sub, if (index == 0) -1f else 1f)
                            tryAwaitRelease()
                            pressed = false
                            onInput?.invoke(sub, 0f)
                        })
                    }
                )
            }
        }
    }
}

@Composable
private fun DnrSelector(widget: RcWidget, isInteractive: Boolean, viewModel: MocInternalViewModel, compact: Boolean) {
    val haptic = LocalHapticFeedback.current
    val c = LiftTheme.colors
    val sport = LocalRcTheme.current == RcThemeIds.SPORT
    val car = LocalRcTheme.current == RcThemeIds.CAR
    val cons = LocalRcTheme.current == RcThemeIds.CONSTRUCTION
    val tech = LocalRcTheme.current == RcThemeIds.TECHNIC
    val cock = LocalRcTheme.current == RcThemeIds.COCKPIT
    val kp = cockpitPalette()
    val train = LocalRcTheme.current == RcThemeIds.TRAIN
    val tp = trainPalette()
    val off = LocalRcTheme.current == RcThemeIds.OFFROAD
    val tread = rememberTreadBrush()
    val sp = sportPalette()
    val cp = carPalette()
    val carbon = rememberCarbonBrush(sp)
    val measurer = rememberTextMeasurer()
    val plateRadius = if (compact) 14.dp else 20.dp
    val muted = constructionMuted()
    val ink = technicInk()
    Row(
        Modifier
            .then(
                when {
                    sport -> Modifier.drawBehind { sportCarbonPlate(sp, carbon, plateRadius.toPx()) }
                    car -> Modifier.drawBehind { carDnrPlate(cp) }
                    cons -> Modifier.drawBehind { steelPlate(12.dp.toPx(), bolts = !compact) }
                    tech -> Modifier
                    cock -> Modifier.drawBehind { cockpitPlate(kp, radius = 8.dp.toPx(), screws = !compact) }
                    train -> Modifier.drawBehind { trainDnrPlate(tp) }
                    off -> Modifier.drawBehind { offroadPlate(tread, radius = 14.dp.toPx(), bolts = !compact) }
                    else -> Modifier.widgetPlate(RoundedCornerShape(plateRadius))
                }
            )
            .padding(if (cons) (if (compact) 6.dp else 12.dp) else if (tech) 0.dp else if (cock || train) (if (compact) 5.dp else 12.dp) else if (off) (if (compact) 5.dp else 10.dp) else if (compact) 4.dp else 5.dp),
        horizontalArrangement = Arrangement.spacedBy(if (cons || tech || off) 0.dp else if (compact) 4.dp else 6.dp)
    ) {
        listOf("D" to 1f, "N" to 0f, "R" to -1f).forEachIndexed { index, (label, value) ->
            val selected = viewModel.globalGearboxState == value
            Box(
                Modifier
                    .then(if (train) Modifier.size(if (compact) 30.dp else 38.dp) else if (off) Modifier.size(if (compact) 34.dp else 44.dp, if (compact) 36.dp else 48.dp) else if (cons || tech) Modifier.size(if (compact) 32.dp else 44.dp, if (compact) 36.dp else 48.dp) else Modifier.size(if (compact) 30.dp else 36.dp, if (compact) 26.dp else 36.dp))
                    .then(
                        if (sport) Modifier.drawBehind { sportGearCell(sp, measurer, label, selected, (if (compact) 13.sp else 16.sp).toPx()) }
                        else if (car) Modifier.drawBehind { carGearCell(cp, measurer, label, selected, (if (compact) 13.sp else 16.sp).toPx()) }
                        else if (cons) Modifier.drawBehind { constructionShuttleCell(measurer, muted, label, selected, index == 0, index == 2) }
                        else if (tech) Modifier.drawBehind { technicDnrCell(measurer, ink, label, selected, index == 0, index == 2) }
                        else if (cock) Modifier.drawBehind { cockpitGearCell(kp, measurer, label, selected, (if (compact) 13.sp else 18.sp).toPx()) }
                        else if (train) Modifier.drawBehind { trainGearCell(measurer, label, selected, (if (compact) 14.sp else 18.sp).toPx()) }
                        else if (off) Modifier.drawBehind { offroadGearCell(measurer, label, selected, index == 0, index == 2, (if (compact) 11.sp else 15.sp).toPx()) }
                        else Modifier.clip(RoundedCornerShape(if (compact) 10.dp else 14.dp)).background(if (selected) LiftYellow else c.text.copy(alpha = 0.1f))
                    )
                    .clickable(enabled = isInteractive) {
                        if (viewModel.globalGearboxState != value) {
                            viewModel.globalGearboxState = value
                            viewModel.updateGearboxState(widget.id, label)
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (!sport && !car && !cons && !tech && !cock && !train && !off) Text(
                    label,
                    style = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = if (compact) 13.sp else 16.sp),
                    color = if (selected) WidgetInk else c.text
                )
            }
        }
    }
}

@Composable
private fun StepperBody(value: Int, isInteractive: Boolean, canMinus: Boolean, canPlus: Boolean, onMinus: () -> Unit, onPlus: () -> Unit) {
    val c = LiftTheme.colors
    if (LocalRcTheme.current == RcThemeIds.SPORT) {
        val sp = sportPalette()
        val carbon = rememberCarbonBrush(sp, 5f)
        val measurer = rememberTextMeasurer()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(40.dp, 52.dp).drawBehind { sportStepKey(sp, carbon, measurer, false, isInteractive && canMinus) }.clickable(enabled = isInteractive && canMinus, onClick = onMinus))
            Box(
                Modifier.size(56.dp, 52.dp).clip(RoundedCornerShape(8.dp)).background(sp.well).border(1.dp, sp.line, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(value.toString(), style = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 28.sp), color = sp.red2)
            }
            Box(Modifier.size(40.dp, 52.dp).drawBehind { sportStepKey(sp, carbon, measurer, true, isInteractive && canPlus) }.clickable(enabled = isInteractive && canPlus, onClick = onPlus))
        }
        return
    }
    if (LocalRcTheme.current == RcThemeIds.OFFROAD) {
        val tread = rememberTreadBrush()
        Row(
            Modifier.drawBehind { offroadPlate(tread, radius = 14.dp.toPx(), bolts = false) }.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(Modifier.size(44.dp).drawBehind { offroadStepKey(false, isInteractive && canMinus) }.clip(RoundedCornerShape(12.dp)).clickable(enabled = isInteractive && canMinus, onClick = onMinus))
            Box(Modifier.size(38.dp, 40.dp).clip(RoundedCornerShape(6.dp)).background(Ox.deep), contentAlignment = Alignment.Center) {
                Text(value.toString(), style = TextStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 22.sp), color = Ox.orange)
            }
            Box(Modifier.size(44.dp).drawBehind { offroadStepKey(true, isInteractive && canPlus) }.clip(RoundedCornerShape(12.dp)).clickable(enabled = isInteractive && canPlus, onClick = onPlus))
        }
        return
    }
    if (LocalRcTheme.current == RcThemeIds.TRAIN) {
        val tp = trainPalette()
        Row(
            Modifier.drawBehind { trainPlate(tp, rivets = false, brassEdge = true) }.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.size(38.dp).drawBehind { trainStepKey(false, isInteractive && canMinus) }.clip(CircleShape).clickable(enabled = isInteractive && canMinus, onClick = onMinus))
            Box(Modifier.size(40.dp, 42.dp).drawBehind { trainStepWindow() }, contentAlignment = Alignment.Center) {
                Text(value.toString(), style = TextStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 22.sp), color = Tr.cream)
            }
            Box(Modifier.size(38.dp).drawBehind { trainStepKey(true, isInteractive && canPlus) }.clip(CircleShape).clickable(enabled = isInteractive && canPlus, onClick = onPlus))
        }
        return
    }
    if (LocalRcTheme.current == RcThemeIds.COCKPIT) {
        val kp = cockpitPalette()
        Row(
            Modifier.drawBehind { cockpitPlate(kp) }.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(Modifier.size(36.dp).drawBehind { cockpitStepKey(kp, false, isInteractive && canMinus) }.clip(CircleShape).clickable(enabled = isInteractive && canMinus, onClick = onMinus))
            Column(
                Modifier.size(48.dp, 38.dp).clip(RoundedCornerShape(3.dp)).background(Color.Black).border(1.dp, Color(0xFF3A3F44), RoundedCornerShape(3.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("ALT", style = TextStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 7.sp, lineHeight = 8.sp), color = kp.cyan)
                Text(value.toString(), style = TextStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 18.sp), color = kp.green)
            }
            Box(Modifier.size(36.dp).drawBehind { cockpitStepKey(kp, true, isInteractive && canPlus) }.clip(CircleShape).clickable(enabled = isInteractive && canPlus, onClick = onPlus))
        }
        return
    }
    if (LocalRcTheme.current == RcThemeIds.TECHNIC) {
        val ink = technicInk()
        Box(contentAlignment = Alignment.Center) {
            Box(Modifier.size(156.dp, 14.dp).drawBehind { technicBeam(Offset.Zero, 13, true, Tx.light, size.width / 13f) })
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Box(Modifier.size(38.dp).drawBehind { technicStepKey(false, isInteractive && canMinus) }.clip(CircleShape).clickable(enabled = isInteractive && canMinus, onClick = onMinus))
                Box(
                    Modifier.size(38.dp, 34.dp).clip(RoundedCornerShape(6.dp)).background(ink.face).border(1.dp, Tx.yellow, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(value.toString(), style = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 20.sp), color = Tx.yellow)
                }
                Box(Modifier.size(38.dp).drawBehind { technicStepKey(true, isInteractive && canPlus) }.clip(CircleShape).clickable(enabled = isInteractive && canPlus, onClick = onPlus))
            }
        }
        return
    }
    if (LocalRcTheme.current == RcThemeIds.CONSTRUCTION) {
        Row(
            Modifier.drawBehind { steelPlate(12.dp.toPx()) }.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.size(42.dp).drawBehind { constructionRubberKey(false, isInteractive && canMinus) }.clickable(enabled = isInteractive && canMinus, onClick = onMinus))
            Box(
                Modifier.size(34.dp, 38.dp).clip(RoundedCornerShape(4.dp)).background(Cx.lcd).border(1.dp, Color.Black, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(value.toString(), style = TextStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 22.sp), color = Cx.lcdText)
            }
            Box(Modifier.size(42.dp).drawBehind { constructionRubberKey(true, isInteractive && canPlus) }.clickable(enabled = isInteractive && canPlus, onClick = onPlus))
        }
        return
    }
    if (LocalRcTheme.current == RcThemeIds.CAR) {
        val cp = carPalette()
        Row(
            Modifier.drawBehind { carDnrPlate(cp) }.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(Modifier.size(44.dp).drawBehind { carStepKey(cp, false, isInteractive && canMinus) }.clip(CircleShape).clickable(enabled = isInteractive && canMinus, onClick = onMinus))
            Text(
                value.toString(),
                style = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 26.sp),
                color = cp.accent,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.width(48.dp)
            )
            Box(Modifier.size(44.dp).drawBehind { carStepKey(cp, true, isInteractive && canPlus) }.clip(CircleShape).clickable(enabled = isInteractive && canPlus, onClick = onPlus))
        }
        return
    }
    Row(
        Modifier.widgetPlate(RoundedCornerShape(28.dp)).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        StepperKey(LiftIcons.Minus, isInteractive && canMinus, onMinus)
        Text(
            value.toString(),
            style = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 22.sp),
            color = c.text,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.width(40.dp)
        )
        StepperKey(LiftIcons.Plus, isInteractive && canPlus, onPlus)
    }
}

@Composable
private fun StepperKey(icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(LiftYellow)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = WidgetInk, modifier = Modifier.size(24.dp))
    }
}

@Composable
fun RealisticStepper(widget: RcWidget, isInteractive: Boolean, onInput: ((String, Float) -> Unit)? = null) {
    val haptic = LocalHapticFeedback.current
    val limit = widget.stepperLimit.coerceAtLeast(1)
    val min = if (widget.stepperNegative) -limit else 1
    var value by remember(widget.stepperNegative, limit) { mutableIntStateOf(if (widget.stepperNegative) 0 else 1) }
    StepperBody(
        value = value,
        isInteractive = isInteractive,
        canMinus = value > min,
        canPlus = value < limit,
        onMinus = {
            value--
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onInput?.invoke("", value.toFloat())
        },
        onPlus = {
            value++
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onInput?.invoke("", value.toFloat())
        }
    )
}

@Composable
fun RealisticGearbox(widget: RcWidget, isInteractive: Boolean, viewModel: MocInternalViewModel) {
    val haptic = LocalHapticFeedback.current
    if (widget.gearboxMode == "NUMERIC") {
        var value by remember { mutableIntStateOf(1) }
        StepperBody(
            value = value,
            isInteractive = isInteractive,
            canMinus = value > 1,
            canPlus = value < widget.gearboxMaxGears,
            onMinus = {
                value--
                viewModel.processWidgetInput(widget.id, "", value.toFloat())
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            },
            onPlus = {
                value++
                viewModel.processWidgetInput(widget.id, "", value.toFloat())
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            }
        )
    } else {
        DnrSelector(widget, isInteractive, viewModel, compact = false)
    }
}

@Composable
private fun UnlinkedBadge(width: Int, height: Int, shape: Shape) {
    Box(Modifier.size(width.dp, height.dp).widgetPlate(shape), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.rc_w_unlinked), style = LiftTheme.type.caption.copy(fontSize = 11.sp), fontWeight = FontWeight.SemiBold, color = LiftTheme.colors.muted)
    }
}

@Composable
fun RealisticGauge(widgetType: RcWidgetType, viewModel: MocInternalViewModel, hubId: String?, ports: List<String> = emptyList(), action: ActionBlock? = null) {
    val batteryLevels by viewModel.hubBatteryLevels.collectAsState()
    val speedLevels by viewModel.portSpeedLevels.collectAsState()
    val commandedSpeeds by viewModel.commandedSpeeds.collectAsState()
    val c = LiftTheme.colors
    val isPreview = hubId == "PREVIEW"
    val sport = LocalRcTheme.current == RcThemeIds.SPORT
    val car = LocalRcTheme.current == RcThemeIds.CAR
    val cons = LocalRcTheme.current == RcThemeIds.CONSTRUCTION
    val tech = LocalRcTheme.current == RcThemeIds.TECHNIC
    val cock = LocalRcTheme.current == RcThemeIds.COCKPIT
    val kp = cockpitPalette()
    val train = LocalRcTheme.current == RcThemeIds.TRAIN
    val off = LocalRcTheme.current == RcThemeIds.OFFROAD
    val tread = rememberTreadBrush()
    val sp = sportPalette()
    val cp = carPalette()
    val carbon = rememberCarbonBrush(sp)
    val measurer = rememberTextMeasurer()

    if (widgetType == RcWidgetType.BATTERY) {
        if (hubId == null) {
            UnlinkedBadge(140, 52, RoundedCornerShape(26.dp))
            return
        }
        val level = if (isPreview) 100 else batteryLevels[hubId] ?: 0
        val low = level <= 15
        if (sport) {
            Box(Modifier.size(166.dp, 52.dp).drawBehind { sportFuel(sp, carbon, measurer, level, low) })
            return
        }
        if (car) {
            Box(Modifier.size(156.dp, 52.dp).drawBehind { carEvBattery(cp, measurer, level, low) })
            return
        }
        if (cons) {
            Box(Modifier.size(164.dp, 54.dp).drawBehind { constructionVolt(measurer, level, low) })
            return
        }
        if (tech) {
            val ink = technicInk()
            Box(Modifier.size(154.dp, 52.dp).drawBehind { technicBattery(measurer, ink, level, low) })
            return
        }
        if (cock) {
            Box(Modifier.size(152.dp, 52.dp).drawBehind { cockpitEicas(kp, measurer, level, low) })
            return
        }
        if (train) {
            Box(Modifier.size(158.dp, 52.dp).drawBehind { trainBattery(measurer, level, low) })
            return
        }
        if (off) {
            Box(Modifier.size(164.dp, 54.dp).drawBehind { offroadBattery(tread, measurer, level, low) })
            return
        }
        val tone = if (low) WidgetRed else c.connected
        val shape = RoundedCornerShape(26.dp)
        Row(
            Modifier
                .height(52.dp)
                .drawBehind {
                    if (low) drawRoundRect(
                        Brush.radialGradient(listOf(WidgetRed.copy(alpha = 0.35f), Color.Transparent), radius = size.width / 1.6f),
                        Offset(-14.dp.toPx(), -14.dp.toPx()),
                        Size(size.width + 28.dp.toPx(), size.height + 28.dp.toPx()),
                        androidx.compose.ui.geometry.CornerRadius(40.dp.toPx())
                    )
                }
                .clip(shape)
                .background(plateFill(), shape)
                .border(1.dp, if (low) WidgetRed.copy(alpha = 0.7f) else plateEdge(), shape)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(Modifier.size(40.dp, 20.dp).border(2.dp, tone, RoundedCornerShape(5.dp)).padding(4.dp)) {
                Box(Modifier.fillMaxHeight().fillMaxWidth((level / 100f).coerceIn(0.04f, 1f)).clip(RoundedCornerShape(2.dp)).background(tone))
            }
            Text("$level%", style = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 20.sp), color = c.text)
        }
        return
    }

    if (hubId == null) {
        UnlinkedBadge(116, 116, CircleShape)
        return
    }
    val unit = action?.speedUnit?.takeIf { it != SPEED_UNIT_PERCENT && (action.wheelDiameterMm) > 0f && (isPreview || viewModel.hubHasPositionFeedback(hubId)) } ?: SPEED_UNIT_PERCENT
    val real = unit != SPEED_UNIT_PERCENT
    if (real && !isPreview) {
        LaunchedEffect(hubId, ports) { viewModel.watchSpeedPorts(hubId, ports) }
    }
    val motion by viewModel.portMotion.collectAsState()
    val now by produceState(android.os.SystemClock.elapsedRealtime(), real) {
        while (real) {
            delay(200)
            value = android.os.SystemClock.elapsedRealtime()
        }
    }
    val speeds: Collection<Int> = if (isPreview) listOf(62) else {
        val prefix = "$hubId/"
        val sent = commandedSpeeds.filterKeys { it.startsWith(prefix) && (ports.isEmpty() || ports.contains(it.removePrefix(prefix))) }.values
        if (sent.isNotEmpty()) sent else speedLevels.filterKeys { it.startsWith("${hubId}_") }.values
    }
    val realSpeed: Float = if (!real || action == null) 0f else if (isPreview) 6.4f else {
        val degPerSec = ports.mapNotNull { p ->
            val index = "ABCDEF".indexOf(p.firstOrNull() ?: ' ')
            motion["${hubId}_$index"]?.takeIf { now - it.second < 400L }?.first?.let { abs(it) }
        }.maxOrNull() ?: 0f
        val motorGear = action.gearMotor.takeIf { it > 0f } ?: 1f
        val wheelGear = action.gearWheel.takeIf { it > 0f } ?: 1f
        val wheelTurnsPerSec = degPerSec / 360f * motorGear / wheelGear
        val kmh = wheelTurnsPerSec * Math.PI.toFloat() * action.wheelDiameterMm * 0.0036f
        if (unit == SPEED_UNIT_MPH) kmh * 0.621371f else kmh
    }
    var scaleMax by remember(unit) { mutableFloatStateOf(10f) }
    if (real) {
        val nice = listOf(10f, 15f, 20f, 30f, 40f, 60f, 80f, 100f, 150f, 200f)
        val need = nice.firstOrNull { it >= realSpeed } ?: realSpeed
        if (need > scaleMax) scaleMax = need
    }
    val top = if (real) realSpeed.roundToInt() else abs(speeds.maxByOrNull { abs(it) } ?: 0).coerceIn(0, 100)
    val label = if (real) (if (realSpeed < 10f) String.format(java.util.Locale.US, "%.1f", realSpeed) else realSpeed.roundToInt().toString()) else top.toString()
    val percentShown = if (real) (realSpeed / scaleMax * 100f).coerceIn(0f, 100f) else top.toFloat()
    val unitLabel = when (unit) {
        SPEED_UNIT_KMH -> stringResource(R.string.rc_w_speed_kmh)
        SPEED_UNIT_MPH -> stringResource(R.string.rc_w_speed_mph)
        else -> stringResource(R.string.rc_w_speed_unit)
    }
    val dialUnit = when (unit) {
        SPEED_UNIT_KMH -> "KM/H"
        SPEED_UNIT_MPH -> "MPH"
        else -> null
    }
    val animated by animateFloatAsState(percentShown, tween(200), label = "speed")
    val track = c.text.copy(alpha = 0.14f)
    if (sport) {
        Box(Modifier.size(116.dp).drawBehind { sportTacho(sp, carbon, measurer, animated / 100f, label) })
        return
    }
    if (car) {
        val carUnit = dialUnit ?: stringResource(R.string.rc_gauge_speed)
        Box(Modifier.size(116.dp).drawBehind { carCluster(cp, measurer, animated / 100f, label, carUnit) })
        return
    }
    if (cons) {
        Box(Modifier.size(116.dp).drawBehind { constructionGauge(measurer, animated / 100f, label, if (real) unitLabel else "%", if (real) scaleMax.roundToInt() else 100) })
        return
    }
    if (tech) {
        val ink = technicInk()
        Box(Modifier.size(116.dp).drawBehind { technicGauge(measurer, ink, animated / 100f, label) })
        return
    }
    if (cock) {
        val cockpitUnit = dialUnit ?: stringResource(R.string.rc_gauge_spd)
        Box(Modifier.size(116.dp).drawBehind { cockpitAirspeed(kp, measurer, animated / 100f, label, cockpitUnit) })
        return
    }
    if (train) {
        Box(Modifier.size(116.dp).drawBehind { trainGauge(measurer, animated / 100f, label) })
        return
    }
    if (off) {
        Box(Modifier.size(116.dp).drawBehind { offroadGauge(measurer, animated / 100f, label) })
        return
    }
    Box(Modifier.size(116.dp).widgetPlate(CircleShape), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val u = size.width / 116f
            val r = 52f * u
            val tl = Offset(center.x - r, center.y - r)
            val sz = Size(r * 2, r * 2)
            drawArc(track, 135f, 270f, false, tl, sz, style = Stroke(6f * u, cap = StrokeCap.Round))
            if (animated > 0.5f) drawArc(LiftYellow, 135f, 270f * animated / 100f, false, tl, sz, style = Stroke(6f * u, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 30.sp), color = c.text)
            Text(unitLabel, style = TextStyle(fontFamily = Inter, fontSize = 11.sp), color = c.muted)
        }
    }
}

@Composable
fun RealisticTiltWidget(viewModel: MocInternalViewModel, hubId: String?, tiltAlert: Boolean) {
    val tiltLevels by viewModel.hubTiltLevels.collectAsState()
    val isPreview = hubId == "PREVIEW"
    val tilt = if (isPreview || hubId == null) TiltAngles(0, 0, 0) else (tiltLevels[hubId] ?: TiltAngles(0, 0, 0))
    val live = tiltAlert && hubId != null && !isPreview
    val pitchOver = live && abs(tilt.pitch) > 45
    val rollOver = live && abs(tilt.roll) > 45

    val context = LocalContext.current
    LaunchedEffect(pitchOver || rollOver) {
        if (pitchOver || rollOver) {
            val vibrator: android.os.Vibrator? = if (android.os.Build.VERSION.SDK_INT >= 31) {
                (context.getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? android.os.Vibrator
            }
            if (vibrator != null && AppHaptics.enabled) {
                if (android.os.Build.VERSION.SDK_INT >= 26) {
                    vibrator.vibrate(android.os.VibrationEffect.createOneShot(250L, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(250L)
                }
            }
        }
    }

    if (hubId == null) {
        UnlinkedBadge(162, 82, RoundedCornerShape(44.dp))
        return
    }
    val sport = LocalRcTheme.current == RcThemeIds.SPORT
    val car = LocalRcTheme.current == RcThemeIds.CAR
    val cons = LocalRcTheme.current == RcThemeIds.CONSTRUCTION
    val tech = LocalRcTheme.current == RcThemeIds.TECHNIC
    val cock = LocalRcTheme.current == RcThemeIds.COCKPIT
    val kp = cockpitPalette()
    val train = LocalRcTheme.current == RcThemeIds.TRAIN
    val off = LocalRcTheme.current == RcThemeIds.OFFROAD
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.then(if (sport || car || cons || tech || cock || train || off) Modifier else Modifier.widgetPlate(RoundedCornerShape(44.dp))).padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (cons) {
                val measurer = rememberTextMeasurer()
                Canvas(Modifier.size(72.dp)) { constructionBubble(measurer, "PITCH", tilt.pitch, pitchOver) }
                Canvas(Modifier.size(72.dp)) { constructionBubble(measurer, "ROLL", tilt.roll, rollOver) }
            } else if (tech) {
                val measurer = rememberTextMeasurer()
                Canvas(Modifier.size(72.dp)) { technicDial(measurer, "PITCH", tilt.pitch, pitchOver, roll = false) }
                Canvas(Modifier.size(72.dp)) { technicDial(measurer, "ROLL", tilt.roll, rollOver, roll = true) }
            } else if (cock) {
                val measurer = rememberTextMeasurer()
                Canvas(Modifier.size(72.dp)) { cockpitAdi(kp, measurer, "PITCH", tilt.pitch, pitchOver, roll = false) }
                Canvas(Modifier.size(72.dp)) { cockpitAdi(kp, measurer, "ROLL", tilt.roll, rollOver, roll = true) }
            } else if (train) {
                val measurer = rememberTextMeasurer()
                Canvas(Modifier.size(72.dp)) { trainTilt(measurer, "PITCH", tilt.pitch, pitchOver, roll = false) }
                Canvas(Modifier.size(72.dp)) { trainTilt(measurer, "ROLL", tilt.roll, rollOver, roll = true) }
            } else if (off) {
                val measurer = rememberTextMeasurer()
                Canvas(Modifier.size(72.dp)) { offroadTilt(measurer, "PITCH", tilt.pitch, pitchOver, roll = false) }
                Canvas(Modifier.size(72.dp)) { offroadTilt(measurer, "ROLL", tilt.roll, rollOver, roll = true) }
            } else {
                TiltDial("PITCH", tilt.pitch, pitchOver, roll = false, sport = sport, car = car)
                TiltDial("ROLL", tilt.roll, rollOver, roll = true, sport = sport, car = car)
            }
        }
        Text(stringResource(R.string.rc_w_yaw, tilt.yaw), style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 10.sp), color = LiftTheme.colors.muted)
    }
}

@Composable
private fun TiltDial(label: String, angle: Int, over: Boolean, roll: Boolean, sport: Boolean = false, car: Boolean = false) {
    val measurer = rememberTextMeasurer()
    val sp = sportPalette()
    val cp = carPalette()
    val sky = if (over) Color(0x4DFF453A) else if (sport) Color(0xFF2A2A30) else if (car) cp.sky else Color(0x474DA3FF)
    val ground = if (over) Color(0x73781414) else if (sport) Color(0xFF121214) else if (car) cp.ground else Color(0x4D966E3C)
    val horizon = if (over) WidgetRed else if (sport) sp.red else if (car) cp.accent else LiftYellow
    val ring = if (over) WidgetRed.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.35f)
    Canvas(Modifier.size(72.dp)) {
        val u = size.width / 72f
        val ctr = Offset(36f * u, 36f * u)
        if (sport) drawCircle(sp.metal(0f, size.height), 36f * u, ctr)
        if (car) drawCircle(carChrome(0f, size.height), 36f * u, ctr)
        val circle = Path().apply { addOval(androidx.compose.ui.geometry.Rect(ctr, 35f * u)) }
        clipPath(circle) {
            val shift = if (roll) 0f else (angle.coerceIn(-45, 45) / 45f) * 27f * u
            rotate(if (roll) -angle.toFloat() else 0f, ctr) {
                translate(top = shift) {
                    drawRect(sky, Offset(-40f * u, -80f * u), Size(152f * u, 116f * u))
                    drawRect(ground, Offset(-40f * u, 36f * u), Size(152f * u, 116f * u))
                    drawLine(horizon, Offset(-40f * u, 36f * u), Offset(112f * u, 36f * u), 2.5f * u)
                }
            }
        }
        drawCircle(ring, 35f * u, ctr, style = Stroke(1.5f * u))
        drawLine(Color.White, Offset(1f * u, 36f * u), Offset(9f * u, 36f * u), 2f * u)
        drawLine(Color.White, Offset(63f * u, 36f * u), Offset(71f * u, 36f * u), 2f * u)
        drawCircle(Color.White, 2.5f * u, ctr)
        val title = measurer.measure(label, TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 7.5.sp, color = Color.White.copy(alpha = 0.75f)))
        drawText(title, topLeft = Offset(ctr.x - title.size.width / 2f, 17f * u - title.size.height * 0.8f))
        val value = measurer.measure("$angle°", TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White))
        drawText(value, topLeft = Offset(ctr.x - value.size.width / 2f, 60f * u - value.size.height * 0.8f))
    }
}

@Composable
fun RealisticBuWizzPower(widget: RcWidget, isInteractive: Boolean, onModeSelected: (String) -> Unit) {
    val c = LiftTheme.colors
    val modes = listOf("Slow" to "S", "Normal" to "N", "Fast" to "F", "Ludicrous" to "L")
    val sport = LocalRcTheme.current == RcThemeIds.SPORT
    val car = LocalRcTheme.current == RcThemeIds.CAR
    val cons = LocalRcTheme.current == RcThemeIds.CONSTRUCTION
    val tech = LocalRcTheme.current == RcThemeIds.TECHNIC
    val cock = LocalRcTheme.current == RcThemeIds.COCKPIT
    val kp = cockpitPalette()
    val train = LocalRcTheme.current == RcThemeIds.TRAIN
    val tp = trainPalette()
    val off = LocalRcTheme.current == RcThemeIds.OFFROAD
    val tread = rememberTreadBrush()
    val sp = sportPalette()
    val cp = carPalette()
    val carbon = rememberCarbonBrush(sp)
    val accent = if (sport) sp.red2 else if (car) cp.accent else if (cons || tech) Cx.yellow else if (cock) kp.green else if (train) Tr.amber else if (off) Ox.orange else LiftYellow
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(LiftIcons.Bolt, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Text(stringResource(R.string.rc_w_buwizz_power), style = TextStyle(fontFamily = Inter, fontSize = 11.sp), color = c.muted)
        }
        Row(
            Modifier.then(
                when {
                    sport -> Modifier.drawBehind { sportCarbonPlate(sp, carbon, 24.dp.toPx()) }
                    car -> Modifier.drawBehind { carDnrPlate(cp) }
                    cons -> Modifier.drawBehind { steelPlate(14.dp.toPx(), bolts = false) }
                    tech -> Modifier.drawBehind { technicPlate(18.dp.toPx()) }
                    cock -> Modifier.drawBehind { cockpitPlate(kp, screws = false) }
                    train -> Modifier.drawBehind { trainPlate(tp, radius = 22.dp.toPx(), rivets = false) }
                    off -> Modifier.drawBehind { offroadPlate(tread, radius = 22.dp.toPx(), bolts = false) }
                    else -> Modifier.widgetPlate(RoundedCornerShape(24.dp))
                }
            ).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            modes.forEach { (mode, short) ->
                val selected = widget.buwizzMode == mode
                if (tech) {
                    val pinColor = when (short) { "S" -> Tx.blue; "N" -> Tx.yellow; "F" -> Tx.red; else -> Tx.black }
                    Column(
                        Modifier.width(36.dp).clickable(enabled = isInteractive) { onModeSelected(mode) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(short, style = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 14.sp), color = if (selected) Tx.yellow else Color.White.copy(alpha = 0.75f))
                        Box(Modifier.size(30.dp).drawBehind { technicModePin(pinColor, selected) })
                    }
                    return@forEach
                }
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (selected) accent else if (sport) sp.well else if (car) Color.Transparent else if (cons) Cx.rubber else if (cock) kp.face else if (train) Tr.well else if (off) Ox.tyre else c.text.copy(alpha = 0.08f))
                        .clickable(enabled = isInteractive) { onModeSelected(mode) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(short, style = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 15.sp), color = if (selected) (if (sport) Color.White else if (car) cp.ink else WidgetInk) else (if (sport) sp.muted else if (car) cp.text else if (cons || train || off) Color.White else c.text))
                }
            }
        }
    }
}
