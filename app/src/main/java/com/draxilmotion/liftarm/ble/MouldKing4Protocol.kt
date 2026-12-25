package com.draxilmotion.liftarm.ble

object MouldKing4Protocol : MkBroadcastProtocol {
    const val MANUFACTURER_ID = 0xFFF0

    const val TELEGRAM_SIZE = 24
    const val CHANNELS_PER_MODULE = 4
    const val MAX_MODULES = 3

    override val channelsPerModule: Int get() = CHANNELS_PER_MODULE
    override val maxModules: Int get() = MAX_MODULES

    private const val NEUTRAL_NIBBLE = 0x8

    private const val CTX_VALUE_1 = 0x3F
    private const val CTX_VALUE_2 = 0x25

    private val ADDRESS_SEED = intArrayOf(0xC1, 0xC2, 0xC3, 0xC4, 0xC5)

    private val CONNECT_RAW = bytesOf(0xAD, 0x7B, 0xA7, 0x80, 0x80, 0x80, 0x4F, 0x52)
    private val BASE_RAW = bytesOf(0x7D, 0x7B, 0xA7, 0x88, 0x88, 0x88, 0x88, 0x88, 0x88, 0x82)

    fun connectRaw(): ByteArray = CONNECT_RAW.copyOf()

    override fun buildConnectPayload(): ByteArray = encrypt(CONNECT_RAW)

    fun buildControlRaw(slot: Int, percents: IntArray): ByteArray {
        require(slot in 0 until MAX_MODULES) { "slot must be 0..2" }
        require(percents.size >= CHANNELS_PER_MODULE) { "need 4 channel values" }
        val t = BASE_RAW.copyOf()
        for (ch in 0 until CHANNELS_PER_MODULE) {
            val nibble = percentToNibble(percents[ch])
            val nibbleIndex = slot * CHANNELS_PER_MODULE + ch
            val byteIndex = 3 + nibbleIndex / 2
            val old = t[byteIndex].toInt() and 0xFF
            val merged = if (nibbleIndex % 2 == 0) {
                (nibble shl 4) or (old and 0x0F)
            } else {
                (old and 0xF0) or nibble
            }
            t[byteIndex] = merged.toByte()
        }
        return t
    }

    override fun buildControlPayload(slot: Int, percents: IntArray): ByteArray =
        encrypt(buildControlRaw(slot, percents))

    fun percentToNibble(percent: Int): Int {
        val p = percent.coerceIn(-100, 100)
        val level = (if (p < 0) -p else p) * 7 / 100
        return when {
            level == 0 -> NEUTRAL_NIBBLE
            p > 0 -> NEUTRAL_NIBBLE + level
            else -> level
        }
    }

    fun encrypt(raw: ByteArray): ByteArray {
        val seedLen = ADDRESS_SEED.size
        require(seedLen + raw.size + 5 <= TELEGRAM_SIZE) { "telegram too long" }

        val total = seedLen + raw.size + 20
        val t = IntArray(total)
        t[15] = 0x71
        t[16] = 0x0F
        t[17] = 0x55
        for (i in 0 until seedLen) t[18 + i] = ADDRESS_SEED[seedLen - 1 - i]
        for (i in raw.indices) t[18 + seedLen + i] = raw[i].toInt() and 0xFF

        for (i in 15 until 18 + seedLen) t[i] = reverseBits8(t[i])

        val crc = crc16(raw)
        t[18 + seedLen + raw.size] = crc and 0xFF
        t[18 + seedLen + raw.size + 1] = (crc shr 8) and 0xFF

        whiten(t, 18, magicRegister(CTX_VALUE_1))
        whiten(t, 0, magicRegister(CTX_VALUE_2))

        val resultLen = seedLen + raw.size + 5
        val out = ByteArray(TELEGRAM_SIZE)
        for (i in 0 until resultLen) out[i] = t[15 + i].toByte()
        for (i in resultLen until TELEGRAM_SIZE) out[i] = (i + 1).toByte()
        return out
    }

    private fun bytesOf(vararg v: Int): ByteArray = ByteArray(v.size) { v[it].toByte() }

    private fun reverseBits8(value: Int): Int {
        var r = 0
        for (i in 0 until 8) {
            if ((value and (1 shl i)) != 0) r = r or (1 shl (7 - i))
        }
        return r
    }

    private fun reverseBits16(value: Int): Int {
        var r = 0
        for (i in 0 until 16) {
            if ((value and (1 shl i)) != 0) r = r or (1 shl (15 - i))
        }
        return r and 0xFFFF
    }

    private fun crcShift8(start: Int): Int {
        var crc = start
        for (bit in 0 until 8) {
            val top = crc and 0x8000
            crc = (crc shl 1) and 0xFFFF
            if (top != 0) crc = crc xor 0x1021
        }
        return crc
    }

    private fun crc16(data: ByteArray): Int {
        var crc = 0xFFFF
        for (i in ADDRESS_SEED.indices) {
            crc = (crc xor (ADDRESS_SEED[ADDRESS_SEED.size - 1 - i] shl 8)) and 0xFFFF
            crc = crcShift8(crc)
        }
        for (b in data) {
            crc = ((reverseBits8(b.toInt() and 0xFF) shl 8) xor crc) and 0xFFFF
            crc = crcShift8(crc)
        }
        return reverseBits16(crc) xor 0xFFFF
    }

    private fun magicRegister(seed: Int): IntArray {
        val m = IntArray(7)
        m[0] = 1
        for (i in 1 until 7) m[i] = (seed shr (6 - i)) and 1
        return m
    }

    private fun shiftRegister(a: IntArray): Int {
        val feedback = a[3] xor a[6]
        a[3] = a[2]
        a[2] = a[1]
        a[1] = a[0]
        a[0] = a[6]
        a[6] = a[5]
        a[5] = a[4]
        a[4] = feedback
        return a[0]
    }

    private fun whiten(buf: IntArray, from: Int, register: IntArray) {
        for (i in from until buf.size) {
            val cur = buf[i]
            var res = 0
            for (bit in 0 until 8) {
                val keyBit = shiftRegister(register)
                res = res or ((((cur shr bit) and 1) xor keyBit) shl bit)
            }
            buf[i] = res and 0xFF
        }
    }
}
