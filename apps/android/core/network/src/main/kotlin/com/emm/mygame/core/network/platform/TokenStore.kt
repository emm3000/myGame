package com.emm.mygame.core.network.platform

import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.ProviderException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

class TokenStore(private val file: File, private val cipher: TokenCipher) {

    private val lock: Any = Any()

    private var isErased: Boolean = false

    private val session: AtomicInteger = AtomicInteger()

    private val sessionChanges: MutableList<() -> Unit> = CopyOnWriteArrayList()

    internal fun currentSession(): Int = session.get()

    internal fun onSessionChange(listener: () -> Unit) {
        sessionChanges += listener
    }

    internal fun read(): String? = (stored() as? StoredToken.Held)?.token

    internal fun stored(): StoredToken = synchronized(lock) {
        if (isErased || !file.exists()) return StoredToken.Absent
        val sealed: ByteArray = file.readBytes()
        if (sealed.isEmpty()) return StoredToken.Absent
        try {
            StoredToken.Held(cipher.decrypt(sealed).decodeToString())
        } catch (expectedLostKey: GeneralSecurityException) {
            StoredToken.Unreadable
        } catch (expectedRefusedCiphertext: IllegalArgumentException) {
            StoredToken.Unreadable
        } catch (expectedProviderFailure: ProviderException) {
            StoredToken.Unreadable
        }
    }

    internal fun write(token: String) {
        synchronized(lock) {
            val staging: File = File(file.parentFile, "${file.name}.staging")
            staging.writeBytes(sealed(token.encodeToByteArray()))
            if (!staging.renameTo(file)) throw IOException("Could not replace the stored session")
            isErased = false
            changeSession()
        }
    }

    internal fun clear() {
        synchronized(lock) {
            erase()
        }
    }

    internal fun clearIfHolding(token: String): Boolean = synchronized(lock) {
        if (read() != token) return false
        erase()
        true
    }

    private fun sealed(plain: ByteArray): ByteArray = try {
        cipher.encrypt(plain)
    } catch (expectedRefusedKey: GeneralSecurityException) {
        sealedUnderNewKey(plain)
    } catch (expectedProviderFailure: ProviderException) {
        sealedUnderNewKey(plain)
    }

    private fun sealedUnderNewKey(plain: ByteArray): ByteArray {
        cipher.replaceKey()
        return cipher.encrypt(plain)
    }

    private fun changeSession() {
        session.incrementAndGet()
        sessionChanges.forEach { listener: () -> Unit -> listener() }
    }

    private fun erase() {
        changeSession()
        if (file.delete() || !file.exists()) return
        isErased = true
        try {
            file.writeBytes(ByteArray(0))
        } catch (expectedReadOnlyFile: IOException) {
        }
    }
}
