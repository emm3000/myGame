package com.emm.mygame.core.network.platform

import java.io.File
import java.security.GeneralSecurityException
import java.security.ProviderException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TokenStoreTest {

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    @Test
    fun `reads back the token it wrote`() {
        val store: TokenStore = TokenStore(sessionFile(), FakeTokenCipher())

        store.write("opaque-session")

        assertEquals("opaque-session", store.read())
    }

    @Test
    fun `keeps only ciphertext on disk`() {
        val file: File = sessionFile()
        val store: TokenStore = TokenStore(file, FakeTokenCipher())

        store.write("opaque-session")

        assertFalse(file.readBytes().decodeToString().contains("opaque-session"))
    }

    @Test
    fun `reads nothing after clear`() {
        val store: TokenStore = TokenStore(sessionFile(), FakeTokenCipher())
        store.write("opaque-session")

        store.clear()

        assertNull(store.read())
    }

    @Test
    fun `keeps a token that a lost key or a failing keystore cannot decrypt, for a later read`() {
        val failures: List<Exception> = listOf(
            GeneralSecurityException("The key under this ciphertext is gone"),
            ProviderException("The keystore could not decrypt"),
            IllegalArgumentException("The keystore refused the nonce"),
        )
        val cipher = FakeTokenCipher()
        val store = TokenStore(sessionFile(), cipher).apply { write("opaque-session") }

        val reads: List<Pair<StoredToken, StoredToken>> = failures.map { failure: Exception ->
            cipher.decryptFailure = failure
            val whileFailing: StoredToken = store.stored()
            cipher.decryptFailure = null
            whileFailing to store.stored()
        }

        assertEquals(List(3) { StoredToken.Unreadable to StoredToken.Held("opaque-session") }, reads)
    }

    @Test
    fun `a token that cannot be decrypted never replaces the key`() {
        val failures: List<Exception> = listOf(
            GeneralSecurityException("The key under this ciphertext is gone"),
            ProviderException("The keystore could not decrypt"),
            IllegalArgumentException("The keystore refused the nonce"),
        )
        val cipher = FakeTokenCipher()
        val store = TokenStore(sessionFile(), cipher).apply { write("opaque-session") }

        failures.forEach { failure: Exception ->
            cipher.decryptFailure = failure
            store.read()
        }

        assertEquals(0, cipher.replacedKeys)
    }

    @Test
    fun `a token written over one that cannot be decrypted is read back`() {
        val cipher = FakeTokenCipher()
        val store = TokenStore(sessionFile(), cipher).apply { write("lost-session") }
        cipher.decryptFailure = GeneralSecurityException("The key under this ciphertext is gone")
        store.read()
        cipher.decryptFailure = null

        store.write("new-session")

        assertEquals("new-session", store.read())
    }

    @Test
    fun `a file no token was written to, or that a clear emptied, holds no token`() {
        val absent: StoredToken = TokenStore(sessionFile(), FakeTokenCipher()).stored()
        sessionFile().writeBytes(ByteArray(0))

        val emptied: StoredToken = TokenStore(sessionFile(), FakeTokenCipher()).stored()

        assertEquals(StoredToken.Absent to StoredToken.Absent, absent to emptied)
    }

    @Test
    fun `reads nothing after a clear whose delete failed`() {
        val file: File = sessionFile()
        val store: TokenStore = TokenStore(file, FakeTokenCipher())
        store.write("opaque-session")
        file.setWritable(false)
        folder.root.setWritable(false)

        store.clear()

        assertNull(store.read())
    }

    @Test
    fun `leaves no readable token on disk after a clear whose delete failed`() {
        val file: File = sessionFile()
        val store: TokenStore = TokenStore(file, FakeTokenCipher())
        store.write("opaque-session")
        folder.root.setWritable(false)

        store.clear()

        assertNull(TokenStore(file, FakeTokenCipher()).read())
    }

    @After
    fun restoreWrites() {
        folder.root.setWritable(true)
        sessionFile().setWritable(true)
    }

    private fun sessionFile(): File = File(folder.root, "session")
}
