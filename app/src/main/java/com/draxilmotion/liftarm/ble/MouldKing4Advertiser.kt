package com.draxilmotion.liftarm.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertisingSet
import android.bluetooth.le.AdvertisingSetCallback
import android.bluetooth.le.AdvertisingSetParameters
import android.content.Context
import com.draxilmotion.liftarm.R
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicIntegerArray

@SuppressLint("MissingPermission", "NewApi")
class MouldKing4Advertiser(context: Context) {
    enum class State { IDLE, CONNECTING, ACTIVE, FAILED }

    enum class ErrorKind { BLUETOOTH_OFF, PERMISSION, NO_SLOT, OTHER }

    private val appContext = context.applicationContext

    private val _state = MutableStateFlow(State.IDLE)
    val state: StateFlow<State> = _state.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _lastErrorKind = MutableStateFlow<ErrorKind?>(null)
    val lastErrorKind: StateFlow<ErrorKind?> = _lastErrorKind.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lock = Any()
    private val channels = AtomicIntegerArray(MAX_CHANNELS)

    @Volatile private var protocol: MkBroadcastProtocol = MouldKing4Protocol

    @Volatile private var slot = 0
    @Volatile private var running = false
    @Volatile private var generation = 0
    @Volatile private var setReady = false
    @Volatile private var lastSetStopAt = 0L

    private var loopJob: Job? = null

    private val callbackThread = HandlerThread("MK4-adv-callbacks").apply { start() }
    private val callbackHandler = Handler(callbackThread.looper)
    @Volatile private var setRequestedAt = 0L
    @Volatile private var slotBusy = false
    private var advertisingSet: AdvertisingSet? = null
    private var setCallback: AdvertisingSetCallback? = null

    private val lateStop = mutableSetOf<AdvertisingSetCallback>()

    fun start(moduleSlot: Int, wantedProtocol: MkBroadcastProtocol = MouldKing4Protocol): Boolean {
        val wantedSlot = moduleSlot.coerceIn(0, wantedProtocol.maxModules - 1)
        synchronized(lock) {
            val s = _state.value
            if (running && slot == wantedSlot && protocol === wantedProtocol &&
                (s == State.CONNECTING || s == State.ACTIVE)
            ) return true
        }
        stopNow()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return fail(appContext.getString(R.string.mk4_err_android))
        }
        val adapter = adapter()
        if (adapter == null || !adapter.isEnabled) return fail(appContext.getString(R.string.bt_msg_off), ErrorKind.BLUETOOTH_OFF)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_ADVERTISE)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return fail(appContext.getString(R.string.bt_msg_permission), ErrorKind.PERMISSION)
        }
        if (adapter.bluetoothLeAdvertiser == null) return fail(appContext.getString(R.string.mk4_err_no_advertising))

        var gen = 0
        synchronized(lock) {
            slot = wantedSlot
            protocol = wantedProtocol
            for (i in 0 until MAX_CHANNELS) channels.set(i, 0)
            setReady = false
            running = true
            generation += 1
            gen = generation
        }
        _lastError.value = null
        _lastErrorKind.value = null
        _state.value = State.CONNECTING
        loopJob = scope.launch { runLoop(gen) }
        return true
    }

    fun setChannel(index: Int, percent: Int) {
        if (index !in 0 until MAX_CHANNELS) return
        channels.set(index, percent.coerceIn(-100, 100))
    }

    fun setChannels(values: IntArray) {
        for (i in values.indices) setChannel(i, values[i])
    }

    fun setChannels(a: Int, b: Int, c: Int, d: Int) {
        setChannel(0, a); setChannel(1, b); setChannel(2, c); setChannel(3, d)
    }

    fun stop() {
        var gen = 0
        synchronized(lock) {
            if (!running) {
                stopSetLocked()
                if (_state.value != State.FAILED) _state.value = State.IDLE
                return
            }
            running = false
            generation += 1
            gen = generation
        }
        loopJob?.cancel()
        loopJob = null
        for (i in 0 until MAX_CHANNELS) channels.set(i, 0)
        _state.value = State.IDLE
        scope.launch {
            synchronized(lock) {
                if (generation == gen) pushDataLocked(neutralPayload())
            }
            delay(STOP_HOLD_MS)
            synchronized(lock) {
                if (generation == gen) stopSetLocked()
            }
        }
    }

    fun shutdown() {
        stopNow()
        scope.cancel()
        callbackThread.quitSafely()
    }

    private fun stopNow() {
        synchronized(lock) {
            running = false
            generation += 1
            stopSetLocked()
        }
        loopJob?.cancel()
        loopJob = null
        for (i in 0 until MAX_CHANNELS) channels.set(i, 0)
        _state.value = State.IDLE
    }

    private suspend fun runLoop(gen: Int) {
        val sinceStop = SystemClock.elapsedRealtime() - lastSetStopAt
        if (sinceStop < SLOT_RELEASE_MS) delay(SLOT_RELEASE_MS - sinceStop)
        if (!isCurrent(gen)) return

        val loopProtocol = protocol
        val connectPayload = loopProtocol.buildConnectPayload()

        var started = false
        var attempt = 0
        var busyRetries = 0
        var gaveUpBusy = false
        while (attempt < START_ATTEMPTS && isCurrent(gen)) {
            attempt++
            slotBusy = false
            if (!beginSet(connectPayload, gen)) return
            val waitStart = SystemClock.elapsedRealtime()
            while (isCurrent(gen) && !setReady && !slotBusy &&
                SystemClock.elapsedRealtime() - waitStart <= START_TIMEOUT_MS
            ) {
                delay(20)
            }
            if (!isCurrent(gen)) return
            if (setReady) {
                started = true
                break
            }
            if (slotBusy) {
                busyRetries++
                if (busyRetries > SLOT_BUSY_RETRIES) {
                    gaveUpBusy = true
                    break
                }
                attempt--
                delay(SLOT_BUSY_DELAY_MS)
                continue
            }

            synchronized(lock) {
                if (isCurrent(gen)) stopSetLocked()
            }
            delay(SLOT_RELEASE_MS)
            if (!isCurrent(gen)) return
        }
        if (!started) {
            synchronized(lock) {
                if (isCurrent(gen)) {
                    failLocked(
                        if (gaveUpBusy) appContext.getString(R.string.mk4_err_no_slot) else appContext.getString(R.string.mk4_err_timeout),
                        ErrorKind.NO_SLOT
                    )
                }
            }
            return
        }
        delay(CONNECT_PHASE_MS)
        if (!isCurrent(gen)) return
        _state.value = State.ACTIVE

        var lastPayload = connectPayload
        var lastPublish = SystemClock.elapsedRealtime()
        var idleSince = lastPublish
        var lastTxLog = 0L
        val percents = IntArray(loopProtocol.channelsPerModule)

        while (isCurrent(gen)) {
            val now = SystemClock.elapsedRealtime()
            var allZero = true
            for (i in percents.indices) {
                percents[i] = channels.get(i)
                if (percents[i] != 0) allZero = false
            }
            if (!allZero) idleSince = now

            val wanted = if (allZero && now - idleSince >= IDLE_RECONNECT_MS) {
                connectPayload
            } else {
                loopProtocol.buildControlPayload(slot, percents)
            }

            if (!wanted.contentEquals(lastPayload) && now - lastPublish >= MIN_PUBLISH_INTERVAL_MS) {
                if (updateData(wanted, gen)) {
                    lastPayload = wanted
                    lastPublish = now
                    if (allZero || now - lastTxLog >= TX_LOG_INTERVAL_MS) {
                        lastTxLog = now
                    }
                } else if (!isCurrent(gen)) {
                    return
                }
            }
            delay(TICK_MS)
        }
    }

    private fun isCurrent(gen: Int): Boolean = running && gen == generation

    private fun neutralPayload(): ByteArray =
        protocol.let { it.buildControlPayload(slot, IntArray(it.channelsPerModule)) }

    private fun buildData(payload: ByteArray): AdvertiseData =
        AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .setIncludeTxPowerLevel(false)
            .addManufacturerData(MouldKing4Protocol.MANUFACTURER_ID, payload)
            .build()

    private fun beginSet(payload: ByteArray, gen: Int): Boolean = synchronized(lock) {
        if (!isCurrent(gen)) return@synchronized false
        val advertiser = adapter()?.bluetoothLeAdvertiser
        if (advertiser == null) {
            failLocked(appContext.getString(R.string.mk4_err_no_advertising))
            return@synchronized false
        }
        val params = AdvertisingSetParameters.Builder()
            .setLegacyMode(true)

            .setConnectable(true)
            .setScannable(true)
            .setInterval(AdvertisingSetParameters.INTERVAL_LOW)
            .setTxPowerLevel(AdvertisingSetParameters.TX_POWER_HIGH)
            .build()
        val callback = createCallback()
        setCallback = callback
        try {
            setRequestedAt = SystemClock.elapsedRealtime()
            advertiser.startAdvertisingSet(params, buildData(payload), null, null, null, callback, callbackHandler)
        } catch (e: Exception) {
            setCallback = null
            failLocked(appContext.getString(R.string.mk4_err_start_detail, e.message.orEmpty()))
            return@synchronized false
        }
        true
    }

    private fun updateData(payload: ByteArray, gen: Int): Boolean = synchronized(lock) {
        if (!isCurrent(gen)) return@synchronized false
        pushDataLocked(payload)
    }

    private fun pushDataLocked(payload: ByteArray): Boolean {
        val set = advertisingSet
        if (!setReady || set == null) return false
        return try {
            set.setAdvertisingData(buildData(payload))
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun createCallback(): AdvertisingSetCallback = object : AdvertisingSetCallback() {
        override fun onAdvertisingSetStarted(advertisingSet: AdvertisingSet?, txPower: Int, status: Int) {
            synchronized(lock) {
                if (lateStop.remove(this)) {
                    if (status == ADVERTISE_SUCCESS) safeStopSet(this)
                    return
                }
                if (setCallback !== this) return
                if (status != ADVERTISE_SUCCESS) {
                    Log.e(TAG, "advertising set failed to start: ${describe(status)}")
                    setCallback = null
                    if (status == ADVERTISE_FAILED_TOO_MANY_ADVERTISERS) {
                        slotBusy = true
                        return
                    }
                    if (running) failLocked(friendlyError(status), ErrorKind.OTHER)
                    return
                }
                this@MouldKing4Advertiser.advertisingSet = advertisingSet
                setReady = true
            }
        }

        override fun onAdvertisingDataSet(advertisingSet: AdvertisingSet?, status: Int) {}

        override fun onAdvertisingSetStopped(advertisingSet: AdvertisingSet?) {
        }
    }

    private fun failLocked(message: String, kind: ErrorKind = ErrorKind.OTHER) {
        Log.e(TAG, message)
        _lastError.value = message
        _lastErrorKind.value = kind
        running = false
        generation += 1
        stopSetLocked()
        _state.value = State.FAILED
    }

    private fun fail(message: String, kind: ErrorKind = ErrorKind.OTHER): Boolean {
        synchronized(lock) { failLocked(message, kind) }
        return false
    }

    private fun stopSetLocked() {
        val callback = setCallback
        val wasReady = setReady
        setCallback = null
        advertisingSet = null
        setReady = false
        if (callback == null) return
        lastSetStopAt = SystemClock.elapsedRealtime()
        if (wasReady) {
            safeStopSet(callback)
        } else {
            lateStop.add(callback)
        }
    }

    private fun safeStopSet(callback: AdvertisingSetCallback) {
        try {
            adapter()?.bluetoothLeAdvertiser?.stopAdvertisingSet(callback)
        } catch (e: Exception) {
        }
    }

    private fun adapter(): BluetoothAdapter? =
        (appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private fun describe(status: Int): String = when (status) {
        AdvertisingSetCallback.ADVERTISE_FAILED_DATA_TOO_LARGE -> "data too large"
        AdvertisingSetCallback.ADVERTISE_FAILED_TOO_MANY_ADVERTISERS -> "too many advertisers"
        AdvertisingSetCallback.ADVERTISE_FAILED_ALREADY_STARTED -> "already started"
        AdvertisingSetCallback.ADVERTISE_FAILED_INTERNAL_ERROR -> "internal error"
        AdvertisingSetCallback.ADVERTISE_FAILED_FEATURE_UNSUPPORTED -> "feature unsupported"
        else -> "error $status"
    }

    private fun friendlyError(status: Int): String = when (status) {
        AdvertisingSetCallback.ADVERTISE_FAILED_TOO_MANY_ADVERTISERS -> appContext.getString(R.string.mk4_err_no_slot)
        AdvertisingSetCallback.ADVERTISE_FAILED_FEATURE_UNSUPPORTED -> appContext.getString(R.string.mk4_err_unsupported)
        else -> appContext.getString(R.string.mk4_err_failed, describe(status))
    }

    private companion object {
        const val TAG = "MK4_ADV"
        const val START_TIMEOUT_MS = 4000L
        const val START_ATTEMPTS = 2
        const val CONNECT_PHASE_MS = 3000L
        const val IDLE_RECONNECT_MS = 3000L

        const val TICK_MS = 20L
        const val MIN_PUBLISH_INTERVAL_MS = 50L
        const val STOP_HOLD_MS = 350L
        const val SLOT_RELEASE_MS = 400L
        const val SLOT_BUSY_RETRIES = 5
        const val SLOT_BUSY_DELAY_MS = 3000L
        const val TX_LOG_INTERVAL_MS = 250L
        const val MAX_CHANNELS = 6
    }
}
