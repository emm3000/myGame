package com.emm.mygame.core.network.platform

import java.security.ProviderException
import kotlin.experimental.xor

class FakeTokenCipher(
    private val encryptFailure: Exception? = null,
    var decryptFailure: Exception? = null,
    private var readsBeforeFailure: Int = Int.MAX_VALUE,
    private var unusableKeyFailure: Exception? = null,
) : TokenCipher {

    var sealTries: Int = 0
        private set

    var replacedKeys: Int = 0
        private set

    override fun encrypt(plain: ByteArray): ByteArray {
        sealTries++
        if (encryptFailure != null) throw encryptFailure
        unusableKeyFailure?.let { failure: Exception -> throw failure }
        return ByteArray(NONCE_BYTES) + plain.map { it xor MASK }.toByteArray()
    }

    override fun decrypt(sealed: ByteArray): ByteArray {
        if (readsBeforeFailure-- <= 0) throw ProviderException("The keystore stopped answering")
        decryptFailure?.let { failure: Exception -> throw failure }
        return sealed.copyOfRange(NONCE_BYTES, sealed.size).map { it xor MASK }.toByteArray()
    }

    override fun replaceKey() {
        replacedKeys++
        unusableKeyFailure = null
    }

    private companion object {
        const val MASK: Byte = 0x5A
        const val NONCE_BYTES: Int = 12
    }
}
