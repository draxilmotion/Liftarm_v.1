package com.draxilmotion.liftarm.ble

import android.annotation.SuppressLint
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanSettings
import android.os.Handler
import android.os.Looper
import com.draxilmotion.liftarm.util.LiftDiag

@SuppressLint("MissingPermission")
object ScanGate {
    private const val WINDOW_MS = 30_000L
    private const val MAX_STARTS = 4
    private val starts = ArrayDeque<Long>()
    private val pending = HashMap<ScanCallback, Runnable>()
    private val handler = Handler(Looper.getMainLooper())

    @Synchronized
    private fun waitMs(now: Long): Long {
        while (starts.isNotEmpty() && now - starts.first() > WINDOW_MS) starts.removeFirst()
        return if (starts.size < MAX_STARTS) 0L else starts.first() + WINDOW_MS - now + 250L
    }

    @Synchronized
    private fun record(now: Long) {
        starts.addLast(now)
    }

    fun start(scanner: BluetoothLeScanner?, filters: List<ScanFilter>, settings: ScanSettings, callback: ScanCallback, who: String): Boolean {
        if (scanner == null) {
            LiftDiag.warn("scan", "$who: no scanner")
            return false
        }
        cancelPending(callback)
        val now = System.currentTimeMillis()
        val wait = waitMs(now)
        if (wait > 0) {
            LiftDiag.warn("scan", "$who: Android allows only a few scan starts per 30 s, start delayed by $wait ms")
            val task = Runnable {
                synchronized(this) { pending.remove(callback) }
                doStart(scanner, filters, settings, callback, who)
            }
            synchronized(this) { pending[callback] = task }
            handler.postDelayed(task, wait)
            return true
        }
        return doStart(scanner, filters, settings, callback, who)
    }

    private fun doStart(scanner: BluetoothLeScanner, filters: List<ScanFilter>, settings: ScanSettings, callback: ScanCallback, who: String): Boolean {
        return try {
            record(System.currentTimeMillis())
            scanner.startScan(filters, settings, callback)
            LiftDiag.log("scan", "$who: started")
            true
        } catch (e: SecurityException) {
            LiftDiag.warn("scan", "$who: no permission")
            false
        } catch (e: Exception) {
            LiftDiag.warn("scan", "$who: start failed ${e.javaClass.simpleName}")
            false
        }
    }

    fun stop(scanner: BluetoothLeScanner?, callback: ScanCallback, who: String) {
        cancelPending(callback)
        try {
            scanner?.stopScan(callback)
        } catch (e: Exception) {
        }
        LiftDiag.log("scan", "$who: stopped")
    }

    private fun cancelPending(callback: ScanCallback) {
        val task = synchronized(this) { pending.remove(callback) } ?: return
        handler.removeCallbacks(task)
    }
}
