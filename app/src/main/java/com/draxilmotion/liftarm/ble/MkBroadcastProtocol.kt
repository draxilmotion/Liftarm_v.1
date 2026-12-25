package com.draxilmotion.liftarm.ble

import kotlin.math.abs

interface MkBroadcastProtocol {
    val channelsPerModule: Int
    val maxModules: Int
    fun buildConnectPayload(): ByteArray
    fun buildControlPayload(slot: Int, percents: IntArray): ByteArray
}

object MouldKing6Protocol : MkBroadcastProtocol {
    override val channelsPerModule: Int = 6
    override val maxModules: Int = 3

    private const val ZERO = 0x80
    private val CONNECT_RAW = byteArrayOf(
        0x6D, 0x7B, 0xA7.toByte(), 0x80.toByte(), 0x80.toByte(), 0x80.toByte(), 0x80.toByte(), 0x92.toByte()
    )

    override fun buildConnectPayload(): ByteArray = MouldKing4Protocol.encrypt(CONNECT_RAW)

    fun buildControlRaw(slot: Int, percents: IntArray): ByteArray {
        require(slot in 0 until maxModules) { "slot must be 0..2" }
        require(percents.size >= channelsPerModule) { "need 6 channel values" }
        val t = ByteArray(10)
        t[0] = (0x61 + slot).toByte()
        t[1] = 0x7B
        t[2] = 0xA7.toByte()
        for (ch in 0 until channelsPerModule) t[3 + ch] = percentToByte(percents[ch]).toByte()
        t[9] = (0x9E - slot).toByte()
        return t
    }

    override fun buildControlPayload(slot: Int, percents: IntArray): ByteArray =
        MouldKing4Protocol.encrypt(buildControlRaw(slot, percents))

    fun percentToByte(percent: Int): Int {
        val p = percent.coerceIn(-100, 100)
        if (p >= -1 && p <= 1) return ZERO
        val delta = minOf(0x80, abs(p) * 0x80 / 100)
        return if (p > 0) minOf(0xFF, ZERO + delta) else maxOf(0x00, ZERO - delta)
    }
}
