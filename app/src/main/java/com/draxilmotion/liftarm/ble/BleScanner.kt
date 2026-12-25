package com.draxilmotion.liftarm.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.util.Log
import com.draxilmotion.liftarm.util.LiftDiag
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DiscoveredHubDevice(
    val address: String,
    val name: String,
    val model: String,
    val rssi: Int,
    val device: BluetoothDevice,
    val manufacturerDataString: String? = null
)

@SuppressLint("MissingPermission")
class HybridBleScanner(
    private val bluetoothAdapter: BluetoothAdapter?
) {
    private val bleScanner: BluetoothLeScanner?
        get() = bluetoothAdapter?.bluetoothLeScanner

    private val _discoveredDevices = MutableStateFlow<List<DiscoveredHubDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<DiscoveredHubDevice>> = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val knownDevicePrefixes = listOf(
        "MK", "MOULDKING", "MOULD KING", "MOULD", "LEGO",
        "HUB", "SMART", "BUWIZZ", "SBRICK", "CONTROL+", "TECHNIC",
        "WM", "JK", "MOVE", "CITY", "ESSENTIAL"
    )

    private fun isMouldKingManufacturerData(manufacturerData: android.util.SparseArray<ByteArray>?): Boolean {
        if (manufacturerData == null || manufacturerData.size() == 0) return false

        if (manufacturerData.get(0xFFE0) != null || manufacturerData.get(0xFFF0) != null) {
            return true
        }

        for (i in 0 until manufacturerData.size()) {
            val bytes = manufacturerData.valueAt(i) ?: continue
            if (bytes.size >= 2) {
                val b0 = bytes[0].toInt() and 0xFF
                val b1 = bytes[1].toInt() and 0xFF

                if ((b0 == 0x6D && b1 == 0x7B) || (b0 == 0xFF && b1 == 0x01) || (b0 == 0x38 && b1 == 0x39) || b0 == 0xA7) {
                    return true
                }
            }
        }
        return false
    }

    private var scanStartedAt = 0L
    private var resultCount = 0
    private val seenAddresses = HashSet<String>()

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            val scanRecord = result.scanRecord
            synchronized(seenAddresses) {
                resultCount++
                seenAddresses.add(device.address)
            }

            val broadcastName = try {
                scanRecord?.deviceName ?: device.name
            } catch (e: SecurityException) {
                null
            }

            val manufacturerData = scanRecord?.manufacturerSpecificData
            val isMkManufacturerData = isMouldKingManufacturerData(manufacturerData)

            val mDataString = if (manufacturerData != null && manufacturerData.size() > 0) {
                val sb = StringBuilder("{")
                for (i in 0 until manufacturerData.size()) {
                    val key = manufacturerData.keyAt(i)
                    val value = manufacturerData.valueAt(i)
                    sb.append(String.format("0x%04X: [%s]", key, value.joinToString(", ") { String.format("0x%02X", it) }))
                    if (i < manufacturerData.size() - 1) sb.append(", ")
                }
                sb.append("}")
                sb.toString()
            } else null

            val serviceUuids = scanRecord?.serviceUuids?.map { it.uuid.toString().lowercase() } ?: emptyList()

            val isLegoUuid = serviceUuids.any { it.contains("1623") || it.contains("1624") }
            val isMouldKingUuid = serviceUuids.any { it.contains("ffe0") || it.contains("ffe1") }
            val isBuWizzUuid = serviceUuids.any { it.contains("936e67b1") }

            val rawUpperName = broadcastName?.uppercase() ?: ""
            val matchesKnownName = knownDevicePrefixes.any { rawUpperName.contains(it) }

            val isCandidate = isLegoUuid || isMouldKingUuid || isBuWizzUuid || matchesKnownName || isMkManufacturerData

            if (!isCandidate) return

            val safeName: String = when {
                !broadcastName.isNullOrBlank() -> broadcastName
                isMkManufacturerData -> "MK Hub (${device.address.takeLast(5)})"
                else -> "Smart Hub (${device.address.takeLast(5)})"
            }
            val upperName = safeName.uppercase()

            val detectedModel = when {
                isBuWizzUuid || upperName.contains("BUWIZZ") -> {
                    if (upperName.contains("3.0") || upperName.contains("3")) "buwizz_3" else "buwizz_2"
                }
                isMouldKingUuid || isMkManufacturerData || upperName.contains("MOULD") || upperName.contains("MK") -> "mould_king"
                isLegoUuid || upperName.contains("LEGO") || upperName.contains("TECHNIC") -> "Technic Hub"
                else -> "mould_king"
            }


            val discoveredHub = DiscoveredHubDevice(
                address = device.address,
                name = safeName,
                model = detectedModel,
                rssi = result.rssi,
                device = device,
                manufacturerDataString = mDataString
            )

            synchronized(_discoveredDevices) {
                val currentList = _discoveredDevices.value
                if (!currentList.any { it.address == device.address }) {
                    LiftDiag.log("scan", "engine found ${discoveredHub.name} ${device.address} rssi=${result.rssi} model=$detectedModel uuids=${serviceUuids.size} after ${System.currentTimeMillis() - scanStartedAt} ms")
                    _discoveredDevices.value = (currentList + discoveredHub).sortedByDescending { it.rssi }
                }
            }
        }

        override fun onScanFailed(errorCode: Int) {
            Log.e("HybridBleScanner", "Scan failed with error code: $errorCode")
            LiftDiag.warn("scan", "engine scan failed, code $errorCode")
            _isScanning.value = false
        }
    }

    fun startScan() {
        if (bleScanner == null || bluetoothAdapter?.isEnabled != true) {
            LiftDiag.warn("scan", "engine: Bluetooth off or no scanner")
            return
        }

        try {
            stopScan()
            _discoveredDevices.value = emptyList()
            synchronized(seenAddresses) {
                resultCount = 0
                seenAddresses.clear()
            }
            scanStartedAt = System.currentTimeMillis()
            _isScanning.value = true

            val settings = ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build()

            if (!ScanGate.start(bleScanner, emptyList<ScanFilter>(), settings, scanCallback, "engine")) {
                _isScanning.value = false
            }
        } catch (e: Exception) {
            Log.e("HybridBleScanner", "Failed to start BLE scan", e)
            _isScanning.value = false
        }
    }

    fun stopScan() {
        if (_isScanning.value) {
            try {
                ScanGate.stop(bleScanner, scanCallback, "engine")
            } finally {
                _isScanning.value = false
                val (results, devices) = synchronized(seenAddresses) { resultCount to seenAddresses.size }
                LiftDiag.log("scan", "engine summary: ${System.currentTimeMillis() - scanStartedAt} ms, adverts=$results, devices=$devices, hubs=${_discoveredDevices.value.joinToString { "${it.name} ${it.address.takeLast(5)} ${it.rssi}" }}")
            }
        }
    }
}
