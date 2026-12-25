package com.draxilmotion.liftarm.ui

import android.Manifest
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.draxilmotion.liftarm.R
import androidx.compose.ui.res.stringResource
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.SegmentedTabs
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import kotlinx.coroutines.delay
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.viewinterop.AndroidView
import android.view.InputDevice
import android.view.MotionEvent
import android.view.KeyEvent as AndroidKeyEvent
import android.widget.FrameLayout
import android.view.ViewGroup
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow

fun isRealGamepad(device: InputDevice): Boolean {
    return gamepadVerdict(device) == "gamepad"
}

private fun gamepadVerdict(device: InputDevice): String {
    if (device.isVirtual) return "virtual"
    val sources = device.sources
    val gamepadSource = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
        (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
    if (!gamepadSource) return "no gamepad or joystick source"
    val name = (device.name ?: "").lowercase()
    val internalChip = name.contains("pmic") || name.contains("gpio") ||
        name.contains("fts") || name.contains("gf") ||
        name.contains("virtual") || name.contains("touch") ||
        name.contains("headset") || name.contains("mt6878") ||
        name.contains("mt6369")
    return if (internalChip) "name of an internal chip" else "gamepad"
}

data class ConnectedHub(
    val name: String,
    val macAddress: String,
    val isConnected: Boolean = false,
    val battery: Int? = null,
    val isConnecting: Boolean = false,
    val modelName: String = "Technic Hub",
    val attachedDevices: Map<String, Int> = emptyMap()
)

data class GamepadState(val id: String, val name: String)
data class HubTypeResource(val name: String, val resId: Int)
data class BleDevice(val name: String?, val address: String, val rssi: Int)

@Composable
fun NoDeviceConnectedScreen(
    onConnectClick: () -> Unit,
    title: String = stringResource(R.string.rc_no_hub),
    subtitle: String = stringResource(R.string.rc_no_hub_sub),
    icon: ImageVector = LiftIcons.Bt,
    buttonText: String = stringResource(R.string.rc_play_go_hubs)
) {
    Box(Modifier.fillMaxSize().padding(end = 16.dp), contentAlignment = Alignment.Center) {
        RcNoDeviceCard(title = title, subtitle = subtitle, buttonText = buttonText, icon = icon, onClick = onConnectClick)
    }
}

@Composable
fun ConnectionRadarScreen(
    viewModel: MocInternalViewModel,
    initialTab: Int = 0,
    savedHubMac: String? = null,
    savedHubName: String? = null,
    onHubConnected: (String, String) -> Unit = { _, _ -> },
    onHubForgotten: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val firmwareTip by viewModel.firmwareTip.collectAsState()

    var selectedTabIndex by remember { mutableIntStateOf(initialTab) }
    var showAddHubDialog by remember { mutableStateOf(false) }
    var showGamepadScanningDialog by remember { mutableStateOf(false) }

    val connectedGamepads = remember { mutableStateListOf<GamepadState>() }
    var testingHub by remember { mutableStateOf<ConnectedHub?>(null) }
    var testingGamepad by remember { mutableStateOf<GamepadState?>(null) }

    val autoConnectStatus by viewModel.autoConnectState.collectAsState()

    val bluetoothIssue by viewModel.bluetoothIssue.collectAsState()

    val issueHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    LaunchedEffect(bluetoothIssue) {
        if (bluetoothIssue != null) {
            issueHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.Reject)
        }
    }

    fun openSystemScreen(intent: android.content.Intent) {
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
        }
    }
    fun openAppSettings() = openSystemScreen(
        android.content.Intent(
            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            android.net.Uri.fromParts("package", context.packageName, null)
        )
    )

    val enableBluetoothLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { }

    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { granted -> !granted }) openAppSettings()
    }

    bluetoothIssue?.let { issue ->
        RcDialogShell(
            title = when (issue.kind) {
                BluetoothIssueKind.BLUETOOTH_OFF -> stringResource(R.string.bt_off_title)
                BluetoothIssueKind.PERMISSION -> stringResource(R.string.bt_perm_title)
                BluetoothIssueKind.NO_SLOT -> stringResource(R.string.bt_busy_title)
                BluetoothIssueKind.LOCATION_OFF -> stringResource(R.string.bt_location_title)
            },
            onDismiss = { viewModel.clearBluetoothIssue() },
            width = 480.dp
        ) {
            Text(issue.message, style = LiftTheme.type.caption, color = LiftTheme.colors.muted)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                RcDialogButton(stringResource(R.string.action_close), primary = false) { viewModel.clearBluetoothIssue() }
                RcDialogButton(
                    when (issue.kind) {
                        BluetoothIssueKind.BLUETOOTH_OFF -> stringResource(R.string.bt_off_action)
                        BluetoothIssueKind.PERMISSION -> stringResource(R.string.bt_perm_action)
                        BluetoothIssueKind.NO_SLOT -> stringResource(R.string.bt_busy_action)
                        BluetoothIssueKind.LOCATION_OFF -> stringResource(R.string.bt_location_action)
                    },
                    primary = true
                ) {
                    when (issue.kind) {
                        BluetoothIssueKind.BLUETOOTH_OFF -> {
                            try {
                                enableBluetoothLauncher.launch(
                                    android.content.Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_ENABLE)
                                )
                            } catch (e: Exception) {
                                openSystemScreen(android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
                            }
                        }
                        BluetoothIssueKind.PERMISSION -> {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                try {
                                    bluetoothPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.BLUETOOTH_SCAN,
                                            Manifest.permission.BLUETOOTH_CONNECT,
                                            Manifest.permission.BLUETOOTH_ADVERTISE
                                        )
                                    )
                                } catch (e: Exception) {
                                    openAppSettings()
                                }
                            } else {
                                openAppSettings()
                            }
                        }
                        BluetoothIssueKind.NO_SLOT ->
                            openSystemScreen(android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
                        BluetoothIssueKind.LOCATION_OFF ->
                            openSystemScreen(android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    }
                    viewModel.clearBluetoothIssue()
                }
            }
        }
    }

    LaunchedEffect(savedHubMac, selectedTabIndex) {
        if (selectedTabIndex == 0 && savedHubMac != null && savedHubName != null) {
            val existingHub = viewModel.activeHubs.find { it.macAddress == savedHubMac }
            if (existingHub == null || !existingHub.isConnected) {
                viewModel.autoConnectToSavedHub(savedHubMac, savedHubName, context)
            }
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val deviceIds = InputDevice.getDeviceIds()
            val currentSystemGamepads = deviceIds.toList().mapNotNull { id ->
                val device = InputDevice.getDevice(id)
                if (device != null) {
                    if (isRealGamepad(device)) {
                        GamepadState(device.descriptor, device.name ?: context.getString(R.string.gamepad_generic))
                    } else null
                } else null
            }

            if (connectedGamepads.size != currentSystemGamepads.size ||
                connectedGamepads.zip(currentSystemGamepads).any { it.first.id != it.second.id }) {
                connectedGamepads.clear()
                connectedGamepads.addAll(currentSystemGamepads)
            }

            delay(2000)
        }
    }

    val c = LiftTheme.colors
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SegmentedTabs(
                items = listOf(stringResource(R.string.rc_hubs_smart), stringResource(R.string.rc_hubs_gamepads)),
                selectedIndex = selectedTabIndex,
                onSelect = { selectedTabIndex = it },
                modifier = Modifier.weight(1f)
            )
            Box(
                Modifier
                    .shadow(12.dp, CircleShape, ambientColor = LiftTheme.accent, spotColor = LiftTheme.accent)
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(LiftTheme.accent)
                    .clickable {
                        if (viewModel.ensureBluetoothReady()) {
                            if (selectedTabIndex == 0) showAddHubDialog = true
                            else showGamepadScanningDialog = true
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(LiftIcons.Plus, contentDescription = stringResource(R.string.rc_hubs_add), tint = c.onAccent, modifier = Modifier.size(22.dp))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (selectedTabIndex == 0) {
                if (viewModel.activeHubs.isEmpty() && savedHubMac == null) {
                    EmptyHubsView(onAdd = { if (viewModel.ensureBluetoothReady()) showAddHubDialog = true })
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 4.dp, end = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (savedHubMac != null && viewModel.activeHubs.none { it.macAddress == savedHubMac }) {
                            item {
                                AutoConnectHubCard(
                                    name = savedHubName ?: stringResource(R.string.hub_saved_fallback),
                                    status = autoConnectStatus,
                                    onRetry = { viewModel.autoConnectToSavedHub(savedHubMac, savedHubName ?: context.getString(R.string.hub_saved_fallback), context) },
                                    onForget = {
                                        viewModel.forgetHub(savedHubMac)
                                        onHubForgotten(savedHubMac)
                                    }
                                )
                            }
                        }

                        items(viewModel.activeHubs) { hub ->
                            HubDeviceCard(
                                hub = hub,
                                viewModel = viewModel,
                                onMotorTest = { testingHub = hub },
                                onDisconnect = { viewModel.disconnectHub(hub.macAddress) },
                                onForget = {
                                    viewModel.forgetHub(hub.macAddress)
                                    onHubForgotten(hub.macAddress)
                                },

                                onRenamed = { newName -> onHubConnected(hub.macAddress, newName) },
                                onConnect = {
                                    val index = viewModel.activeHubs.indexOf(hub)
                                    viewModel.activeHubs[index] = hub.copy(isConnecting = true)
                                    viewModel.connectHub(context, hub.name, hub.macAddress)
                                }
                            )
                        }
                    }
                }
            } else if (connectedGamepads.isEmpty()) {
                GamepadsEmptyView(onAdd = { if (viewModel.ensureBluetoothReady()) showGamepadScanningDialog = true })
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 4.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .border(1.5.dp, LiftTheme.accent, RoundedCornerShape(22.dp))
                                .clickable { testingGamepad = connectedGamepads.first() },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            Icon(LiftIcons.Pad, contentDescription = null, tint = LiftTheme.accent, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.rc_gamepad_tester), style = LiftTheme.type.bodySmall, fontWeight = FontWeight.SemiBold, color = LiftTheme.accent)
                        }
                    }
                    items(connectedGamepads) { gamepad ->
                        GamepadDeviceCard(
                            gamepad = gamepad,
                            onDisconnect = { connectedGamepads.remove(gamepad) }
                        )
                    }
                }
            }
        }
    }

    if (showAddHubDialog) {
        AddHubDialog(
            onDismiss = { showAddHubDialog = false },
            onDeviceSelected = { name, address ->
                val existing = viewModel.activeHubs.find { it.macAddress == address }
                if (existing != null) {
                    val index = viewModel.activeHubs.indexOf(existing)
                    viewModel.activeHubs[index] = existing.copy(isConnecting = true)
                }
                viewModel.connectHub(context, name, address, seenNow = true)
                onHubConnected(address, name)
                showAddHubDialog = false
            }
        )
    }

    if (showGamepadScanningDialog) {
        GamepadScanningDialog(
            onDismiss = { showGamepadScanningDialog = false },
            onDeviceSelected = { name, address ->

                showGamepadScanningDialog = false
            }
        )
    }

    if (testingHub != null) {
        MotorTesterDialog(
            hub = testingHub!!,
            onDismiss = { testingHub = null },
            viewModel = viewModel
        )
    }

    if (testingGamepad != null) {
        GamepadTesterDialog(onDismiss = { testingGamepad = null })
    }

    firmwareTip?.let { hub ->
        RcDialogShell(title = stringResource(R.string.fw_title), onDismiss = { viewModel.firmwareTipSeen(hub.id) }, width = 520.dp) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.fw_new), style = LiftTheme.type.bodySmall, fontWeight = FontWeight.SemiBold, color = LiftTheme.colors.text)
                Text(stringResource(R.string.fw_current, hub.name, hub.firmwareVersion), style = LiftTheme.type.caption, color = LiftTheme.colors.muted)
                Text(stringResource(R.string.fw_safety), style = LiftTheme.type.caption, color = LiftTheme.colors.muted)
                Text(stringResource(R.string.fw_howto), style = LiftTheme.type.caption, color = LiftTheme.colors.text)
                Text(stringResource(R.string.fw_once), style = LiftTheme.type.caption, color = LiftTheme.colors.muted)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                RcDialogButton(stringResource(R.string.action_got_it), primary = true) { viewModel.firmwareTipSeen(hub.id) }
            }
        }
    }
}

@Composable
fun MotorTesterDialog(hub: ConnectedHub, onDismiss: () -> Unit, viewModel: MocInternalViewModel) {
    val c = LiftTheme.colors
    val liveHub = viewModel.activeHubs.firstOrNull { it.macAddress == hub.macAddress } ?: hub
    val ports = portsForHubModel(hub.modelName, hub.name)
    val reportsDevices = viewModel.hubHasPositionFeedback(hub.macAddress)
    val half = (ports.size + 1) / 2
    fun run(port: String, speed: Int) {
        if (reportsDevices && port in listOf("A", "B", "C", "D")) viewModel.testMotor(hub.macAddress, port, speed)
        else viewModel.testMotorPort(hub.macAddress, port, speed)
    }
    RcDialogShell(title = stringResource(R.string.rc_motor_test_title, hub.name), onDismiss = onDismiss, width = 700.dp) {
        Text(
            stringResource(if (reportsDevices) R.string.rc_motor_test_hint else R.string.rc_motor_test_hint_blind),
            style = LiftTheme.type.caption.copy(fontSize = 12.sp),
            color = c.muted
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ports.take(half).forEach { p -> MotorPortRow(p, liveHub, viewModel, reportsDevices) { run(p, it) } }
            }
            Image(
                painter = painterResource(id = viewModel.getHubImageRes(hub.modelName, hub.name)),
                contentDescription = hub.name,
                modifier = Modifier.size(140.dp),
                contentScale = ContentScale.Fit
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.End) {
                ports.drop(half).forEach { p -> MotorPortRow(p, liveHub, viewModel, reportsDevices) { run(p, it) } }
            }
        }
    }
}

@Composable
private fun MotorPortRow(port: String, hub: ConnectedHub, viewModel: MocInternalViewModel, reportsDevices: Boolean, onRun: (Int) -> Unit) {
    val c = LiftTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(LiftTheme.accent), contentAlignment = Alignment.Center) {
            Text(port, style = LiftTheme.type.number.copy(fontSize = 13.sp), color = c.onAccent)
        }
        if (reportsDevices) {
            val device = hub.attachedDevices[port]
            if (device != null) {
                Column(Modifier.width(64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val res = viewModel.getLpf2ActuatorDrawable(device)
                    if (res != null) {
                        Image(painter = painterResource(id = res), contentDescription = null, modifier = Modifier.size(30.dp), contentScale = ContentScale.Fit)
                    } else {
                        Icon(logicPortIcon(device), contentDescription = null, tint = c.text, modifier = Modifier.size(22.dp))
                    }
                    Text(viewModel.getLpf2ActuatorName(device), style = LiftTheme.type.caption.copy(fontSize = 10.sp), color = c.muted, maxLines = 1, textAlign = TextAlign.Center)
                }
            } else {
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .drawBehind {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.2f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f))
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.rc_motor_empty), style = LiftTheme.type.caption.copy(fontSize = 10.sp), color = c.muted)
                }
            }
        }
        HoldButton(icon = LiftIcons.Ccw, onHold = onRun, speed = -100)
        HoldButton(icon = LiftIcons.Cw, onHold = onRun, speed = 100)
    }
}

@Composable
fun HoldButton(icon: ImageVector, onHold: (Int) -> Unit, speed: Int) {
    val c = LiftTheme.colors
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(c.card2)
            .border(1.dp, c.text.copy(alpha = 0.12f), CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    onHold(speed)
                    do {
                        val event = awaitPointerEvent()
                        val anyPressed = event.changes.any { it.pressed }
                        if (!anyPressed) {
                            onHold(0)
                        }
                    } while (anyPressed)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = c.text, modifier = Modifier.size(22.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GamepadTesterDialog(onDismiss: () -> Unit) {
    val c = LiftTheme.colors
    var leftStickX by remember { mutableFloatStateOf(0f) }
    var leftStickY by remember { mutableFloatStateOf(0f) }
    var rightStickX by remember { mutableFloatStateOf(0f) }
    var rightStickY by remember { mutableFloatStateOf(0f) }
    var l2Trigger by remember { mutableFloatStateOf(0f) }
    var r2Trigger by remember { mutableFloatStateOf(0f) }
    var dpadState by remember { mutableStateOf<String?>(null) }
    val pressedButtons = remember { mutableStateListOf<String>() }
    val dpadNames = mapOf("UP" to "Up", "DOWN" to "Down", "LEFT" to "Left", "RIGHT" to "Right")

    RcDialogShell(title = stringResource(R.string.rc_gamepad_tester_title), onDismiss = onDismiss, width = 640.dp) {
        Box(Modifier.fillMaxWidth()) {
            AndroidView(
                factory = { context ->
                    object : FrameLayout(context) {
                        init {
                            isFocusable = true
                            isFocusableInTouchMode = true
                            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                            background = null
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) defaultFocusHighlightEnabled = false
                            setOnFocusChangeListener { v, hasFocus -> if (!hasFocus) v.requestFocus() }
                        }

                        override fun onAttachedToWindow() {
                            super.onAttachedToWindow()
                            requestFocus()
                        }

                        override fun dispatchKeyEvent(event: AndroidKeyEvent): Boolean {
                            if (event.keyCode == AndroidKeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event)
                            val down = event.action == AndroidKeyEvent.ACTION_DOWN
                            val dir = when (event.keyCode) {
                                AndroidKeyEvent.KEYCODE_DPAD_UP -> "UP"
                                AndroidKeyEvent.KEYCODE_DPAD_DOWN -> "DOWN"
                                AndroidKeyEvent.KEYCODE_DPAD_LEFT -> "LEFT"
                                AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> "RIGHT"
                                else -> null
                            }
                            if (dir != null) {
                                if (down) dpadState = dir else if (dpadState == dir) dpadState = null
                                return true
                            }
                            val name = AndroidKeyEvent.keyCodeToString(event.keyCode).removePrefix("KEYCODE_").removePrefix("BUTTON_")
                            if (down) {
                                if (!pressedButtons.contains(name)) pressedButtons.add(name)
                            } else if (event.action == AndroidKeyEvent.ACTION_UP) {
                                pressedButtons.remove(name)
                            }
                            return true
                        }

                        override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
                            if (event.source and (InputDevice.SOURCE_JOYSTICK or InputDevice.SOURCE_GAMEPAD) != 0) {
                                leftStickX = event.getAxisValue(MotionEvent.AXIS_X)
                                leftStickY = event.getAxisValue(MotionEvent.AXIS_Y)
                                val rx = event.getAxisValue(MotionEvent.AXIS_RX)
                                val ry = event.getAxisValue(MotionEvent.AXIS_RY)
                                val z = event.getAxisValue(MotionEvent.AXIS_Z)
                                val rz = event.getAxisValue(MotionEvent.AXIS_RZ)
                                rightStickX = if (Math.abs(rx) > 0.01f) rx else z
                                rightStickY = if (Math.abs(ry) > 0.01f) ry else rz
                                l2Trigger = maxOf(event.getAxisValue(MotionEvent.AXIS_LTRIGGER), event.getAxisValue(MotionEvent.AXIS_BRAKE))
                                r2Trigger = maxOf(event.getAxisValue(MotionEvent.AXIS_RTRIGGER), event.getAxisValue(MotionEvent.AXIS_GAS))
                                val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
                                val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
                                dpadState = when {
                                    hatY == -1f -> "UP"
                                    hatY == 1f -> "DOWN"
                                    hatX == -1f -> "LEFT"
                                    hatX == 1f -> "RIGHT"
                                    else -> dpadState?.takeIf { hatX != 0f || hatY != 0f }
                                }
                                return true
                            }
                            return super.dispatchGenericMotionEvent(event)
                        }
                    }
                },
                modifier = Modifier.matchParentSize()
            )
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                TesterStick(stringResource(R.string.rc_left_stick), leftStickX, leftStickY)
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TesterTriggerBar("L2", l2Trigger, Modifier.weight(1f))
                        TesterTriggerBar("R2", r2Trigger, Modifier.weight(1f))
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.card2)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.gamepad_dpad), style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.muted, modifier = Modifier.weight(1f))
                        Text(dpadNames[dpadState] ?: "—", style = LiftTheme.type.number.copy(fontSize = 14.sp), color = if (dpadState != null) LiftTheme.accent else c.text)
                    }
                    RcSectionLabel(stringResource(R.string.rc_pressed_buttons))
                    FlowRow(
                        Modifier.fillMaxWidth().heightIn(min = 30.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (pressedButtons.isEmpty()) {
                            Text("—", style = LiftTheme.type.caption, color = c.muted)
                        } else {
                            pressedButtons.forEach { RcPressedChip(it, 30.dp) }
                        }
                    }
                }
                TesterStick(stringResource(R.string.rc_right_stick), rightStickX, rightStickY)
            }
        }
    }
}

private fun testerValue(v: Float): String = "%.2f".format(if (kotlin.math.abs(v) < 0.005f) 0f else v)

@Composable
private fun TesterStick(title: String, x: Float, y: Float) {
    val c = LiftTheme.colors
    Column(Modifier.width(112.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        RcStickView(x, y, 96.dp, crosshair = true)
        Text(title, style = LiftTheme.type.caption.copy(fontSize = 12.sp), fontWeight = FontWeight.SemiBold, color = c.text)
        Text(
            "X ${testerValue(x)} · Y ${testerValue(y)}",
            style = LiftTheme.type.number.copy(fontSize = 12.sp, fontWeight = FontWeight.Normal),
            color = c.muted,
            maxLines = 1
        )
    }
}

@Composable
private fun TesterTriggerBar(label: String, value: Float, modifier: Modifier) {
    val c = LiftTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(label, style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.text, modifier = Modifier.weight(1f))
            Text(testerValue(value), style = LiftTheme.type.number.copy(fontSize = 12.sp), color = c.text)
        }
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.card2)) {
            Box(Modifier.fillMaxWidth(value.coerceIn(0f, 1f)).fillMaxHeight().background(LiftTheme.accent))
        }
    }
}

@Composable
fun AddHubDialog(onDismiss: () -> Unit, onDeviceSelected: (String, String) -> Unit) {
    var scanningHubName by remember { mutableStateOf<String?>(null) }
    var showMouldKing4Dialog by remember { mutableStateOf(false) }
    var showMouldKing6Dialog by remember { mutableStateOf(false) }
    var noticeForHub by remember { mutableStateOf<String?>(null) }

    fun openHubFlow(name: String) {
        if (name == "Mould King 4.0") {
            showMouldKing4Dialog = true
        } else if (name == "Mould King 6.0") {
            showMouldKing6Dialog = true
        } else {
            scanningHubName = name
        }
    }

    val hubs = listOf(
        HubTypeResource("BuWizz 2.0", R.drawable.hub_buwizz_2),
        HubTypeResource("BuWizz 3.0", R.drawable.hub_buwizz_3),
        HubTypeResource("City Hub", R.drawable.hub_city),
        HubTypeResource("Essential Hub", R.drawable.hub_essential),
        HubTypeResource("Inventor Hub", R.drawable.hub_inventor),
        HubTypeResource("Mould King 4.0", R.drawable.hub_mouldking_4),
        HubTypeResource("Mould King 6.0", R.drawable.hub_mouldking_6),
        HubTypeResource("Move Hub", R.drawable.hub_move),
        HubTypeResource("Prime Hub", R.drawable.hub_prime),
        HubTypeResource("SBrick", R.drawable.hub_sbrick),
        HubTypeResource("SBrick Plus", R.drawable.hub_sbrick_plus),
        HubTypeResource("Technic Hub", R.drawable.hub_technic),
        HubTypeResource("Technic USB", R.drawable.hub_technic_usb)
    )

    val notice = noticeForHub
    if (notice != null) {
        HubLimitationsDialog(
            hubName = notice,
            notes = hubLimitationNotice(notice) ?: emptyList(),
            onContinue = {
                noticeForHub = null
                openHubFlow(notice)
            },
            onDismiss = { noticeForHub = null }
        )
    } else if (showMouldKing6Dialog) {
        MouldKing6PairDialog(
            onDismiss = { showMouldKing6Dialog = false },
            onDeviceSelected = { name, address ->
                onDeviceSelected(name, address)
                showMouldKing6Dialog = false
            }
        )
    } else if (showMouldKing4Dialog) {
        MouldKing4PairDialog(
            onDismiss = { showMouldKing4Dialog = false },
            onDeviceSelected = { name, address ->
                onDeviceSelected(name, address)
                showMouldKing4Dialog = false
            }
        )
    } else if (scanningHubName != null) {
        HubScanningDialog(
            hubName = scanningHubName!!,
            onDismiss = { scanningHubName = null },
            onDeviceSelected = { name, address ->
                onDeviceSelected(name, address)
                scanningHubName = null
            }
        )
    } else {
        RcDialogShell(title = stringResource(R.string.rc_add_hub_title), onDismiss = onDismiss, width = 760.dp) {
            Text(stringResource(R.string.rc_add_hub_sub), style = LiftTheme.type.caption, color = LiftTheme.colors.muted)
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                hubs.chunked(7).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { hub ->
                            HubTypeCard(hub, Modifier.weight(1f)) {
                                if (hubLimitationNotice(hub.name) != null) {
                                    noticeForHub = hub.name
                                } else {
                                    openHubFlow(hub.name)
                                }
                            }
                        }
                        repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

fun hubLimitationNotice(hubName: String): List<Int>? = when (hubName) {
    "Mould King 6.0" -> listOf(R.string.note_oneway, R.string.note_no_battery, R.string.note_no_sensors, R.string.note_mk6_number, R.string.note_manual_pick, R.string.note_no_servo)
    "Mould King 4.0" -> listOf(R.string.note_oneway, R.string.note_no_battery, R.string.note_no_sensors, R.string.note_mk4_servo, R.string.note_manual_pick, R.string.note_no_servo)
    "SBrick", "SBrick Plus" -> listOf(R.string.note_sbrick_experimental, R.string.note_sbrick_password, R.string.note_no_servo, R.string.note_sbrick_no_sensors, R.string.note_sbrick_ports)
    "BuWizz 3.0" -> listOf(R.string.note_buwizz3_servo, R.string.note_buwizz_power_only, R.string.note_no_tilt)
    "BuWizz 2.0" -> listOf(R.string.note_buwizz2_pf, R.string.note_no_tilt)
    else -> null
}

@Composable
fun HubLimitationsDialog(
    hubName: String,
    notes: List<Int>,
    onContinue: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = LiftTheme.colors
    RcDialogShell(title = stringResource(R.string.notice_title, hubName), onDismiss = onDismiss, width = 560.dp) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.notice_intro), style = LiftTheme.type.caption, color = c.muted)
            notes.forEach { note ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.padding(top = 7.dp).size(5.dp).clip(CircleShape).background(LiftTheme.accent))
                    Text(stringResource(note), style = LiftTheme.type.caption, color = c.text, modifier = Modifier.weight(1f))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            RcDialogButton(stringResource(R.string.action_cancel), primary = false, onClick = onDismiss)
            RcDialogButton(stringResource(R.string.notice_continue), primary = true, onClick = onContinue)
        }
    }
}

@Composable
private fun RcDialogButton(text: String, primary: Boolean, onClick: () -> Unit) {
    val c = LiftTheme.colors
    Box(
        Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(if (primary) LiftTheme.accent else c.card2).clickable(onClick = onClick).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = LiftTheme.type.bodySmall, fontWeight = FontWeight.SemiBold, color = if (primary) c.onAccent else c.text)
    }
}

@Composable
fun MouldKingPairDialog(
    hubName: String,
    description: String,
    imageRes: Int,
    options: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onDeviceSelected: (String, String) -> Unit
) {
    val c = LiftTheme.colors
    RcDialogShell(title = hubName, onDismiss = onDismiss, width = 520.dp) {
        Text(description, style = LiftTheme.type.caption, color = c.muted)
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (subtitle, address) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.card2)
                        .clickable {
                            onDeviceSelected(hubName, address)
                            onDismiss()
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(painter = painterResource(id = imageRes), contentDescription = null, modifier = Modifier.size(40.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(hubName, style = LiftTheme.type.bodySmall, fontWeight = FontWeight.SemiBold, color = c.text)
                        Text(subtitle, style = LiftTheme.type.caption, color = c.muted)
                    }
                    Text(stringResource(R.string.action_connect), style = LiftTheme.type.bodySmall, fontWeight = FontWeight.SemiBold, color = LiftTheme.accent)
                }
            }
        }
    }
}

@Composable
fun MouldKing4PairDialog(onDismiss: () -> Unit, onDeviceSelected: (String, String) -> Unit) {
    MouldKingPairDialog(
        hubName = "Mould King 4.0",
        description = stringResource(R.string.mk4_pair_desc),
        imageRes = R.drawable.hub_mouldking_4,
        options = listOf(stringResource(R.string.mk4_pair_option) to MK4_ADDRESS_PREFIX + "1"),
        onDismiss = onDismiss,
        onDeviceSelected = onDeviceSelected
    )
}

@Composable
fun MouldKing6PairDialog(onDismiss: () -> Unit, onDeviceSelected: (String, String) -> Unit) {
    MouldKingPairDialog(
        hubName = "Mould King 6.0",
        description = stringResource(R.string.mk6_pair_desc),
        imageRes = R.drawable.hub_mouldking_6,
        options = listOf(
            stringResource(R.string.mk6_pair_option_1) to MK6_ADDRESS_PREFIX + "1",
            stringResource(R.string.mk6_pair_option_2) to MK6_ADDRESS_PREFIX + "2",
            stringResource(R.string.mk6_pair_option_3) to MK6_ADDRESS_PREFIX + "3"
        ),
        onDismiss = onDismiss,
        onDeviceSelected = onDeviceSelected
    )
}

@Composable
fun HubScanningDialog(hubName: String, onDismiss: () -> Unit, onDeviceSelected: (String, String) -> Unit) {
    ScanningDialog(
        title = stringResource(R.string.rc_scan_title, hubName),
        isScanningFor = hubName,
        onDismiss = onDismiss,
        serviceUuid = "00001623-1212-efde-1623-785feabcd123",
        onDeviceSelected = onDeviceSelected
    )
}

@Composable
fun GamepadScanningDialog(onDismiss: () -> Unit, onDeviceSelected: (String, String) -> Unit) {
    ScanningDialog(
        title = stringResource(R.string.rc_scan_gamepads),
        onDismiss = onDismiss,
        serviceUuid = null,
        hint = stringResource(R.string.rc_scan_hint_gamepad),
        onDeviceSelected = onDeviceSelected
    )
}

@Composable
fun ScanningDialog(
    title: String,
    onDismiss: () -> Unit,
    serviceUuid: String? = null,
    isScanningFor: String? = null,
    hint: String = stringResource(R.string.rc_scan_hint),
    onDeviceSelected: (String, String) -> Unit
) {
    val context = LocalContext.current
    val unnamedDevice = stringResource(R.string.rc_unnamed_device)
    val unknownDevice = stringResource(R.string.rc_unknown_device)
    var foundDevices by remember(isScanningFor) { mutableStateOf(listOf<BleDevice>()) }
    var isScanning by remember { mutableStateOf(false) }
    var showTryAgain by remember { mutableStateOf(false) }
    var timerKey by remember { mutableIntStateOf(0) }
    var gamepadBlocksScan by remember { mutableStateOf(false) }
    val advertCount = remember { java.util.concurrent.atomic.AtomicInteger(0) }

    val bluetoothManager = remember { context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager }
    val bluetoothAdapter = remember { bluetoothManager.adapter }
    val scanner = remember { bluetoothAdapter?.bluetoothLeScanner }

    val scanCallback = remember {
        object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                advertCount.incrementAndGet()
                val device = result.device
                val scanRecord = result.scanRecord
                val manufacturerData = scanRecord?.manufacturerSpecificData
                val serviceUuids = scanRecord?.serviceUuids?.map { it.uuid.toString().lowercase() } ?: emptyList()

                val broadcastName = try { scanRecord?.deviceName ?: device.name } catch (e: SecurityException) { null }

                var hasMkManufacturerKey = false
                if (manufacturerData != null) {
                    if (manufacturerData.get(0xFFE0) != null || manufacturerData.get(0xFFF0) != null) {
                        hasMkManufacturerKey = true
                    } else {
                        for (i in 0 until manufacturerData.size()) {
                            val bytes = manufacturerData.valueAt(i) ?: continue
                            if (bytes.size >= 2) {
                                val b0 = bytes[0].toInt() and 0xFF
                                val b1 = bytes[1].toInt() and 0xFF
                                if ((b0 == 0x6D && b1 == 0x7B) || (b0 == 0xFF && b1 == 0x01) || (b0 == 0x38 && b1 == 0x39) || b0 == 0xA7) {
                                    hasMkManufacturerKey = true
                                    break
                                }
                            }
                        }
                    }
                }

                val vengitData = manufacturerData?.get(0x0198)
                var sbrickIsPlus = false
                if (vengitData != null) {
                    var p = 0
                    while (p + 1 < vengitData.size) {
                        val recordLength = vengitData[p].toInt() and 0xFF
                        if (recordLength == 0) break
                        if (p + 3 < vengitData.size && vengitData[p + 1].toInt() == 0) {
                            val hardwareMajor = vengitData[p + 3].toInt() and 0xFF
                            sbrickIsPlus = hardwareMajor == 11 || hardwareMajor == 13
                        }
                        p += recordLength + 1
                    }
                }

                val displayName = when {
                    vengitData != null && (broadcastName.isNullOrBlank() || broadcastName.equals("SBrick", ignoreCase = true)) ->
                        if (sbrickIsPlus) "SBrick Plus" else "SBrick"
                    !broadcastName.isNullOrBlank() -> broadcastName
                    hasMkManufacturerKey -> "MK Hub (${device.address.takeLast(5)})"
                    else -> unnamedDevice.format(device.address.takeLast(5))
                }


                val lwp3Uuid = "00001623-1212-efde-1623-785feabcd123"
                val mkUuid = "0000ffe0-0000-1000-8000-00805f9b34fb"

                val isLegoSignature = serviceUuids.any { it == lwp3Uuid }
                val isMouldKingSignature = serviceUuids.any { it == mkUuid } ||
                                           hasMkManufacturerKey ||
                                           (broadcastName?.contains("MK", ignoreCase = true) == true) ||
                                           (broadcastName?.contains("Mould", ignoreCase = true) == true)

                val legoFamily = listOf("Technic", "City", "Essential", "Move", "Prime", "Inventor")
                val isScanningForLego = isScanningFor != null && legoFamily.any { isScanningFor.contains(it, ignoreCase = true) }
                val isScanningForMK = isScanningFor?.contains("Mould King", ignoreCase = true) == true ||
                                       isScanningFor?.contains("MK", ignoreCase = true) == true
                val isScanningForBuWizz = isScanningFor?.contains("BuWizz", ignoreCase = true) == true
                val isScanningForSBrick = isScanningFor?.contains("SBrick", ignoreCase = true) == true

                val hasLegoManufacturer = manufacturerData?.get(0x0397) != null

                val buWizzUuids = setOf(
                    "4e050000-74fb-4481-88b3-9919b1676e93",
                    "500592d1-74fb-4481-88b3-9919b1676e93"
                )
                val isBuWizzSignature = serviceUuids.any { it in buWizzUuids } ||
                                        (broadcastName?.contains("BuWizz", ignoreCase = true) == true)

                val passesFilter = when {
                    isScanningFor == null -> true
                    isScanningForLego -> isLegoSignature || hasLegoManufacturer || (broadcastName?.contains("Hub", ignoreCase = true) == true) || (broadcastName?.contains("LEGO", ignoreCase = true) == true)
                    isScanningForBuWizz -> isBuWizzSignature
                    isScanningForSBrick -> vengitData != null || (broadcastName?.contains("SBrick", ignoreCase = true) == true)
                    isScanningForMK -> isMouldKingSignature || (broadcastName?.contains("MK", ignoreCase = true) == true) || (broadcastName?.contains("Mould", ignoreCase = true) == true)
                    else -> broadcastName?.contains(isScanningFor, ignoreCase = true) == true
                }

                if (passesFilter && foundDevices.none { it.address == device.address }) {
                    val newBleDevice = BleDevice(displayName, device.address, result.rssi)
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        if (foundDevices.none { it.address == newBleDevice.address }) {
                            com.draxilmotion.liftarm.util.LiftDiag.log("scan", "dialog found $displayName ${device.address} rssi=${result.rssi} for ${isScanningFor ?: "gamepad"}")
                            foundDevices = (foundDevices + newBleDevice).sortedByDescending { it.rssi }
                        }
                    }
                }
            }
        }
    }

    val permissionsToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (allGranted) {
            timerKey++
        } else {
            com.draxilmotion.liftarm.ui.design.LiftNotice.show(context.getString(R.string.scan_permissions_needed), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.WARNING)
        }
    }

    fun startBleScan() {
        if (scanner == null || !bluetoothAdapter.isEnabled) return

        val filters = emptyList<ScanFilter>()

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        com.draxilmotion.liftarm.util.LiftDiag.logRadioEnvironment(context, "dialog scan for ${isScanningFor ?: "gamepad"}")
        advertCount.set(0)
        gamepadBlocksScan = isScanningFor != null && com.draxilmotion.liftarm.util.LiftDiag.isGamepadLinked(context)
        isScanning = com.draxilmotion.liftarm.ble.ScanGate.start(scanner, filters, settings, scanCallback, "dialog")
    }

    fun stopBleScan() {
        if (isScanning) {
            com.draxilmotion.liftarm.ble.ScanGate.stop(scanner, scanCallback, "dialog")
            val gamepadLinked = com.draxilmotion.liftarm.util.LiftDiag.isGamepadLinked(context)
            com.draxilmotion.liftarm.util.LiftDiag.log("scan", "dialog summary: adverts=${advertCount.get()}, shown=${foundDevices.size}, gamepad linked: $gamepadLinked")
            gamepadBlocksScan = gamepadBlocksScan || (isScanningFor != null && foundDevices.isEmpty() && gamepadLinked)
        }
        isScanning = false
    }

    LaunchedEffect(timerKey) {
        val hasPermissions = permissionsToRequest.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }

        if (hasPermissions) {
            showTryAgain = false
            foundDevices = emptyList()
            startBleScan()
            delay(3000)
            if (isScanning && isScanningFor != null && advertCount.get() == 0 && com.draxilmotion.liftarm.util.LiftDiag.isGamepadLinked(context)) {
                com.draxilmotion.liftarm.util.LiftDiag.warn("scan", "dialog: nothing heard in 3 s while a gamepad is linked")
                gamepadBlocksScan = true
            }
            delay(7000)
            stopBleScan()
            showTryAgain = true
        } else {
            permissionLauncher.launch(permissionsToRequest)
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                stopBleScan()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            stopBleScan()
        }
    }

    val c = LiftTheme.colors
    RcDialogShell(title = if (isScanning) title else if (foundDevices.isEmpty()) stringResource(R.string.rc_scan_none) else stringResource(R.string.rc_scan_done), onDismiss = onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(200.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ScanningRadarAnimation()
                Text(hint, style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.muted, textAlign = TextAlign.Center)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RcSectionLabel(stringResource(R.string.rc_scan_found))
                Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    foundDevices.forEach { device ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(c.card2)
                                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(LiftIcons.Bt, contentDescription = null, tint = LiftTheme.accent, modifier = Modifier.size(20.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(device.name ?: stringResource(R.string.rc_scan_unknown), style = LiftTheme.type.bodySmall, fontWeight = FontWeight.SemiBold, color = c.text, maxLines = 1)
                                Text(
                                    stringResource(
                                        when {
                                            device.rssi > -65 -> R.string.rc_signal_strong
                                            device.rssi > -80 -> R.string.rc_signal_ok
                                            else -> R.string.rc_signal_weak
                                        }
                                    ),
                                    style = LiftTheme.type.caption.copy(fontSize = 11.sp),
                                    color = c.muted
                                )
                            }
                            Box(
                                Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(17.dp))
                                    .background(LiftTheme.accent)
                                    .clickable {
                                        stopBleScan()
                                        onDeviceSelected(device.name ?: unknownDevice, device.address)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(stringResource(R.string.rc_hub_connect), style = LiftTheme.type.bodySmall, fontWeight = FontWeight.SemiBold, color = c.onAccent)
                            }
                        }
                    }
                }
                if (isScanning) {
                    Text(stringResource(if (foundDevices.isEmpty()) R.string.rc_scan_looking else R.string.rc_scan_more), style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.muted)
                }
                if (gamepadBlocksScan && foundDevices.isEmpty()) {
                    Text(stringResource(R.string.rc_scan_gamepad_hint), style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = androidx.compose.ui.graphics.Color(0xFFFFB020))
                }
                if (showTryAgain) {
                    RcOutlineButton(stringResource(R.string.rc_scan_again), onClick = { timerKey++ })
                }
            }
        }
    }
}

@Composable
fun HubTypeCard(hub: HubTypeResource, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LiftTheme.colors
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(c.card2)
            .clickable { onClick() }
            .padding(horizontal = 2.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Image(
            painter = painterResource(id = hub.resId),
            contentDescription = null,
            modifier = Modifier.size(44.dp),
            contentScale = ContentScale.Fit
        )
        Text(
            text = hub.name,
            style = LiftTheme.type.caption.copy(fontSize = 11.sp, lineHeight = 13.sp),
            fontWeight = FontWeight.SemiBold,
            color = c.text,
            textAlign = TextAlign.Center,
            maxLines = 2,
            minLines = 2
        )
    }
}

@Composable
fun EmptyHubsView(onAdd: () -> Unit) {
    val c = LiftTheme.colors
    Column(
        Modifier.fillMaxSize().padding(end = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
    ) {
        Box(
            Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(LiftTheme.accent.copy(alpha = 0.12f))
                .border(1.dp, LiftTheme.accent.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(LiftIcons.Hub, contentDescription = null, tint = LiftTheme.accent, modifier = Modifier.size(36.dp))
        }
        Text(stringResource(R.string.rc_hubs_none), style = LiftTheme.type.heading, color = c.text)
        Text(stringResource(R.string.rc_hubs_none_sub), style = LiftTheme.type.caption, color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 360.dp))
        RcFilledButton(stringResource(R.string.rc_hubs_add_hub), onClick = onAdd, icon = LiftIcons.Plus)
    }
}

@Composable
fun GamepadsEmptyView(onAdd: () -> Unit) {
    val c = LiftTheme.colors
    Column(
        Modifier.fillMaxSize().padding(end = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
    ) {
        Box(
            Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(LiftTheme.accent.copy(alpha = 0.12f))
                .border(1.dp, LiftTheme.accent.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(LiftIcons.Pad, contentDescription = null, tint = LiftTheme.accent, modifier = Modifier.size(36.dp))
        }
        Text(stringResource(R.string.rc_gamepads_none), style = LiftTheme.type.heading, color = c.text)
        Text(stringResource(R.string.rc_gamepads_none_sub), style = LiftTheme.type.caption, color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 360.dp))
        RcFilledButton(stringResource(R.string.rc_gamepads_add), onClick = onAdd, icon = LiftIcons.Plus)
    }
}

@Composable
private fun HubRowShell(content: @Composable RowScope.() -> Unit) {
    val c = LiftTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(c.card)
            .border(1.dp, c.rim, RoundedCornerShape(22.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
private fun HubPicture(res: Int) {
    Box(Modifier.size(60.dp).clip(RoundedCornerShape(16.dp)).background(LiftTheme.colors.card2), contentAlignment = Alignment.Center) {
        Image(painter = painterResource(id = res), contentDescription = null, modifier = Modifier.size(46.dp), contentScale = ContentScale.Fit)
    }
}

@Composable
private fun HubOutlineButton(text: String, onClick: () -> Unit) {
    val c = LiftTheme.colors
    Box(
        Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(19.dp))
            .border(1.5.dp, c.text, RoundedCornerShape(19.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = LiftTheme.type.bodySmall, fontWeight = FontWeight.SemiBold, color = c.text, maxLines = 1)
    }
}

@Composable
private fun HubForgetButton(onClick: () -> Unit) {
    val c = LiftTheme.colors
    Row(
        Modifier.height(38.dp).clip(RoundedCornerShape(19.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(LiftIcons.Trash, contentDescription = null, tint = c.error, modifier = Modifier.size(16.dp))
        Text(stringResource(R.string.rc_hub_forget), style = LiftTheme.type.caption, fontWeight = FontWeight.SemiBold, color = c.error)
    }
}

@Composable
fun AutoConnectHubCard(name: String, status: MocInternalViewModel.AutoConnectStatus, onRetry: () -> Unit, onForget: () -> Unit = {}) {
    val c = LiftTheme.colors
    HubRowShell {
        Box(Modifier.size(60.dp).clip(RoundedCornerShape(16.dp)).background(c.card2), contentAlignment = Alignment.Center) {
            if (status == MocInternalViewModel.AutoConnectStatus.CONNECTING) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp, color = LiftTheme.accent)
            } else {
                Icon(LiftIcons.Bt, null, tint = c.muted, modifier = Modifier.size(26.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(if (status == MocInternalViewModel.AutoConnectStatus.FAILED) c.error else LiftTheme.accent))
                Text(name, style = LiftTheme.type.body, fontWeight = FontWeight.SemiBold, color = c.text, maxLines = 1)
            }
            Text(
                text = when (status) {
                    MocInternalViewModel.AutoConnectStatus.CONNECTING -> stringResource(R.string.rc_hub_autoconnecting)
                    MocInternalViewModel.AutoConnectStatus.FAILED -> stringResource(R.string.rc_hub_autoconnect_failed)
                    else -> stringResource(R.string.rc_hub_saved)
                },
                style = LiftTheme.type.caption.copy(fontSize = 12.sp),
                color = if (status == MocInternalViewModel.AutoConnectStatus.FAILED) c.error else c.muted
            )
        }
        if (status == MocInternalViewModel.AutoConnectStatus.FAILED) {
            RcFilledButton(stringResource(R.string.rc_hub_retry), onClick = onRetry)
            HubForgetButton(onForget)
        }
    }
}

@Composable
fun HubDeviceCard(
    hub: ConnectedHub,
    viewModel: MocInternalViewModel,
    onMotorTest: () -> Unit,
    onDisconnect: () -> Unit,
    onConnect: () -> Unit,
    onForget: () -> Unit = {},
    onRenamed: (String) -> Unit = {}
) {
    val c = LiftTheme.colors
    var showRename by remember { mutableStateOf(false) }
    if (showRename) {
        var newName by remember { mutableStateOf(hub.name.take(14)) }
        RcDialogShell(title = stringResource(R.string.rc_rename_title), onDismiss = { showRename = false }, width = 420.dp) {
            RcSectionLabel(stringResource(R.string.rc_rename_label))
            androidx.compose.foundation.text.BasicTextField(
                value = newName,
                onValueChange = { typed -> if (typed.toByteArray(Charsets.UTF_8).size <= 14) newName = typed },
                singleLine = true,
                textStyle = LiftTheme.type.bodySmall.copy(color = c.text),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(LiftTheme.accent),
                decorationBox = { inner ->
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(c.card2)
                            .border(1.dp, c.rim, RoundedCornerShape(22.dp))
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart
                    ) { inner() }
                }
            )
            Text(stringResource(R.string.rc_rename_hint), style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.muted)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                Box(
                    Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(c.card2).clickable { showRename = false }.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.rc_cancel), style = LiftTheme.type.bodySmall, fontWeight = FontWeight.SemiBold, color = c.text)
                }
                RcFilledButton(stringResource(R.string.rc_save), onClick = {
                    val name = newName.trim()
                    if (name.isNotBlank()) {
                        if (viewModel.renameLegoHub(hub.macAddress, name)) onRenamed(name)
                        showRename = false
                    }
                })
            }
        }
    }

    var confirmForget by remember { mutableStateOf(false) }
    if (confirmForget) {
        RcDialogShell(title = stringResource(R.string.rc_forget_title, hub.name), onDismiss = { confirmForget = false }, width = 420.dp) {
            Text(stringResource(R.string.rc_forget_text), style = LiftTheme.type.caption, color = c.muted)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                Box(
                    Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(c.card2).clickable { confirmForget = false }.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.rc_cancel), style = LiftTheme.type.bodySmall, fontWeight = FontWeight.SemiBold, color = c.text)
                }
                Box(
                    Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(c.error).clickable { confirmForget = false; onForget() }.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.rc_hub_forget), style = LiftTheme.type.bodySmall, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
        }
    }

    val noBatteryData = hub.modelName.equals("mould_king", true) || hub.modelName.contains("sbrick", true)
    val ports = portsForHubModel(hub.modelName, hub.name)
    HubRowShell {
        HubPicture(viewModel.getHubImageRes(hub.modelName, hub.name))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(if (hub.isConnected) c.connected else c.muted))
                Text(hub.name, style = LiftTheme.type.body, fontWeight = FontWeight.SemiBold, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (hub.isConnected && viewModel.canRenameHub(hub.macAddress)) {
                    Icon(LiftIcons.Pencil, contentDescription = stringResource(R.string.rc_rename_title), tint = c.muted, modifier = Modifier.size(16.dp).clickable { showRename = true })
                }
                if (hub.isConnected) {
                    Row(
                        Modifier
                            .padding(start = 4.dp)
                            .height(30.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(LiftTheme.accent.copy(alpha = 0.16f))
                            .clickable(onClick = onMotorTest)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(LiftIcons.Play, contentDescription = null, tint = LiftTheme.accent, modifier = Modifier.size(14.dp))
                        Text(stringResource(R.string.rc_hub_motor_test), style = LiftTheme.type.caption.copy(fontSize = 12.sp), fontWeight = FontWeight.SemiBold, color = LiftTheme.accent, maxLines = 1)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(hub.modelName.replace('_', ' ').replaceFirstChar { it.uppercase() }, style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.muted, maxLines = 1)
                when {
                    hub.isConnecting -> Text(stringResource(R.string.rc_hub_connecting), style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = LiftTheme.accent)
                    !hub.isConnected -> Text(stringResource(R.string.rc_hub_offline), style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.muted)
                    noBatteryData -> Text(stringResource(R.string.rc_hub_no_battery), style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.muted)
                    (hub.battery ?: 0) <= 0 -> Text(stringResource(R.string.rc_hub_reading), style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.muted)
                    else -> {
                        val low = (hub.battery ?: 0) <= 20
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(LiftIcons.Battery, contentDescription = null, tint = if (low) c.error else c.connected, modifier = Modifier.size(14.dp))
                            Text("${hub.battery}%", style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = if (low) c.error else c.connected)
                        }
                    }
                }
                if (ports.size != 4) {
                    Text(stringResource(R.string.rc_n_ports, ports.size), style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.muted)
                }
            }
        }
        if (hub.isConnected) {
            HubOutlineButton(stringResource(R.string.rc_hub_disconnect), onDisconnect)
        } else if (!hub.isConnecting) {
            RcFilledButton(stringResource(R.string.rc_hub_connect), onClick = onConnect)
        }
        HubForgetButton { confirmForget = true }
    }
}

@Composable
fun GamepadDeviceCard(gamepad: GamepadState, onDisconnect: () -> Unit) {
    val c = LiftTheme.colors
    HubRowShell {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(c.card2), contentAlignment = Alignment.Center) {
            Icon(LiftIcons.Pad, contentDescription = null, tint = c.text, modifier = Modifier.size(28.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(c.connected))
                Text(gamepad.name, style = LiftTheme.type.body, fontWeight = FontWeight.SemiBold, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(stringResource(R.string.rc_gamepad_row_sub), style = LiftTheme.type.caption.copy(fontSize = 12.sp), color = c.muted, maxLines = 1)
        }
        HubOutlineButton(stringResource(R.string.rc_hub_disconnect), onClick = onDisconnect)
    }
}

@Composable
fun ScanningRadarAnimation() {
    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scale"
    )
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "alpha"
    )

    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(LiftTheme.accent.copy(alpha = alpha))
        )
        Box(Modifier.size(80.dp).clip(CircleShape).background(LiftTheme.accent.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            Icon(LiftIcons.Radar, contentDescription = null, modifier = Modifier.size(40.dp), tint = LiftTheme.accent)
        }
    }
}
