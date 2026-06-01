package io.github.amedeoalf.konclient

import java.io.InputStream
import java.nio.ByteBuffer
import kotlin.experimental.or

class KonPacket(val action: Action, val payload: ByteArray = emptyByteArray, val nonce: ByteArray? = null) {
    companion object {
        private val emptyByteArray: ByteArray = ByteArray(0)

        fun deserialize(from: InputStream): KonPacket {
            fun packetTooShort(): Nothing = throw Exception("Packet too short")

            ByteArray(SALT.size).also {
                if (from.read(it) != SALT.size) packetTooShort()
                if (!it.contentEquals(SALT)) throw Exception("Packet did not start with expected salt")
            }

            val action = from.read().let {
                if (it == -1) packetTooShort()
                Action.fromByte(it.toByte())!!
            }

            val (len, hasNonce) = ByteBuffer.allocate(2).let {
                if (from.read(it.array()) != 2) packetTooShort()
                val raw = it.getShort().toInt()
                Pair(
                    raw and 0x7fff,
                    raw and 0x8000 != 0
                )
            }

            if (len == 0) return KonPacket(action, ByteArray(0), null)

            val payload = ByteArray(len).also {
                if (from.read(it) != len) packetTooShort()
            }

            val nonce = if (!hasNonce) null else ByteArray(24).also {
                if (from.read(it) != 24) packetTooShort()
            }

            return KonPacket(
                action, payload, nonce
            )
        }

        // Must be of len 3
        val SALT = "kon".toByteArray()
    }

    fun serialize(): ByteArray {

        if (payload.size > 10000) throw Exception("msg must be under 10KB as per spec")
        if (nonce != null)
            if (nonce.size < 24) throw Exception("nonce must be 24 bytes in length")
            else if (nonce.size > 24) println("nonce should be 24 bytes in length")

        return ByteBuffer.allocate(6 + payload.size + if (nonce == null) 0 else 24).apply {
            put(SALT)
            put(action.code)
            putShort(payload.size.toShort() or if (nonce == null) 0 else 0x8000.toShort())
            put(payload)
            if (nonce != null)
                put(nonce.slice(0..24).toByteArray())
        }.array()
    }
}