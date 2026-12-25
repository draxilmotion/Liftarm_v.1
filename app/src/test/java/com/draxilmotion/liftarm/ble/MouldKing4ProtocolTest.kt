package com.draxilmotion.liftarm.ble

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class MouldKing4ProtocolTest {
    private fun hex(s: String): ByteArray =
        ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }

    private fun ByteArray.toHex(): String = joinToString("") { "%02X".format(it.toInt() and 0xFF) }

    @Test
    fun connectPayloadMatchesReference() {
        assertEquals(
            "6DB643CF7E8F4711" + "48665938D17A65E6" + "347F131415161718",
            MouldKing4Protocol.buildConnectPayload().toHex()
        )
    }

    @Test
    fun neutralControlPayloadMatchesReference() {
        val raw = MouldKing4Protocol.buildControlRaw(0, intArrayOf(0, 0, 0, 0))
        assertEquals("7D7BA7888888888888" + "82", raw.toHex())
        assertEquals(
            "6DB643CF7E8F471198665930D972A23C6F56112615161718",
            MouldKing4Protocol.encrypt(raw).toHex()
        )
    }

    @Test
    fun mixedChannelsSlot0() {
        val raw = MouldKing4Protocol.buildControlRaw(0, intArrayOf(100, -100, 50, -50))
        assertEquals("7D7BA7F7B38888888882", raw.toHex())
        assertEquals(
            "6DB643CF7E8F47119866594FE272A23C6F565CC415161718",
            MouldKing4Protocol.encrypt(raw).toHex()
        )
    }

    @Test
    fun otherModuleSlots() {
        val s1 = MouldKing4Protocol.buildControlRaw(1, intArrayOf(100, 0, 0, 0))
        assertEquals("7D7BA78888F888888882", s1.toHex())
        assertEquals(
            "6DB643CF7E8F471198665930D902A23C6F56E23315161718",
            MouldKing4Protocol.encrypt(s1).toHex()
        )
        val s2 = MouldKing4Protocol.buildControlRaw(2, intArrayOf(0, 0, 0, -100))
        assertEquals("7D7BA788888888888782", s2.toHex())
        assertEquals(
            "6DB643CF7E8F471198665930D972A23C6056D9A515161718",
            MouldKing4Protocol.encrypt(s2).toHex()
        )
    }

    @Test
    fun percentToNibbleMapping() {
        assertEquals(0x8, MouldKing4Protocol.percentToNibble(0))
        assertEquals(0x8, MouldKing4Protocol.percentToNibble(14))
        assertEquals(0x9, MouldKing4Protocol.percentToNibble(15))
        assertEquals(0xB, MouldKing4Protocol.percentToNibble(50))
        assertEquals(0xF, MouldKing4Protocol.percentToNibble(100))
        assertEquals(0xF, MouldKing4Protocol.percentToNibble(500))
        assertEquals(0x8, MouldKing4Protocol.percentToNibble(-14))
        assertEquals(0x1, MouldKing4Protocol.percentToNibble(-15))
        assertEquals(0x3, MouldKing4Protocol.percentToNibble(-50))
        assertEquals(0x7, MouldKing4Protocol.percentToNibble(-100))
    }

    @Test
    fun payloadAlwaysFitsAdvertisingPacket() {
        assertEquals(24, MouldKing4Protocol.buildConnectPayload().size)
        assertEquals(24, MouldKing4Protocol.buildControlPayload(0, intArrayOf(1, 2, 3, 4)).size)
        assertArrayEquals(
            hex("AD7BA78080804F52"),
            MouldKing4Protocol.connectRaw()
        )
    }
}
