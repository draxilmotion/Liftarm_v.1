package com.draxilmotion.liftarm.util

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.util.Log
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

object LiftDiag {
    const val TAG = "LiftDiag"

    fun log(area: String, message: String) {
        Log.i(TAG, "[$area] $message")
    }

    fun warn(area: String, message: String) {
        Log.w(TAG, "[$area] $message")
    }

    private val counters = ConcurrentHashMap<String, AtomicInteger>()

    fun count(name: String) {
        counters.getOrPut(name) { AtomicInteger() }.incrementAndGet()
    }

    fun flushCounters(area: String) {
        if (counters.isEmpty()) return
        val snapshot = counters.entries.map { it.key to it.value.getAndSet(0) }.filter { it.second > 0 }.sortedBy { it.first }
        counters.entries.removeIf { it.value.get() == 0 }
        if (snapshot.isNotEmpty()) log(area, snapshot.joinToString(", ") { "${it.first}=${it.second}" })
    }

    fun deviceType(type: Int): String = when (type) {
        BluetoothDevice.DEVICE_TYPE_LE -> "LE"
        BluetoothDevice.DEVICE_TYPE_CLASSIC -> "classic"
        BluetoothDevice.DEVICE_TYPE_DUAL -> "dual"
        else -> "unknown"
    }

    fun gattStatus(status: Int): String = when (status) {
        0 -> "0 success"
        8 -> "8 link timeout"
        19 -> "19 remote closed"
        22 -> "22 local closed"
        34 -> "34 LMP timeout"
        62 -> "62 failed to establish"
        133 -> "133 generic error"
        147 -> "147 connection timeout"
        257 -> "257 failure"
        else -> status.toString()
    }

    fun isGamepadLinked(context: Context): Boolean = try {
        val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
        adapter?.getProfileConnectionState(4) == BluetoothProfile.STATE_CONNECTED
    } catch (e: Exception) {
        false
    }

    @SuppressLint("MissingPermission")
    fun logRadioEnvironment(context: Context, reason: String) {
        try {
            val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter: BluetoothAdapter = manager?.adapter ?: run { log("radio", "$reason: no adapter"); return }
            val profiles = listOf(
                "A2DP" to BluetoothProfile.A2DP,
                "HEADSET" to BluetoothProfile.HEADSET,
                "HID" to 4
            ).joinToString(", ") { (label, profile) ->
                val state = try { adapter.getProfileConnectionState(profile) } catch (e: Exception) { -1 }
                "$label=" + when (state) {
                    BluetoothProfile.STATE_CONNECTED -> "connected"
                    BluetoothProfile.STATE_CONNECTING -> "connecting"
                    BluetoothProfile.STATE_DISCONNECTED -> "off"
                    else -> "?"
                }
            }
            val gattDevices = try {
                manager.getConnectedDevices(BluetoothProfile.GATT).joinToString(", ") { "${it.name ?: "?"} ${it.address.takeLast(5)}" }
            } catch (e: Exception) { "?" }
            val bonded = try {
                adapter.bondedDevices.joinToString(", ") { "${it.name ?: "?"} (${deviceType(it.type)})" }
            } catch (e: Exception) { "?" }
            log("radio", "$reason: bt=${adapter.isEnabled}, $profiles, gatt=[$gattDevices], paired=[$bonded]")
        } catch (e: Exception) {
            warn("radio", "$reason: ${e.javaClass.simpleName}")
        }
    }
}
