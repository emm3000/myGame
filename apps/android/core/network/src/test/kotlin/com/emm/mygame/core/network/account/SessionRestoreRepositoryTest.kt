package com.emm.mygame.core.network.account

import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SessionRepository
import com.emm.mygame.core.model.account.SignedInPlayer
import com.emm.mygame.core.network.platform.FakeTokenCipher
import com.emm.mygame.core.network.platform.TokenStore
import java.security.ProviderException
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionRestoreRepositoryTest : SessionRepositoryFixture() {

    @Test
    fun `restores the player the stored token's session names`() = runTest {
        val store: TokenStore = tokenStore().apply { write("opaque-session") }
        api.enqueue(player(email = "ines@sotoverde.es"))

        val result: RestoreResult = repository(store).restore()

        assertEquals(
            RestoreResult.SignedIn(
                SignedInPlayer(email = "ines@sotoverde.es", isEmailVerified = true, scaffold = PlayerScaffold.Spanish),
            ),
            result,
        )
    }

    @Test
    fun `restores a player whose email the api has not verified`() = runTest {
        val store: TokenStore = tokenStore().apply { write("opaque-session") }
        api.enqueue(json(200, playerJson(email = "ines@sotoverde.es", isEmailVerified = false)))

        val result: RestoreResult = repository(store).restore()

        assertEquals(
            RestoreResult.SignedIn(
                SignedInPlayer(email = "ines@sotoverde.es", isEmailVerified = false, scaffold = PlayerScaffold.Spanish),
            ),
            result,
        )
    }

    @Test
    fun `clears the stored token when the api refuses it`() = runTest {
        val store: TokenStore = tokenStore().apply { write("expired-session") }
        api.enqueue(MockResponse.Builder().code(401).build())

        val result: RestoreResult = repository(store).restore()

        assertEquals(RestoreResult.SignedOut, result)
        assertNull(store.read())
    }

    @Test
    fun `asks the api nothing on restore once a read has ended the session`() = runTest {
        val store: TokenStore = tokenStore().apply { write("expired-session") }
        api.enqueue(MockResponse.Builder().code(401).build())
        learnerRepository(store).read()

        val result: RestoreResult = repository(store).restore()

        assertEquals(RestoreResult.SignedOut, result)
        assertEquals(1, api.requestCount)
    }

    @Test
    fun `answers signed out without asking the api when no token is stored`() = runTest {
        val result: RestoreResult = repository(tokenStore()).restore()

        assertEquals(RestoreResult.SignedOut, result)
        assertEquals(0, api.requestCount)
    }

    @Test
    fun `a token that cannot be decrypted asks the api nothing, and restores once it decrypts`() = runTest {
        val cipher = FakeTokenCipher()
        val store: TokenStore = tokenStore(cipher).apply { write("opaque-session") }
        api.enqueue(player(email = "ines@sotoverde.es"))
        cipher.decryptFailure = ProviderException("The keystore could not decrypt")

        val whileFailing: RestoreResult = repository(store).restore()
        val requestsWhileFailing: Int = api.requestCount
        cipher.decryptFailure = null
        val later: RestoreResult = repository(store).restore()

        assertEquals(RestoreResult.Unreadable to 0, whileFailing to requestsWhileFailing)
        assertEquals("ines@sotoverde.es", (later as? RestoreResult.SignedIn)?.player?.email)
    }

    @Test
    fun `an api that refuses a request sent with no token has not refused the token`() = runTest {
        val cipher = FakeTokenCipher(readsBeforeFailure = 1)
        val store: TokenStore = tokenStore(cipher).apply { write("opaque-session") }
        api.enqueue(MockResponse.Builder().code(401).build())

        val result: RestoreResult = repository(store).restore()

        assertEquals(null to RestoreResult.Unreadable, api.takeRequest().headers["Authorization"] to result)
    }

    @Test
    fun `keeps the stored token when the api cannot be reached on restore`() = runTest {
        val store: TokenStore = tokenStore().apply { write("opaque-session") }
        val sessions: SessionRepository = repository(store)
        api.close()

        val result: RestoreResult = sessions.restore()

        assertEquals(RestoreResult.Unreachable, result)
        assertEquals("opaque-session", store.read())
    }

    @Test
    fun `answers unreachable on restore for a player whose id is not a uuid`() = runTest {
        val store: TokenStore = tokenStore().apply { write("opaque-session") }
        api.enqueue(
            json(
                200,
                playerJson(email = "ines@sotoverde.es", isEmailVerified = true)
                    .replace("0b6f2f2e-6a43-4a8e-9c4e-2f1d3c4b5a69", "player-one"),
            ),
        )

        assertEquals(RestoreResult.Unreachable, repository(store).restore())
    }
}
