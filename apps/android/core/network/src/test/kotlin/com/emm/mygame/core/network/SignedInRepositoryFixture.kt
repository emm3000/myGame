package com.emm.mygame.core.network

import com.emm.mygame.core.network.platform.FakeTokenCipher
import com.emm.mygame.core.network.platform.TokenStore
import java.io.File
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.rules.TemporaryFolder

abstract class SignedInRepositoryFixture {

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    protected val api: MockWebServer = MockWebServer()

    @Before
    fun startApi() {
        api.start()
    }

    @After
    fun stopApi() {
        api.close()
    }

    protected fun signedIn(): TokenStore =
        TokenStore(File(folder.root, "session"), FakeTokenCipher()).apply { write("opaque-session") }

    protected fun json(code: Int, body: String): MockResponse =
        MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()
}
