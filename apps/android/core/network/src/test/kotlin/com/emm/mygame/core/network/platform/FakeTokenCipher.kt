package com.emm.mygame.core.network.platform

import java.security.ProviderException
import kotlin.experimental.xor

class FakeTokenCipher(
    private val encryptFailure: Exception? = null,
    var decryptFailure: Exception? = null,
    private var readsBeforeFailure: Int = Int.MAX_VALUE,
) : TokenCipher {

    override fun encrypt(plain: ByteArray): ByteArray {
        if (encryptFailure != null) throw encryptFailure
        return ByteArray(NONCE_BYTES) + plain.map { it xor MASK }.toByteArray()
    }

    override fun decrypt(sealed: ByteArray): ByteArray {
        if (readsBeforeFailure-- <= 0) throw ProviderException("The keystore stopped answering")
        decryptFailure?.let { failure: Exception -> throw failure }
        return sealed.copyOfRange(NONCE_BYTES, sealed.size).map { it xor MASK }.toByteArray()
    }

    private companion object {
        const val MASK: Byte = 0x5A
        const val NONCE_BYTES: Int = 12
    }
}
