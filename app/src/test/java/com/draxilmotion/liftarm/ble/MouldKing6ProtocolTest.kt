package com.draxilmotion.liftarm.ble

import org.junit.Assert.assertEquals
import org.junit.Test

class MouldKing6ProtocolTest {
    private fun ByteArray.toHex(): String = joinToString("") { "%02X".format(it.toInt() and 0xFF) }

    @Test
    fun connectPayload() {
        assertEquals(
            "6DB643CF7E8F4711" + "88665938D17AAA26" + "495E131415161718",
            MouldKing6Protocol.buildConnectPayload().toHex()
        )
    }

    @Test
    fun stopAllMatchesCapturedPayload() {
        val payload = MouldKing6Protocol.buildControlPayload(0, IntArray(6))
        assertEquals("6DB643CF7E8F4711" + "84665938D17AAA34" + "674A55BF15161718", payload.toHex())
    }

    @Test
    fun channelAFullSpeedMatchesCapturedPayload() {
        val payload = MouldKing6Protocol.buildControlPayload(0, intArrayOf(100, 0, 0, 0, 0, 0))
        assertEquals("6DB643CF7E8F4711" + "84665947D17AAA34" + "674AEDB715161718", payload.toHex())
    }

    @Test
    fun otherModuleAndMixedChannels() {
        val raw = MouldKing6Protocol.buildControlRaw(2, intArrayOf(50, -50, 0, 0, 100, -100))
        assertEquals("637BA7C0408080FF009C", raw.toHex())
        assertEquals(
            "6DB643CF7E8F4711" + "86665978117AAA4B" + "E748AF4215161718",
            MouldKing6Protocol.buildControlPayload(2, intArrayOf(50, -50, 0, 0, 100, -100)).toHex()
        )
    }

    @Test
    fun percentToByteMapping() {
        assertEquals(0x80, MouldKing6Protocol.percentToByte(0))
        assertEquals(0x80, MouldKing6Protocol.percentToByte(1))
        assertEquals(0x80, MouldKing6Protocol.percentToByte(-1))
        assertEquals(0xC0, MouldKing6Protocol.percentToByte(50))
        assertEquals(0x40, MouldKing6Protocol.percentToByte(-50))
        assertEquals(0xFF, MouldKing6Protocol.percentToByte(100))
        assertEquals(0x00, MouldKing6Protocol.percentToByte(-100))
    }
}
