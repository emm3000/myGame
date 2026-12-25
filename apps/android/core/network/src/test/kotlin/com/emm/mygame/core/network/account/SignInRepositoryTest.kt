package com.emm.mygame.core.network.account

import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.SessionRepository
import com.emm.mygame.core.model.account.SignInRefusal
import com.emm.mygame.core.model.account.SignInResult
import com.emm.mygame.core.model.account.SignedInPlayer
import com.emm.mygame.core.network.platform.FakeTokenCipher
import com.emm.mygame.core.network.platform.TokenStore
import com.emm.mygame.core.network.platform.droppedBeforeTheAnswer
import com.emm.mygame.core.network.takeRequestWithin
import java.security.GeneralSecurityException
import java.security.ProviderException
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SignInRepositoryTest : SessionRepositoryFixture() {

    @Test
    fun `signs in as the player the api names`() = runTest {
        api.enqueue(nativeSession(token = "opaque-session", email = "ines@sotoverde.es"))

        val result: SignInResult = repository(tokenStore()).signIn("ines@sotoverde.es", "contrasena")

        assertEquals(
            SignInResult.SignedIn(
                SignedInPlayer(email = "ines@sotoverde.es", isEmailVerified = true, scaffold = PlayerScaffold.Spanish),
            ),
            result,
        )
    }

    @Test
    fun `sends the signed-in token as a bearer on the next request`() = runTest {
        val sessions: SessionRepository = repository(tokenStore())
        api.enqueue(nativeSession(token = "opaque-session", email = "ines@sotoverde.es"))
        api.enqueue(player(email = "ines@sotoverde.es"))
        sessions.signIn("ines@sotoverde.es", "contrasena")

        sessions.restore()

        api.takeRequestWithin()
        val sessionRequest: RecordedRequest = api.takeRequestWithin()
        assertEquals("Bearer opaque-session", sessionRequest.headers["Authorization"])
    }

    @Test
    fun `signs in without a bearer while a token is still stored`() = runTest {
        val store: TokenStore = tokenStore().apply { write("stale-session") }
        api.enqueue(nativeSession(token = "opaque-session", email = "ines@sotoverde.es"))

        repository(store).signIn("ines@sotoverde.es", "contrasena")

        assertNull(api.takeRequestWithin().headers["Authorization"])
    }

    @Test
    fun `carries the token of a sign-in that follows an unreachable restore`() = runTest {
        val store: TokenStore = tokenStore().apply { write("stale-session") }
        val sessions: SessionRepository = repository(store)
        api.enqueue(MockResponse.Builder().code(503).build())
        api.enqueue(nativeSession(token = "opaque-session", email = "ines@sotoverde.es"))
        api.enqueue(player(email = "ines@sotoverde.es"))
        sessions.restore()

        sessions.signIn("ines@sotoverde.es", "contrasena")
        sessions.restore()

        api.takeRequestWithin()
        api.takeRequestWithin()
        assertEquals("opaque-session", store.read())
        assertEquals("Bearer opaque-session", api.takeRequestWithin().headers["Authorization"])
    }

    @Test
    fun `asks the api under the base path it was given`() = runTest {
        val sessions: SessionRepository = repository(tokenStore())
        api.enqueue(nativeSession(token = "opaque-session", email = "ines@sotoverde.es"))
        api.enqueue(player(email = "ines@sotoverde.es"))
        sessions.signIn("ines@sotoverde.es", "contrasena")

        sessions.restore()

        assertEquals("/api/auth/sign-in/native", api.takeRequestWithin().url.encodedPath)
        assertEquals("/api/auth/session", api.takeRequestWithin().url.encodedPath)
    }

    @Test
    fun `a sign-in whose key cannot be used replaces the key and signs in`() = runTest {
        val failures: List<Exception> = listOf(
            GeneralSecurityException("The keystore refused the key"),
            ProviderException("The keystore could not encrypt"),
        )

        val signIns: List<Pair<String?, Int>> = failures.map { failure: Exception ->
            val cipher = FakeTokenCipher(unusableKeyFailure = failure)
            val store: TokenStore = tokenStore(cipher)
            api.enqueue(nativeSession(token = "opaque-session", email = "ines@sotoverde.es"))
            val result: SignInResult = repository(store).signIn("ines@sotoverde.es", "contrasena")
            store.read().takeIf { result is SignInResult.SignedIn } to cipher.replacedKeys
        }

        assertEquals(List(2) { "opaque-session" to 1 }, signIns)
    }

    @Test
    fun `a second failure answers unreachable and tries no third time`() = runTest {
        val failures: List<Exception> = listOf(
            GeneralSecurityException("The keystore refused the key"),
            ProviderException("The keystore could not encrypt"),
        )

        val signIns: List<Pair<SignInResult, Int>> = failures.map { failure: Exception ->
            val cipher = FakeTokenCipher(encryptFailure = failure)
            api.enqueue(nativeSession(token = "opaque-session", email = "ines@sotoverde.es"))
            repository(tokenStore(cipher)).signIn("ines@sotoverde.es", "contrasena") to cipher.sealTries
        }

        assertEquals(List(2) { SignInResult.Unreachable to 2 }, signIns)
    }

    @Test
    fun `answers unreachable when the keystore provider cannot seal the token`() = runTest {
        val sealFailure: ProviderException = ProviderException("The keystore could not encrypt")
        val store: TokenStore = tokenStore(FakeTokenCipher(encryptFailure = sealFailure))
        api.enqueue(nativeSession(token = "opaque-session", email = "ines@sotoverde.es"))

        val result: SignInResult = repository(store).signIn("ines@sotoverde.es", "contrasena")

        assertEquals(SignInResult.Unreachable, result)
        assertNull(store.read())
    }

    @Test
    fun `answers unreachable when the keystore refuses to seal the token`() = runTest {
        val sealFailure: GeneralSecurityException = GeneralSecurityException("The keystore refused the key")
        val store: TokenStore = tokenStore(FakeTokenCipher(encryptFailure = sealFailure))
        api.enqueue(nativeSession(token = "opaque-session", email = "ines@sotoverde.es"))

        val result: SignInResult = repository(store).signIn("ines@sotoverde.es", "contrasena")

        assertEquals(SignInResult.Unreachable, result)
        assertNull(store.read())
    }

    @Test
    fun `answers the refusal the api names`() = runTest {
        api.enqueue(refusal(kind = "InvalidCredentials"))

        val result: SignInResult = repository(tokenStore()).signIn("ines@sotoverde.es", "equivocada")

        assertEquals(SignInResult.Refused(SignInRefusal.InvalidCredentials), result)
    }

    @Test
    fun `answers an unrecognized refusal for a kind sign-in does not name`() = runTest {
        api.enqueue(refusal(kind = "MailNotSent"))

        val result: SignInResult = repository(tokenStore()).signIn("ines@sotoverde.es", "contrasena")

        assertEquals(SignInResult.Refused(SignInRefusal.Unrecognized), result)
    }

    @Test
    fun `answers unreachable when the api cannot be reached`() = runTest {
        val sessions: SessionRepository = repository(tokenStore())
        api.close()

        val result: SignInResult = sessions.signIn("ines@sotoverde.es", "contrasena")

        assertEquals(SignInResult.Unreachable, result)
    }

    @Test
    fun `signs in once when the connection drops before the api answers`() = runTest {
        api.enqueue(droppedBeforeTheAnswer())
        api.enqueue(nativeSession(token = "opaque-session", email = "ines@sotoverde.es"))

        val result: SignInResult = repositoryResolvedTwice(tokenStore()).signIn("ines@sotoverde.es", "contrasena")

        assertEquals(SignInResult.Unreachable, result)
        assertEquals(1, api.requestCount)
    }
}
