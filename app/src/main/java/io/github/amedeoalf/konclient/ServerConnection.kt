package io.github.amedeoalf.konclient

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.google.crypto.tink.Aead
import com.google.crypto.tink.InsecureSecretKeyAccess
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.StreamingAead
import com.google.crypto.tink.TinkProtoKeysetFormat
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.streamingaead.PredefinedStreamingAeadParameters
import java.math.BigInteger
import java.net.Socket
import java.net.SocketAddress
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PublicKey
import java.security.spec.ECGenParameterSpec
import java.security.spec.NamedParameterSpec
import java.security.spec.XECPublicKeySpec
import javax.crypto.KeyAgreement
import kotlin.io.encoding.Base64

class ServerConnection(val addr: SocketAddress) {

    val serverPub: PublicKey = BigInteger(
        1, Base64.decode("8sUS0/lbCW+ksvhgk3gWmBFQNA8Fp+jKzXHFkIPBl2I=").reversedArray()
    ).let {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            KeyFactory.getInstance("XDH").generatePublic(
                XECPublicKeySpec(
                    NamedParameterSpec.X25519, it
                )
            )
        } else {
            TODO("VERSION.SDK_INT < TIRAMISU")
        }
    }

    var aead: Aead? = null

    private val iv = ByteArray(24)

    private val sock: Socket = Socket().apply {
        connect(addr)
    }

    fun handshake() {
        val keyPair =
            KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, "AndroidKeyStore").apply {
                initialize(
                    KeyGenParameterSpec.Builder(
                        "eckeypair", KeyProperties.PURPOSE_AGREE_KEY
                    ).setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1")).build()
                )
            }.generateKeyPair()

        sendPkt(KonPacket(Action.SESSION_INIT, keyPair.public.encoded))

        val sharedSecret = KeyAgreement.getInstance("ECDH", "AndroidKeyStore").apply {
            init(keyPair.private)
            doPhase(serverPub, true)
        }.generateSecret()

        // HKDF key derivation
        val key = KeysetHandle.generateNew(PredefinedStreamingAeadParameters.AES128_GCM_HKDF_1MB)
            .getPrimitive(RegistryConfiguration.get(), StreamingAead::class.java)
            .newDecryptingStream(
                sharedSecret.inputStream(), "session".toByteArray(Charsets.US_ASCII)
            ).let {
                val bytes = it.readBytes()
                it.close()
                bytes
            }

        AeadConfig.register()
        val keySetHandle = TinkProtoKeysetFormat.parseKeyset(key, InsecureSecretKeyAccess.get())
        aead = keySetHandle.getPrimitive(RegistryConfiguration.get(), Aead::class.java)

    }


    private fun sendEncrypted(action: Action, plaintext: ByteArray) {
        if (aead == null) throw NullPointerException("aead has not been initialized during handshake")
        // Increment iv
        val endOfCarry = iv.indexOfLast { it != 255.toByte() }
        iv.fill(0, endOfCarry + 1)
        if (endOfCarry != -1) iv[endOfCarry]++

        val cipherText = aead!!.encrypt(plaintext, iv)
        sendPkt(KonPacket(action, cipherText, iv))
    }

    fun auth(username: CharSequence, pass: CharSequence) {
        sendEncrypted(Action.SIGN_IN, "$username;$pass".toByteArray())
        val response = recvPkt()
        if (response.action != Action.SUCCESS) throw Exception(
            "Error: ${response.action} ${
                response.payload.toString(
                    Charsets.UTF_8
                )
            }"
        )
        val params = {
            val str = response.payload.toString(Charsets.UTF_8)
            if (str.count { it == ';' } != 1) {
                sendPkt(KonPacket(Action.ERROR))
                throw Exception("Server send invalid response")
            }
            val (a, b) = str.split(';')
            println("Got response from auth $a $b, now I must use them")
        }
    }

    private fun logOut() {

    }

    private fun sendPkt(packet: KonPacket) = sock.getOutputStream().write(packet.serialize())

    private fun recvPkt() = KonPacket.deserialize(sock.getInputStream())

}