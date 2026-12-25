package com.draxilmotion.liftarm.ui

import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.*
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.os.Build
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.Job

enum class RcWidgetType {
    JOYSTICK,
    SLIDER,
    BUTTON,
    DUAL_BUTTON,
    TOGGLE,
    STEPPER,
    BATTERY,
    TILT_MONITOR,
    SPEEDOMETER,
    STEERING_WHEEL,
    PEDALS,
    GEARBOX,
    BUWIZZ_POWER
}

data class RcWidget(
    val id: String = UUID.randomUUID().toString(),
    val type: RcWidgetType,
    var offsetX: Float = 0f,
    var offsetY: Float = 0f,
    val widgetNumber: Int = 1,

    var scale: Float = 1.0f,
    var rotation: Float = 0f,
    var joystickAxes: String = "XY",
    var sliderDiscrete: Boolean = false,
    var sliderSpring: Boolean = true,
    var sliderNegative: Boolean = true,
    var stepperNegative: Boolean = false,
    var stepperLimit: Int = 10,
    var wheelAngle: Int = 360,
    var wheelSpring: Boolean = true,
    var wheelSpringSmooth: Boolean = true,
    var wheelStyle: String = "classic",
    var gearboxMode: String = "DNR",
    var gearboxMaxGears: Int = 5,
    val enableProportionalReturn: Boolean = false,
    val returnSpeed: Float = 50f,
    var buwizzMode: String = "Normal",
    var pedalsGear: Boolean = false
)


enum class BluetoothIssueKind { BLUETOOTH_OFF, PERMISSION, NO_SLOT, LOCATION_OFF }

data class BluetoothIssue(val kind: BluetoothIssueKind, val message: String)

fun portsForHubModel(model: String?, name: String? = null): List<String> {
    val m = (model ?: "").lowercase()
    val n = (name ?: "").lowercase()
    return when {
        m == "mould_king" || n.contains("mould king") ->
            if (n.contains("6.0")) listOf("A", "B", "C", "D", "E", "F") else listOf("A", "B", "C", "D")
        m == "buwizz_3" -> listOf("A", "B", "C", "D", "E", "F")
        m.contains("buwizz") -> listOf("A", "B", "C", "D")
        m.contains("city") || m.contains("essential") -> listOf("A", "B")
        m.contains("prime") || m.contains("inventor") -> listOf("A", "B", "C", "D", "E", "F")
        else -> listOf("A", "B", "C", "D")
    }
}

const val MK4_ADDRESS_PREFIX = "MK4:"

const val MK6_ADDRESS_PREFIX = "MK6:"

fun isAdvertisingHubAddress(address: String): Boolean =
    address.startsWith(MK4_ADDRESS_PREFIX) || address.startsWith(MK6_ADDRESS_PREFIX)

data class HubInfo(
    val id: String,
    val name: String,
    val batteryLevel: Int = 100,
    val firmwareVersion: String = "1.0.0",
    val icon: String = "hub",
    val index: Int = 0,
    val portCount: Int = 4,
    val hubBrand: String = "LEGO",
    val hubModel: String = "Technic Hub",
    val imageResId: Int? = null,
    val availablePorts: List<String> = listOf("A", "B", "C", "D"),
    val attachedDevices: Map<String, Int> = emptyMap(),
    val gatt: BluetoothGatt? = null
)

data class TiltAngles(val pitch: Int, val roll: Int, val yaw: Int)

enum class BlockType { TRIGGER, ACTION }

data class LogicBlock(
    val id: String,
    val type: BlockType,
    val name: String
)

data class PortConfig(
    val id: String,
    val isReversed: Boolean = false,
    val isPfServo: Boolean = false
)

private const val RAMP_TICK_MS = 50L
const val SPEED_UNIT_PERCENT = "%"
const val SPEED_UNIT_KMH = "kmh"
const val SPEED_UNIT_MPH = "mph"

data class AxisConfig(
    var invert: Boolean = false,
    var deadzone: Float = 0.15f,
    var outputRange: Int = 100
)

data class ActionBlock(
    val type: String,
    val name: String,

    var speedLimit: Int = 100,
    var accelTime: Float = 0.0f,
    var decelTime: Float = 0.0f,
    var timeLimit: Float = 60.0f,

    var servoAngle: Int = 360,
    var servoRotations: Int = 1,
    var servoPower: Int = 50,
    var isAutoCalibrate: Boolean = false,

    var ledBrightness: Int = 100,
    var ledIsBlink: Boolean = false,
    var ledBlinkFreq: Float = 1.0f,

    var hubOrientation: String = "Bottom",
    var tiltAlertEnabled: Boolean = false,

    var holdPosition: Boolean = false,

    var stepAngle: Int = 90,
    var stepCount: Int = 4,
    var stepWrap: Boolean = false,

    var ledToggle: Boolean = false,

    var speedUnit: String? = null,
    var gearMotor: Float = 1f,
    var gearWheel: Float = 1f,
    var wheelDiameterMm: Float = 0f
)

data class LogicRail(
    val id: String = UUID.randomUUID().toString(),
    var trigger: LogicBlock? = null,
    var targetHubId: String? = null,
    var targetPorts: List<PortConfig> = emptyList(),
    var action: ActionBlock? = null
)

data class DiscoveredDevice(
    val id: String,
    val name: String,
    val type: String = "Unknown",
    val portCount: Int = 0,
    val device: BluetoothDevice? = null
)

@SuppressLint("MissingPermission")
class MocInternalViewModel(application: Application) : AndroidViewModel(application) {
    private val bluetoothManager =
        application.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter = bluetoothManager.adapter
    private val bleScanner = bluetoothAdapter?.bluetoothLeScanner
    private val hybridBleScanner = com.draxilmotion.liftarm.ble.HybridBleScanner(bluetoothAdapter)

    private val mouldKing4 = com.draxilmotion.liftarm.ble.MouldKing4Advertiser(application)
    private var mouldKing4Watcher: Job? = null
    private val mk4LastSteer = mutableMapOf<String, Int>()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    val activeHubs = mutableStateListOf<ConnectedHub>()

    val isAnyHubConnected: Boolean
        get() = activeHubs.any { it.isConnected }

    enum class AutoConnectStatus { IDLE, CONNECTING, FAILED }
    private val _autoConnectState = MutableStateFlow(AutoConnectStatus.IDLE)

    private val _bluetoothIssue = MutableStateFlow<BluetoothIssue?>(null)
    val bluetoothIssue: StateFlow<BluetoothIssue?> = _bluetoothIssue.asStateFlow()
    fun clearBluetoothIssue() { _bluetoothIssue.value = null }

    fun ensureBluetoothReady(): Boolean = checkBluetoothReady()

    private fun checkBluetoothReady(): Boolean {
        val ctx = getApplication<Application>().applicationContext
        val adapter = (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager)?.adapter
        if (adapter == null || !adapter.isEnabled) {
            _bluetoothIssue.value = BluetoothIssue(
                BluetoothIssueKind.BLUETOOTH_OFF,
                ctx.getString(com.draxilmotion.liftarm.R.string.bt_msg_off)
            )
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val missing = listOf(
                android.Manifest.permission.BLUETOOTH_CONNECT,
                android.Manifest.permission.BLUETOOTH_SCAN
            ).any {
                androidx.core.content.ContextCompat.checkSelfPermission(ctx, it) !=
                    android.content.pm.PackageManager.PERMISSION_GRANTED
            }
            if (missing) {
                _bluetoothIssue.value = BluetoothIssue(
                    BluetoothIssueKind.PERMISSION,
                    ctx.getString(com.draxilmotion.liftarm.R.string.bt_msg_permission)
                )
                return false
            }
        } else {
            val locationManager = ctx.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager
            if (locationManager != null && !androidx.core.location.LocationManagerCompat.isLocationEnabled(locationManager)) {
                _bluetoothIssue.value = BluetoothIssue(
                    BluetoothIssueKind.LOCATION_OFF,
                    ctx.getString(com.draxilmotion.liftarm.R.string.bt_msg_location)
                )
                return false
            }
        }
        return true
    }
    val autoConnectState: StateFlow<AutoConnectStatus> = _autoConnectState.asStateFlow()

    fun autoConnectToSavedHub(mac: String, name: String, context: Context) {
        if (isAdvertisingHubAddress(mac)) {
            connectMouldKing4(name, mac)
            return
        }
        if (!checkBluetoothReady()) {
            _autoConnectState.value = AutoConnectStatus.FAILED
            return
        }
        if (activeGatts.containsKey(mac) || connectingMacs.contains(mac)) {
            return
        }
        com.draxilmotion.liftarm.util.LiftDiag.log("connect", "auto connect to saved hub $name $mac")
        val index = activeHubs.indexOfFirst { it.macAddress == mac }
        if (index == -1) {
            activeHubs.add(ConnectedHub(name = name, macAddress = mac, isConnected = false, isConnecting = true))
        } else {
            activeHubs[index] = activeHubs[index].copy(isConnecting = true, attachedDevices = emptyMap())
        }
        _autoConnectState.value = AutoConnectStatus.CONNECTING
        connectHubInternal(context, name, mac)
    }

    private fun connectMouldKing4(name: String, address: String) {
        val module = address.substringAfter(':').toIntOrNull() ?: 1
        val protocol: com.draxilmotion.liftarm.ble.MkBroadcastProtocol =
            if (address.startsWith(MK6_ADDRESS_PREFIX)) com.draxilmotion.liftarm.ble.MouldKing6Protocol
            else com.draxilmotion.liftarm.ble.MouldKing4Protocol
        viewModelScope.launch(Dispatchers.Main) {
            val current = activeHubs.firstOrNull { it.macAddress == address }
            val advState = mouldKing4.state.value
            val advertising = advState == com.draxilmotion.liftarm.ble.MouldKing4Advertiser.State.CONNECTING ||
                advState == com.draxilmotion.liftarm.ble.MouldKing4Advertiser.State.ACTIVE

            if (advertising && current != null && (current.isConnecting || current.isConnected)) {
                return@launch
            }
            val existing = activeHubs.indexOfFirst { it.macAddress == address }
            if (existing == -1) {
                activeHubs.add(ConnectedHub(name, address, isConnected = false, isConnecting = true, modelName = "mould_king"))
            } else {
                activeHubs[existing] = activeHubs[existing].copy(isConnecting = true)
            }
            _autoConnectState.value = AutoConnectStatus.CONNECTING
            hubPortSpeeds.remove(address)

            if (!mouldKing4.start(module - 1, protocol)) {
                android.util.Log.e("MocEngine", "MK4 start failed: ${mouldKing4.lastError.value}")
                showMouldKing4Error()
                markMouldKing4Disconnected(address)
                _autoConnectState.value = AutoConnectStatus.FAILED
                return@launch
            }

            val result = withTimeoutOrNull(45000) {
                mouldKing4.state.first {
                    it == com.draxilmotion.liftarm.ble.MouldKing4Advertiser.State.ACTIVE ||
                        it == com.draxilmotion.liftarm.ble.MouldKing4Advertiser.State.FAILED
                }
            }
            if (result != com.draxilmotion.liftarm.ble.MouldKing4Advertiser.State.ACTIVE) {
                showMouldKing4Error()
                mouldKing4.stop()
                markMouldKing4Disconnected(address)
                _autoConnectState.value = AutoConnectStatus.FAILED
                return@launch
            }

            _connectedHubs.update { hubs ->
                hubs.filterNot { it.id == address } + HubInfo(
                    id = address,
                    name = name,
                    index = hubs.size,
                    hubBrand = "Mould King",
                    hubModel = "mould_king",
                    firmwareVersion = "n/a",
                    portCount = portsForHubModel("mould_king", name).size,
                    availablePorts = portsForHubModel("mould_king", name)
                )
            }
            val idx = activeHubs.indexOfFirst { it.macAddress == address }
            if (idx != -1) activeHubs[idx] = activeHubs[idx].copy(isConnected = true, isConnecting = false)
            _autoConnectState.value = AutoConnectStatus.IDLE

            mouldKing4Watcher?.cancel()
            mouldKing4Watcher = viewModelScope.launch {
                mouldKing4.state.collect { s ->
                    if (s == com.draxilmotion.liftarm.ble.MouldKing4Advertiser.State.FAILED ||
                        s == com.draxilmotion.liftarm.ble.MouldKing4Advertiser.State.IDLE
                    ) {
                        if (s == com.draxilmotion.liftarm.ble.MouldKing4Advertiser.State.FAILED) showMouldKing4Error()
                        markMouldKing4Disconnected(address)
                        mouldKing4Watcher?.cancel()
                    }
                }
            }
        }
    }

    private fun showMouldKing4Error() {
        val message = mouldKing4.lastError.value ?: getApplication<Application>().getString(com.draxilmotion.liftarm.R.string.mk4_err_start)
        val kind = when (mouldKing4.lastErrorKind.value) {
            com.draxilmotion.liftarm.ble.MouldKing4Advertiser.ErrorKind.BLUETOOTH_OFF -> BluetoothIssueKind.BLUETOOTH_OFF
            com.draxilmotion.liftarm.ble.MouldKing4Advertiser.ErrorKind.PERMISSION -> BluetoothIssueKind.PERMISSION
            com.draxilmotion.liftarm.ble.MouldKing4Advertiser.ErrorKind.NO_SLOT -> BluetoothIssueKind.NO_SLOT
            else -> null
        }
        if (kind != null) {
            _bluetoothIssue.value = BluetoothIssue(kind, message)
        } else {
            com.draxilmotion.liftarm.ui.design.LiftNotice.show(message, com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.ERROR)
        }
    }

    fun pauseMouldKing4() {
        val mkHubs = activeHubs.filter {
            isAdvertisingHubAddress(it.macAddress) && (it.isConnected || it.isConnecting)
        }
        if (mkHubs.isEmpty()) return
        mouldKing4Watcher?.cancel()
        mouldKing4.stop()
        mkHubs.forEach { markMouldKing4Disconnected(it.macAddress) }
    }

    private fun markMouldKing4Disconnected(address: String) {
        _connectedHubs.update { hubs -> hubs.filterNot { it.id == address } }
        val idx = activeHubs.indexOfFirst { it.macAddress == address }
        if (idx != -1) activeHubs[idx] = activeHubs[idx].copy(isConnected = false, isConnecting = false, battery = null)
        hubPortSpeeds.remove(address)
    }

    private fun disconnectMouldKing4(address: String) {
        mouldKing4Watcher?.cancel()
        mouldKing4.stop()
        markMouldKing4Disconnected(address)
    }

    fun connectHub(context: Context, name: String, address: String, seenNow: Boolean = false) {
        if (isAdvertisingHubAddress(address)) {
            connectMouldKing4(name, address)
            return
        }
        if (!checkBluetoothReady()) return
        val nameLower = name.lowercase()
        if (nameLower.contains("sbrick") && nameLower.contains("plus")) sbrickPlusMacs.add(address)
        val model = when {
            nameLower.contains("buwizz") -> if (nameLower.contains("3")) "buwizz_3" else "buwizz_2"
            nameLower.contains("sbrick") -> if (nameLower.contains("plus")) "sbrick_plus" else "sbrick"
            nameLower.contains("mould king") || nameLower.contains("mk") -> "mould_king"
            else -> "Technic Hub"
        }

        if (activeHubs.none { it.macAddress == address }) {
            activeHubs.add(ConnectedHub(name, address, isConnected = false, modelName = model))
        }
        connectHubInternal(context, name, address, seenNow)
    }

    private suspend fun findHubOnAir(address: String, timeoutMs: Long): android.bluetooth.BluetoothDevice? {
        return try {
            hybridBleScanner.startScan()
            withTimeoutOrNull(timeoutMs) {
                hybridBleScanner.discoveredDevices
                    .first { list -> list.any { it.address.equals(address, ignoreCase = true) } }
                    .first { it.address.equals(address, ignoreCase = true) }
                    .device
            }
        } catch (e: Exception) {
            null
        } finally {
            try { hybridBleScanner.stopScan() } catch (e: Exception) { }
        }
    }

    private val connectAttemptTimeoutMs = 10_000L
    private val waitForButtonTimeoutMs = 25_000L

    private fun toastMain(resId: Int, kind: com.draxilmotion.liftarm.ui.design.LiftNotice.Kind = com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.WARNING) {
        com.draxilmotion.liftarm.ui.design.LiftNotice.show(getApplication<Application>().getString(resId), kind)
    }

    private fun connectHubInternal(context: Context, name: String, address: String, seenNow: Boolean = false) {
        if (activeGatts.containsKey(address) || connectingMacs.contains(address)) {
            return
        }

        viewModelScope.launch {
            connectionMutex.withLock {
                if (activeGatts.containsKey(address) || connectingMacs.contains(address)) return@withLock
                connectingMacs.add(address)
                withContext(Dispatchers.Main) {
                    val index = activeHubs.indexOfFirst { it.macAddress == address }
                    if (index != -1) activeHubs[index] = activeHubs[index].copy(isConnecting = true)
                }
                com.draxilmotion.liftarm.util.LiftDiag.logRadioEnvironment(getApplication<Application>(), "connect $name $address")

                val heard = _discoveredDevices.value.firstOrNull { it.id.equals(address, ignoreCase = true) }?.device
                    ?: (if (seenNow) runCatching { bluetoothAdapter?.getRemoteDevice(address) }.getOrNull() else null)
                stopScan()
                delay(300)

                val gamepadLinked = com.draxilmotion.liftarm.util.LiftDiag.isGamepadLinked(getApplication<Application>())
                if (heard == null && gamepadLinked) toastMain(com.draxilmotion.liftarm.R.string.rc_gamepad_connect_warning)
                var device: android.bluetooth.BluetoothDevice? = heard ?: findHubOnAir(address, 6_000L)
                var seen = device != null
                com.draxilmotion.liftarm.util.LiftDiag.log("connect", "$address on air before connect: $seen (from last scan: ${heard != null})")
                if (!seen) {
                    toastMain(
                        if (gamepadLinked) com.draxilmotion.liftarm.R.string.rc_hub_press_button_gamepad
                        else com.draxilmotion.liftarm.R.string.rc_hub_press_button
                    )
                    device = try { bluetoothAdapter?.getRemoteDevice(address) } catch (e: Exception) { null }
                }

                var gaveUp = false
                var cancelled = false
                cancelledMacs.remove(address)
                var seenOnAirBeforeRetry: Boolean? = null
                for (attempt in 1..2) {
                    if (!connectingMacs.contains(address)) break
                    val timeoutMs = if (seen) connectAttemptTimeoutMs else waitForButtonTimeoutMs
                    val startedAt = System.currentTimeMillis()
                    connectStartedAt[address] = startedAt
                    com.draxilmotion.liftarm.util.LiftDiag.log("connect", "attempt $attempt to $address, seen=$seen, wait ${timeoutMs / 1000} s, type=${device?.let { com.draxilmotion.liftarm.util.LiftDiag.deviceType(it.type) } ?: "?"}")

                    val gatt = try {
                        device?.connectGatt(context, false, gattCallback, android.bluetooth.BluetoothDevice.TRANSPORT_LE)
                    } catch (e: SecurityException) {
                        com.draxilmotion.liftarm.util.LiftDiag.warn("connect", "no permission to connect")
                        null
                    }
                    if (gatt == null) {
                        gaveUp = true
                        break
                    }
                    activeGatts[address] = gatt

                    val answered = withTimeoutOrNull(timeoutMs) {
                        while (connectingMacs.contains(address)) delay(100)
                        true
                    } != null
                    if (answered) {
                        val connected = activeGatts[address] === gatt
                        cancelled = cancelledMacs.remove(address)
                        com.draxilmotion.liftarm.util.LiftDiag.log("connect", "attempt $attempt to $address finished after ${System.currentTimeMillis() - startedAt} ms, connected=$connected, cancelled=$cancelled")
                        if (connected || cancelled) break
                        if (attempt == 2) {
                            gaveUp = true
                            break
                        }
                        delay(600)
                        val fresh = findHubOnAir(address, 8_000L)
                        seenOnAirBeforeRetry = fresh != null
                        com.draxilmotion.liftarm.util.LiftDiag.log("connect", "$address refused the link, on air before retry: ${fresh != null}")
                        if (cancelledMacs.remove(address)) {
                            cancelled = true
                            break
                        }
                        if (fresh == null) {
                            gaveUp = true
                            break
                        }
                        device = fresh
                        seen = true
                        connectingMacs.add(address)
                        withContext(Dispatchers.Main) {
                            _autoConnectState.value = AutoConnectStatus.CONNECTING
                            val index = activeHubs.indexOfFirst { it.macAddress == address }
                            if (index != -1) activeHubs[index] = activeHubs[index].copy(isConnecting = true)
                        }
                        continue
                    }

                    val seenInScan = _discoveredDevices.value.any { it.id.equals(address, ignoreCase = true) }
                    android.util.Log.e("MocEngine", "Connect attempt $attempt to $address got no answer in ${timeoutMs / 1000} s (seen in scan: $seenInScan, scanning: ${_isScanning.value})")
                    com.draxilmotion.liftarm.util.LiftDiag.warn("connect", "attempt $attempt to $address: no answer in ${timeoutMs / 1000} s")
                    if (activeGatts[address] === gatt) activeGatts.remove(address)
                    try { gatt.disconnect() } catch (e: Exception) { }
                    try { gatt.close() } catch (e: Exception) { }
                    if (attempt == 2) {
                        gaveUp = true
                    } else {
                        val fresh = findHubOnAir(address, 8_000L)
                        seenOnAirBeforeRetry = fresh != null
                        com.draxilmotion.liftarm.util.LiftDiag.log("connect", "$address on air before retry: ${fresh != null}")
                        if (fresh == null) {
                            gaveUp = true
                            break
                        }
                        device = fresh
                        seen = true
                        delay(300)
                    }
                }

                if (gaveUp && !cancelled) {
                    val gamepadLinked = com.draxilmotion.liftarm.util.LiftDiag.isGamepadLinked(getApplication<Application>())
                    com.draxilmotion.liftarm.util.LiftDiag.warn("connect", "gave up on $address, seen before retry: $seenOnAirBeforeRetry, gamepad linked: $gamepadLinked")
                    toastMain(
                        when {
                            seenOnAirBeforeRetry == true -> com.draxilmotion.liftarm.R.string.rc_hub_no_answer
                            gamepadLinked -> com.draxilmotion.liftarm.R.string.rc_hub_not_found_gamepad
                            else -> com.draxilmotion.liftarm.R.string.rc_hub_not_found
                        }
                    )
                }

                if (gaveUp) {
                    connectingMacs.remove(address)
                    withContext(Dispatchers.Main) {
                        _autoConnectState.value = AutoConnectStatus.FAILED
                        val index = activeHubs.indexOfFirst { it.macAddress == address }
                        if (index != -1) {
                            activeHubs[index] = activeHubs[index].copy(isConnected = false, isConnecting = false)
                        }
                    }
                }
            }
        }
    }


    private val _connectedHubs = MutableStateFlow<List<HubInfo>>(emptyList())
    val connectedHubs: StateFlow<List<HubInfo>> = _connectedHubs.asStateFlow()

    private val _firmwareTip = MutableStateFlow<HubInfo?>(null)
    val firmwareTip: StateFlow<HubInfo?> = _firmwareTip.asStateFlow()

    private fun firmwareTipHubs(): Set<String> =
        getApplication<Application>().getSharedPreferences("moc_prefs", Context.MODE_PRIVATE)
            .getStringSet("firmware_tip_hubs", emptySet()).orEmpty()

    fun firmwareTipSeen(hubId: String) {
        getApplication<Application>().getSharedPreferences("moc_prefs", Context.MODE_PRIVATE)
            .edit().putStringSet("firmware_tip_hubs", firmwareTipHubs() + hubId).apply()
        _firmwareTip.value = null
    }

    val isConnected: StateFlow<Boolean> = _connectedHubs.map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _discoveredDevices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<DiscoveredDevice>> = _discoveredDevices.asStateFlow()

    private val _placedWidgets = MutableStateFlow<List<RcWidget>>(emptyList())
    val placedWidgets: StateFlow<List<RcWidget>> = _placedWidgets.asStateFlow()

    var isPlayScreenActive = false

    var safetyNotice by mutableStateOf<String?>(null)
        private set
    fun dismissSafetyNotice() { safetyNotice = null }

    private fun raiseSafetyNotice(text: String) {
        safetyNotice = text
    }
    private val lowBatteryWarned: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    private fun checkLowBattery(hubId: String, level: Int) {
        if (level > 25) { lowBatteryWarned.remove(hubId); return }
        if (level in 1..15 && lowBatteryWarned.add(hubId)) {
            val hubName = activeHubs.firstOrNull { it.macAddress == hubId }?.name ?: "Hub"
            raiseSafetyNotice(getApplication<Application>().getString(com.draxilmotion.liftarm.R.string.notice_battery_low, hubName, level))
        }
    }

    private val _logicRails = MutableStateFlow<List<LogicRail>>(List(20) { LogicRail() })
    val logicRails: StateFlow<List<LogicRail>> = _logicRails.asStateFlow()

    val axisConfigs = mutableStateMapOf<String, AxisConfig>()

    private val _isGamepadConnected = MutableStateFlow(false)
    var gamepadName by mutableStateOf("")
    val isGamepadConnected: StateFlow<Boolean> = _isGamepadConnected.asStateFlow()

    private val _gearboxStates = MutableStateFlow<Map<String, String>>(emptyMap())

    var globalGearboxState by mutableFloatStateOf(1f)

    var leftStickX by mutableFloatStateOf(0f)
    var leftStickY by mutableFloatStateOf(0f)
    var rightStickX by mutableFloatStateOf(0f)
    var rightStickY by mutableFloatStateOf(0f)
    var l2Trigger by mutableFloatStateOf(0f)
    var r2Trigger by mutableFloatStateOf(0f)
    var dpadUp by mutableStateOf(false)
    var dpadDown by mutableStateOf(false)
    var dpadLeft by mutableStateOf(false)
    var dpadRight by mutableStateOf(false)


    private fun filterAxisValue(axisId: String, rawValue: Float): Float {
        val config = axisConfigs[axisId] ?: AxisConfig()

        if (kotlin.math.abs(rawValue) < config.deadzone) return 0f

        val sign = if (rawValue > 0) 1f else -1f
        var scaled = (kotlin.math.abs(rawValue) - config.deadzone) / (1f - config.deadzone)

        if (config.invert) scaled = -scaled

        return if (config.outputRange == 100) {
            Math.round(sign * scaled * 100f).toFloat().coerceIn(-100f, 100f)
        } else {
            (Math.round(sign * scaled * 100f) / 100f).coerceIn(-1f, 1f)
        }
    }

    fun handleGamepadMotionEvent(event: android.view.MotionEvent) {
        if (event.source and (android.view.InputDevice.SOURCE_JOYSTICK or android.view.InputDevice.SOURCE_GAMEPAD) != 0) {
            com.draxilmotion.liftarm.util.LiftDiag.count("pad_motion")
            val lag = android.os.SystemClock.uptimeMillis() - event.eventTime
            if (lag > 40) com.draxilmotion.liftarm.util.LiftDiag.count("pad_late_40ms")
            val lsX = event.getAxisValue(android.view.MotionEvent.AXIS_X)
            val lsY = event.getAxisValue(android.view.MotionEvent.AXIS_Y)
            val rx = event.getAxisValue(android.view.MotionEvent.AXIS_RX)
            val ry = event.getAxisValue(android.view.MotionEvent.AXIS_RY)
            val z = event.getAxisValue(android.view.MotionEvent.AXIS_Z)
            val rz = event.getAxisValue(android.view.MotionEvent.AXIS_RZ)
            val rsX = if (Math.abs(rx) > 0.01f) rx else z
            val rsY = if (Math.abs(ry) > 0.01f) ry else rz
            val l2 = maxOf(event.getAxisValue(android.view.MotionEvent.AXIS_LTRIGGER), event.getAxisValue(android.view.MotionEvent.AXIS_BRAKE))
            val r2 = maxOf(event.getAxisValue(android.view.MotionEvent.AXIS_RTRIGGER), event.getAxisValue(android.view.MotionEvent.AXIS_GAS))

            val filteredLsX = filterAxisValue("GP_AXIS_LS_X", lsX)
            if (leftStickX != filteredLsX) { leftStickX = filteredLsX; gamepadInput("GP_AXIS_LS_X", "", unitAxis("GP_AXIS_LS_X", filteredLsX)) }

            val filteredLsY = filterAxisValue("GP_AXIS_LS_Y", lsY)
            if (leftStickY != filteredLsY) { leftStickY = filteredLsY; gamepadInput("GP_AXIS_LS_Y", "", unitAxis("GP_AXIS_LS_Y", filteredLsY)) }

            val filteredRsX = filterAxisValue("GP_AXIS_RS_X", rsX)
            if (rightStickX != filteredRsX) { rightStickX = filteredRsX; gamepadInput("GP_AXIS_RS_X", "", unitAxis("GP_AXIS_RS_X", filteredRsX)) }

            val filteredRsY = filterAxisValue("GP_AXIS_RS_Y", rsY)
            if (rightStickY != filteredRsY) { rightStickY = filteredRsY; gamepadInput("GP_AXIS_RS_Y", "", unitAxis("GP_AXIS_RS_Y", filteredRsY)) }

            val filteredL2 = filterAxisValue("GP_AXIS_L2", l2)
            if (l2Trigger != filteredL2) { l2Trigger = filteredL2; gamepadInput("GP_AXIS_L2", "", unitAxis("GP_AXIS_L2", filteredL2)) }

            val filteredR2 = filterAxisValue("GP_AXIS_R2", r2)
            if (r2Trigger != filteredR2) { r2Trigger = filteredR2; gamepadInput("GP_AXIS_R2", "", unitAxis("GP_AXIS_R2", filteredR2)) }

            val hatX = event.getAxisValue(android.view.MotionEvent.AXIS_HAT_X)
            val hatY = event.getAxisValue(android.view.MotionEvent.AXIS_HAT_Y)
            val up = hatY == -1f; val down = hatY == 1f; val left = hatX == -1f; val right = hatX == 1f
            if (dpadUp != up) { dpadUp = up; gamepadInput("GP_BTN_DPAD_UP", "", if(up) 1f else 0f) }
            if (dpadDown != down) { dpadDown = down; gamepadInput("GP_BTN_DPAD_DOWN", "", if(down) 1f else 0f) }
            if (dpadLeft != left) { dpadLeft = left; gamepadInput("GP_BTN_DPAD_LEFT", "", if(left) 1f else 0f) }
            if (dpadRight != right) { dpadRight = right; gamepadInput("GP_BTN_DPAD_RIGHT", "", if(right) 1f else 0f) }
            updateGamepadPairs()
        }
    }

    fun handleGamepadKeyEvent(event: android.view.KeyEvent) {
        com.draxilmotion.liftarm.util.LiftDiag.count("pad_key")
        val isDown = event.action == android.view.KeyEvent.ACTION_DOWN
        val id = when (event.keyCode) {
            android.view.KeyEvent.KEYCODE_BUTTON_A -> "GP_BTN_BTN_A"
            android.view.KeyEvent.KEYCODE_BUTTON_B -> "GP_BTN_BTN_B"
            android.view.KeyEvent.KEYCODE_BUTTON_X -> "GP_BTN_BTN_X"
            android.view.KeyEvent.KEYCODE_BUTTON_Y -> "GP_BTN_BTN_Y"
            android.view.KeyEvent.KEYCODE_BUTTON_L1 -> { btnL1 = isDown; "GP_BTN_L1" }
            android.view.KeyEvent.KEYCODE_BUTTON_R1 -> { btnR1 = isDown; "GP_BTN_R1" }
            android.view.KeyEvent.KEYCODE_DPAD_UP -> { dpadUp = isDown; "GP_BTN_DPAD_UP" }
            android.view.KeyEvent.KEYCODE_DPAD_DOWN -> { dpadDown = isDown; "GP_BTN_DPAD_DOWN" }
            android.view.KeyEvent.KEYCODE_DPAD_LEFT -> { dpadLeft = isDown; "GP_BTN_DPAD_LEFT" }
            android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> { dpadRight = isDown; "GP_BTN_DPAD_RIGHT" }
            else -> return
        }
        if (isDown) pressedGamepadButtons.add(id) else pressedGamepadButtons.remove(id)
        val label = id.removePrefix("GP_BTN_").removePrefix("BTN_")
        if (!label.startsWith("DPAD")) {
            if (isDown) { if (label !in pressedButtonLabels) pressedButtonLabels.add(label) } else pressedButtonLabels.remove(label)
        }
        gamepadInput(id, "", if (isDown) 1f else 0f)
        updateGamepadPairs()
    }

    fun unitAxis(axisId: String, filtered: Float): Float {
        val range = axisConfigs[axisId]?.outputRange ?: 100
        return if (range == 100) (filtered / 100f).coerceIn(-1f, 1f) else filtered.coerceIn(-1f, 1f)
    }

    private var btnL1 = false
    private var btnR1 = false
    private val pressedGamepadButtons = mutableSetOf<String>()
    val pressedButtonLabels = androidx.compose.runtime.mutableStateListOf<String>()
    var gamepadPreviewOnly = false

    private fun gamepadInput(id: String, slot: String, value: Float) {
        if (!gamepadPreviewOnly) processWidgetInput(id, slot, value)
    }
    private val lastPairValues = mutableMapOf<String, Float>()

    private fun emitPair(id: String, value: Float) {
        if (gamepadPreviewOnly) return
        if ((lastPairValues[id] ?: 0f) == value) return
        lastPairValues[id] = value
        processWidgetInput(id, "", value)
    }

    private fun updateGamepadPairs() {
        emitPair("GP_PAIR_L1R1", (if (btnR1) 1f else 0f) - (if (btnL1) 1f else 0f))
        emitPair("GP_PAIR_DPAD_X", (if (dpadRight) 1f else 0f) - (if (dpadLeft) 1f else 0f))
        emitPair("GP_PAIR_DPAD_Y", (if (dpadUp) 1f else 0f) - (if (dpadDown) 1f else 0f))
        emitPair("GP_PAIR_L2R2", (unitAxis("GP_AXIS_R2", r2Trigger) - unitAxis("GP_AXIS_L2", l2Trigger)).coerceIn(-1f, 1f))
    }

    fun resetGamepadInputs() {
        if (leftStickX != 0f) { leftStickX = 0f; processWidgetInput("GP_AXIS_LS_X", "", 0f) }
        if (leftStickY != 0f) { leftStickY = 0f; processWidgetInput("GP_AXIS_LS_Y", "", 0f) }
        if (rightStickX != 0f) { rightStickX = 0f; processWidgetInput("GP_AXIS_RS_X", "", 0f) }
        if (rightStickY != 0f) { rightStickY = 0f; processWidgetInput("GP_AXIS_RS_Y", "", 0f) }
        if (l2Trigger != 0f) { l2Trigger = 0f; processWidgetInput("GP_AXIS_L2", "", 0f) }
        if (r2Trigger != 0f) { r2Trigger = 0f; processWidgetInput("GP_AXIS_R2", "", 0f) }
        btnL1 = false
        btnR1 = false
        dpadUp = false
        dpadDown = false
        dpadLeft = false
        dpadRight = false
        pressedGamepadButtons.toList().forEach { processWidgetInput(it, "", 0f) }
        pressedGamepadButtons.clear()
        pressedButtonLabels.clear()
        updateGamepadPairs()
    }

    private val lastStepInput = mutableMapOf<String, Float>()
    private val stepPositions = mutableMapOf<String, Int>()
    private val ledToggleStates = mutableMapOf<String, Boolean>()

    private val dnrBrakeHeld = mutableSetOf<String>()

    private val railHoldJobs = mutableMapOf<String, Job>()
    private val holdInputs = mutableMapOf<String, Float>()
    private val holdAngles = mutableMapOf<String, Float>()

    private val lastMotorSpeed = mutableMapOf<String, Int>()

    private val _commandedSpeeds = MutableStateFlow<Map<String, Int>>(emptyMap())
    val commandedSpeeds: StateFlow<Map<String, Int>> = _commandedSpeeds.asStateFlow()
    private val cruiseSpeeds = mutableMapOf<String, Int>()

    fun emergencyStop() {
        ledToggleStates.clear()
        pauseStop()
    }

    fun pauseStop() {
        rampJobs.values.forEach { it.cancel() }
        rampJobs.clear()
        rampTargets.clear()
        rampLevels.clear()
        trailingMotorJobs.values.forEach { it.cancel() }
        trailingMotorJobs.clear()
        railHoldJobs.values.forEach { it.cancel() }
        railHoldJobs.clear()
        holdInputs.clear()
        cruiseSpeeds.clear()
        stopAll()
    }

    fun hubHasPositionFeedback(hubId: String): Boolean {
        if (isAdvertisingHubAddress(hubId)) return false
        val model = (_connectedHubs.value.find { it.id == hubId }?.hubModel ?: "").lowercase()
        return !(model.contains("mould") || model.contains("buwizz") || model.contains("sbrick"))
    }

    fun testMotorPort(hubId: String, portName: String, speed: Int) {
        sendMotorCommand(hubId, portName, speed)
    }

    private val activeGatts: MutableMap<String, BluetoothGatt> = java.util.concurrent.ConcurrentHashMap()
    private val connectingMacs: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    private val connectionMutex = Mutex()
    private val connectStartedAt = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val cancelledMacs: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    private val hubPortSpeeds: MutableMap<String, MutableMap<String, Float>> = java.util.concurrent.ConcurrentHashMap()

    private var scanJob: kotlinx.coroutines.Job? = null

    val hubBatteryLevels = MutableStateFlow<Map<String, Int>>(emptyMap())
    val portSpeedLevels = MutableStateFlow<Map<String, Int>>(emptyMap())
    val hubPositionLevels = MutableStateFlow<Map<String, Int>>(emptyMap())
    val hubTiltLevels = MutableStateFlow<Map<String, TiltAngles>>(emptyMap())

    private val tiltOffsets: MutableMap<String, TiltAngles> = java.util.concurrent.ConcurrentHashMap()

    private val tiltAbsolute: MutableMap<String, TiltAngles> = java.util.concurrent.ConcurrentHashMap()

    private val lastSentPower: MutableMap<String, Int> = java.util.concurrent.ConcurrentHashMap()
    private val lastSentTime: MutableMap<String, Long> = java.util.concurrent.ConcurrentHashMap()
    val servoOffsets = mutableStateMapOf<String, Int>()

    private val positionSeenAt = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val motionSamples = java.util.concurrent.ConcurrentHashMap<String, Pair<Int, Long>>()
    private val _portMotion = MutableStateFlow<Map<String, Pair<Float, Long>>>(emptyMap())
    val portMotion: StateFlow<Map<String, Pair<Float, Long>>> = _portMotion.asStateFlow()

    private fun recordMotion(key: String, position: Int) {
        val now = android.os.SystemClock.elapsedRealtime()
        val prev = motionSamples[key]
        motionSamples[key] = position to now
        if (prev == null) return
        val dt = now - prev.second
        if (dt <= 0L || dt > 1000L) return
        val instant = (position - prev.first) * 1000f / dt
        val old = _portMotion.value[key]?.first ?: instant
        val smooth = old * 0.6f + instant * 0.4f
        _portMotion.update { it + (key to (smooth to now)) }
    }

    fun watchSpeedPorts(hubId: String, ports: List<String>) {
        if (!hubHasPositionFeedback(hubId)) return
        ports.forEach { p ->
            val index = "ABCDEF".indexOf(p.uppercase().firstOrNull() ?: ' ')
            if (index >= 0) enablePositionTelemetry(hubId, index)
        }
    }
    private val pendingServoJobs = mutableMapOf<String, kotlinx.coroutines.Job>()

    private fun toast(resId: Int) {
        com.draxilmotion.liftarm.ui.design.LiftNotice.show(getApplication<Application>().getString(resId), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.ERROR)
    }

    private suspend fun readFreshPosition(hubId: String, portIndex: Int): Int? {
        val key = "${hubId}_$portIndex"
        val requestedAt = System.currentTimeMillis()
        enablePositionTelemetry(hubId, portIndex)
        delay(200)
        var waited = 0
        while (waited < 2500) {
            if (waited % 600 == 0) requestPortValue(hubId, portIndex)
            delay(50)
            waited += 50
            if ((positionSeenAt[key] ?: 0L) >= requestedAt) return hubPositionLevels.value[key]
        }
        return null
    }

    private fun requestPortValue(hubId: String, portIndex: Int) {
        sendRawBluetoothPayload(hubId, byteArrayOf(0x05, 0x00, 0x21, portIndex.toByte(), 0x00))
    }

    private fun presetEncoder(hubId: String, portIndex: Int, position: Int = 0) {
        val p = position
        sendRawBluetoothPayload(
            hubId,
            byteArrayOf(
                0x0B, 0x00, 0x81.toByte(), portIndex.toByte(), 0x11, 0x51, 0x02,
                (p and 0xFF).toByte(), ((p shr 8) and 0xFF).toByte(),
                ((p shr 16) and 0xFF).toByte(), ((p shr 24) and 0xFF).toByte()
            )
        )
    }
    private val lightJobs = mutableMapOf<String, kotlinx.coroutines.Job>()

    private var currentProjectId: Long = -1
    private var diagJob: Job? = null
    private val gson = Gson()

    fun stopAll() {
        blinkerJobs.values.forEach { it.cancel() }
        blinkerJobs.clear()
        lightJobs.values.forEach { it.cancel() }
        lightJobs.clear()

        activeGatts.keys.forEach { macAddress ->
            listOf("A", "B", "C", "D").forEach { port ->
                sendMotorCommand(macAddress, port, 0)
            }
        }

        _connectedHubs.value.forEach { hub ->
            portsForHubModel(hub.hubModel, hub.name).forEach { port -> sendMotorCommand(hub.id, port, 0) }
        }

        viewModelScope.launch {
            delay(150)
            everPoweredLegoPorts.toList().forEach { key ->
                val mac = key.substringBeforeLast("_")
                val portIndex = key.substringAfterLast("_").toIntOrNull() ?: return@forEach
                if (!activeGatts.containsKey(mac)) return@forEach
                if ((lastSentPower[key] ?: 0) != 0) return@forEach
                setMotorPower(mac, portIndex, 0)
                delay(30)
            }
        }
    }

    fun startServoAutoCalibration(hubId: String, portId: String) {
        viewModelScope.launch {
            val lowPowerSpeed = 25
            val checkInterval = 50L
            val stallThresholdMs = 150L

            val p = portId.uppercase()
            val portIndex = when {
                p.contains("A") || p == "0" -> 0
                p.contains("B") || p == "1" -> 1
                p.contains("C") || p == "2" -> 2
                p.contains("D") || p == "3" -> 3
                p.contains("E") || p == "4" -> 4
                p.contains("F") || p == "5" -> 5
                else -> portId.toIntOrNull() ?: 0
            }

            val stateKey = "${hubId}_$portIndex"

            val previousOffset = servoOffsets[stateKey]
            servoOffsets[stateKey] = 0

            enablePositionTelemetry(hubId, portIndex)
            delay(200)

            suspend fun detectStall(speed: Int): Int {
                sendMotorCommand(hubId, portId, speed)
                delay(checkInterval * 2)
                var lastAngle = getCurrentRawAngle(hubId, portId)
                var stallStartTime = System.currentTimeMillis()
                val detectStartedAt = System.currentTimeMillis()

                while (isActive) {
                    delay(checkInterval)
                    val currentAngle = getCurrentRawAngle(hubId, portId)
                    if (System.currentTimeMillis() - detectStartedAt > 8000L) {
                        sendMotorCommand(hubId, portId, 0)
                        return currentAngle
                    }
                    if (kotlin.math.abs(currentAngle - lastAngle) > 1) {
                        lastAngle = currentAngle
                        stallStartTime = System.currentTimeMillis()
                    } else {
                        if (System.currentTimeMillis() - stallStartTime >= stallThresholdMs) {
                            sendMotorCommand(hubId, portId, 0)
                            return currentAngle
                        }
                    }
                }
                return lastAngle
            }


            val rawMaxRight = detectStall(lowPowerSpeed)
            delay(500)
            val rawMaxLeft = detectStall(-lowPowerSpeed)
            delay(500)

            val rawCenter = (rawMaxRight + rawMaxLeft) / 2
            if (kotlin.math.abs(rawMaxRight - rawMaxLeft) < 20) {
                sendMotorCommand(hubId, portId, 0)
                if (previousOffset != null) servoOffsets[stateKey] = previousOffset
                toast(com.draxilmotion.liftarm.R.string.servo_calibration_failed)
                return@launch
            }

            val tolerance = 1
            var currentPos = getCurrentRawAngle(hubId, portId)
            var lastDiff = rawCenter - currentPos
            val centerStartedAt = System.currentTimeMillis()

            while (isActive) {
                if (System.currentTimeMillis() - centerStartedAt > 5000L) break
                currentPos = getCurrentRawAngle(hubId, portId)
                val diff = rawCenter - currentPos

                if (kotlin.math.abs(diff) <= tolerance || (diff * lastDiff < 0)) {
                    break
                }

                var propSpeed = (diff * 0.5f).toInt().coerceIn(-20, 20)
                if (propSpeed in 1..7) propSpeed = 8
                if (propSpeed in -7..-1) propSpeed = -8

                sendMotorCommand(hubId, portId, propSpeed)
                lastDiff = diff
                delay(25)
            }

            sendMotorCommand(hubId, portId, 0)
            servoOffsets[stateKey] = rawCenter
            saveOffsetsLocally()

            val stateKeyServo = "${hubId}_${portIndex}_servo"
            lastSentPower[stateKeyServo] = rawCenter
            lastSentPower[stateKey] = 0

        }
    }

    private var pendingDisconnectJob: Job? = null

    fun appBackgrounded() {
        pendingDisconnectJob?.cancel()
        pendingDisconnectJob = null
        stopScan()
        if (activeGatts.isEmpty() && connectingMacs.isEmpty() && _connectedHubs.value.isEmpty()) return
        com.draxilmotion.liftarm.util.LiftDiag.log("link", "app in background, closing hubs so other apps can find them")
        pauseStop()
        disconnectAllHubs()
    }

    fun leaveProfile() {
        stopScan()
        pauseStop()
        pendingDisconnectJob?.cancel()
        if (activeGatts.isEmpty() && connectingMacs.isEmpty()) {
            disconnectAllHubs()
            return
        }
        com.draxilmotion.liftarm.util.LiftDiag.log("link", "profile $currentProjectId closed, hubs stay connected for 20 s")
        pendingDisconnectJob = viewModelScope.launch {
            delay(20_000)
            com.draxilmotion.liftarm.util.LiftDiag.log("link", "profile $currentProjectId not reopened, closing hubs")
            disconnectAllHubs()
        }
    }

    fun initProject(projectId: Long) {
        com.draxilmotion.liftarm.util.LiftDiag.log("rc", "open profile $projectId (previous $currentProjectId)")
        pendingDisconnectJob?.cancel()
        pendingDisconnectJob = null
        if (projectId != currentProjectId && (activeGatts.isNotEmpty() || connectingMacs.isNotEmpty())) {
            disconnectAllHubs()
        }
        pauseStop()
        ledToggleStates.clear()
        stepPositions.clear()
        lastStepInput.clear()
        lastPairValues.clear()
        dnrBrakeHeld.clear()
        holdAngles.clear()
        executionCache.clear()
        pendingServoJobs.values.forEach { it.cancel() }
        pendingServoJobs.clear()
        trailingMotorJobs.values.forEach { it.cancel() }
        trailingMotorJobs.clear()
        rampJobs.values.forEach { it.cancel() }
        rampJobs.clear()
        rampTargets.clear()
        rampLevels.clear()
        motionSamples.clear()
        _portMotion.value = emptyMap()
        _gearboxStates.value = emptyMap()
        globalGearboxState = 1f
        _placedWidgets.value = emptyList()
        _logicRails.value = List(20) { LogicRail() }
        servoOffsets.clear()
        axisConfigs.clear()
        if (activeGatts.isEmpty() && connectingMacs.isEmpty() && projectId != currentProjectId) activeHubs.clear()
        currentProjectId = projectId
        if (diagJob?.isActive != true) {
            diagJob = viewModelScope.launch {
                while (isActive) {
                    delay(5000)
                    com.draxilmotion.liftarm.util.LiftDiag.flushCounters("stats 5s")
                }
            }
        }
        loadLayoutLocally()
        loadRailsLocally()
        loadOffsetsLocally()
        loadGamepadConfigsLocally()
    }

    private fun loadLayoutLocally() {
        val prefs =
            getApplication<Application>().getSharedPreferences("moc_prefs", Context.MODE_PRIVATE)
        val json = prefs.getString("layout_${currentProjectId}", null)
        if (json != null) {
            val type = object : com.google.gson.reflect.TypeToken<List<RcWidget>>() {}.type
            val loadedWidgets: List<RcWidget>? = try {
                gson.fromJson(json, type)
            } catch (e: Exception) {
                null
            }

            if (loadedWidgets != null) {
                var needsSave = false
                val fixedWidgets = loadedWidgets.map { widget ->

                    val isIdNull = (widget.id as String?) == null
                    if (isIdNull) {
                        needsSave = true
                        widget.copy(id = java.util.UUID.randomUUID().toString())
                    } else {
                        widget
                    }
                }
                _placedWidgets.value = fixedWidgets
                if (needsSave) saveLayoutLocally()
            }
        }
    }

    private fun saveLayoutLocally() {
        val prefs =
            getApplication<Application>().getSharedPreferences("moc_prefs", Context.MODE_PRIVATE)
        val json = gson.toJson(_placedWidgets.value)
        prefs.edit().putString("layout_${currentProjectId}", json).apply()
    }

    private fun loadRailsLocally() {
        val prefs =
            getApplication<Application>().getSharedPreferences("moc_prefs", Context.MODE_PRIVATE)
        val json = prefs.getString("rails_${currentProjectId}", null)
        if (json != null) {
            val type = object : TypeToken<List<LogicRail>>() {}.type
            val loaded: List<LogicRail>? = try { gson.fromJson(json, type) } catch (e: Exception) { null }
            if (loaded != null) _logicRails.value = loaded
        }
    }

    private fun saveRailsLocally() {
        val prefs =
            getApplication<Application>().getSharedPreferences("moc_prefs", Context.MODE_PRIVATE)
        val json = gson.toJson(_logicRails.value)
        prefs.edit().putString("rails_${currentProjectId}", json).apply()
    }

    private fun loadOffsetsLocally() {
        val prefs =
            getApplication<Application>().getSharedPreferences("moc_prefs", Context.MODE_PRIVATE)
        val json = prefs.getString("offsets_${currentProjectId}", null)
        if (json != null) {
            val type = object : TypeToken<Map<String, Int>>() {}.type
            val loadedOffsets: Map<String, Int>? = try {
                gson.fromJson(json, type)
            } catch (e: Exception) {
                null
            }
            if (loadedOffsets != null) {
                servoOffsets.clear()
                servoOffsets.putAll(loadedOffsets)
            }
        }
    }

    private fun saveOffsetsLocally() {
        val prefs =
            getApplication<Application>().getSharedPreferences("moc_prefs", Context.MODE_PRIVATE)
        val json = gson.toJson(servoOffsets.toMap())
        prefs.edit().putString("offsets_${currentProjectId}", json).apply()
    }

    fun saveGamepadConfigsLocally() {
        val prefs = getApplication<Application>().getSharedPreferences("moc_prefs", Context.MODE_PRIVATE)
        val json = gson.toJson(axisConfigs.toMap())
        prefs.edit().putString("gp_configs_${currentProjectId}", json).apply()
    }

    private fun loadGamepadConfigsLocally() {
        val prefs = getApplication<Application>().getSharedPreferences("moc_prefs", Context.MODE_PRIVATE)
        val json = prefs.getString("gp_configs_${currentProjectId}", null)
        if (json != null) {
            val type = object : TypeToken<Map<String, AxisConfig>>() {}.type
            val loadedConfigs: Map<String, AxisConfig>? = try {
                gson.fromJson(json, type)
            } catch (e: Exception) {
                null
            }
            if (loadedConfigs != null) {
                axisConfigs.clear()
                axisConfigs.putAll(loadedConfigs)
            }
        }

        val defaultKeys = listOf("GP_AXIS_LS_X", "GP_AXIS_LS_Y", "GP_AXIS_RS_X", "GP_AXIS_RS_Y", "GP_AXIS_L2", "GP_AXIS_R2")
        defaultKeys.forEach { key ->
            if (!axisConfigs.containsKey(key)) {
                axisConfigs[key] = AxisConfig()
            }
        }
    }

    fun startScan() {
        if (activeGatts.isNotEmpty() || connectingMacs.isNotEmpty()) {
            return
        }

        scanJob?.cancel()
        _discoveredDevices.value = emptyList()
        _isScanning.value = true

        try {
            hybridBleScanner.startScan()
        } catch (e: Exception) {
            android.util.Log.e("MocEngine", "Failed to start scan", e)
        }

        scanJob = viewModelScope.launch {
            launch {
                hybridBleScanner.discoveredDevices.collect { hubs ->
                    val mapped = hubs.filterNot { activeGatts.containsKey(it.address) || connectingMacs.contains(it.address) }
                        .map { DiscoveredDevice(id = it.address, name = it.name, type = it.model, device = it.device) }
                    _discoveredDevices.value = mapped
                }
            }
            delay(6000)
            stopScan()
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        try {
            hybridBleScanner.stopScan()
            bleScanner?.stopScan(scanCallback)
        } catch (e: Exception) {
        }
        _isScanning.value = false
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            if (activeGatts.containsKey(device.address) || connectingMacs.contains(device.address)) return

            val safeName = try { result.scanRecord?.deviceName ?: device.name ?: getApplication<Application>().getString(com.draxilmotion.liftarm.R.string.rc_unknown_hub) } catch (e: SecurityException) { getApplication<Application>().getString(com.draxilmotion.liftarm.R.string.rc_unknown_hub) }
            if (!_discoveredDevices.value.any { it.id == device.address }) {
                _discoveredDevices.value += DiscoveredDevice(
                    id = device.address,
                    name = safeName,
                    device = device
                )
            }
        }
    }

    fun forgetHub(hubId: String) {
        disconnectHub(hubId)
        activeHubs.removeAll { it.macAddress == hubId }
        hubPortSpeeds.remove(hubId)
        _autoConnectState.value = AutoConnectStatus.IDLE
    }

    fun disconnectHub(hubId: String) {
        com.draxilmotion.liftarm.util.LiftDiag.log("link", "app disconnects $hubId (LEGO hubs switch off a few seconds later)")
        if (isAdvertisingHubAddress(hubId)) {
            disconnectMouldKing4(hubId)
            return
        }
        if (connectingMacs.remove(hubId)) cancelledMacs.add(hubId)
        activeGatts.remove(hubId)?.let { releaseGatt(it) }
        _connectedHubs.update { hubs -> hubs.filterNot { it.id == hubId } }
        val index = activeHubs.indexOfFirst { it.macAddress == hubId }
        if (index != -1) {
            activeHubs[index] = activeHubs[index].copy(isConnected = false, battery = null, isConnecting = false)
        }
    }

    private fun releaseGatt(gatt: BluetoothGatt) {
        try { gatt.disconnect() } catch (e: Exception) { }
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            try { gatt.close() } catch (e: Exception) { }
        }, 400)
    }

    fun disconnectAllHubs() {
        if (activeGatts.isNotEmpty() || connectingMacs.isNotEmpty()) {
            com.draxilmotion.liftarm.util.LiftDiag.log("link", "app disconnects all hubs: ${activeGatts.keys + connectingMacs}")
        }
        mouldKing4Watcher?.cancel()
        mouldKing4.stop()
        val gatts = activeGatts.values.toList()
        activeGatts.clear()
        gatts.forEach { releaseGatt(it) }
        cancelledMacs.addAll(connectingMacs)
        connectingMacs.clear()
        viewModelScope.launch(Dispatchers.Main) {
            _connectedHubs.value = emptyList()
            activeHubs.forEach {
                val idx = activeHubs.indexOf(it)
                if (idx != -1) activeHubs[idx] = it.copy(isConnected = false, isConnecting = false)
            }
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            val deviceAddress = gatt.device.address
            val since = connectStartedAt[deviceAddress]?.let { System.currentTimeMillis() - it }
            com.draxilmotion.liftarm.util.LiftDiag.log(
                "link",
                "$deviceAddress state=${if (newState == android.bluetooth.BluetoothProfile.STATE_CONNECTED) "connected" else "disconnected"}, status=${com.draxilmotion.liftarm.util.LiftDiag.gattStatus(status)}, ${since?.let { "$it ms after connect" } ?: ""}, ours=${activeGatts[deviceAddress] === gatt}"
            )

            if (newState == android.bluetooth.BluetoothProfile.STATE_CONNECTED && status == android.bluetooth.BluetoothGatt.GATT_SUCCESS) {
                val previous = activeGatts.put(deviceAddress, gatt)
                if (previous != null && previous !== gatt) {
                    try { previous.disconnect() } catch (e: Exception) { }
                    try { previous.close() } catch (e: Exception) { }
                }
                connectingMacs.remove(deviceAddress)

                viewModelScope.launch(Dispatchers.Main) {
                    _autoConnectState.value = AutoConnectStatus.IDLE

                    val index = activeHubs.indexOfFirst { it.macAddress == deviceAddress }
                    if (index != -1) {
                        activeHubs[index] = activeHubs[index].copy(isConnected = true, isConnecting = false)
                    } else {
                        activeHubs.add(ConnectedHub(gatt.device.name ?: "Hub", deviceAddress, isConnected = true, isConnecting = false))
                    }
                }

                gatt.requestMtu(247)
            } else {
                if (status == 147) {
                    android.util.Log.e("MocEngine", "Status 147 GATT Error (Timeout/Stack Error) for $deviceAddress. Explicitly closing GATT and resetting state.")
                } else {
                    android.util.Log.e("MocEngine", "BLE Disconnected or Error for $deviceAddress. Status: $status, State: $newState")
                }

                val current = activeGatts[deviceAddress]
                if (current != null && current !== gatt) {
                    try { gatt.close() } catch (e: Exception) { }
                    return
                }
                val wasReady = _connectedHubs.value.any { it.id == deviceAddress }
                val lostWhileWorking = activeGatts.remove(deviceAddress) != null && wasReady
                connectingMacs.remove(deviceAddress)

                viewModelScope.launch(Dispatchers.Main) {
                    if (lostWhileWorking) {
                        val hubName = activeHubs.firstOrNull { it.macAddress == deviceAddress }?.name ?: "Hub"
                        emergencyStop()
                        lowBatteryWarned.remove(deviceAddress)
                        raiseSafetyNotice(getApplication<Application>().getString(com.draxilmotion.liftarm.R.string.notice_link_lost, hubName))
                    }
                    _autoConnectState.value = AutoConnectStatus.FAILED
                    _connectedHubs.update { hubs -> hubs.filterNot { it.id == deviceAddress } }
                    val index = activeHubs.indexOfFirst { it.macAddress == deviceAddress }
                    if (index != -1) {
                        activeHubs[index] = activeHubs[index].copy(isConnected = false, isConnecting = false, attachedDevices = emptyMap())
                    }
                }

                try {
                    gatt.disconnect()
                } catch (e: Exception) {
                }
                try {
                    gatt.close()
                } catch (e: Exception) {
                }

            }
        }

        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
            com.draxilmotion.liftarm.util.LiftDiag.log("link", "${gatt.device.address} mtu=$mtu status=$status")
            if (status == BluetoothGatt.GATT_SUCCESS) {
                gatt.discoverServices()
            } else {
                android.util.Log.e("MocEngine", "MTU Request failed, trying discovery anyway...")
                gatt.discoverServices()
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            com.draxilmotion.liftarm.util.LiftDiag.log("link", "${gatt.device.address} services status=$status count=${gatt.services?.size ?: 0}")
            if (status == BluetoothGatt.GATT_SUCCESS) {
                val priorityOk = try { gatt.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_HIGH) } catch (e: Exception) { false }
                com.draxilmotion.liftarm.util.LiftDiag.log("link", "${gatt.device.address} fast link requested: $priorityOk")
                val deviceAddress = gatt.device.address
                val nameLower = (gatt.device.name ?: "Hub").lowercase()
                val model = when {
                    gatt.getService(UUID.fromString(LWP_SERVICE_UUID)) != null -> "Technic Hub"
                    hasBuWizz3Service(gatt) -> "buwizz_3"
                    hasBuWizz2Service(gatt) -> "buwizz_2"
                    nameLower.contains("buwizz") -> if (nameLower.contains("3")) "buwizz_3" else "buwizz_2"
                    nameLower.contains("sbrick") -> if (nameLower.contains("plus") || sbrickPlusMacs.contains(deviceAddress)) "sbrick_plus" else "sbrick"
                    nameLower.contains("mould king") || nameLower.contains("mk") -> "mould_king"
                    else -> "Technic Hub"
                }

                val (serviceUuid, charUuid) = when (model) {
                    "buwizz_2" -> Pair(BUWIZZ2_SERVICE_UUIDS.first(), BUWIZZ2_CHAR_UUIDS.first())
                    "buwizz_3" -> Pair(BUWIZZ3_SERVICE_UUIDS.first(), BUWIZZ3_CHAR_UUIDS.first())
                    "mould_king" -> Pair(MOULD_KING_SERVICE_UUID, MOULD_KING_CHAR_UUID)
                    "sbrick", "sbrick_plus" -> Pair(SBRICK_SERVICE_UUID, SBRICK_CHAR_UUID)
                    else -> Pair(UUID.fromString(LWP_SERVICE_UUID), UUID.fromString(LWP_CHARACTERISTIC_UUID))
                }

                val characteristic = if (model.startsWith("buwizz")) {
                    findBuWizzCharacteristic(gatt, isBuWizz3 = model == "buwizz_3")
                } else {
                    gatt.getService(serviceUuid)?.getCharacteristic(charUuid)
                }

                if (characteristic != null && !model.startsWith("sbrick")) {
                    gatt.setCharacteristicNotification(characteristic, true)
                    val descriptor = characteristic.getDescriptor(java.util.UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"))
                    if (descriptor != null) {
                        val payload = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            gatt.writeDescriptor(descriptor, payload)
                        } else {
                            @Suppress("DEPRECATION")
                            descriptor.value = payload
                            @Suppress("DEPRECATION")
                            gatt.writeDescriptor(descriptor)
                        }
                    }
                }

                viewModelScope.launch(Dispatchers.Main) {
                    val newHub = HubInfo(
                        id = deviceAddress,
                        name = gatt.device.name ?: "Hub",
                        index = _connectedHubs.value.size,
                        gatt = gatt,
                        hubModel = model,
                        portCount = portsForHubModel(model, gatt.device.name).size,
                        availablePorts = portsForHubModel(model, gatt.device.name)
                    )
                    _connectedHubs.update { hubs -> hubs.filterNot { it.id == deviceAddress } + newHub }
                    connectingMacs.remove(deviceAddress)


                    if (model == "buwizz_2") {
                        delay(700)
                        sendBuWizzPowerMode(deviceAddress, "Normal", false)
                    }
                }
            } else {
                android.util.Log.e("MocEngine", "Service discovery failed for ${gatt.device.address}, status: $status")
                activeGatts.remove(gatt.device.address)
                connectingMacs.remove(gatt.device.address)
            }
        }

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            com.draxilmotion.liftarm.util.LiftDiag.log("link", "${gatt.device.address} notifications on, status=$status, ready after ${connectStartedAt[gatt.device.address]?.let { System.currentTimeMillis() - it } ?: -1} ms")
            if (status == BluetoothGatt.GATT_SUCCESS) {
                requestHubProperties(gatt)
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            if (characteristic.uuid == java.util.UUID.fromString(LWP_CHARACTERISTIC_UUID)) {
                @Suppress("DEPRECATION")
                val data = characteristic.value
                if (data != null) {
                    parseLwpMessage(gatt.device.address, data)
                }
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            if (characteristic.uuid == java.util.UUID.fromString(LWP_CHARACTERISTIC_UUID)) {
                parseLwpMessage(gatt.device.address, value)
            }
        }
    }

    private fun requestHubProperties(gatt: BluetoothGatt) {
        val deviceAddress = gatt.device.address
        val nameLower = (gatt.device.name ?: "Hub").lowercase()

        val hasLegoService = gatt.getService(UUID.fromString(LWP_SERVICE_UUID)) != null
        val isLego = hasLegoService || nameLower.contains("technic") || nameLower.contains("hub") || nameLower.contains("city") || nameLower.contains("essential") || nameLower.contains("inventor")

        if (isLego) {
            viewModelScope.launch(Dispatchers.IO) {
                val service = gatt.getService(UUID.fromString(LWP_SERVICE_UUID))
                val characteristic = service?.getCharacteristic(UUID.fromString(LWP_CHARACTERISTIC_UUID))
                if (characteristic != null) {
                    val payloads = listOf(
                        byteArrayOf(0x05, 0x00, 0x01, 0x06, 0x02),
                        byteArrayOf(0x05, 0x00, 0x01, 0x03, 0x05),
                        byteArrayOf(0x05, 0x00, 0x01, 0x0B, 0x05)
                    )
                    payloads.forEach { payload ->
                        writeBleCharacteristicRaw(gatt, characteristic, payload)
                        delay(60)
                    }
                }
                enableTiltTelemetry(deviceAddress)
                delay(200)

                val characteristicPorts = gatt.getService(UUID.fromString(LWP_SERVICE_UUID))?.getCharacteristic(UUID.fromString(LWP_CHARACTERISTIC_UUID))
                if (characteristicPorts != null) {
                    for (p in 0..3) {
                        writeBleCharacteristicRaw(gatt, characteristicPorts, byteArrayOf(0x05, 0x00, 0x21, p.toByte(), 0x00))
                        delay(40)
                    }
                }
            }
        }
    }

    private fun parseLwpMessage(hubId: String, data: ByteArray) {

        if (data.size >= 3 && data[0] == 0xFF.toByte() && data[1] == 0x01.toByte()) {
            val batteryRaw = data[2].toInt() and 0xFF

            val batteryPercent = if (batteryRaw > 100) (batteryRaw * 100 / 255) else batteryRaw

            if (hubBatteryLevels.value[hubId] != batteryPercent) {
                hubBatteryLevels.update { it + (hubId to batteryPercent) }
                _connectedHubs.update { hubs ->
                    hubs.map { if (it.id == hubId) it.copy(batteryLevel = batteryPercent) else it }
                }
            }

            val index = activeHubs.indexOfFirst { it.macAddress == hubId }
            if (index != -1 && activeHubs[index].battery != batteryPercent) {
                viewModelScope.launch(Dispatchers.Main) {
                    activeHubs[index] = activeHubs[index].copy(battery = batteryPercent)
                }
            }
            return
        }

        if (data.size >= 5 && data[2] == 0x04.toByte()) {
            val portIdInt = data[3].toInt()
            val eventType = data[4].toInt()
            val attached = (eventType == 0x01 || eventType == 0x02) && data.size >= 7
            val detached = eventType == 0x00

            if (portIdInt in 0..3 && (attached || detached)) {
                val portLetter = when (portIdInt) {
                    0 -> "A"; 1 -> "B"; 2 -> "C"; 3 -> "D"; else -> "A"
                }
                val deviceType = if (attached) (data[5].toInt() and 0xFF) or ((data[6].toInt() and 0xFF) shl 8) else null
                val apply: (Map<String, Int>) -> Map<String, Int> = { devices ->
                    if (deviceType != null) devices + (portLetter to deviceType) else devices - portLetter
                }

                _connectedHubs.update { hubs ->
                    hubs.map { hub -> if (hub.id == hubId) hub.copy(attachedDevices = apply(hub.attachedDevices)) else hub }
                }

                viewModelScope.launch(Dispatchers.Main) {
                    val index = activeHubs.indexOfFirst { it.macAddress == hubId }
                    if (index != -1) {
                        val updated = apply(activeHubs[index].attachedDevices)
                        if (updated != activeHubs[index].attachedDevices) activeHubs[index] = activeHubs[index].copy(attachedDevices = updated)
                    }
                }
            }
        }

        if (data.size >= 6 && data[2] == 0x01.toByte()) {
            val property = data[3]
            val operation = data[4]
            if (property == 0x06.toByte() && (operation == 0x06.toByte() || operation == 0x04.toByte())) {
                val batteryLevel = data[5].toInt() and 0xFF
                if (hubBatteryLevels.value[hubId] != batteryLevel) {
                    hubBatteryLevels.update { it + (hubId to batteryLevel) }
                    _connectedHubs.update { hubs ->
                        hubs.map { if (it.id == hubId) it.copy(batteryLevel = batteryLevel) else it }
                    }
                }

                viewModelScope.launch(Dispatchers.Main) {
                    val index = activeHubs.indexOfFirst { it.macAddress == hubId }
                    if (index != -1 && activeHubs[index].battery != batteryLevel) {
                        activeHubs[index] = activeHubs[index].copy(battery = batteryLevel)
                    }
                    checkLowBattery(hubId, batteryLevel)
                }
            }

            if (property == 0x03.toByte() && operation == 0x06.toByte() && data.size >= 9) {
                val firmwareInt = (data[5].toInt() and 0xFF) or
                        ((data[6].toInt() and 0xFF) shl 8) or
                        ((data[7].toInt() and 0xFF) shl 16) or
                        ((data[8].toInt() and 0xFF) shl 24)

                val major = (firmwareInt ushr 28) and 0x0F
                val minor = (firmwareInt ushr 24) and 0x0F
                val bugfix = (firmwareInt ushr 16) and 0xFF
                val build = firmwareInt and 0xFFFF
                val firmwareVersion = "$major.$minor.$bugfix.${String.format("%04d", build)}"

                _connectedHubs.update { hubs ->
                    hubs.map { if (it.id == hubId) it.copy(firmwareVersion = firmwareVersion) else it }
                }
                if (_firmwareTip.value == null && hubId !in firmwareTipHubs()) {
                    _firmwareTip.value = _connectedHubs.value.firstOrNull { it.id == hubId }
                }
            }
        }

        if (data.size >= 5 && data[2] == 0x45.toByte()) {
            val portId = data[3].toInt()
            if (portId != 0x63) {
                if (data.size >= 8) {
                    val position = (data[4].toInt() and 0xFF) or
                            ((data[5].toInt() and 0xFF) shl 8) or
                            ((data[6].toInt() and 0xFF) shl 16) or
                            ((data[7].toInt() and 0xFF) shl 24)
                    val key = "${hubId}_$portId"
                    positionSeenAt[key] = System.currentTimeMillis()
                    recordMotion(key, position)
                    if (hubPositionLevels.value[key] != position) {
                        hubPositionLevels.update { it + (key to position) }
                    }
                } else {
                    val rawSpeed = data[4].toByte().toInt()
                    val key = "${hubId}_${portId}"
                    if (portSpeedLevels.value[key] != rawSpeed) {
                        portSpeedLevels.update { it + (key to rawSpeed) }
                    }
                }
            }
        }

        if (data.size >= 10 && data[2] == 0x45.toByte() && data[3] == 0x63.toByte()) {
            val yawRaw = readInt16(data, 4)
            val pitchRaw = readInt16(data, 6)
            val rollRaw = readInt16(data, 8)
            val side = tiltSideFor(hubId)
            val absolute = applyTiltSide(pitchRaw, rollRaw, yawRaw, side)
            tiltAbsolute[hubId] = absolute
            val zero = tiltZeroFor(hubId, side)
            val shown = TiltAngles(
                pitch = wrap180(absolute.pitch - zero.pitch),
                roll = wrap180(absolute.roll - zero.roll),
                yaw = wrap180(absolute.yaw - zero.yaw)
            )
            if (hubTiltLevels.value[hubId] != shown) {
                hubTiltLevels.update { it + (hubId to shown) }
            }
        }
    }

    private fun readInt16(data: ByteArray, index: Int): Int =
        ((data[index + 1].toInt() shl 8) or (data[index].toInt() and 0xFF)).toShort().toInt()

    private fun wrap180(angle: Int): Int {
        var a = angle % 360
        if (a > 180) a -= 360
        if (a < -180) a += 360
        return a
    }

    private fun tiltSideFor(hubId: String): String =
        _logicRails.value
            .firstOrNull { it.targetHubId == hubId && it.action?.type.equals("tilt", ignoreCase = true) }
            ?.action?.hubOrientation ?: "Bottom"

    private fun applyTiltSide(pitch: Int, roll: Int, yaw: Int, side: String): TiltAngles {
        if (side == "Bottom") return TiltAngles(pitch, roll, yaw)
        val p = Math.toRadians(pitch.toDouble())
        val r = Math.toRadians(roll.toDouble())

        val ax = -Math.sin(p)
        val ay = Math.cos(p) * Math.sin(r)
        val az = Math.cos(p) * Math.cos(r)

        val (mx, my, mz) = when (side) {
            "Top" -> Triple(ax, -ay, -az)
            "Front" -> Triple(az, ay, -ax)
            "Back" -> Triple(-az, ay, ax)
            "Right" -> Triple(ax, az, -ay)
            "Left" -> Triple(ax, -az, ay)
            else -> Triple(ax, ay, az)
        }
        val newPitch = Math.round(Math.toDegrees(Math.asin((-mx).coerceIn(-1.0, 1.0)))).toInt()
        val newRoll = Math.round(Math.toDegrees(Math.atan2(my, mz))).toInt()
        return TiltAngles(newPitch, newRoll, yaw)
    }

    private fun tiltZeroFor(hubId: String, side: String): TiltAngles {
        val key = "$hubId|$side"
        tiltOffsets[key]?.let { return it }
        val saved = getApplication<Application>()
            .getSharedPreferences("moc_prefs", Context.MODE_PRIVATE)
            .getString("tilt_zero_$hubId", null)
        val parts = saved?.split("|")
        val zero = if (parts != null && parts.size == 4 && parts[0] == side) {
            TiltAngles(parts[1].toIntOrNull() ?: 0, parts[2].toIntOrNull() ?: 0, parts[3].toIntOrNull() ?: 0)
        } else {
            TiltAngles(0, 0, 0)
        }
        tiltOffsets[key] = zero
        return zero
    }

    fun setMotorPower(hubId: String, portId: Int, power: Int) {
        val gatt = activeGatts[hubId] ?: return
        val service = gatt.getService(java.util.UUID.fromString(LWP_SERVICE_UUID)) ?: return
        val characteristic =
            service.getCharacteristic(java.util.UUID.fromString(LWP_CHARACTERISTIC_UUID)) ?: return

        val command = byteArrayOf(
            0x08.toByte(),
            0x00.toByte(),
            0x81.toByte(),
            portId.toByte(),
            0x11.toByte(),
            0x51.toByte(),
            0x00.toByte(),
            power.toByte()
        )

        val pendingKey = "${hubId}_$portId"
        pendingMotorPower[pendingKey] = power
        if (writeLwpCommand(gatt, characteristic, command)) return
        viewModelScope.launch {
            repeat(8) { attempt ->
                delay(20)
                if (pendingMotorPower[pendingKey] != power) return@launch
                val liveGatt = activeGatts[hubId] ?: return@launch
                if (writeLwpCommand(liveGatt, characteristic, command)) {
                    return@launch
                }
            }
        }
    }

    private val pendingMotorPower = java.util.concurrent.ConcurrentHashMap<String, Int>()

    private val everPoweredLegoPorts = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    fun setMotorAbsoluteAngle(hubId: String, portIndex: Int, absoluteAngle: Int, speed: Int, maxPowerPercent: Int = 100) {
        val gatt = activeGatts[hubId] ?: return
        val service = gatt.getService(java.util.UUID.fromString(LWP_SERVICE_UUID)) ?: return
        val characteristic =
            service.getCharacteristic(java.util.UUID.fromString(LWP_CHARACTERISTIC_UUID)) ?: return

        val a1 = (absoluteAngle and 0xFF).toByte()
        val a2 = ((absoluteAngle shr 8) and 0xFF).toByte()
        val a3 = ((absoluteAngle shr 16) and 0xFF).toByte()
        val a4 = ((absoluteAngle shr 24) and 0xFF).toByte()

        val speedByte = speed.toByte()
        val maxPower = maxPowerPercent.coerceIn(1, 100).toByte()
        val endState = 126.toByte()
        val useProfile = 3.toByte()

        val command = byteArrayOf(
            0x0E,
            0x00,
            0x81.toByte(),
            portIndex.toByte(),
            0x11,
            0x0D,
            a1, a2, a3, a4,
            speedByte,
            maxPower,
            endState,
            useProfile
        )

        writeLwpCommand(gatt, characteristic, command)
    }

    fun resetServoZero(hubId: String, portIndex: Int) {
        presetEncoder(hubId, portIndex, 0)

        val key = "${hubId}_$portIndex"
        servoOffsets[key] = 0
        saveOffsetsLocally()

        val stateKeyServo = "${hubId}_${portIndex}_servo"
        lastSentPower[stateKeyServo] = 0
        lastSentTime[stateKeyServo] = System.currentTimeMillis()
        hubPositionLevels.update { it + (key to 0) }
        positionSeenAt[key] = System.currentTimeMillis()

    }

    fun canRenameHub(hubId: String): Boolean {
        if (isAdvertisingHubAddress(hubId)) return false
        val gatt = activeGatts[hubId] ?: return false
        return gatt.getService(java.util.UUID.fromString(LWP_SERVICE_UUID)) != null
    }

    fun renameLegoHub(hubId: String, newName: String): Boolean {
        val name = newName.trim()
        val bytes = name.toByteArray(Charsets.UTF_8)
        if (bytes.isEmpty() || bytes.size > 14 || !canRenameHub(hubId)) return false
        val payload = byteArrayOf((5 + bytes.size).toByte(), 0x00, 0x01, 0x01, 0x01) + bytes
        sendRawBluetoothPayload(hubId, payload)
        _connectedHubs.update { hubs -> hubs.map { if (it.id == hubId) it.copy(name = name) else it } }
        val index = activeHubs.indexOfFirst { it.macAddress == hubId }
        if (index != -1) activeHubs[index] = activeHubs[index].copy(name = name)
        return true
    }

    private fun sendRawBluetoothPayload(hubId: String, payload: ByteArray) {
        val gatt = activeGatts[hubId] ?: return
        val service = gatt.getService(java.util.UUID.fromString(LWP_SERVICE_UUID)) ?: return
        val characteristic =
            service.getCharacteristic(java.util.UUID.fromString(LWP_CHARACTERISTIC_UUID)) ?: return
        writeLwpCommand(gatt, characteristic, payload)
    }

    fun fineTuneServo(hubId: String, portIndex: Int, deltaAngle: Int) {
        viewModelScope.launch {
            val stateKey = "${hubId}_${portIndex}_servo"

            val base = lastSentPower[stateKey] ?: readFreshPosition(hubId, portIndex)
            if (base == null) {
                toast(com.draxilmotion.liftarm.R.string.servo_no_position)
                return@launch
            }
            val newAngle = base + deltaAngle
            lastSentPower[stateKey] = newAngle
            lastSentTime[stateKey] = System.currentTimeMillis()
            setMotorAbsoluteAngle(hubId, portIndex, newAngle, 30)
        }
    }

    fun enablePositionTelemetry(hubId: String, portIndex: Int) {
        val payload = byteArrayOf(
            0x0A, 0x00, 0x41, portIndex.toByte(), 0x02,
            0x01, 0x00, 0x00, 0x00, 0x01
        )
        sendRawBluetoothPayload(hubId, payload)
    }

    fun getCurrentRawAngle(hubId: String, portId: String): Int {
        val p = portId.uppercase()
        val portIndex = when {
            p.contains("A") || p == "0" -> 0
            p.contains("B") || p == "1" -> 1
            p.contains("C") || p == "2" -> 2
            p.contains("D") || p == "3" -> 3
            p.contains("E") || p == "4" -> 4
            p.contains("F") || p == "5" -> 5
            else -> portId.toIntOrNull() ?: 0
        }
        return hubPositionLevels.value["${hubId}_$portIndex"] ?: 0
    }

    fun enableTiltTelemetry(hubId: String) {
        val payload = byteArrayOf(
            0x0A, 0x00, 0x41, 0x63.toByte(), 0x00,
            0x01, 0x00, 0x00, 0x00, 0x01
        )
        sendRawBluetoothPayload(hubId, payload)
    }

    fun calibrateTiltZero(hubId: String) {
        val absolute = tiltAbsolute[hubId] ?: return
        val side = tiltSideFor(hubId)
        tiltOffsets["$hubId|$side"] = absolute
        getApplication<Application>()
            .getSharedPreferences("moc_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("tilt_zero_$hubId", "$side|${absolute.pitch}|${absolute.roll}|${absolute.yaw}")
            .apply()

        hubTiltLevels.update { it + (hubId to TiltAngles(0, 0, 0)) }

    }

    private fun writeLwpCommand(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        command: ByteArray
    ): Boolean {
        val ok = writeLwpOnce(gatt, characteristic, command)
        com.draxilmotion.liftarm.util.LiftDiag.count(if (ok) "write_ok" else "write_busy")
        return ok
    }

    private fun writeLwpOnce(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        command: ByteArray
    ): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeCharacteristic(
                    characteristic,
                    command,
                    BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                ) == 0
            } else {
                @Suppress("DEPRECATION")
                characteristic.value = command
                @Suppress("DEPRECATION")
                characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                @Suppress("DEPRECATION")
                gatt.writeCharacteristic(characteristic)
            }
        } catch (e: Exception) {
            false
        }
    }

    companion object {
        const val LWP_SERVICE_UUID = "00001623-1212-efde-1623-785feabcd123"
        const val LWP_CHARACTERISTIC_UUID = "00001624-1212-efde-1623-785feabcd123"

        private val BUWIZZ2_SERVICE_UUIDS = listOf(
            UUID.fromString("4e050000-74fb-4481-88b3-9919b1676e93"),
            UUID.fromString("936e67b1-1999-b388-8144-fb740000054e")
        )
        private val BUWIZZ2_CHAR_UUIDS = listOf(
            UUID.fromString("000092d1-0000-1000-8000-00805f9b34fb"),
            UUID.fromString("4e0592d1-74fb-4481-88b3-9919b1676e93"),
            UUID.fromString("936e67b1-1999-b388-8144-fb7492d1054e")
        )

        private val BUWIZZ3_SERVICE_UUIDS = listOf(
            UUID.fromString("500592d1-74fb-4481-88b3-9919b1676e93"),
            UUID.fromString("936e67b1-1999-b388-8144-fb74d1920550")
        )
        private val BUWIZZ3_CHAR_UUIDS = listOf(
            UUID.fromString("50052901-74fb-4481-88b3-9919b1676e93"),
            UUID.fromString("00002901-0000-1000-8000-00805f9b34fb")
        )

        private val MOULD_KING_SERVICE_UUID = UUID.fromString("0000ffe0-0000-1000-8000-00805f9b34fb")
        private val MOULD_KING_CHAR_UUID = UUID.fromString("0000ffe1-0000-1000-8000-00805f9b34fb")


        private val SBRICK_SERVICE_UUID = UUID.fromString("4dc591b0-857c-41de-b5f1-15abda665b0c")
        private val SBRICK_CHAR_UUID = UUID.fromString("02b8cbcc-0e25-4bda-8790-a15f53e6010f")
    }

    private val executionCache = mutableMapOf<String, Int>()

    fun updateRailSlot(targetKey: String, block: ActiveBlock) {
        val parts = targetKey.split("_")
        if (parts.size != 2) return

        val railIndex = parts[0].toIntOrNull() ?: return
        val slotType = parts[1]

        if (slotType == "trigger") {
            executionCache.entries.removeAll { it.value == railIndex }
            executionCache[block.id] = railIndex
            android.util.Log.e(
                "MocEngine",
                ">>> ЖЕЛЕЗНАЯ ПРИВЯЗКА: Виджет ${block.id} -> Рельса $railIndex"
            )
        }

        _logicRails.update { currentRails ->
            val newList = currentRails.toMutableList()
            if (railIndex in newList.indices) {
                val currentRail = newList[railIndex]
                val updatedRail = when (slotType) {
                    "trigger" -> currentRail.copy(
                        trigger = LogicBlock(
                            id = block.id,
                            type = BlockType.TRIGGER,
                            name = block.name
                        )
                    )

                    "hub" -> currentRail.copy(targetHubId = block.id)
                    "port" -> {
                        val currentPorts = currentRail.targetPorts.toMutableList()
                        val existing = currentPorts.find { it.id == block.id }
                        if (existing != null) currentPorts.remove(existing)
                        else currentPorts.apply {
                            add(
                                PortConfig(
                                    id = block.id,
                                    isReversed = false,
                                    isPfServo = false
                                )
                            ); sortBy { it.id }
                        }

                        currentRail.copy(
                            targetPorts = currentPorts,
                            targetHubId = currentRail.targetHubId ?: (block.data as? String)
                        )
                    }

                    "action" -> currentRail.copy(
                        action = ActionBlock(
                            type = block.id,
                            name = block.name
                        )
                    )

                    else -> currentRail
                }
                newList[railIndex] = updatedRail
            }
            newList
        }
        saveRailsLocally()
    }

    fun togglePortReverse(railIndex: Int, portId: String) {
        _logicRails.update { currentRails ->
            val newList = currentRails.toMutableList()
            if (railIndex in newList.indices) {
                val rail = newList[railIndex]
                val updatedPorts = rail.targetPorts.map {
                    if (it.id == portId) it.copy(isReversed = !it.isReversed) else it
                }
                newList[railIndex] = rail.copy(targetPorts = updatedPorts)
            }
            newList
        }
        saveRailsLocally()
    }

    fun togglePortPfServo(railIndex: Int, portId: String) {
        _logicRails.update { currentRails ->
            val newList = currentRails.toMutableList()
            if (railIndex in newList.indices) {
                val rail = newList[railIndex]
                val updatedPorts = rail.targetPorts.map {
                    if (it.id == portId) it.copy(isPfServo = !it.isPfServo) else it
                }
                newList[railIndex] = rail.copy(targetPorts = updatedPorts)
            }
            newList
        }
        saveRailsLocally()
    }

    fun updateRailActionSettings(railIndex: Int, updatedAction: ActionBlock) {
        _logicRails.update { currentRails ->
            val newList = currentRails.toMutableList()
            if (railIndex in newList.indices) {
                newList[railIndex] = newList[railIndex].copy(action = updatedAction)
            }
            newList
        }
        saveRailsLocally()
    }

    fun findRailIndex(triggerId: String): Int = _logicRails.value.indexOfFirst { it.trigger?.id == triggerId }

    fun configureGamepadControl(triggerId: String, triggerName: String, hubId: String?, portIds: List<String>, actionType: String?) {
        var index = findRailIndex(triggerId)
        if (index < 0) {
            index = _logicRails.value.indexOfFirst { it.trigger == null && it.action == null && it.targetPorts.isEmpty() && it.targetHubId == null }
        }
        if (index < 0) return
        executionCache.entries.removeAll { it.value == index }
        executionCache[triggerId] = index
        _logicRails.update { current ->
            val list = current.toMutableList()
            val old = list[index]
            val newAction = when {
                actionType == null -> null
                old.action?.type == actionType -> old.action
                else -> ActionBlock(type = actionType, name = actionType)
            }
            list[index] = old.copy(
                trigger = LogicBlock(id = triggerId, type = BlockType.TRIGGER, name = triggerName),
                targetHubId = hubId,
                targetPorts = portIds.sorted().map { pid -> old.targetPorts.find { it.id == pid } ?: PortConfig(id = pid) },
                action = newAction
            )
            list
        }
        saveRailsLocally()
    }

    fun removeGamepadControl(triggerId: String) {
        val index = findRailIndex(triggerId)
        if (index >= 0) {
            clearRail(index)
            forceSaveRails()
        }
    }

    fun clearRail(railIndex: Int) {
        executionCache.entries.removeAll { it.value == railIndex }
        _logicRails.update { currentRails ->
            val newList = currentRails.toMutableList()
            if (railIndex in newList.indices) {
                newList[railIndex] = LogicRail()
            }
            newList
        }
        saveRailsLocally()
    }

    fun forceSaveRails() {
        saveRailsLocally()
    }

    fun addWidget(type: RcWidgetType, x: Float = 100f, y: Float = 100f) {
        val newWidget = RcWidget(
            type = type,
            widgetNumber = _placedWidgets.value.count { it.type == type } + 1,
            offsetX = x,
            offsetY = y
        )
        _placedWidgets.value += newWidget
        saveLayoutLocally()
    }

    fun updateWidgetPosition(widgetId: String, x: Float, y: Float) {
        _placedWidgets.update { current ->
            current.map { if (it.id == widgetId) it.copy(offsetX = x, offsetY = y) else it }
        }
    }

    fun persistLayout() {
        saveLayoutLocally()
    }

    fun updateWidgetConfig(widgetId: String, update: (RcWidget) -> RcWidget) {
        _placedWidgets.update { current ->
            current.map { if (it.id == widgetId) update(it) else it }
        }
        saveLayoutLocally()
    }

    fun removeWidget(widgetId: String) {
        _placedWidgets.value = _placedWidgets.value.filterNot { it.id == widgetId }
        saveLayoutLocally()
    }

    fun updateGearboxState(widgetId: String, state: String) {
        val currentStates = _gearboxStates.value.toMutableMap()
        val upperState = state.uppercase()
        currentStates[widgetId] = upperState
        _gearboxStates.value = currentStates

        if (upperState == "D") globalGearboxState = 1f
        else if (upperState == "N") globalGearboxState = 0f
        else if (upperState == "R") globalGearboxState = -1f

    }

    fun shiftGearUp(widgetId: String = "global") {
        val gearbox = _placedWidgets.value.find { it.type == RcWidgetType.GEARBOX }
        val currentMode = gearbox?.gearboxMode ?: "DNR"

        if (currentMode == "DNR") {
            val current = _gearboxStates.value[widgetId] ?: "N"
            val next = when (current) {
                "R" -> "N"
                "N" -> "D"
                else -> "D"
            }
            updateGearboxState(widgetId, next)
        } else {
            val maxGears = gearbox?.gearboxMaxGears ?: 5
            val current = _gearboxStates.value[widgetId]?.toIntOrNull() ?: 1
            if (current < maxGears) {
                updateGearboxState(widgetId, (current + 1).toString())
            }
        }
    }

    fun shiftGearDown(widgetId: String = "global") {
        val gearbox = _placedWidgets.value.find { it.type == RcWidgetType.GEARBOX }
        val currentMode = gearbox?.gearboxMode ?: "DNR"

        if (currentMode == "DNR") {
            val current = _gearboxStates.value[widgetId] ?: "N"
            val next = when (current) {
                "D" -> "N"
                "N" -> "R"
                else -> "R"
            }
            updateGearboxState(widgetId, next)
        } else {
            val current = _gearboxStates.value[widgetId]?.toIntOrNull() ?: 1
            if (current > 1) {
                updateGearboxState(widgetId, (current - 1).toString())
            }
        }
    }

    fun updateGamepadStatus() {
        val pad = android.view.InputDevice.getDeviceIds().toList()
            .mapNotNull { android.view.InputDevice.getDevice(it) }
            .firstOrNull { isRealGamepad(it) }
        val newName = pad?.name ?: ""
        if (newName != gamepadName || _isGamepadConnected.value != (pad != null)) {
            com.draxilmotion.liftarm.util.LiftDiag.log("pad", if (pad != null) "gamepad ready: $newName" else "no gamepad")
        }
        gamepadName = newName
        _isGamepadConnected.value = pad != null
    }

    fun getGamepadTriggerBlocks(): List<ActiveBlock> {
        val axes = listOf(
            ActiveBlock("Controller", "GP_AXIS_LS_Y", "Joy LS Y"),
            ActiveBlock("Controller", "GP_AXIS_LS_X", "Joy LS X"),
            ActiveBlock("Controller", "GP_AXIS_RS_Y", "Joy RS Y"),
            ActiveBlock("Controller", "GP_AXIS_RS_X", "Joy RS X"),
            ActiveBlock("Controller", "GP_AXIS_L2", "Joy L2"),
            ActiveBlock("Controller", "GP_AXIS_R2", "Joy R2")
        )

        val buttons = listOf(
            ActiveBlock("Controller", "GP_BTN_BTN_A", "Button A"),
            ActiveBlock("Controller", "GP_BTN_BTN_B", "Button B"),
            ActiveBlock("Controller", "GP_BTN_BTN_X", "Button X"),
            ActiveBlock("Controller", "GP_BTN_BTN_Y", "Button Y"),
            ActiveBlock("Controller", "GP_BTN_L1", "Button L1"),
            ActiveBlock("Controller", "GP_BTN_R1", "Button R1"),
            ActiveBlock("Controller", "GP_BTN_DPAD_UP", "DPad Up"),
            ActiveBlock("Controller", "GP_BTN_DPAD_DOWN", "DPad Down"),
            ActiveBlock("Controller", "GP_BTN_DPAD_LEFT", "DPad Left"),
            ActiveBlock("Controller", "GP_BTN_DPAD_RIGHT", "DPad Right")
        )

        val pairs = listOf(
            ActiveBlock("Controller", "GP_PAIR_L1R1", "L1 / R1 (left, right)"),
            ActiveBlock("Controller", "GP_PAIR_DPAD_X", "DPad Left / Right"),
            ActiveBlock("Controller", "GP_PAIR_DPAD_Y", "DPad Down / Up"),
            ActiveBlock("Controller", "GP_PAIR_L2R2", "L2 / R2 (brake, gas)")
        )

        return axes + buttons + pairs
    }

    fun processWidgetInput(baseWidgetId: String, subId: String, inputValue: Float) {
        try {
            var activeRails = mutableListOf<LogicRail>()
            val targetTriggerId = if (subId.isNotEmpty()) "${baseWidgetId}_$subId" else baseWidgetId

            val cacheKey = if (executionCache.containsKey(targetTriggerId)) targetTriggerId else baseWidgetId
            val cachedRailIndex = executionCache[cacheKey]
            if (cachedRailIndex != null) {
                val cachedRail = _logicRails.value.getOrNull(cachedRailIndex)

                if (cachedRail != null && cachedRail.targetHubId != null &&
                    cachedRail.trigger?.id.equals(cacheKey, ignoreCase = true)) {
                    activeRails.add(cachedRail)
                }
            }

            val widgetIndex = _placedWidgets.value.indexOfFirst { it.id == baseWidgetId }
            val widgetOpt = _placedWidgets.value.getOrNull(widgetIndex)
            val widgetNameOpt = widgetOpt?.let { "${it.type.name}_${it.widgetNumber}" }

            if (activeRails.isEmpty()) {
                activeRails.addAll(_logicRails.value.filter { rail ->
                    val tId = rail.trigger?.id ?: return@filter false

                    if (tId.equals(baseWidgetId, ignoreCase = true)) return@filter true
                    if (subId.isNotEmpty() && tId.equals(targetTriggerId, ignoreCase = true)) return@filter true
                    if (widgetNameOpt != null) {
                        if (tId.equals(widgetNameOpt, ignoreCase = true)) return@filter true
                        if (subId.isNotEmpty() && tId.equals("${widgetNameOpt}_$subId", ignoreCase = true)) return@filter true
                        if (tId.startsWith(widgetNameOpt, ignoreCase = true)) {
                            if (subId.isNotEmpty()) return@filter tId.endsWith(subId, ignoreCase = true)
                            return@filter true
                        }
                    }
                    false
                })
            }

            val dnrTriggerId = "${baseWidgetId}_DNR"
            _logicRails.value.forEach { rail ->
                if (rail.trigger?.id.equals(dnrTriggerId, ignoreCase = true) && activeRails.none { it === rail }) {
                    activeRails.add(rail)
                }
            }

            if (activeRails.isEmpty()) return

            val safeInput = if (Math.abs(inputValue) < 0.01f) 0f else inputValue

            viewModelScope.launch {
                activeRails.forEach { rail ->
                    if (rail.action?.type?.lowercase()?.contains("emergency") == true) {
                        if (Math.abs(safeInput) > 0.5f) emergencyStop()
                        return@forEach
                    }
                    val rawHubId = rail.targetHubId ?: return@forEach
                    val hubId = if (rawHubId.contains(":")) rawHubId else _connectedHubs.value.firstOrNull()?.id ?: return@forEach

                    val action = rail.action ?: return@forEach
                    val ports = rail.targetPorts
                    val actType = action.type.lowercase()

                    if (ports.isEmpty() && !actType.contains("tilt") && !actType.contains("battery")) return@forEach

                    val rawSpeed = if (action.speedLimit <= 0) 100 else action.speedLimit

                    try {
                        when {
                            actType.contains("timer") && actType.contains("rotate") -> {
                                if (safeInput > 0.5f) {
                                    viewModelScope.launch {
                                        val baseSpeed = rawSpeed.toFloat()
                                        ports.forEach { portConfig ->
                                            val finalSpeed = if (portConfig.isReversed) -baseSpeed else baseSpeed

                                            val clampedSpeed = finalSpeed.toInt().coerceIn(-100, 100)
                                            sendMotorCommand(hubId, portConfig.id, clampedSpeed)
                                            delay(40)
                                        }
                                        delay((action.timeLimit * 1000L).toLong())
                                        ports.forEach { portConfig ->
                                            sendMotorCommand(hubId, portConfig.id, 0)
                                            delay(40)
                                        }
                                    }
                                }
                            }

                            actType.contains("rotate") || actType.contains("speed") || actType.contains("motor") -> {
                                val isLeftPedal = subId.uppercase() == "LEFT" || subId.uppercase() == "BRAKE"

                                val isDnrRail = rail.trigger?.id?.endsWith("_DNR", ignoreCase = true) == true
                                if (isDnrRail && isLeftPedal) {
                                    if (safeInput != 0f) dnrBrakeHeld.add(rail.id) else dnrBrakeHeld.remove(rail.id)
                                }
                                val baseInput = when {
                                    isDnrRail && (isLeftPedal || dnrBrakeHeld.contains(rail.id)) -> 0f
                                    isDnrRail -> Math.abs(safeInput)

                                    isLeftPedal -> -Math.abs(safeInput)
                                    else -> safeInput
                                }

                                ports.forEach { portConfig ->
                                    val gearbox = _placedWidgets.value.find { it.type == RcWidgetType.GEARBOX }
                                    val currentGear = _gearboxStates.value.values.firstOrNull() ?: "D"

                                    val gearMultiplier = if (gearbox?.gearboxMode == "NUMERIC") {
                                        val current = currentGear.toIntOrNull() ?: 1
                                        val max = gearbox.gearboxMaxGears.coerceAtLeast(1)
                                        current.toFloat() / max.toFloat()
                                    } else if (!isDnrRail) {
                                        1f
                                    } else {
                                        when (currentGear) {
                                            "N" -> 0f
                                            "R" -> -1f
                                            else -> 1f
                                        }
                                    }

                                    if (gearMultiplier == 0f && gearbox?.gearboxMode != "NUMERIC") {
                                        driveMotor(hubId, portConfig.id, 0, action.accelTime, action.decelTime)
                                        return@forEach
                                    }

                                    val finalTargetSpeed = (baseInput * rawSpeed * gearMultiplier)
                                    val filteredSpeed = if (portConfig.isPfServo) applyPfServoMath(finalTargetSpeed) else finalTargetSpeed

                                    val finalSpeed = (if (portConfig.isReversed) -filteredSpeed else filteredSpeed).toInt()

                                    val clampedSpeed = finalSpeed.coerceIn(-100, 100)

                                    val cruiseKey = "$hubId/${portConfig.id.uppercase()}"
                                    val cruiseSpeed = cruiseSpeeds[cruiseKey]
                                    if (cruiseSpeed != null) {
                                        if (safeInput == 0f) {
                                            driveMotor(hubId, portConfig.id, cruiseSpeed, action.accelTime, action.decelTime)
                                            return@forEach
                                        }
                                        if ((clampedSpeed > 0 && cruiseSpeed < 0) || (clampedSpeed < 0 && cruiseSpeed > 0)) {
                                            cruiseSpeeds.remove(cruiseKey)
                                        }
                                    }
                                    driveMotor(hubId, portConfig.id, clampedSpeed, action.accelTime, action.decelTime)
                                }
                            }

                            actType.contains("cruise") -> {
                                val previousCruise = lastStepInput[rail.id] ?: 0f
                                lastStepInput[rail.id] = safeInput
                                if (!(safeInput > 0.5f && previousCruise <= 0.5f)) return@forEach
                                val wasOn = ports.any { cruiseSpeeds.containsKey("$hubId/${it.id.uppercase()}") }
                                if (wasOn) {
                                    ports.forEach { portConfig ->
                                        cruiseSpeeds.remove("$hubId/${portConfig.id.uppercase()}")
                                        sendMotorCommand(hubId, portConfig.id, 0)
                                    }
                                } else {
                                    ports.forEach { portConfig ->
                                        val key = "$hubId/${portConfig.id.uppercase()}"
                                        val speedNow = lastMotorSpeed[key] ?: 0
                                        if (speedNow != 0) cruiseSpeeds[key] = speedNow
                                    }
                                }
                            }

                            actType.contains("step") -> {
                                val previousInput = lastStepInput[rail.id] ?: 0f
                                lastStepInput[rail.id] = safeInput
                                val direction = when {
                                    safeInput > 0.5f && previousInput <= 0.5f -> 1
                                    safeInput < -0.5f && previousInput >= -0.5f -> -1
                                    else -> 0
                                }
                                if (direction == 0) return@forEach
                                if (!hubHasPositionFeedback(hubId)) return@forEach
                                val count = action.stepCount.coerceIn(2, 8)
                                val current = stepPositions[rail.id] ?: 0
                                val next = if (action.stepWrap) {
                                    (((current + direction) % count) + count) % count
                                } else {
                                    (current + direction).coerceIn(0, count - 1)
                                }
                                if (next == current) return@forEach
                                stepPositions[rail.id] = next
                                val stepTarget = next * action.stepAngle
                                ports.forEach { portConfig ->
                                    val p = portConfig.id.uppercase()
                                    val portIndex = when {
                                        p.contains("A") -> 0; p.contains("B") -> 1; p.contains("C") -> 2; p.contains("D") -> 3; p.contains("E") -> 4; p.contains("F") -> 5; else -> 0
                                    }
                                    val offset = servoOffsets["${hubId}_$portIndex"] ?: 0
                                    val finalAngle = (if (portConfig.isReversed) -stepTarget else stepTarget) + offset
                                    sendServoCommand(hubId, portConfig.id, finalAngle, rawSpeed.coerceIn(0, 100), action.servoPower)
                                    delay(40)
                                }
                            }

                            actType.contains("servo") || actType.contains("steer") -> {
                                val maxAbsoluteAngle = action.servoAngle * action.servoRotations
                                val targetAngle = (maxAbsoluteAngle * safeInput).toInt()

                                if (isAdvertisingHubAddress(hubId)) {
                                    val percent = (safeInput * 100f).toInt().coerceIn(-100, 100)
                                    ports.forEach { portConfig ->
                                        val signed = if (portConfig.isReversed) -percent else percent
                                        val key = "$hubId/${portConfig.id}"
                                        if (mk4LastSteer[key] != signed) {
                                            mk4LastSteer[key] = signed
                                        }
                                        sendMotorCommand(hubId, portConfig.id, signed)
                                    }
                                    return@forEach
                                }

                                if (action.holdPosition) {
                                    holdInputs[rail.id] = safeInput
                                    if (railHoldJobs[rail.id]?.isActive != true) {
                                        railHoldJobs[rail.id] = viewModelScope.launch {
                                            var heldAngle = holdAngles[rail.id] ?: 0f
                                            while (isActive) {
                                                val heldInput = holdInputs[rail.id] ?: 0f
                                                if (heldInput == 0f) break
                                                val maxAngle = (action.servoAngle * action.servoRotations).toFloat()
                                                val perSecond = maxAngle * (rawSpeed / 100f)
                                                heldAngle = (heldAngle + heldInput * perSecond * 0.05f).coerceIn(-maxAngle, maxAngle)
                                                holdAngles[rail.id] = heldAngle
                                                ports.forEach { portConfig ->
                                                    val hp = portConfig.id.uppercase()
                                                    val holdPortIndex = when {
                                                        hp.contains("A") -> 0; hp.contains("B") -> 1; hp.contains("C") -> 2; hp.contains("D") -> 3; hp.contains("E") -> 4; hp.contains("F") -> 5; else -> 0
                                                    }
                                                    val holdOffset = servoOffsets["${hubId}_$holdPortIndex"] ?: 0
                                                    val holdTarget = heldAngle.toInt()
                                                    val holdFinal = (if (portConfig.isReversed) -holdTarget else holdTarget) + holdOffset
                                                    sendServoCommand(hubId, portConfig.id, holdFinal, rawSpeed.coerceIn(0, 100), action.servoPower)
                                                }
                                                updateTurnSignal(hubId, heldAngle.toInt())
                                                delay(50)
                                            }
                                        }
                                    }
                                    return@forEach
                                }

                                ports.forEach { portConfig ->
                                    val p = portConfig.id.uppercase()
                                    val portIndex = when {
                                        p.contains("A") -> 0; p.contains("B") -> 1; p.contains("C") -> 2; p.contains("D") -> 3; p.contains("E") -> 4; p.contains("F") -> 5; else -> 0
                                    }
                                    val offset = servoOffsets["${hubId}_$portIndex"] ?: 0
                                    val finalAngle = (if (portConfig.isReversed) -targetAngle else targetAngle) + offset
                                    val clampedSpeed = rawSpeed.coerceIn(0, 100)

                                    sendServoCommand(hubId, portConfig.id, finalAngle, clampedSpeed, action.servoPower)
                                    updateTurnSignal(hubId, targetAngle)
                                    delay(40)
                                }
                            }

                            actType.contains("light") || actType.contains("led") -> {
                                if (action.ledToggle) {
                                    val previousLed = lastStepInput[rail.id] ?: 0f
                                    lastStepInput[rail.id] = safeInput
                                    if (!(safeInput > 0.5f && previousLed <= 0.5f)) return@forEach
                                    ledToggleStates[rail.id] = !(ledToggleStates[rail.id] ?: false)
                                }
                                val isOn = if (action.ledToggle) (ledToggleStates[rail.id] ?: false) else safeInput > 0f
                                val isBlink = action.ledIsBlink
                                val delayMs = (action.ledBlinkFreq * 1000f).toLong().coerceIn(100L, 10000L)

                                ports.forEach { portConfig ->
                                    val jobKey = "${hubId}_${portConfig.id}"
                                    lightJobs[jobKey]?.cancel()

                                    if (isOn) {
                                        if (isBlink) {
                                            lightJobs[jobKey] = viewModelScope.launch {
                                                while(isActive) {
                                                    sendMotorCommand(hubId, portConfig.id, 100)
                                                    delay(delayMs)
                                                    sendMotorCommand(hubId, portConfig.id, 0)
                                                    delay(delayMs)
                                                }
                                            }
                                        } else {
                                            sendMotorCommand(hubId, portConfig.id, 100)
                                        }
                                    } else {
                                        sendMotorCommand(hubId, portConfig.id, 0)
                                    }
                                }
                            }

                            actType.contains("shift") -> {
                                if (safeInput > 0.5f) {
                                    if (actType.contains("up")) shiftGearUp()
                                    else if (actType.contains("down")) shiftGearDown()
                                }
                            }

                            actType.contains("buwizz") && actType.contains("power") -> {
                                val widget = _placedWidgets.value.find { it.id == baseWidgetId }
                                val mode = widget?.buwizzMode ?: "Normal"
                                val hubId = if (rawHubId.contains(":")) rawHubId else _connectedHubs.value.firstOrNull()?.id ?: return@forEach
                                val targetHub = _connectedHubs.value.find { it.id == hubId }
                                val model = targetHub?.hubModel?.lowercase() ?: ""
                                sendBuWizzPowerMode(hubId, mode, model.contains("buwizz_3"))
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("MocEngine", "Error executing action", e)
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("MocEngine", "Crash in logic evaluator", e)
        }
    }

    private val trailingMotorJobs: MutableMap<String, Job> = java.util.concurrent.ConcurrentHashMap()
    private val rampJobs: MutableMap<String, Job> = java.util.concurrent.ConcurrentHashMap()
    private val rampTargets: MutableMap<String, Triple<Int, Float, Float>> = java.util.concurrent.ConcurrentHashMap()
    private val rampLevels: MutableMap<String, Float> = java.util.concurrent.ConcurrentHashMap()

    private fun driveMotor(hubId: String, portId: String, target: Int, accelTime: Float, decelTime: Float) {
        val key = "$hubId/${portId.uppercase()}"
        if (accelTime <= 0f && decelTime <= 0f) {
            rampJobs.remove(key)?.cancel()
            rampTargets.remove(key)
            rampLevels.remove(key)
            sendMotorCommand(hubId, portId, target)
            return
        }
        rampTargets[key] = Triple(target, accelTime, decelTime)
        if (rampJobs[key]?.isActive == true) return
        rampJobs[key] = viewModelScope.launch {
            val last = lastMotorSpeed[key] ?: 0
            var current = rampLevels[key]?.takeIf { kotlin.math.round(it).toInt() == last } ?: last.toFloat()
            while (isActive) {
                val (goal, accel, decel) = rampTargets[key] ?: break
                val g = goal.toFloat()
                if (current == g) break
                val crossing = current != 0f && g != 0f && (current > 0f) != (g > 0f)
                val speedingUp = !crossing && kotlin.math.abs(g) > kotlin.math.abs(current)
                val time = if (speedingUp) accel else decel
                val step = if (time <= 0f) 200f else 100f * RAMP_TICK_MS / (time * 1000f)
                val aim = if (crossing) 0f else g
                current = if (current < aim) minOf(current + step, aim) else maxOf(current - step, aim)
                rampLevels[key] = current
                sendMotorCommand(hubId, portId, kotlin.math.round(current).toInt())
                if (current == g) break
                delay(RAMP_TICK_MS)
            }
            rampJobs.remove(key)
        }
    }

    private fun sendMotorCommand(hubId: String, portId: String, speed: Int) {
        lastMotorSpeed["$hubId/${portId.uppercase()}"] = speed
        val speedKey = "$hubId/${portId.uppercase()}"
        if (_commandedSpeeds.value[speedKey] != speed) _commandedSpeeds.update { it + (speedKey to speed) }
        val targetHub = _connectedHubs.value.find { it.id == hubId }
        val model = targetHub?.hubModel?.lowercase() ?: ""

        if (model.contains("buwizz") || model == "mould_king" || model.startsWith("sbrick")) {
            val portMap = hubPortSpeeds.getOrPut(hubId) { java.util.concurrent.ConcurrentHashMap() }
            portMap[portId.uppercase()] = speed.toFloat()
        }

        when (model) {
            "buwizz_3" -> sendBuWizz3MotorCommand(hubId)
            "buwizz_2" -> sendBuWizz2MotorCommand(hubId)
            "mould_king" -> sendMouldKingMotorCommand(hubId)
            "sbrick", "sbrick_plus" -> sendSBrickMotorCommand(hubId)
            else -> {
                val p = portId.uppercase()
                val portIndex = when {
                    p.contains("A") || p == "0" -> 0
                    p.contains("B") || p == "1" -> 1
                    p.contains("C") || p == "2" -> 2
                    p.contains("D") || p == "3" -> 3
                    p.contains("E") || p == "4" -> 4
                    p.contains("F") || p == "5" -> 5
                    else -> {
                        android.util.Log.e("MocEngine", "Invalid port mapping for ID: $portId")
                        return
                    }
                }

                val stateKey = "${hubId}_${portIndex}"
                val currentTime = System.currentTimeMillis()
                val lastPower = lastSentPower[stateKey]
                val lastTime = lastSentTime[stateKey] ?: 0L

                if (speed == lastPower) {
                    trailingMotorJobs.remove(stateKey)?.cancel()
                    return
                }
                if (speed != 0 && currentTime - lastTime < 50) {
                    trailingMotorJobs.remove(stateKey)?.cancel()
                    trailingMotorJobs[stateKey] = viewModelScope.launch {
                        delay(50 - (currentTime - lastTime) + 5)
                        trailingMotorJobs.remove(stateKey)
                        com.draxilmotion.liftarm.util.LiftDiag.count("motor_trailing")
                        sendMotorCommand(hubId, portId, speed)
                    }
                    return
                }
                trailingMotorJobs.remove(stateKey)?.cancel()
                com.draxilmotion.liftarm.util.LiftDiag.count("motor_cmd")

                lastSentPower[stateKey] = speed
                lastSentTime[stateKey] = currentTime
                if (speed != 0) everPoweredLegoPorts.add(stateKey)

                setMotorPower(hubId, portIndex, speed)
            }
        }
    }

    private fun hasBuWizz3Service(gatt: BluetoothGatt): Boolean =
        BUWIZZ3_SERVICE_UUIDS.any { gatt.getService(it) != null }

    private fun hasBuWizz2Service(gatt: BluetoothGatt): Boolean =
        BUWIZZ2_SERVICE_UUIDS.any { gatt.getService(it) != null }

    private fun findBuWizzCharacteristic(gatt: BluetoothGatt, isBuWizz3: Boolean): BluetoothGattCharacteristic? {
        val serviceIds = if (isBuWizz3) BUWIZZ3_SERVICE_UUIDS else BUWIZZ2_SERVICE_UUIDS
        val charIds = if (isBuWizz3) BUWIZZ3_CHAR_UUIDS else BUWIZZ2_CHAR_UUIDS
        val service = serviceIds.firstNotNullOfOrNull { gatt.getService(it) }
        if (service == null) {
            android.util.Log.e("MocEngine", "BuWizz service not found on ${gatt.device.address}. Services: ${gatt.services.map { it.uuid }}")
            return null
        }
        charIds.forEach { id -> service.getCharacteristic(id)?.let { return it } }
        val writable = service.characteristics.firstOrNull {
            (it.properties and BluetoothGattCharacteristic.PROPERTY_WRITE) != 0 ||
                (it.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0
        }
        return writable
    }

    private fun sendBuWizz2MotorCommand(mac: String) {
        val gatt = activeGatts[mac] ?: return
        val portMap = hubPortSpeeds[mac] ?: return

        val portA = ((portMap["A"] ?: 0f) * 1.27f).toInt().coerceIn(-127, 127).toByte()
        val portB = ((portMap["B"] ?: 0f) * 1.27f).toInt().coerceIn(-127, 127).toByte()
        val portC = ((portMap["C"] ?: 0f) * 1.27f).toInt().coerceIn(-127, 127).toByte()
        val portD = ((portMap["D"] ?: 0f) * 1.27f).toInt().coerceIn(-127, 127).toByte()

        val payload = byteArrayOf(0x10.toByte(), portA, portB, portC, portD, 0x00.toByte())

        val char = findBuWizzCharacteristic(gatt, isBuWizz3 = false)
        if (char != null) {
            writeBleCharacteristicRaw(gatt, char, payload)
        }
    }

    private fun sendBuWizz3MotorCommand(mac: String) {
        val gatt = activeGatts[mac] ?: return
        val portMap = hubPortSpeeds[mac] ?: return

        val p1 = ((portMap["A"] ?: 0f) * 1.27f).toInt().coerceIn(-127, 127).toByte()
        val p2 = ((portMap["B"] ?: 0f) * 1.27f).toInt().coerceIn(-127, 127).toByte()
        val p3 = ((portMap["C"] ?: 0f) * 1.27f).toInt().coerceIn(-127, 127).toByte()
        val p4 = ((portMap["D"] ?: 0f) * 1.27f).toInt().coerceIn(-127, 127).toByte()
        val p5 = ((portMap["E"] ?: 0f) * 1.27f).toInt().coerceIn(-127, 127).toByte()
        val p6 = ((portMap["F"] ?: 0f) * 1.27f).toInt().coerceIn(-127, 127).toByte()

        val payload = byteArrayOf(0x30.toByte(), p1, p2, p3, p4, p5, p6, 0x00.toByte())

        val char = findBuWizzCharacteristic(gatt, isBuWizz3 = true)

        if (char != null) {
            writeBleCharacteristicRaw(gatt, char, payload)
        }
    }

    private val sbrickPlusMacs: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()
    private val sbrickKeepAliveJobs: MutableMap<String, Job> = java.util.concurrent.ConcurrentHashMap()
    private val sbrickLastWrite: MutableMap<String, Long> = java.util.concurrent.ConcurrentHashMap()
    private val sbrickLastPayload: MutableMap<String, ByteArray> = java.util.concurrent.ConcurrentHashMap()

    private fun sbrickChannel(port: String): Int = when (port.uppercase()) {
        "A" -> 0
        "C" -> 1
        "B" -> 2
        "D" -> 3
        else -> -1
    }

    private fun buildSBrickDrivePayload(mac: String): ByteArray {
        val speeds = IntArray(4)
        hubPortSpeeds[mac]?.forEach { (port, speed) ->
            val channel = sbrickChannel(port)
            if (channel in 0..3) speeds[channel] = speed.toInt().coerceIn(-100, 100)
        }
        val payload = ByteArray(13)
        payload[0] = 0x01.toByte()
        for (channel in 0..3) {
            val s = speeds[channel]
            payload[1 + channel * 3] = channel.toByte()
            payload[2 + channel * 3] = (if (s < 0) 1 else 0).toByte()
            payload[3 + channel * 3] = (Math.abs(s) * 255 / 100).toByte()
        }
        return payload
    }

    private fun sbrickIsMoving(payload: ByteArray): Boolean = (0..3).any { payload[3 + it * 3].toInt() != 0 }

    private fun writeSBrick(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, payload: ByteArray) {
        val writeType = if ((characteristic.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) {
            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        } else {
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(characteristic, payload, writeType)
        } else {
            @Suppress("DEPRECATION")
            characteristic.value = payload
            @Suppress("DEPRECATION")
            characteristic.writeType = writeType
            @Suppress("DEPRECATION")
            gatt.writeCharacteristic(characteristic)
        }
    }

    private fun sendSBrickMotorCommand(mac: String) {
        val gatt = activeGatts[mac] ?: return
        val characteristic = gatt.getService(SBRICK_SERVICE_UUID)?.getCharacteristic(SBRICK_CHAR_UUID) ?: return
        val payload = buildSBrickDrivePayload(mac)
        val moving = sbrickIsMoving(payload)
        val now = System.currentTimeMillis()
        val lastPayload = sbrickLastPayload[mac]
        val changed = lastPayload == null || !lastPayload.contentEquals(payload)

        if (changed && (!moving || now - (sbrickLastWrite[mac] ?: 0L) >= 30L)) {
            writeSBrick(gatt, characteristic, payload)
            sbrickLastWrite[mac] = now
            sbrickLastPayload[mac] = payload
        }
        if (moving) startSBrickKeepAlive(mac)
    }

    private fun startSBrickKeepAlive(mac: String) {
        if (sbrickKeepAliveJobs[mac]?.isActive == true) return
        sbrickKeepAliveJobs[mac] = viewModelScope.launch {
            while (isActive) {
                delay(250)
                val gatt = activeGatts[mac] ?: break
                val characteristic = gatt.getService(SBRICK_SERVICE_UUID)?.getCharacteristic(SBRICK_CHAR_UUID) ?: break
                val payload = buildSBrickDrivePayload(mac)
                if (!sbrickIsMoving(payload)) break
                writeSBrick(gatt, characteristic, payload)
                sbrickLastWrite[mac] = System.currentTimeMillis()
                sbrickLastPayload[mac] = payload
            }
        }
    }

    private fun sendBuWizzPowerMode(mac: String, mode: String, isBuWizz3: Boolean) {
        val gatt = activeGatts[mac] ?: return
        val levelByte: Byte = when (mode) {
            "Slow" -> 0x01.toByte()
            "Normal" -> 0x02.toByte()
            "Fast" -> 0x03.toByte()
            "Ludicrous" -> 0x04.toByte()
            else -> 0x02.toByte()
        }
        if (!isBuWizz3) {
            val char = findBuWizzCharacteristic(gatt, isBuWizz3 = false)
            if (char != null) {
                writeBleCharacteristicRaw(gatt, char, byteArrayOf(0x11.toByte(), levelByte))
            }
        }
    }

    private fun writeBleCharacteristicRaw(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        command: ByteArray
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(
                characteristic,
                command,
                BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            )
        } else {
            @Suppress("DEPRECATION")
            characteristic.value = command
            @Suppress("DEPRECATION")
            characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            @Suppress("DEPRECATION")
            gatt.writeCharacteristic(characteristic)
        }
    }

    private fun sendMouldKingMotorCommand(mac: String) {
        if (isAdvertisingHubAddress(mac)) {
            val ports = hubPortSpeeds[mac] ?: return
            mouldKing4.setChannels(
                listOf("A", "B", "C", "D", "E", "F").map { (ports[it] ?: 0f).toInt() }.toIntArray()
            )
            return
        }
        val gatt = activeGatts[mac] ?: return
        val portMap = hubPortSpeeds[mac] ?: return

        fun mapSpeed(speed: Float): Byte {
            return ((speed * 1.27f) + 128).toInt().coerceIn(0, 255).toByte()
        }

        val portA = mapSpeed(portMap["A"] ?: 0f)
        val portB = mapSpeed(portMap["B"] ?: 0f)
        val portC = mapSpeed(portMap["C"] ?: 0f)
        val portD = mapSpeed(portMap["D"] ?: 0f)

        val payload = byteArrayOf(0x6D.toByte(), 0x7B.toByte(), 0xA7.toByte(), portA, portB, portC, portD, 0x92.toByte())

        val service = gatt.getService(MOULD_KING_SERVICE_UUID)
        val char = service?.getCharacteristic(MOULD_KING_CHAR_UUID)
        if (char != null) {
            writeBleCharacteristicRaw(gatt, char, payload)
        }
    }

    private fun sendServoCommand(hubId: String, portId: String, angle: Int, speedLimit: Int, maxPower: Int = 100) {
        val p = portId.uppercase()
        val portIndex = when {
            p.contains("A") || p == "0" -> 0
            p.contains("B") || p == "1" -> 1
            p.contains("C") || p == "2" -> 2
            p.contains("D") || p == "3" -> 3
            p.contains("E") || p == "4" -> 4
            p.contains("F") || p == "5" -> 5
            else -> {
                android.util.Log.e("MocEngine", "Invalid port mapping for ID: $portId")
                return
            }
        }
        val stateKey = "${hubId}_${portIndex}_servo"

        val currentTime = System.currentTimeMillis()
        val lastAngle = lastSentPower[stateKey]
        val lastTime = lastSentTime[stateKey] ?: 0L

        if (angle == lastAngle) {
            pendingServoJobs.remove(stateKey)?.cancel()
            return
        }

        val relative = angle - (servoOffsets["${hubId}_$portIndex"] ?: 0)
        if (relative != 0 && currentTime - lastTime < 50) {
            pendingServoJobs[stateKey]?.cancel()
            pendingServoJobs[stateKey] = viewModelScope.launch {
                delay(60)
                pendingServoJobs.remove(stateKey)
                sendServoCommand(hubId, portId, angle, speedLimit, maxPower)
            }
            return
        }
        pendingServoJobs.remove(stateKey)?.cancel()

        lastSentPower[stateKey] = angle
        lastSentTime[stateKey] = currentTime

        setMotorAbsoluteAngle(hubId, portIndex, angle, speedLimit, maxPower)
    }

    private var blinkerJobs = mutableMapOf<String, kotlinx.coroutines.Job>()

    fun updateTurnSignal(hubId: String, steeringAngle: Int) {
        val isTurning = Math.abs(steeringAngle) > 30

        if (isTurning && !blinkerJobs.containsKey(hubId)) {
            blinkerJobs[hubId] = viewModelScope.launch {
                while (isActive) {
                    sendHubLedColor(hubId, 7)
                    kotlinx.coroutines.delay(400)
                    sendHubLedColor(hubId, 0)
                    kotlinx.coroutines.delay(400)
                }
            }
        } else if (!isTurning && blinkerJobs.containsKey(hubId)) {
            blinkerJobs[hubId]?.cancel()
            blinkerJobs.remove(hubId)
            sendHubLedColor(hubId, 5)
        }
    }

    fun sendHubLedColor(hubId: String, colorCode: Int) {
        val portId = 0x32
        val portCode = portId.toByte()
        val payload = byteArrayOf(
            0x08, 0x00, 0x81.toByte(), portCode, 0x11, 0x51, 0x00, colorCode.toByte()
        )
        sendRawBluetoothPayload(hubId, payload)
    }

    fun getLpf2ActuatorName(deviceId: Int): String {
        return when (deviceId) {
            8 -> "LED Light"
            37 -> "Train Motor"
            38 -> "M-Motor"
            39 -> "L-Motor (Basic)"
            40 -> "XL-Motor (Basic)"
            46 -> "L-Angular Motor"
            47 -> "XL-Angular Motor"
            48 -> "M-Angular Motor"
            65 -> "S-Angular Motor"
            75 -> "SPIKE M-Motor"
            76 -> "SPIKE L-Motor"
            else -> "Motor / Output"
        }
    }

    fun getHubImageRes(model: String?, name: String? = null): Int {
        val m = model ?: ""
        val n = name ?: ""
        return when {
            m.equals("mould_king", ignoreCase = true) || n.contains("Mould King", ignoreCase = true) ->
                if (n.contains("6.0")) com.draxilmotion.liftarm.R.drawable.hub_mouldking_6
                else com.draxilmotion.liftarm.R.drawable.hub_mouldking_4
            m.equals("buwizz_3", ignoreCase = true) -> com.draxilmotion.liftarm.R.drawable.hub_buwizz_3
            m.contains("buwizz", ignoreCase = true) -> com.draxilmotion.liftarm.R.drawable.hub_buwizz_2
            m.equals("sbrick_plus", ignoreCase = true) -> com.draxilmotion.liftarm.R.drawable.hub_sbrick_plus
            m.contains("sbrick", ignoreCase = true) -> com.draxilmotion.liftarm.R.drawable.hub_sbrick
            m.contains("Technic", ignoreCase = true) -> com.draxilmotion.liftarm.R.drawable.hub_technic
            m.contains("City", ignoreCase = true) -> com.draxilmotion.liftarm.R.drawable.hub_city
            m.contains("Move", ignoreCase = true) -> com.draxilmotion.liftarm.R.drawable.hub_move
            m.contains("Essential", ignoreCase = true) -> com.draxilmotion.liftarm.R.drawable.hub_essential
            m.contains("Inventor", ignoreCase = true) || m.contains("Prime", ignoreCase = true) -> com.draxilmotion.liftarm.R.drawable.hub_inventor
            else -> com.draxilmotion.liftarm.R.drawable.hub_technic
        }
    }

    fun getLpf2ActuatorDrawable(deviceId: Int?): Int? {
        return when (deviceId) {
            8 -> com.draxilmotion.liftarm.R.drawable.led_light
            37 -> com.draxilmotion.liftarm.R.drawable.render_motor_pf_m
            38 -> com.draxilmotion.liftarm.R.drawable.render_motor_pf_m
            39, 40, 46, 47, 76 -> com.draxilmotion.liftarm.R.drawable.render_motor_c_l
            48, 75 -> com.draxilmotion.liftarm.R.drawable.render_motor_spike_m
            65 -> com.draxilmotion.liftarm.R.drawable.render_motor_spike_s
            else -> null
        }
    }

    private fun applyPfServoMath(rawSpeed: Float): Float {
        if (kotlin.math.abs(rawSpeed) < 5f) return 0f
        val sign = if (rawSpeed > 0) 1f else -1f
        val absSpeed = kotlin.math.abs(rawSpeed)

        val stepSize = 100f / 7f
        val step = (absSpeed / stepSize).toInt().coerceIn(1, 7)
        return sign * (step * stepSize)
    }

    fun testMotor(macAddress: String, portName: String, speed: Int) {

        if (isAdvertisingHubAddress(macAddress)) {
            val channel = when (portName.uppercase()) {
                "A" -> 0
                "B" -> 1
                "C" -> 2
                "D" -> 3
                "E" -> 4
                "F" -> 5
                else -> return
            }
            mouldKing4.setChannel(channel, speed)
            return
        }

        val gatt = activeGatts[macAddress] ?: return
        val portId = when (portName.uppercase()) {
            "A" -> 0x00.toByte()
            "B" -> 0x01.toByte()
            "C" -> 0x02.toByte()
            "D" -> 0x03.toByte()
            else -> return
        }

        val payload = byteArrayOf(
            0x08,
            0x00,
            0x81.toByte(),
            portId,
            0x11,
            0x51,
            0x00,
            speed.toByte()
        )

        val serviceUuid = java.util.UUID.fromString(LWP_SERVICE_UUID)
        val charUuid = java.util.UUID.fromString(LWP_CHARACTERISTIC_UUID)

        val service = gatt.getService(serviceUuid) ?: return
        val characteristic = service.getCharacteristic(charUuid) ?: return

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(
                characteristic,
                payload,
                android.bluetooth.BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            )
        } else {
            @Suppress("DEPRECATION")
            characteristic.value = payload
            @Suppress("DEPRECATION")
            characteristic.writeType = android.bluetooth.BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            @Suppress("DEPRECATION")
            gatt.writeCharacteristic(characteristic)
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopScan()
        mouldKing4Watcher?.cancel()
        mouldKing4.shutdown()
        activeGatts.values.forEach {
            try {
                it.disconnect()
                Thread.sleep(50)
                it.close()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        activeGatts.clear()
    }
}
