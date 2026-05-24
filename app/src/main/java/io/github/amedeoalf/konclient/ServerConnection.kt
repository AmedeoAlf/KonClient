package io.github.amedeoalf.konclient

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.net.Socket
import java.net.SocketAddress
import java.nio.ByteBuffer
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.spec.ChaCha20ParameterSpec
import kotlin.experimental.or
import kotlin.io.encoding.Base64

class ServerConnection(val addr: SocketAddress) {

    val serverPub =
        KeyFactory.getInstance(KeyProperties.KEY_ALGORITHM_EC, "AndroidKeyStore").generatePublic(
            X509EncodedKeySpec(Base64.decode("8sUS0/lbCW+ksvhgk3gWmBFQNA8Fp+jKzXHFkIPBl2I="))
        )

    private val iv = ByteArray(24)

    private val sock: Socket = Socket().apply {
        connect(addr)
    }

    private fun handshake() {
        val keyPair =
            KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, "AndroidKeyStore").apply {
                initialize(
                    KeyGenParameterSpec.Builder(
                        "eckeypair",
                        KeyProperties.PURPOSE_AGREE_KEY
                    )
                        .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                        .build()
                )
            }.generateKeyPair()

        sendPkt(Action.SESSION_INIT, keyPair.public.encoded)

        val sharedSecret = KeyAgreement.getInstance("ECDH", "AndroidKeyStore").apply {
            init(keyPair.private)
            doPhase(serverPub, true)
        }.generateSecret()

        TODO("gen hkdf with sha256 for shared secret")
    }



    private fun sendEncrypted(action: Action, plaintext: ByteArray) {
        // Increment iv
        val endOfCarry = iv.indexOfLast { it != 255.toByte() }
        iv.fill(0, endOfCarry + 1)
        if (endOfCarry != -1) iv[endOfCarry]++

        // FIXME: no cipher used
        // NOTE: ChaCha20 is Android 15+, must also use some other lib
        sendPkt(action, plaintext, iv)
    }

    private fun signIn(username: String, pass: String) {}

    private fun logOut() {

    }

    private fun sendPkt(action: Action, msg: ByteArray, nonce: ByteArray? = null) {
        // Must be of len 3
        val salt = "kon".toByteArray()

        if (msg.size > 10000) throw Exception("msg must be under 10KB as per spec")
        if (nonce != null)
            if (nonce.size < 24) throw Exception("nonce must be 24 bytes in length")
            else if (nonce.size > 24) println("nonce should be 24 bytes in length")

        val buf = ByteArray(6 + msg.size + if (nonce == null) 0 else 24)
        val out = ByteBuffer.wrap(buf)

        out.put(salt)
        out.put(action.code)
        val payloadLen = msg.size.toShort()
        out.putShort(payloadLen or if (nonce == null) 0 else 0x8000.toShort())
        out.put(msg)
        if (nonce != null)
            out.put(nonce.slice(0..24).toByteArray())

        sock.getOutputStream().write(buf)
    }

}