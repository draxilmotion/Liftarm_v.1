package com.draxilmotion.liftarm.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import android.view.View
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.*
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.*
import kotlin.math.roundToInt
import androidx.compose.ui.unit.Density
import com.draxilmotion.liftarm.R
import androidx.compose.ui.res.stringResource
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.RoundIconButton
import com.draxilmotion.liftarm.ui.design.StepperPill
import com.draxilmotion.liftarm.ui.design.SideNavPill
import com.draxilmotion.liftarm.ui.theme.LiftSection
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import com.draxilmotion.liftarm.ui.theme.LocalLiftSection

suspend fun PointerInputScope.detectPaletteDrag(
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback? = null,
    onDragStart: (Offset) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onDragCancel: () -> Unit = {},
    onDrag: (change: PointerInputChange, dragAmount: Offset) -> Unit
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val slop = viewConfiguration.touchSlop
        var total = Offset.Zero
        var start = false
        var giveUp = false
        var last: PointerInputChange = down
        val finished = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            while (!start && !giveUp) {
                val ch = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                if (ch == null || !ch.pressed) { giveUp = true; break }
                last = ch

                total += ch.positionChangeIgnoreConsumed()

                if (abs(total.y) > slop * 0.4f && abs(total.y) >= abs(total.x) * 0.5f) start = true
                else if (abs(total.x) > slop && abs(total.x) > abs(total.y) * 2f) giveUp = true
            }
            true
        }
        if (finished == null && !giveUp) start = true
        if (!start) return@awaitEachGesture
        var ended = false
        try {
            haptic?.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.GestureThresholdActivate)
            onDragStart(down.position)
            last.consume()
            if (total != Offset.Zero) onDrag(last, total)
            while (true) {
                val ch = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                if (ch == null) break
                if (!ch.pressed) { ch.consume(); ended = true; haptic?.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.GestureEnd); onDragEnd(); break }
                val d = ch.positionChangeIgnoreConsumed()
                if (d != Offset.Zero) onDrag(ch, d)
                ch.consume()
            }
        } finally {
            if (!ended) onDragCancel()
        }
    }
}

fun findRailDropTarget(
    targets: Map<String, androidx.compose.ui.geometry.Rect>,
    point: Offset,
    blockType: String?,
    tolerancePx: Float
): String? {
    val slot = when (blockType) {
        "Hubs" -> "hub"
        "Ports" -> "port"
        "Operations" -> "action"
        "Controller", "Controllers" -> "trigger"
        else -> null
    }
    val exact = targets.entries.firstOrNull { it.value.contains(point) }
    if (exact != null) {
        if (slot == null || exact.key.endsWith("_$slot")) return exact.key
        val fitting = "${exact.key.substringBefore("_")}_$slot"
        return if (targets.containsKey(fitting)) fitting else exact.key
    }
    if (slot == null) return null
    val row = targets.entries.groupBy { it.key.substringBefore("_") }.entries.firstOrNull { (_, es) ->
        val top = es.minOf { it.value.top } - tolerancePx
        val bottom = es.maxOf { it.value.bottom } + tolerancePx
        val left = es.minOf { it.value.left } - tolerancePx
        point.y in top..bottom && point.x >= left
    } ?: return null
    val key = "${row.key}_$slot"
    return if (targets.containsKey(key)) key else null
}

@Composable
fun MocInternalScreen(
    projectId: Long,
    onBack: () -> Unit,
    viewModel: MocInternalViewModel = viewModel(),
    rcMocViewModel: RcMocViewModel = viewModel()
) {
    val profiles by rcMocViewModel.profiles.collectAsState()
    val currentProfile = profiles.find { it.id == projectId }

    val context = LocalContext.current
    val activity = context as? Activity
    val window = activity?.window

    BackHandler {
        onBack()
    }

    DisposableEffect(Unit) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE
        if (window != null) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
        }
    }

    LaunchedEffect(projectId) {
        viewModel.initProject(projectId)
    }

    DisposableEffect(projectId) {
        onDispose {
            viewModel.leaveProfile()
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                viewModel.stopScan()
                viewModel.pauseMouldKing4()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val isGamepadConnected by viewModel.isGamepadConnected.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.updateGamepadStatus()
    }

    DisposableEffect(Unit) {
        val inputManager = context.getSystemService(android.content.Context.INPUT_SERVICE) as? android.hardware.input.InputManager
        val inputListener = object : android.hardware.input.InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) { viewModel.updateGamepadStatus() }
            override fun onInputDeviceRemoved(deviceId: Int) { viewModel.updateGamepadStatus() }
            override fun onInputDeviceChanged(deviceId: Int) { viewModel.updateGamepadStatus() }
        }
        inputManager?.registerInputDeviceListener(inputListener, null)
        onDispose { inputManager?.unregisterInputDeviceListener(inputListener) }
    }

    DisposableEffect(isGamepadConnected, selectedTab) {
        val inPlayTab = selectedTab == 0
        val listening = inPlayTab || selectedTab == 4
        viewModel.gamepadPreviewOnly = !inPlayTab
        if (isGamepadConnected) {
            val gamepadKeys = setOf(
                android.view.KeyEvent.KEYCODE_BUTTON_A, android.view.KeyEvent.KEYCODE_BUTTON_B,
                android.view.KeyEvent.KEYCODE_BUTTON_X, android.view.KeyEvent.KEYCODE_BUTTON_Y,
                android.view.KeyEvent.KEYCODE_BUTTON_L1, android.view.KeyEvent.KEYCODE_BUTTON_R1,
                android.view.KeyEvent.KEYCODE_DPAD_UP, android.view.KeyEvent.KEYCODE_DPAD_DOWN,
                android.view.KeyEvent.KEYCODE_DPAD_LEFT, android.view.KeyEvent.KEYCODE_DPAD_RIGHT
            )
            com.draxilmotion.liftarm.GamepadInputHook.onKey = { event: android.view.KeyEvent ->
                val src = event.source
                val fromGamepad = (src and android.view.InputDevice.SOURCE_GAMEPAD) == android.view.InputDevice.SOURCE_GAMEPAD ||
                    (src and android.view.InputDevice.SOURCE_JOYSTICK) == android.view.InputDevice.SOURCE_JOYSTICK ||
                    (src and android.view.InputDevice.SOURCE_DPAD) == android.view.InputDevice.SOURCE_DPAD
                if (fromGamepad && event.keyCode in gamepadKeys) {
                    if (listening && event.repeatCount == 0) viewModel.handleGamepadKeyEvent(event)
                    true
                } else {
                    false
                }
            }
            com.draxilmotion.liftarm.GamepadInputHook.onMotion = { event: android.view.MotionEvent ->
                if ((event.source and android.view.InputDevice.SOURCE_JOYSTICK) == android.view.InputDevice.SOURCE_JOYSTICK &&
                    event.action == android.view.MotionEvent.ACTION_MOVE) {
                    if (listening) viewModel.handleGamepadMotionEvent(event)
                    true
                } else {
                    false
                }
            }
        }
        onDispose {
            com.draxilmotion.liftarm.GamepadInputHook.onKey = null
            com.draxilmotion.liftarm.GamepadInputHook.onMotion = null
            if (isGamepadConnected && listening) viewModel.resetGamepadInputs()
        }
    }

    if (isGamepadConnected) {
        AndroidView(
            factory = { ctx ->
                View(ctx).apply {
                    isFocusable = true
                    isFocusableInTouchMode = true
                    requestFocus()
                    setOnKeyListener { _, _, event ->
                        viewModel.handleGamepadKeyEvent(event)
                        true
                    }
                    setOnGenericMotionListener { _, event ->
                        viewModel.handleGamepadMotionEvent(event)
                        true
                    }
                }
            },
            modifier = Modifier.size(0.dp)
        )
    }

    val tabs = listOf(
        com.draxilmotion.liftarm.ui.design.NavItem(stringResource(R.string.rc_tab_play), LiftIcons.Play, LiftSection.Rc),
        com.draxilmotion.liftarm.ui.design.NavItem(stringResource(R.string.rc_tab_editor), LiftIcons.Editor, LiftSection.Rc),
        com.draxilmotion.liftarm.ui.design.NavItem(stringResource(R.string.rc_tab_logic), LiftIcons.Logic, LiftSection.Rc),
        com.draxilmotion.liftarm.ui.design.NavItem(stringResource(R.string.rc_tab_hubs), LiftIcons.Bt, LiftSection.Rc),
        com.draxilmotion.liftarm.ui.design.NavItem(stringResource(R.string.rc_tab_input), LiftIcons.Input, LiftSection.Rc),
        com.draxilmotion.liftarm.ui.design.NavItem(stringResource(R.string.rc_tab_gamepad), LiftIcons.Pad, LiftSection.Rc)
    )

    var hubsSubTab by remember { mutableIntStateOf(0) }
    val lookKey = projectId.toString()
    var panelLook by remember(projectId) { mutableStateOf(RcPanelLookStore.load(context, lookKey)) }
    var showPanelLook by remember { mutableStateOf(false) }
    CompositionLocalProvider(LocalLiftSection provides LiftSection.Rc) {
        val c = LiftTheme.colors
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme.copy(
                primary = LiftTheme.accent,
                onPrimary = c.onAccent,
                primaryContainer = LiftTheme.accent.copy(alpha = 0.18f),
                onPrimaryContainer = LiftTheme.accentInk,
                secondaryContainer = c.card2,
                onSecondaryContainer = c.text
            )
        ) {
        Box(Modifier.fillMaxSize().background(c.bg)) {
            val inset = Modifier.padding(start = RcPillInset, top = 12.dp, bottom = 12.dp)
            Box(Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalRcTheme provides panelLook.theme) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220, delayMillis = 90)) togetherWith
                            fadeOut(animationSpec = tween(90))
                    },
                    label = "rcTabs"
                ) { tab ->
                    when (tab) {
                        0 -> {
                            if (viewModel.isAnyHubConnected) {
                                PlayModeTab(viewModel, panelLook, onConnectClick = { selectedTab = 3 })
                            } else {
                                PlayEmptyState(viewModel, panelLook, onConnectClick = { selectedTab = 3 })
                            }
                        }
                        1 -> UiEditorTab(viewModel, panelLook)
                        2 -> {
                            if (viewModel.isAnyHubConnected) {
                                LogicTab(viewModel, onConnectClick = { selectedTab = 3 })
                            } else {
                                Box(inset) { NoDeviceConnectedScreen(onConnectClick = { selectedTab = 3 }) }
                            }
                        }
                        3 -> Box(inset) {
                            ConnectionRadarScreen(
                                viewModel = viewModel,
                                initialTab = hubsSubTab,
                                savedHubMac = currentProfile?.savedHubMac,
                                savedHubName = currentProfile?.savedHubName,
                                onHubConnected = { mac, name ->
                                    rcMocViewModel.saveHubToProfile(projectId, mac, name)
                                },
                                onHubForgotten = { mac ->
                                    rcMocViewModel.clearSavedHub(projectId, mac)
                                }
                            )
                        }
                        4 -> Box(inset) { GamepadSettingsTab(viewModel) }
                        else -> Box(inset) { GamepadQuickSetupTab(viewModel) }
                    }
                }
                }

                if ((selectedTab == 4 || selectedTab == 5) && !isGamepadConnected) {
                    Box(inset) {
                        GamepadMissingOverlay(onGoToConnection = {
                            hubsSubTab = 1
                            selectedTab = 3
                        })
                    }
                }

                SafetyNoticeBanner(viewModel, Modifier.align(Alignment.TopCenter).padding(start = RcPillInset))

                if (selectedTab == 1) {
                    RcGlassRoundButton(
                        LiftIcons.Pencil,
                        stringResource(R.string.rc_look_open),
                        onClick = { showPanelLook = true },
                        modifier = Modifier.align(Alignment.TopEnd).padding(top = 16.dp, end = 16.dp)
                    )
                }
                if (showPanelLook) {
                    PanelLookSheet(
                        look = panelLook,
                        onChange = {
                            panelLook = it
                            RcPanelLookStore.save(context, lookKey, it)
                        },
                        onDismiss = { showPanelLook = false }
                    )
                }
            }

            SideNavPill(
                items = tabs,
                selectedIndex = selectedTab,
                onSelect = {
                    hubsSubTab = 0
                    selectedTab = it
                },
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
                topButton = { RoundIconButton(LiftIcons.Back, stringResource(R.string.rc_back_profiles), onClick = onBack) }
            )
        }
        }
    }
}

@Composable
fun PlayEmptyState(viewModel: MocInternalViewModel, look: RcPanelLook, onConnectClick: () -> Unit) {
    val placedWidgets by viewModel.placedWidgets.collectAsState()
    Box(Modifier.fillMaxSize()) {
        RcCanvasBackground(look)
        Box(Modifier.fillMaxSize().alpha(0.25f).padding(start = RcPillInset, top = 12.dp, bottom = 12.dp)) {
            placedWidgets.forEach { widget ->
                key(widget.id) {
                    CanvasWidget(
                        widget = widget,
                        viewModel = viewModel,
                        isEditMode = false,
                        onPositionUpdate = { _, _ -> },
                        onDelete = {},
                        onEdit = {}
                    )
                }
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(start = RcPillInset, end = 16.dp, top = 12.dp, bottom = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            RcNoDeviceCard(
                title = stringResource(R.string.rc_play_no_device),
                subtitle = stringResource(R.string.rc_play_no_device_sub),
                buttonText = stringResource(R.string.rc_play_go_hubs),
                icon = LiftIcons.Bt,
                onClick = onConnectClick
            )
        }
    }
}

@Composable
fun PlayModeTab(viewModel: MocInternalViewModel, look: RcPanelLook, onConnectClick: () -> Unit) {
    val placedWidgets by viewModel.placedWidgets.collectAsState()
    val logicRails by viewModel.logicRails.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        viewModel.isPlayScreenActive = true

        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE || event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                com.draxilmotion.liftarm.util.LiftDiag.log("rc", "app paused ($event), motors stopped")
                viewModel.pauseStop()
                viewModel.isPlayScreenActive = false
            } else if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.isPlayScreenActive = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.pauseStop()
            viewModel.isPlayScreenActive = false
        }
    }

    Box(Modifier.fillMaxSize()) {
    RcCanvasBackground(look)
    val connectedHubs by viewModel.connectedHubs.collectAsState()
    val hasBuWizz = connectedHubs.any { it.hubModel.lowercase().contains("buwizz") }
    Box(modifier = Modifier.fillMaxSize().padding(start = RcPillInset, top = 12.dp, bottom = 12.dp)) {
        placedWidgets.filter { hasBuWizz || it.type != RcWidgetType.BUWIZZ_POWER }.forEach { widget ->
            key(widget.id) {
                val assignedRail = logicRails.find { it.trigger?.id?.startsWith(widget.id) == true }
                val assignedHubId = assignedRail?.targetHubId

                CanvasWidget(
                    widget = widget,
                    viewModel = viewModel,
                    isEditMode = false,
                    assignedHubId = assignedHubId,
                    onPositionUpdate = { _, _ -> },
                    onDelete = {},
                    onEdit = {}
                )
            }
        }

        if (!isConnected) {
            NoDeviceConnectedScreen(onConnectClick = onConnectClick)
        }
    }
    }
}

@Composable
fun SafetyNoticeBanner(viewModel: MocInternalViewModel, modifier: Modifier = Modifier) {
    val safetyNotice = viewModel.safetyNotice ?: return
    val noticeHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    LaunchedEffect(safetyNotice) {
        noticeHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
        kotlinx.coroutines.delay(6000)
        viewModel.dismissSafetyNotice()
    }
    val c = LiftTheme.colors
    Row(
        modifier
            .padding(top = 4.dp, start = 16.dp, end = 16.dp)
            .clip(LiftShapes.pill)
            .background(c.error)
            .clickable { viewModel.dismissSafetyNotice() }
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(LiftIcons.Warn, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(safetyNotice, style = LiftTheme.type.body, fontWeight = FontWeight.SemiBold, color = Color.White)
    }
}

@Composable
fun InteractiveWidget(
    widget: RcWidget,
    isInteractive: Boolean,
    viewModel: MocInternalViewModel,
    assignedHubId: String?
) {
    val logicRails by viewModel.logicRails.collectAsState()
    val myRail = logicRails.find { it.trigger?.id?.startsWith(widget.id) == true }
    val dynamicHubId = myRail?.targetHubId ?: assignedHubId

    val monitorHubId = if (isInteractive) dynamicHubId else "PREVIEW"

    val typeName = widget.type.name
    val baseDensity = androidx.compose.ui.platform.LocalDensity.current
    CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides Density(baseDensity.density * RcWidgetBaseScale, baseDensity.fontScale)
    ) {
    when (typeName) {
        "BUTTON" -> RealisticButton(isInteractive) { value -> viewModel.processWidgetInput(widget.id, "", value) }
        "JOYSTICK" -> RealisticJoystick(widget, isInteractive) { subId, value -> viewModel.processWidgetInput(widget.id, subId, value) }
        "STEERING_WHEEL" -> RealisticSteeringWheel(widget, isInteractive) { value -> viewModel.processWidgetInput(widget.id, "", value) }
        "SLIDER" -> RealisticSlider(widget, isInteractive) { value -> viewModel.processWidgetInput(widget.id, "", value) }
        "PEDALS" -> RealisticPedals(widget, isInteractive, viewModel) { subId, value -> viewModel.processWidgetInput(widget.id, subId, value) }
        "DUAL_BUTTON" -> RealisticDualButton(isInteractive) { value -> viewModel.processWidgetInput(widget.id, "", value) }
        "TOGGLE" -> RealisticToggle(isInteractive) { value -> viewModel.processWidgetInput(widget.id, "", value) }
        "STEPPER" -> RealisticStepper(widget, isInteractive) { subId, value -> viewModel.processWidgetInput(widget.id, subId, value) }
        "BATTERY", "SPEEDOMETER" -> RealisticGauge(widget.type, viewModel, monitorHubId, myRail?.targetPorts?.map { it.id.uppercase() } ?: emptyList(), myRail?.action)
        "TILT_MONITOR" -> RealisticTiltWidget(viewModel, monitorHubId, myRail?.action?.tiltAlertEnabled == true)
        "GEARBOX" -> RealisticGearbox(widget, isInteractive, viewModel)
        "BUWIZZ_POWER" -> RealisticBuWizzPower(widget, isInteractive) { mode ->
            viewModel.updateWidgetConfig(widget.id) { it.copy(buwizzMode = mode) }
            viewModel.processWidgetInput(widget.id, "", 0f)
        }
    }
    }
}

const val RcWidgetBaseScale = 0.8f

@Composable
fun UiEditorTab(viewModel: MocInternalViewModel, look: RcPanelLook) {
    val c = LiftTheme.colors
    val placedWidgets by viewModel.placedWidgets.collectAsState()
    var isPaletteVisible by remember { mutableStateOf(false) }
    var paletteDragDistance by remember { mutableFloatStateOf(0f) }
    var editingWidgetId by remember { mutableStateOf<String?>(null) }
    val activeWidget = placedWidgets.find { it.id == editingWidgetId }

    var draggedWidgetType by remember { mutableStateOf<RcWidgetType?>(null) }
    var draggedWidgetLabel by remember { mutableStateOf("") }
    var dragPosition by remember { mutableStateOf(Offset.Zero) }
    var tabCoords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    var canvasCoords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }

    val connectedHubs by viewModel.connectedHubs.collectAsState()
    val hasBuWizz = connectedHubs.any { it.hubModel.lowercase().contains("buwizz") }
    val paletteWidgets = buildList {
        add(stringResource(R.string.rc_w_joystick) to RcWidgetType.JOYSTICK)
        add(stringResource(R.string.rc_w_button) to RcWidgetType.BUTTON)
        add(stringResource(R.string.rc_w_dual) to RcWidgetType.DUAL_BUTTON)
        add(stringResource(R.string.rc_w_toggle) to RcWidgetType.TOGGLE)
        add(stringResource(R.string.rc_w_slider) to RcWidgetType.SLIDER)
        add(stringResource(R.string.rc_w_wheel) to RcWidgetType.STEERING_WHEEL)
        add(stringResource(R.string.rc_w_pedals) to RcWidgetType.PEDALS)
        add(stringResource(R.string.rc_w_gearbox) to RcWidgetType.GEARBOX)
        add(stringResource(R.string.rc_w_speedo) to RcWidgetType.SPEEDOMETER)
        add(stringResource(R.string.rc_w_battery) to RcWidgetType.BATTERY)
        add(stringResource(R.string.rc_w_tilt) to RcWidgetType.TILT_MONITOR)
        add(stringResource(R.string.rc_w_stepper) to RcWidgetType.STEPPER)
        if (hasBuWizz) add(stringResource(R.string.rc_w_buwizz) to RcWidgetType.BUWIZZ_POWER)
    }

    Box(modifier = Modifier.fillMaxSize().onGloballyPositioned { tabCoords = it }) {
        RcCanvasBackground(look)

        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = RcPillInset, top = 12.dp, bottom = 12.dp)
                    .onGloballyPositioned { canvasCoords = it }
            ) {
                placedWidgets.forEach { widget ->
                    key(widget.id) {
                        CanvasWidget(
                            widget = widget,
                            viewModel = viewModel,
                            isEditMode = true,
                            assignedHubId = null,
                            onPositionUpdate = { x: Float, y: Float -> viewModel.updateWidgetPosition(widget.id, x, y) },
                            onDragEnd = { viewModel.persistLayout() },
                            onDelete = {
                                viewModel.removeWidget(widget.id)
                                if (editingWidgetId == widget.id) editingWidgetId = null
                            },
                            onEdit = {
                                editingWidgetId = widget.id
                                isPaletteVisible = false
                            }
                        )
                    }
                }

                if (placedWidgets.isEmpty()) {
                    Column(
                        Modifier.fillMaxWidth().padding(top = 84.dp, end = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(stringResource(R.string.rc_editor_hint), style = LiftTheme.type.bodySmall, color = c.muted, textAlign = TextAlign.Center)
                        Text(stringResource(R.string.rc_editor_hint_sub), style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.muted, textAlign = TextAlign.Center)
                    }
                }

                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 8.dp)
                        .shadow(14.dp, CircleShape, ambientColor = LiftTheme.accent, spotColor = LiftTheme.accent)
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(LiftTheme.accent)
                        .clickable {
                            isPaletteVisible = !isPaletteVisible
                            if (isPaletteVisible) editingWidgetId = null
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isPaletteVisible) LiftIcons.Close else LiftIcons.Plus,
                        contentDescription = stringResource(R.string.rc_editor_widgets),
                        tint = c.onAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (isPaletteVisible) {
                EditorStrip(height = 104.dp) {
                    androidx.compose.foundation.lazy.LazyRow(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        contentPadding = PaddingValues(start = 12.dp, end = 56.dp)
                    ) {
                        items(paletteWidgets) { (label: String, type: RcWidgetType) ->
                            PaletteItem(
                                label = label,
                                type = type,
                                onClick = { viewModel.addWidget(type) },
                                onDragStart = { rootPos: Offset ->
                                    paletteDragDistance = 0f
                                    draggedWidgetType = type
                                    draggedWidgetLabel = label
                                    val rootTab = tabCoords?.positionInRoot() ?: Offset.Zero
                                    dragPosition = rootPos - rootTab
                                },
                                onDrag = { amount: Offset ->
                                    dragPosition += amount
                                    paletteDragDistance += amount.getDistance()
                                },
                                onDragEnd = {
                                    if (paletteDragDistance < 24f) {
                                        viewModel.addWidget(type)
                                    } else {
                                        val rootTab = tabCoords?.positionInRoot() ?: Offset.Zero
                                        val rootCanvas = canvasCoords?.positionInRoot() ?: rootTab
                                        val p = dragPosition + rootTab - rootCanvas
                                        viewModel.addWidget(type, p.x, p.y)
                                    }
                                    draggedWidgetType = null
                                }
                            )
                        }
                    }
                    Box(
                        Modifier
                            .align(Alignment.CenterEnd)
                            .width(56.dp)
                            .fillMaxHeight()
                            .background(rcGlassFade(c.card2))
                    )
                }
            }

            if (activeWidget != null) {
                EditorStrip(height = 136.dp) {
                    CompactSettingsPanel(
                        widget = activeWidget,
                        onDismiss = { editingWidgetId = null },
                        onUpdate = { update: (RcWidget) -> RcWidget ->
                            viewModel.updateWidgetConfig(activeWidget.id, update)
                        }
                    )
                }
            }
        }

        if (draggedWidgetType != null) {
            RcPaletteTile(
                draggedWidgetLabel,
                draggedWidgetType!!,
                Modifier
                    .offset { IntOffset(dragPosition.x.roundToInt(), dragPosition.y.roundToInt()) }
                    .alpha(0.95f)
                    .border(1.dp, LiftTheme.accent.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            )
        }
    }
}

val RcPillInset = 96.dp

fun logicOpIcon(name: String): ImageVector = when (name.lowercase()) {
    "rotate", "вращение" -> LiftIcons.Rotate
    "timer rotate", "вращение по таймеру" -> LiftIcons.Timer
    "servo", "серво" -> LiftIcons.Servo
    "servo step" -> LiftIcons.Stepper
    "emergency stop" -> LiftIcons.Warn
    "cruise control" -> CruiseControlIcon
    "led", "управление освещением" -> LiftIcons.Bulb
    "port speed", "скорость порта" -> LiftIcons.Speedo
    "tilt", "наклон хаба" -> LiftIcons.Tilt
    "battery", "заряд батареи" -> LiftIcons.Battery
    "shift up" -> LiftIcons.Up
    "shift down" -> LiftIcons.Down
    else -> LiftIcons.Tools
}

fun logicPortIcon(deviceId: Int?, reversed: Boolean = false): ImageVector = when {
    deviceId == 8 -> LiftIcons.Bulb
    deviceId == null -> LiftIcons.Plug
    reversed -> LiftIcons.Ccw
    else -> LiftIcons.Cw
}
val LogicHub = Color(0xFF2DD4BF)
val LogicPort = Color(0xFF4DA3FF)
val LogicAction = Color(0xFFF5C400)
val LogicTrigger = Color(0xFFA78BFA)
val LogicReversed = Color(0xFFFF8A3D)
val LogicInk = Color(0xFF121316)

@Composable
private fun EditorStrip(height: androidx.compose.ui.unit.Dp, content: @Composable BoxScope.() -> Unit) {
    val c = LiftTheme.colors
    val shape = RoundedCornerShape(26.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = RcPillInset, end = 16.dp, bottom = 12.dp)
            .height(height)
            .shadow(12.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(c.glass)
            .border(1.dp, c.glassRim, shape)
    ) {
        content()
    }
}

@Composable
fun CompactSettingsPanel(
    widget: RcWidget,
    onDismiss: () -> Unit,
    onUpdate: ((RcWidget) -> RcWidget) -> Unit
) {
    val c = LiftTheme.colors
    var snap90 by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp)) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(c.text.copy(alpha = 0.08f)).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(LiftIcons.Close, contentDescription = stringResource(R.string.rc_close), tint = c.text, modifier = Modifier.size(20.dp))
                }
                RcSlider(
                    label = stringResource(R.string.rc_set_size),
                    valueText = "%.2f×".format(widget.scale),
                    value = widget.scale,
                    range = 0.5f..3.0f,
                    onValueChange = { v -> onUpdate { it.copy(scale = v) } },
                    modifier = Modifier.weight(1f)
                )
                if (widget.type != RcWidgetType.BUTTON) {
                    RcSlider(
                        label = stringResource(R.string.rc_set_rotation),
                        valueText = "${widget.rotation.toInt()}°",
                        value = widget.rotation,
                        range = 0f..360f,
                        onValueChange = { r ->
                            val finalR = if (snap90) (Math.round(r / 90f) * 90f) % 360f else r
                            onUpdate { it.copy(rotation = finalR) }
                        },
                        modifier = Modifier.weight(1.2f)
                    )
                    RcLabeledToggle(stringResource(R.string.rc_set_snap), snap90) { snap90 = it }
                }
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (widget.type) {
                    RcWidgetType.JOYSTICK -> {
                        ChipGroup(stringResource(R.string.rc_set_axes), listOf("XY", "X", "Y"), widget.joystickAxes, { it }) { axis -> onUpdate { it.copy(joystickAxes = axis) } }
                        SmoothReturn(widget, onUpdate)
                    }
                    RcWidgetType.SLIDER -> {
                        RcLabeledToggle(stringResource(R.string.rc_set_discrete), widget.sliderDiscrete) { v -> onUpdate { it.copy(sliderDiscrete = v) } }
                        RcLabeledToggle(stringResource(R.string.rc_set_spring), widget.sliderSpring) { v -> onUpdate { it.copy(sliderSpring = v) } }
                        RcLabeledToggle(stringResource(R.string.rc_set_negative), widget.sliderNegative) { v -> onUpdate { it.copy(sliderNegative = v) } }
                        SmoothReturn(widget, onUpdate)
                    }
                    RcWidgetType.STEPPER -> {
                        RcLabeledToggle(stringResource(R.string.rc_set_negative), widget.stepperNegative) { v -> onUpdate { it.copy(stepperNegative = v) } }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.rc_set_limit), style = LiftTheme.type.caption.copy(fontSize = 11.sp), color = c.muted)
                            StepperPill(
                                value = widget.stepperLimit,
                                onMinus = { if (widget.stepperLimit > 1) onUpdate { it.copy(stepperLimit = it.stepperLimit - 1) } },
                                onPlus = { onUpdate { it.copy(stepperLimit = it.stepperLimit + 1) } },
                                minusEnabled = widget.stepperLimit > 1
                            )
                        }
                    }
                    RcWidgetType.STEERING_WHEEL -> {
                        ChipGroup(stringResource(R.string.rc_set_angle), listOf(180, 360, 720, 1080), widget.wheelAngle, { "$it°" }) { a -> onUpdate { it.copy(wheelAngle = a) } }
                        ChipGroup(stringResource(R.string.rc_set_style), listOf("classic", "arc"), widget.wheelStyle, { st -> st.replaceFirstChar { it.uppercase() } }) { st -> onUpdate { it.copy(wheelStyle = st) } }
                        RcLabeledToggle(stringResource(R.string.rc_set_spring), widget.wheelSpring) { v -> onUpdate { it.copy(wheelSpring = v) } }
                        if (widget.wheelSpring) {
                            RcLabeledToggle(stringResource(R.string.rc_set_smooth), widget.wheelSpringSmooth) { v -> onUpdate { it.copy(wheelSpringSmooth = v) } }
                        }
                        SmoothReturn(widget, onUpdate)
                    }
                    RcWidgetType.GEARBOX -> {
                        ChipGroup(stringResource(R.string.rc_set_mode), listOf("NUMERIC", "DNR"), widget.gearboxMode, { if (it == "NUMERIC") "1–N" else "D N R" }) { m -> onUpdate { it.copy(gearboxMode = m) } }
                        if (widget.gearboxMode == "NUMERIC") {
                            RcSlider(
                                label = stringResource(R.string.rc_set_max_gears),
                                valueText = widget.gearboxMaxGears.toString(),
                                value = widget.gearboxMaxGears.toFloat(),
                                range = 1f..10f,
                                steps = 8,
                                onValueChange = { v -> onUpdate { it.copy(gearboxMaxGears = v.roundToInt()) } },
                                modifier = Modifier.width(180.dp)
                            )
                        } else {
                            Text(stringResource(R.string.rc_set_dnr_hint), style = LiftTheme.type.caption.copy(fontSize = 11.sp), color = c.muted, modifier = Modifier.width(320.dp))
                        }
                    }
                    RcWidgetType.PEDALS -> {
                        RcLabeledToggle(stringResource(R.string.rc_set_pedals_gear), widget.pedalsGear) { v -> onUpdate { it.copy(pedalsGear = v) } }
                    }
                    else -> Text(stringResource(R.string.rc_set_no_more), style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.muted)
                }
            }
        }
    }
}

@Composable
private fun SmoothReturn(widget: RcWidget, onUpdate: ((RcWidget) -> RcWidget) -> Unit) {
    RcLabeledToggle(stringResource(R.string.rc_set_smooth_return), widget.enableProportionalReturn) { v -> onUpdate { it.copy(enableProportionalReturn = v) } }
    if (widget.enableProportionalReturn) {
        RcSlider(
            label = stringResource(R.string.rc_set_return_speed),
            valueText = "${widget.returnSpeed.toInt()}%",
            value = widget.returnSpeed,
            range = 10f..100f,
            onValueChange = { v -> onUpdate { it.copy(returnSpeed = v) } },
            modifier = Modifier.padding(end = 20.dp).width(150.dp)
        )
    }
}

@Composable
private fun <T> ChipGroup(label: String, options: List<T>, selected: T, text: (T) -> String, onSelect: (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = LiftTheme.type.caption.copy(fontSize = 11.sp), color = LiftTheme.colors.muted)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { o -> RcChip(text(o), selected = o == selected, onClick = { onSelect(o) }) }
        }
    }
}

@Composable
fun PaletteItem(
    label: String,
    type: RcWidgetType,
    onClick: () -> Unit,
    onDragStart: (Offset) -> Unit = {},
    onDrag: (Offset) -> Unit = {},
    onDragEnd: () -> Unit = {}
) {
    val dragHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var itemCoords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }

    RcPaletteTile(
        label,
        type,
        modifier = Modifier
            .onGloballyPositioned { itemCoords = it }
            .pointerInput(type) {
                coroutineScope {
                    launch {
                        detectTapGestures(onTap = { onClick() })
                    }
                    launch {
                        detectPaletteDrag(
                            haptic = dragHaptic,
                            onDragStart = { onDragStart(itemCoords?.positionInRoot() ?: Offset.Zero) },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onDrag(dragAmount)
                            },
                            onDragEnd = onDragEnd,
                            onDragCancel = onDragEnd
                        )
                    }
                }
            }
    )
}

@Composable
fun CanvasWidget(
    widget: RcWidget,
    viewModel: MocInternalViewModel,
    isEditMode: Boolean = true,
    assignedHubId: String? = null,
    onPositionUpdate: (Float, Float) -> Unit,
    onDragEnd: () -> Unit = {},
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    val moveHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val currentOffsetX by rememberUpdatedState(widget.offsetX)
    val currentOffsetY by rememberUpdatedState(widget.offsetY)

    val badgeSpace = if (isEditMode) 32.dp else 0.dp
    val badgeSpacePx = with(androidx.compose.ui.platform.LocalDensity.current) { badgeSpace.roundToPx() }
    Column(
        modifier = Modifier
            .rcWidgetBadgeOffset(widget, badgeSpacePx)
            .pointerInput(widget.id, isEditMode) {
                if (!isEditMode) return@pointerInput
                detectDragGestures(
                    onDragStart = { moveHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.GestureThresholdActivate) },
                    onDragEnd = {
                        moveHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.GestureEnd)
                        onDragEnd()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onPositionUpdate(currentOffsetX + dragAmount.x, currentOffsetY + dragAmount.y)
                    }
                )
            }
    ) {
        val c = LiftTheme.colors
        if (isEditMode) {
            Row(
                Modifier.height(26.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0xFFF5C400)), contentAlignment = Alignment.Center) {
                    Text(widget.widgetNumber.toString(), style = LiftTheme.type.number.copy(fontSize = 13.sp), color = Color(0xFF121316))
                }
                Box(
                    Modifier.size(26.dp).clip(CircleShape).background(LiftTheme.accent).clickable { onEdit() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(LiftIcons.Gear, contentDescription = stringResource(R.string.rc_widget_settings), modifier = Modifier.size(14.dp), tint = c.onAccent)
                }
                Box(
                    Modifier.size(26.dp).clip(CircleShape).background(c.error).clickable { onDelete() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(LiftIcons.Close, contentDescription = stringResource(R.string.rc_delete_widget), modifier = Modifier.size(14.dp), tint = Color.White)
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        val accent = LiftTheme.accent
        Box(
            modifier = Modifier
                .rotate(widget.rotation)
                .scale(widget.scale)
                .then(
                    if (isEditMode) Modifier
                        .background(accent.copy(alpha = 0.06f), RoundedCornerShape(18.dp))
                        .drawBehind {
                            drawRoundRect(
                                color = accent,
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx(), pathEffect = RcDashedStroke)
                            )
                        }
                    else Modifier
                )
                .padding(12.dp)
        ) {
            InteractiveWidget(
                widget = widget,
                isInteractive = !isEditMode,
                viewModel = viewModel,
                assignedHubId = assignedHubId
            )
        }
    }
}

data class ActiveBlock(val type: String, val id: String, val name: String, val data: Any? = null)

fun getFormattedHubName(hub: HubInfo, allHubs: List<HubInfo>): String {
    val duplicates = allHubs.filter { it.name == hub.name }
    if (duplicates.size <= 1) return hub.name

    val tag = if (isAdvertisingHubAddress(hub.id)) {
        "module ${hub.id.substringAfter(':')}"
    } else {
        "…" + hub.id.filter { it.isLetterOrDigit() }.takeLast(4).uppercase()
    }
    return "${hub.name} ($tag)"
}

private sealed class PortPaletteItem {
    data class Header(val hub: HubInfo) : PortPaletteItem()
    data class Port(val hub: HubInfo, val portName: String) : PortPaletteItem()
}

@Composable
private fun HubPortGroupHeader(hub: HubInfo, allHubs: List<HubInfo>, viewModel: MocInternalViewModel) {
    val fixedDensity = Density(androidx.compose.ui.platform.LocalDensity.current.density, fontScale = 1f)
    CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides fixedDensity) {
        Column(
            modifier = Modifier
                .size(width = 96.dp, height = 78.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(1.5.dp, LogicHub, RoundedCornerShape(18.dp))
                .padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
        ) {
            Image(
                painter = painterResource(id = viewModel.getHubImageRes(hub.hubModel, hub.name)),
                contentDescription = null,
                modifier = Modifier.size(26.dp),
                contentScale = ContentScale.Fit
            )
            Text(
                text = getFormattedHubName(hub, allHubs),
                color = LiftTheme.colors.text,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.rc_n_ports, hub.availablePorts.size),
                color = LiftTheme.colors.muted,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
fun LogicTab(viewModel: MocInternalViewModel, onConnectClick: () -> Unit) {
    val dragHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val rails by viewModel.logicRails.collectAsState()
    val connectedHubs by viewModel.connectedHubs.collectAsState()
    val placedWidgets by viewModel.placedWidgets.collectAsState()
    val isGamepadConnected by viewModel.isGamepadConnected.collectAsState()
    val isConnected = connectedHubs.isNotEmpty()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val c = LiftTheme.colors

    var draggedBlock by remember { mutableStateOf<ActiveBlock?>(null) }
    var dragPosition by remember { mutableStateOf(Offset.Zero) }
    val dropTargets = remember { mutableStateMapOf<String, androidx.compose.ui.geometry.Rect>() }
    var tabCoords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }

    Box(modifier = Modifier.fillMaxSize().onGloballyPositioned { tabCoords = it }) {
        if (!isConnected) {
            Box(Modifier.padding(start = RcPillInset)) { NoDeviceConnectedScreen(onConnectClick = onConnectClick) }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .weight(3f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = RcPillInset, end = 26.dp, top = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(rails.size) { index: Int ->
                        var activeRailIndexForAction by remember { mutableStateOf<Int?>(null) }

                        DisposableEffect(index) {
                            onDispose { dropTargets.keys.filter { it.startsWith("${index}_") }.forEach { dropTargets.remove(it) } }
                        }

                        LogicRailRow(
                            rail = rails[index],
                            index = index,
                            viewModel = viewModel,
                            connectedHubs = connectedHubs,
                            onClickAction = { activeRailIndexForAction = it },
                            onUpdateDropTarget = { slot: String, rect: androidx.compose.ui.geometry.Rect ->
                                dropTargets["${index}_$slot"] = rect
                            }
                        )

                        val actionRailIndex = activeRailIndexForAction
                        if (actionRailIndex != null && actionRailIndex in rails.indices) {
                            val rail = rails[actionRailIndex]
                            val triggerId = rail.trigger?.id?.split("_")?.get(0)
                            val triggerWidget = placedWidgets.find { it.id == triggerId }
                            val controllerType = triggerWidget?.type?.name?.uppercase()

                            val allOps = listOf(
                                ActiveBlock("Operations", "Rotate", "Rotate"),
                                ActiveBlock("Operations", "Timer Rotate", "Timer Rotate"),
                                ActiveBlock("Operations", "Servo", "Servo"),
                                ActiveBlock("Operations", "Servo Step", "Servo Step"),
                                ActiveBlock("Operations", "Emergency Stop", "Emergency Stop"),
                                ActiveBlock("Operations", "Cruise Control", "Cruise Control"),
                                ActiveBlock("Operations", "LED", "LED"),
                                ActiveBlock("Operations", "Port Speed", "Port Speed"),
                                ActiveBlock("Operations", "Tilt", "Tilt"),
                                ActiveBlock("Operations", "Battery", "Battery"),
                                ActiveBlock("Operations", "Shift Up", "Shift Up"),
                                ActiveBlock("Operations", "Shift Down", "Shift Down"),
                                ActiveBlock("Operations", "BuWizz Power", "BuWizz Power")
                            )

                            val availableOps = if (controllerType != null) {
                                val allowedTypes = when (controllerType) {
                                    "BATTERY" -> listOf("battery")
                                    "SPEEDOMETER", "SPEED" -> listOf("speed")
                                    "TILT_MONITOR", "TILT" -> listOf("tilt")
                                    "SLIDER", "JOYSTICK", "PEDALS", "STEERING_WHEEL", "WHEEL" -> listOf("rotate", "servo", "speed", "shift", "emergency")
                                    "BUTTON", "DOUBLE_BUTTON", "TOGGLE" -> listOf("rotate", "led", "timer", "shift", "buwizz", "step", "emergency", "cruise")
                                    "BUWIZZ_POWER" -> listOf("buwizz")
                                    else -> listOf("rotate", "timer", "servo", "led", "speed", "tilt", "battery", "shift", "buwizz")
                                }
                                allOps.filter { op ->
                                    allowedTypes.any { allowed -> op.id.lowercase().contains(allowed) }
                                }
                            } else {
                                allOps
                            }

                            RcDialogShell(
                                title = stringResource(R.string.rc_logic_select_op),
                                onDismiss = { activeRailIndexForAction = null }
                            ) {
                                Column(
                                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    availableOps.chunked(6).forEach { row ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            row.forEach { op: ActiveBlock ->
                                                Column(
                                                    Modifier
                                                        .size(78.dp)
                                                        .clip(RoundedCornerShape(18.dp))
                                                        .background(LogicAction.copy(alpha = 0.18f))
                                                        .border(1.dp, LogicAction.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                                                        .clickable {
                                                            viewModel.updateRailSlot("${actionRailIndex}_action", op)
                                                            activeRailIndexForAction = null
                                                        }
                                                        .padding(4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically)
                                                ) {
                                                    Icon(logicOpIcon(op.name), contentDescription = null, tint = LogicAction, modifier = Modifier.size(24.dp))
                                                    Text(logicOpLabel(op.id), style = LiftTheme.type.caption.copy(fontSize = 11.sp, lineHeight = 13.sp), fontWeight = FontWeight.SemiBold, color = c.text, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = RcPillInset, end = 16.dp, bottom = 12.dp)
                        .height(104.dp)
                        .shadow(12.dp, RoundedCornerShape(26.dp), ambientColor = Color.Black, spotColor = Color.Black)
                        .clip(RoundedCornerShape(26.dp))
                        .background(c.glass)
                        .border(1.dp, c.glassRim, RoundedCornerShape(26.dp))
                ) {
                Row(Modifier.fillMaxSize().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    var selectedCategory by remember { mutableIntStateOf(0) }

                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        val tabs = listOf(
                            stringResource(R.string.rc_logic_hubs) to LogicHub,
                            stringResource(R.string.rc_logic_ports) to LogicPort,
                            stringResource(R.string.rc_logic_operations) to LogicAction,
                            stringResource(R.string.rc_logic_controllers) to LogicTrigger
                        )
                        tabs.forEachIndexed { index: Int, (tabName: String, tabColor: Color) ->
                            Box(
                                modifier = Modifier
                                    .size(width = 30.dp, height = 80.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(if (selectedCategory == index) tabColor else tabColor.copy(alpha = 0.2f))
                                    .clickable { selectedCategory = index },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tabName,
                                    color = if (selectedCategory == index) LogicInk else tabColor,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .requiredWidth(120.dp)
                                        .graphicsLayer { rotationZ = -90f }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.size(width = 1.dp, height = 64.dp).background(c.text.copy(alpha = 0.12f)))
                    Spacer(Modifier.width(10.dp))

                    Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                        val tabColor = when(selectedCategory) {
                            0 -> LogicHub
                            1 -> LogicPort
                            2 -> LogicAction
                            else -> LogicTrigger
                        }

                        when (selectedCategory) {
                            0 -> {
                                androidx.compose.foundation.lazy.LazyRow(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(end = 56.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    items(connectedHubs) { hub: HubInfo ->
                                        val hubImageRes = viewModel.getHubImageRes(hub.hubModel, hub.name)

                                        var itemCoords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
                                        Box(modifier = Modifier.size(78.dp)) {
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .onGloballyPositioned { itemCoords = it }
                                                    .pointerInput(hub.id) {
                                                        detectPaletteDrag(
                                                            haptic = dragHaptic,
                                                            onDragStart = {
                                                                draggedBlock = ActiveBlock(type = "Hubs", id = hub.id, name = hub.name)
                                                                if (tabCoords != null && itemCoords != null) {
                                                                    dragPosition = tabCoords!!.localPositionOf(itemCoords!!, Offset.Zero)
                                                                }
                                                            },
                                                            onDrag = { change, dragAmount ->
                                                                change.consume()
                                                                dragPosition += dragAmount
                                                            },
                                                            onDragEnd = {
                                                                val centerOffset = with(density) { 40.dp.toPx() }
                                                                val localDropCenter = dragPosition + Offset(centerOffset, centerOffset)

                                                                val absoluteDropCenter = tabCoords?.localToWindow(localDropCenter) ?: localDropCenter

                                                                val droppedTargetKey = findRailDropTarget(dropTargets, absoluteDropCenter, draggedBlock?.type, with(density) { 12.dp.toPx() })

                                                                if (droppedTargetKey != null && draggedBlock != null) {
                                                                    val parts = droppedTargetKey.split("_")
                                                                    if (parts.size == 2) {
                                                                        val railIndexStr = parts[0]
                                                                        val slotType = parts[1]
                                                                        val railIndex = railIndexStr.toIntOrNull()

                                                                        if (railIndex != null && railIndex in rails.indices) {
                                                                            val targetRail = rails[railIndex]
                                                                            val actionType = targetRail.action?.type?.lowercase()

                                                                            var isDropAllowed = true

                                                                            if (slotType == "port" && (actionType == "tilt" || actionType == "battery")) {
                                                                                isDropAllowed = false
                                                                            }

                                                                            if (slotType == "action" && (draggedBlock!!.id.lowercase() == "tilt" || draggedBlock!!.id.lowercase() == "battery")) {
                                                                                if (targetRail.targetPorts.isNotEmpty()) {
                                                                                    isDropAllowed = false
                                                                                }
                                                                            }

                                                                            if (slotType == "hub" && draggedBlock!!.type != "Hubs") isDropAllowed = false
                                                                            if (slotType == "port" && draggedBlock!!.type != "Ports") isDropAllowed = false
                                                                            if (slotType == "action" && draggedBlock!!.type != "Operations") isDropAllowed = false
                                                                            if (slotType == "trigger" && draggedBlock!!.type != "Controller") isDropAllowed = false

                                                                            if (isDropAllowed) {
                                                                                viewModel.updateRailSlot(droppedTargetKey, draggedBlock!!)
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                                draggedBlock = null
                                                            }
                                                        )
                                                    },
                                                color = tabColor.copy(alpha = 0.18f),
                                                border = BorderStroke(1.dp, tabColor.copy(alpha = 0.55f)),
                                                shape = RoundedCornerShape(18.dp)
                                            ) {
                                                Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                                    FitText(text = getFormattedHubName(hub, connectedHubs), color = c.text, maxFontSize = 10.sp, modifier = Modifier.padding(horizontal = 4.dp))

                                                    Image(
                                                        painter = painterResource(id = hubImageRes),
                                                        contentDescription = stringResource(R.string.rc_hub_photo),
                                                        modifier = Modifier.size(40.dp).padding(top = 4.dp),
                                                        contentScale = ContentScale.Fit
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            1 -> {
                                val paletteItems = connectedHubs.flatMap { hub ->
                                    listOf<PortPaletteItem>(PortPaletteItem.Header(hub)) +
                                        hub.availablePorts.map { PortPaletteItem.Port(hub, it) }
                                }

                                androidx.compose.foundation.lazy.LazyRow(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(end = 56.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    items(paletteItems) { entry: PortPaletteItem ->
                                        when (entry) {
                                        is PortPaletteItem.Header -> {
                                            HubPortGroupHeader(entry.hub, connectedHubs, viewModel)
                                        }
                                        is PortPaletteItem.Port -> {
                                        val hub = entry.hub
                                        val portName = entry.portName
                                        val deviceId = hub.attachedDevices[portName]
                                        val actuatorRes = viewModel.getLpf2ActuatorDrawable(deviceId)
                                        val actuatorIcon = logicPortIcon(deviceId)

                                        var itemCoords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
                                        Box(
                                            modifier = Modifier
                                                .size(78.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(tabColor.copy(alpha = 0.18f))
                                                .border(1.dp, tabColor.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                                                .onGloballyPositioned { itemCoords = it }
                                                .pointerInput(hub.id + portName) {
                                                    detectPaletteDrag(
                                                        haptic = dragHaptic,
                                                        onDragStart = {
                                                            draggedBlock = ActiveBlock(type = "Ports", id = portName, name = "Port $portName", data = hub.id)
                                                            if (tabCoords != null && itemCoords != null) {
                                                                dragPosition = tabCoords!!.localPositionOf(itemCoords!!, Offset.Zero)
                                                            }
                                                        },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            dragPosition += dragAmount
                                                        },
                                                        onDragEnd = {
                                                            val centerOffset = with(density) { 40.dp.toPx() }
                                                            val localDropCenter = dragPosition + Offset(centerOffset, centerOffset)

                                                            val absoluteDropCenter = tabCoords?.localToWindow(localDropCenter) ?: localDropCenter

                                                            val droppedTargetKey = findRailDropTarget(dropTargets, absoluteDropCenter, draggedBlock?.type, with(density) { 12.dp.toPx() })

                                                            if (droppedTargetKey != null && draggedBlock != null) {
                                                                val parts = droppedTargetKey.split("_")
                                                                if (parts.size == 2) {
                                                                    val railIndexStr = parts[0]
                                                                    val slotType = parts[1]
                                                                    val railIndex = railIndexStr.toIntOrNull()

                                                                    if (railIndex != null && railIndex in rails.indices) {
                                                                        val targetRail = rails[railIndex]
                                                                        val actionType = targetRail.action?.type?.lowercase()

                                                                        var isDropAllowed = true

                                                                        if (slotType == "port" && (actionType == "tilt" || actionType == "battery")) {
                                                                            isDropAllowed = false
                                                                        }

                                                                        if (slotType == "action" && (draggedBlock!!.id.lowercase() == "tilt" || draggedBlock!!.id.lowercase() == "battery")) {
                                                                            if (targetRail.targetPorts.isNotEmpty()) {
                                                                                isDropAllowed = false
                                                                            }
                                                                        }

                                                                        if (slotType == "hub" && draggedBlock!!.type != "Hubs") isDropAllowed = false
                                                                        if (slotType == "port" && draggedBlock!!.type != "Ports") isDropAllowed = false
                                                                        if (slotType == "action" && draggedBlock!!.type != "Operations") isDropAllowed = false
                                                                        if (slotType == "trigger" && draggedBlock!!.type != "Controller") isDropAllowed = false

                                                                        val portHubId = draggedBlock!!.data as? String
                                                                        if (slotType == "port" && portHubId != null) {
                                                                            val railHub = targetRail.targetHubId
                                                                            if (railHub != null && railHub != portHubId) isDropAllowed = false
                                                                        }

                                                                        if (isDropAllowed) {
                                                                            viewModel.updateRailSlot(droppedTargetKey, draggedBlock!!)
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            draggedBlock = null
                                                        }
                                                    )
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                if (actuatorRes != null) {
                                                    Image(
                                                        painter = painterResource(id = actuatorRes),
                                                        contentDescription = null,
                                                        modifier = Modifier.size(34.dp),
                                                        contentScale = ContentScale.Fit
                                                    )
                                                } else {
                                                    Icon(actuatorIcon, null, tint = tabColor, modifier = Modifier.size(24.dp))
                                                }
                                                Text(stringResource(R.string.rc_port_n, portName), color = c.text, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                                            }
                                        }
                                        }
                                        }
                                    }
                                }
                            }
                            2 -> {
                                androidx.compose.foundation.lazy.LazyRow(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(end = 56.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val ops = listOf("Rotate", "Timer Rotate", "Servo", "Servo Step", "Emergency Stop", "Cruise Control", "LED", "Port Speed", "Tilt", "Battery")
                                    items(ops) { operationName: String ->
                                        val opIcon = logicOpIcon(operationName)
                                        var itemCoords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
                                        Surface(
                                            modifier = Modifier
                                                .size(78.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .onGloballyPositioned { itemCoords = it }
                                                .pointerInput(operationName) {
                                                    detectPaletteDrag(
                                                        haptic = dragHaptic,
                                                        onDragStart = {
                                                            draggedBlock = ActiveBlock(type = "Operations", id = operationName, name = operationName)
                                                            if (tabCoords != null && itemCoords != null) {
                                                                dragPosition = tabCoords!!.localPositionOf(itemCoords!!, Offset.Zero)
                                                            }
                                                        },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            dragPosition += dragAmount
                                                        },
                                                        onDragEnd = {
                                                            val centerOffset = with(density) { 40.dp.toPx() }
                                                            val localDropCenter = dragPosition + Offset(centerOffset, centerOffset)

                                                            val absoluteDropCenter = tabCoords?.localToWindow(localDropCenter) ?: localDropCenter

                                                            val droppedTargetKey = findRailDropTarget(dropTargets, absoluteDropCenter, draggedBlock?.type, with(density) { 12.dp.toPx() })

                                                            if (droppedTargetKey != null && draggedBlock != null) {
                                                                val parts = droppedTargetKey.split("_")
                                                                if (parts.size == 2) {
                                                                    val railIndexStr = parts[0]
                                                                    val slotType = parts[1]
                                                                    val railIndex = railIndexStr.toIntOrNull()

                                                                    if (railIndex != null && railIndex in rails.indices) {
                                                                        val targetRail = rails[railIndex]
                                                                        val actionType = targetRail.action?.type?.lowercase()

                                                                        var isDropAllowed = true

                                                                        if (slotType == "port" && (actionType == "tilt" || actionType == "battery")) {
                                                                            isDropAllowed = false
                                                                        }

                                                                        if (slotType == "action" && (draggedBlock!!.id.lowercase() == "tilt" || draggedBlock!!.id.lowercase() == "battery")) {
                                                                            if (targetRail.targetPorts.isNotEmpty()) {
                                                                                isDropAllowed = false
                                                                            }
                                                                        }

                                                                        if (slotType == "hub" && draggedBlock!!.type != "Hubs") isDropAllowed = false
                                                                        if (slotType == "port" && draggedBlock!!.type != "Ports") isDropAllowed = false
                                                                        if (slotType == "action" && draggedBlock!!.type != "Operations") isDropAllowed = false
                                                                        if (slotType == "trigger" && draggedBlock!!.type != "Controller") isDropAllowed = false

                                                                        if (isDropAllowed) {
                                                                            viewModel.updateRailSlot(droppedTargetKey, draggedBlock!!)
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            draggedBlock = null
                                                        }
                                                    )
                                                },
                                            color = tabColor.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, tabColor.copy(alpha = 0.55f)),
                                            shape = RoundedCornerShape(18.dp)
                                        ) {
                                            Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                                Icon(opIcon, contentDescription = null, tint = tabColor, modifier = Modifier.size(28.dp))
                                                TileLabel(logicOpLabel(operationName))
                                            }
                                        }
                                    }
                                }
                            }
                            3 -> {
                                val widgetBlocks = placedWidgets.flatMap { widget: RcWidget ->
                                    val typeIndex = placedWidgets.takeWhile { it.id != widget.id }.count { it.type == widget.type } + 1
                                    when (widget.type.name) {
                                        "JOYSTICK" -> listOf(
                                            Triple("${widget.id}_X", "Joy X #$typeIndex", rcWidgetIcon(widget.type)),
                                            Triple("${widget.id}_Y", "Joy Y #$typeIndex", rcWidgetIcon(widget.type))
                                        )
                                        else -> {
                                            val formattedName = widget.type.name
                                                .replace("_", " ")
                                                .lowercase()
                                                .replaceFirstChar { if (it.isLowerCase()) it.uppercase() else it.toString() }

                                            val icon = rcWidgetIcon(widget.type)
                                            val plainTile = listOf(Triple(widget.id, "$formattedName #$typeIndex", icon))

                                            val hasDnrSelector = placedWidgets.any { it.type.name == "GEARBOX" && it.gearboxMode == "DNR" }
                                            if (widget.type.name == "PEDALS" && hasDnrSelector) {
                                                plainTile + Triple("${widget.id}_DNR", "Pedals + DNR #$typeIndex", icon)
                                            } else {
                                                plainTile
                                            }
                                        }
                                    }
                                }

                                val triggerBlocks = widgetBlocks + viewModel.getGamepadTriggerBlocks().map { block: ActiveBlock ->
                                    val icon = if (block.id.startsWith("GP_AXIS") || block.id.startsWith("GP_PAIR")) LiftIcons.WJoystick else LiftIcons.Button
                                    Triple(block.id, block.name, icon)
                                }

                                val filteredTriggerBlocks = triggerBlocks.filter { block: Triple<String, String, ImageVector> ->
                                    if (!isGamepadConnected && block.first.startsWith("GP_")) return@filter false
                                    true
                                }

                                androidx.compose.foundation.lazy.LazyRow(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(end = 56.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    items(filteredTriggerBlocks) { item: Triple<String, String, ImageVector> ->
                                        val id = item.first
                                        val name = item.second
                                        val icon = item.third
                                        var itemCoords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
                                        Surface(
                                            modifier = Modifier
                                                .size(78.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .onGloballyPositioned { itemCoords = it }
                                                .pointerInput(id) {
                                                    detectPaletteDrag(
                                                        haptic = dragHaptic,
                                                        onDragStart = {
                                                            draggedBlock = ActiveBlock(type = "Controller", id = id, name = name)
                                                            if (tabCoords != null && itemCoords != null) {
                                                                dragPosition = tabCoords!!.localPositionOf(itemCoords!!, Offset.Zero)
                                                            }
                                                        },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            dragPosition += dragAmount
                                                        },
                                                        onDragEnd = {
                                                            val centerOffset = with(density) { 40.dp.toPx() }
                                                            val localDropCenter = dragPosition + Offset(centerOffset, centerOffset)

                                                            val absoluteDropCenter = tabCoords?.localToWindow(localDropCenter) ?: localDropCenter

                                                            val droppedTargetKey = findRailDropTarget(dropTargets, absoluteDropCenter, draggedBlock?.type, with(density) { 12.dp.toPx() })

                                                            if (droppedTargetKey != null && draggedBlock != null) {
                                                                val parts = droppedTargetKey.split("_")
                                                                if (parts.size == 2) {
                                                                    val railIndexStr = parts[0]
                                                                    val slotType = parts[1]
                                                                    val railIndex = railIndexStr.toIntOrNull()

                                                                    if (railIndex != null && railIndex in rails.indices) {
                                                                        val targetRail = rails[railIndex]
                                                                        val actionType = targetRail.action?.type?.lowercase()

                                                                        var isDropAllowed = true

                                                                        if (slotType == "port" && (actionType == "tilt" || actionType == "battery")) {
                                                                            isDropAllowed = false
                                                                        }

                                                                        if (slotType == "action" && (draggedBlock!!.id.lowercase() == "tilt" || draggedBlock!!.id.lowercase() == "battery")) {
                                                                            if (targetRail.targetPorts.isNotEmpty()) {
                                                                                isDropAllowed = false
                                                                            }
                                                                        }

                                                                        if (slotType == "hub" && draggedBlock!!.type != "Hubs") isDropAllowed = false
                                                                        if (slotType == "port" && draggedBlock!!.type != "Ports") isDropAllowed = false
                                                                        if (slotType == "action" && draggedBlock!!.type != "Operations") isDropAllowed = false
                                                                        if (slotType == "trigger" && draggedBlock!!.type != "Controller") isDropAllowed = false

                                                                        if (isDropAllowed) {
                                                                            viewModel.updateRailSlot(droppedTargetKey, draggedBlock!!)
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            draggedBlock = null
                                                        }
                                                    )
                                                },
                                            color = tabColor.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, tabColor.copy(alpha = 0.55f)),
                                            shape = RoundedCornerShape(18.dp)
                                        ) {
                                            Box(modifier = Modifier.fillMaxSize()) {
                                                Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Icon(icon, contentDescription = null, tint = tabColor, modifier = Modifier.size(28.dp))
                                                    TileLabel(logicTriggerLabel(id, name))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .width(56.dp)
                        .fillMaxHeight()
                        .background(rcGlassFade(c.card2))
                )
                }
            }
        }

        if (draggedBlock != null) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(dragPosition.x.toInt(), dragPosition.y.toInt())
                    }
                    .size(78.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.card2)
                    .border(1.dp, LiftTheme.accent.copy(alpha = 0.6f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                val dragged = draggedBlock!!
                Text(
                    text = when (dragged.type) {
                        "Operations" -> logicOpLabel(dragged.id)
                        "Controller" -> logicTriggerLabel(dragged.id, dragged.name)
                        else -> dragged.name
                    },
                    color = c.text,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

@Composable
fun LogicRailRow(rail: LogicRail, index: Int, viewModel: MocInternalViewModel, connectedHubs: List<HubInfo>, onClickAction: (Int) -> Unit, onUpdateDropTarget: (String, androidx.compose.ui.geometry.Rect) -> Unit) {
    val isNotEmpty = rail.trigger != null || rail.action != null || rail.targetHubId != null || rail.targetPorts.isNotEmpty()
    var showSettingsDialog by remember { mutableStateOf(false) }
    var portToConfigure by remember { mutableStateOf<PortConfig?>(null) }

    val actionType = rail.action?.type?.lowercase()
    val hidePorts = actionType == "tilt" || actionType == "battery" || actionType == "emergency stop"
    val hideSettings = actionType == "battery" || actionType == "emergency stop" || actionType == "cruise control"

    val c = LiftTheme.colors
    val railShape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp)
            .clip(railShape)
            .background(c.card.copy(alpha = 0.85f))
            .border(width = 1.dp, color = c.rim, shape = railShape)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxSize().horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = "${index + 1}.", modifier = Modifier.width(26.dp), style = LiftTheme.type.number.copy(fontSize = 15.sp), color = c.muted)

            val targetHub = connectedHubs.find { it.id == rail.targetHubId }
            val hubName = targetHub?.let { getFormattedHubName(it, connectedHubs) } ?: rail.targetHubId
            val hubImageRes = viewModel.getHubImageRes(targetHub?.hubModel, targetHub?.name)

            LogicSlot(
                label = stringResource(R.string.rc_slot_hub),
                value = if (actionType == "emergency stop") stringResource(R.string.rc_slot_all_hubs) else hubName,
                color = LogicHub,
                imageResId = if (targetHub != null) hubImageRes else null,
                onClick = null
            ) { onUpdateDropTarget("hub", it) }

            if (!hidePorts) {
                Row(
                    modifier = Modifier.onGloballyPositioned { onUpdateDropTarget("port", it.boundsInWindow()) },
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (rail.targetPorts.isEmpty()) {
                        LogicSlot(stringResource(R.string.rc_slot_port), null, LogicPort, null) {}
                    } else {
                        rail.targetPorts.forEach { portConfig ->
                            val pColor = if (portConfig.isReversed) LogicReversed else LogicPort

                            val deviceId = targetHub?.attachedDevices?.get(portConfig.id)
                            val actuatorRes = viewModel.getLpf2ActuatorDrawable(deviceId)

                            RcLogicTile(
                                label = stringResource(R.string.rc_port_n, portConfig.id),
                                color = pColor,
                                imageResId = actuatorRes,
                                icon = logicPortIcon(deviceId ?: -1, portConfig.isReversed),
                                modifier = Modifier.pointerInput(portConfig.id) {
                                    detectTapGestures(
                                        onTap = { viewModel.togglePortReverse(index, portConfig.id) },
                                        onLongPress = { portToConfigure = portConfig }
                                    )
                                }
                            )
                        }
                    }
                }
            }

            LogicSlot(
                label = stringResource(R.string.rc_slot_action),
                value = rail.action?.let { logicOpLabel(it.type) },
                color = LogicAction,
                icon = rail.action?.let { logicOpIcon(it.name) },
                onClick = { onClickAction(index) }
            ) { onUpdateDropTarget("action", it) }

            val placed by viewModel.placedWidgets.collectAsState()
            val triggerIcon = rail.trigger?.let { t ->
                placed.firstOrNull { t.id.startsWith(it.id) }?.let { rcWidgetIcon(it.type) } ?: LiftIcons.Pad
            }
            LogicSlot(
                label = stringResource(R.string.rc_slot_trigger),
                value = rail.trigger?.let { logicTriggerLabel(it.id, it.name) },
                color = LogicTrigger,
                icon = triggerIcon
            ) { onUpdateDropTarget("trigger", it) }

            Spacer(modifier = Modifier.weight(1f))

            if (rail.action != null && !hideSettings) {
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(c.card2).clickable { showSettingsDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(LiftIcons.Gear, contentDescription = stringResource(R.string.rc_widget_settings), modifier = Modifier.size(18.dp), tint = c.text)
                }
            }

            if (isNotEmpty) {
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(c.error.copy(alpha = 0.12f)).clickable { viewModel.clearRail(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(LiftIcons.Trash, contentDescription = stringResource(R.string.rc_clear_rail), modifier = Modifier.size(18.dp), tint = c.error)
                }
            }
        }
    }

    if (portToConfigure != null) {
        val latestPortState = rail.targetPorts.find { it.id == portToConfigure!!.id }
        if (latestPortState != null) {
            PortSettingsDialog(
                port = latestPortState,
                onDismiss = { portToConfigure = null },
                onToggleReverse = { viewModel.togglePortReverse(index, latestPortState.id) },
                onTogglePfServo = { viewModel.togglePortPfServo(index, latestPortState.id) }
            )
        } else {
            portToConfigure = null
        }
    }

    if (showSettingsDialog && rail.action != null) {
        ActionSettingsDialog(
            action = rail.action!!,
            index = index,
            viewModel = viewModel,
            onDismiss = {
                showSettingsDialog = false
                viewModel.forceSaveRails()
            },
            onUpdate = { updatedAction ->
                viewModel.updateRailActionSettings(index, updatedAction)
            }
        )
    }
}

@Composable
fun ActionSettingsDialog(action: ActionBlock, index: Int, viewModel: MocInternalViewModel, onDismiss: () -> Unit, onUpdate: (ActionBlock) -> Unit) {
    val c = LiftTheme.colors
    val type = action.type.lowercase()
    val rails by viewModel.logicRails.collectAsState()
    val rail = rails.getOrNull(index)
    val placed by viewModel.placedWidgets.collectAsState()
    val isSpeedometer = placed.any { it.type == RcWidgetType.SPEEDOMETER && rail?.trigger?.id?.startsWith(it.id) == true }
    val hubId = rail?.targetHubId
    val portId = rail?.targetPorts?.firstOrNull()?.id
    val portIndex = when (portId?.uppercase()) { "A" -> 0; "B" -> 1; "C" -> 2; "D" -> 3; "E" -> 4; "F" -> 5; else -> -1 }
    val rimColor = c.rim
    val leftRule = Modifier.drawBehind { drawLine(rimColor, Offset(0f, 0f), Offset(0f, size.height), 1.dp.toPx()) }.padding(start = 22.dp)

    @Composable
    fun Speed() = SliderRow(stringResource(R.string.rc_act_rot_speed), action.speedLimit.toFloat(), 0f..100f, 0, suffix = "%") { onUpdate(action.copy(speedLimit = it.toInt())) }
    @Composable
    fun Accel() = SliderRow(stringResource(R.string.rc_act_accel), action.accelTime, 0f..10f, 0, true, suffix = " s") { onUpdate(action.copy(accelTime = it)) }
    @Composable
    fun Decel() = SliderRow(stringResource(R.string.rc_act_decel), action.decelTime, 0f..10f, 0, true, suffix = " s") { onUpdate(action.copy(decelTime = it)) }

    RcDialogShell(title = stringResource(R.string.rc_act_title, logicOpLabel(action.type)), onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            when (type) {
                "rotate", "port speed" -> if (isSpeedometer) {
                    SpeedometerSettings(action, hubId, viewModel, onUpdate)
                } else {
                    Speed()
                    Accel()
                    Decel()
                }
                "timer rotate" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(String.format(java.util.Locale.US, "%.1f", action.timeLimit).removeSuffix(".0"), style = LiftTheme.type.number.copy(fontSize = 40.sp), color = LiftTheme.accent)
                                Text(stringResource(R.string.rc_act_seconds), style = LiftTheme.type.bodySmall, color = c.muted, modifier = Modifier.padding(bottom = 8.dp))
                            }
                            SliderRow(stringResource(R.string.rc_act_time), action.timeLimit, 0f..60f, 0, true, suffix = " s") { onUpdate(action.copy(timeLimit = it)) }
                        }
                        Column(Modifier.weight(1f).then(leftRule), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Speed()
                            Accel()
                            Decel()
                        }
                    }
                }
                "servo", "servo step" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        Column(Modifier.weight(1.25f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            if (type == "servo") {
                                SliderRow(stringResource(R.string.rc_act_angle), action.servoAngle.toFloat(), 0f..360f, 0, suffix = "°") { onUpdate(action.copy(servoAngle = it.toInt())) }
                                SliderRow(stringResource(R.string.rc_act_rotations), action.servoRotations.toFloat(), 1f..10f, 8) { onUpdate(action.copy(servoRotations = it.roundToInt())) }
                            } else {
                                SliderRow(stringResource(R.string.rc_act_step_angle), action.stepAngle.toFloat(), 5f..360f, 0, suffix = "°") { onUpdate(action.copy(stepAngle = (it / 5f).roundToInt() * 5)) }
                                SliderRow(stringResource(R.string.rc_act_positions), action.stepCount.toFloat(), 2f..8f, 5) { onUpdate(action.copy(stepCount = it.roundToInt())) }
                                RcToggleRow(stringResource(R.string.rc_act_wrap), stringResource(R.string.rc_act_wrap_sub), action.stepWrap) { onUpdate(action.copy(stepWrap = it)) }
                            }
                            Speed()
                            SliderRow(stringResource(R.string.rc_act_power), action.servoPower.toFloat(), 0f..100f, 0, suffix = "%") { onUpdate(action.copy(servoPower = it.toInt())) }
                            if (type == "servo") {
                                RcToggleRow(stringResource(R.string.rc_act_autoreturn), stringResource(R.string.rc_act_autoreturn_sub), !action.holdPosition) { onUpdate(action.copy(holdPosition = !it)) }
                            }
                        }
                        Column(Modifier.weight(1f).then(leftRule), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            RcSectionLabel(stringResource(R.string.rc_act_calibration))
                            if (hubId != null && !viewModel.hubHasPositionFeedback(hubId)) {
                                Text(
                                    stringResource(if (type == "servo step") R.string.rc_act_no_feedback_step else R.string.rc_act_no_feedback),
                                    style = LiftTheme.type.caption.copy(fontSize = 12.sp),
                                    color = c.muted
                                )
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    RcChip(stringResource(R.string.rc_act_manual), selected = !action.isAutoCalibrate, onClick = { onUpdate(action.copy(isAutoCalibrate = false)) }, height = 34.dp)
                                    RcChip(stringResource(R.string.rc_act_auto), selected = action.isAutoCalibrate, onClick = { onUpdate(action.copy(isAutoCalibrate = true)) }, height = 34.dp)
                                }
                                if (action.isAutoCalibrate) {
                                    RcFilledButton(
                                        stringResource(R.string.rc_act_start_auto),
                                        onClick = { if (hubId != null && portId != null) viewModel.startServoAutoCalibration(hubId, portId) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(stringResource(R.string.rc_act_auto_hint), style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.muted)
                                } else {
                                    Text(stringResource(R.string.rc_act_finetune), style = LiftTheme.type.caption, color = c.muted)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)) {
                                        RepeatingButton(onClick = { if (hubId != null && portIndex != -1) viewModel.fineTuneServo(hubId, portIndex, -2) }) {
                                            Icon(LiftIcons.Ccw, contentDescription = stringResource(R.string.rc_act_left), modifier = Modifier.size(24.dp))
                                        }
                                        RepeatingButton(onClick = { if (hubId != null && portIndex != -1) viewModel.fineTuneServo(hubId, portIndex, 2) }) {
                                            Icon(LiftIcons.Cw, contentDescription = stringResource(R.string.rc_act_right), modifier = Modifier.size(24.dp))
                                        }
                                    }
                                }
                                RcOutlineButton(
                                    stringResource(R.string.rc_act_set_zero),
                                    onClick = { if (hubId != null && portIndex != -1) viewModel.resetServoZero(hubId, portIndex) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
                "led" -> {
                    SliderRow(stringResource(R.string.rc_act_brightness), action.ledBrightness.toFloat(), 0f..100f, 0, suffix = "%") { onUpdate(action.copy(ledBrightness = it.toInt())) }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RcSectionLabel(stringResource(R.string.rc_act_led_mode))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RcChip(stringResource(R.string.rc_act_solid), selected = !action.ledIsBlink, onClick = { onUpdate(action.copy(ledIsBlink = false)) }, height = 34.dp)
                            RcChip(stringResource(R.string.rc_act_blink), selected = action.ledIsBlink, onClick = { onUpdate(action.copy(ledIsBlink = true)) }, height = 34.dp)
                        }
                    }
                    if (action.ledIsBlink) {
                        SliderRow(stringResource(R.string.rc_act_blink_freq), action.ledBlinkFreq, 0f..10f, 0, true, suffix = " s") { onUpdate(action.copy(ledBlinkFreq = it)) }
                    }
                    RcToggleRow(stringResource(R.string.rc_act_toggle), stringResource(R.string.rc_act_toggle_sub), action.ledToggle) { onUpdate(action.copy(ledToggle = it)) }
                }
                "tilt" -> {
                    RcSectionLabel(stringResource(R.string.rc_act_orient))
                    Text(stringResource(R.string.rc_act_orient_hint), style = LiftTheme.type.caption, color = c.muted)
                    val orientations = listOf("Bottom", "Top", "Front", "Back", "Left", "Right")
                    val names = listOf(R.string.rc_or_bottom, R.string.rc_or_top, R.string.rc_or_front, R.string.rc_or_back, R.string.rc_or_left, R.string.rc_or_right)
                    val images = listOf(R.drawable.cplus_bottom, R.drawable.cplus_top, R.drawable.cplus_front, R.drawable.cplus_back, R.drawable.cplus_left, R.drawable.cplus_right)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        orientations.forEachIndexed { i, o ->
                            val selected = action.hubOrientation == o
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (selected) LiftTheme.accent.copy(alpha = 0.16f) else c.card2)
                                    .border(2.dp, if (selected) LiftTheme.accent else Color.Transparent, RoundedCornerShape(18.dp))
                                    .clickable { onUpdate(action.copy(hubOrientation = o)) }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Image(painter = painterResource(id = images[i]), contentDescription = null, modifier = Modifier.size(40.dp))
                                Text(
                                    stringResource(names[i]),
                                    style = LiftTheme.type.caption.copy(fontSize = 12.sp),
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) LiftTheme.accent else c.text
                                )
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(c.rim))
                    RcToggleRow(stringResource(R.string.rc_act_tilt_alert), stringResource(R.string.rc_act_tilt_alert_sub), action.tiltAlertEnabled) { onUpdate(action.copy(tiltAlertEnabled = it)) }
                    if (hubId != null) {
                        RcOutlineButton(stringResource(R.string.rc_act_set_level), onClick = { viewModel.calibrateTiltZero(hubId) }, modifier = Modifier.fillMaxWidth())
                    }
                }
                else -> Text(stringResource(R.string.rc_set_no_more), style = LiftTheme.type.caption, color = c.muted)
            }
        }
    }
}

@Composable
private fun SpeedometerSettings(action: ActionBlock, hubId: String?, viewModel: MocInternalViewModel, onUpdate: (ActionBlock) -> Unit) {
    val c = LiftTheme.colors
    val hasSensor = hubId != null && viewModel.hubHasPositionFeedback(hubId)
    val unit = action.speedUnit?.takeIf { hasSensor } ?: SPEED_UNIT_PERCENT
    var pickTyre by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.rc_speedo_unit), style = LiftTheme.type.body, color = c.muted, modifier = Modifier.padding(end = 6.dp))
        RcChip("%", selected = unit == SPEED_UNIT_PERCENT, onClick = { onUpdate(action.copy(speedUnit = SPEED_UNIT_PERCENT)) }, height = 34.dp)
        RcChip(stringResource(R.string.rc_w_speed_kmh), selected = unit == SPEED_UNIT_KMH, onClick = { onUpdate(action.copy(speedUnit = SPEED_UNIT_KMH)) }, height = 34.dp, enabled = hasSensor)
        RcChip(stringResource(R.string.rc_w_speed_mph), selected = unit == SPEED_UNIT_MPH, onClick = { onUpdate(action.copy(speedUnit = SPEED_UNIT_MPH)) }, height = 34.dp, enabled = hasSensor)
    }
    if (!hasSensor) {
        Text(stringResource(R.string.rc_speedo_no_sensor), style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.muted)
        return
    }
    if (unit == SPEED_UNIT_PERCENT) return
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RcNumberField(stringResource(R.string.rc_speedo_motor), action.gearMotor.takeIf { it > 0f } ?: 1f, Modifier.weight(1f)) { onUpdate(action.copy(gearMotor = it)) }
        Text(":", style = LiftTheme.type.number.copy(fontSize = 22.sp), color = c.muted, modifier = Modifier.padding(bottom = 10.dp))
        RcNumberField(stringResource(R.string.rc_speedo_wheel_side), action.gearWheel.takeIf { it > 0f } ?: 1f, Modifier.weight(1f)) { onUpdate(action.copy(gearWheel = it)) }
        Spacer(Modifier.width(8.dp))
        RcNumberField(stringResource(R.string.rc_speedo_wheel), action.wheelDiameterMm, Modifier.weight(1.3f), suffix = "mm") { onUpdate(action.copy(wheelDiameterMm = it)) }
        RcFilledButton(stringResource(R.string.rc_speedo_pick_tyre), onClick = { pickTyre = true })
    }
    Text(stringResource(R.string.rc_speedo_gearing_hint), style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.muted)
    if (action.wheelDiameterMm <= 0f) Text(stringResource(R.string.rc_speedo_need_wheel), style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.error)
    if (pickTyre) {
        RcDialogShell(title = stringResource(R.string.rc_speedo_pick_tyre), onDismiss = { pickTyre = false }) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                com.draxilmotion.liftarm.ui.tools.legoTires.filter { (it.diameter ?: 0.0) > 0.0 }.sortedBy { it.diameter }.forEach { tyre ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                            onUpdate(action.copy(wheelDiameterMm = tyre.diameter!!.toFloat()))
                            pickTyre = false
                        }.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        com.draxilmotion.liftarm.ui.tools.PartPicture(tyre.imageRes, tyre.imageUrls, tyre.partNum, 44.dp) {}
                        Text(stringResource(R.string.rc_speedo_mm, formatNumber(tyre.diameter!!.toFloat())), style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = LiftTheme.accent, modifier = Modifier.width(78.dp))
                        Text("${tyre.partNum} · ${tyre.name}", style = LiftTheme.type.caption, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

private fun formatNumber(value: Float): String = when {
    value <= 0f -> ""
    value % 1f == 0f -> value.toInt().toString()
    else -> String.format(java.util.Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
}

@Composable
private fun RcNumberField(label: String, value: Float, modifier: Modifier = Modifier, suffix: String = "", onValue: (Float) -> Unit) {
    val c = LiftTheme.colors
    var text by remember { mutableStateOf(formatNumber(value)) }
    LaunchedEffect(value) {
        if (text.replace(',', '.').toFloatOrNull() != value) text = formatNumber(value)
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = LiftTheme.type.caption, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        androidx.compose.foundation.text.BasicTextField(
            value = text,
            onValueChange = { input ->
                val clean = input.filter { it.isDigit() || it == ',' || it == '.' }.take(7)
                text = clean
                clean.replace(',', '.').toFloatOrNull()?.takeIf { it > 0f }?.let(onValue)
            },
            singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                imeAction = androidx.compose.ui.text.input.ImeAction.Done
            ),
            textStyle = LiftTheme.type.number.copy(fontSize = 20.sp, color = c.text),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(LiftTheme.accent),
            decorationBox = { inner ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.card2).border(1.dp, c.rim, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f)) { inner() }
                    if (suffix.isNotEmpty()) Text(suffix, style = LiftTheme.type.caption, color = c.muted)
                }
            }
        )
    }
}

@Composable
fun RepeatingButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(isPressed) {
        if (isPressed) {
            while (isPressed) {
                onClick()
                kotlinx.coroutines.delay(50)
            }
        }
    }

    Box(
        Modifier
            .size(60.dp)
            .clip(CircleShape)
            .background(LiftTheme.accent)
            .clickable(interactionSource = interactionSource, indication = null) {},
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides LiftTheme.colors.onAccent) { content() }
    }
}

@Composable
fun SliderRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, steps: Int, isDecimal: Boolean = false, suffix: String = "", onValueChange: (Float) -> Unit) {
    RcSlider(
        label = label,
        valueText = (if (isDecimal) String.format(java.util.Locale.US, "%.1f", value) else value.roundToInt().toString()) + suffix,
        value = value,
        range = range,
        onValueChange = onValueChange,
        steps = steps,
        dialog = true,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun TileLabel(text: String) {
    Text(
        text,
        color = LiftTheme.colors.text,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp)
    )
}

@Composable
private fun FitText(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    maxFontSize: androidx.compose.ui.unit.TextUnit = 12.sp,
    minFontSize: androidx.compose.ui.unit.TextUnit = 7.sp,
    fontWeight: FontWeight = FontWeight.Bold
) {
    var fontSize by remember(text, maxFontSize) { mutableStateOf(maxFontSize) }
    var ready by remember(text, maxFontSize) { mutableStateOf(false) }
    Text(
        text = text,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.alpha(if (ready) 1f else 0f),
        onTextLayout = { layout ->
            if (layout.didOverflowWidth && fontSize > minFontSize) {
                fontSize = (fontSize.value * 0.9f).sp
            } else {
                ready = true
            }
        }
    )
}

@Composable
fun LogicSlot(
    label: String,
    value: String?,
    color: Color,
    imageResId: Int? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    onGloballyPositionedRect: (androidx.compose.ui.geometry.Rect) -> Unit
) {
    val filled = value != null || imageResId != null
    val base = Modifier
        .then(if (onClick != null) Modifier.clip(RoundedCornerShape(16.dp)).clickable { onClick() } else Modifier)
        .onGloballyPositioned { onGloballyPositionedRect(it.boundsInWindow()) }
    if (filled) {
        RcLogicTile(label = value ?: label, color = color, imageResId = imageResId, icon = icon, modifier = base)
    } else {
        val c = LiftTheme.colors
        val dash = c.text.copy(alpha = 0.14f)
        Box(
            base
                .size(width = 76.dp, height = 60.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(c.text.copy(alpha = 0.03f))
                .drawBehind {
                    drawRoundRect(
                        color = dash,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx()),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f))
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Text(label, style = LiftTheme.type.caption.copy(fontSize = 11.sp), color = c.muted.copy(alpha = 0.7f))
        }
    }
}

@Composable
fun RcLogicTile(label: String, color: Color, imageResId: Int?, icon: ImageVector?, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .size(width = 76.dp, height = 60.dp)
            .clip(shape)
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.6f), shape)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
    ) {
        Box(Modifier.height(30.dp), contentAlignment = Alignment.Center) {
            if (imageResId != null) {
                Image(painter = painterResource(id = imageResId), contentDescription = null, modifier = Modifier.size(30.dp), contentScale = ContentScale.Fit)
            } else if (icon != null) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            }
        }
        Text(
            label,
            style = LiftTheme.type.caption.copy(fontSize = 10.5.sp),
            fontWeight = FontWeight.SemiBold,
            color = LiftTheme.colors.text,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PortSettingsDialog(
    port: PortConfig,
    onDismiss: () -> Unit,
    onToggleReverse: () -> Unit,
    onTogglePfServo: () -> Unit
) {
    RcDialogShell(title = stringResource(R.string.rc_port_settings, port.id), onDismiss = onDismiss, width = 420.dp) {
        RcToggleRow(stringResource(R.string.rc_port_reverse), null, port.isReversed) { onToggleReverse() }
        RcToggleRow(stringResource(R.string.rc_port_pf_servo), stringResource(R.string.rc_port_pf_servo_sub), port.isPfServo) { onTogglePfServo() }
    }
}

@Composable
fun GamepadMissingOverlay(onGoToConnection: () -> Unit) {
    NoDeviceConnectedScreen(
        onConnectClick = onGoToConnection,
        title = stringResource(R.string.rc_no_gamepad),
        subtitle = stringResource(R.string.rc_no_gamepad_sub),
        icon = LiftIcons.Pad,
        buttonText = stringResource(R.string.rc_go_gamepads)
    )
}

