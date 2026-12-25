package com.emm.mygame

import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.network.account.PlayerLanguages
import com.emm.mygame.core.network.platform.ApiRepositories
import com.emm.mygame.core.network.platform.SessionEnds
import com.emm.mygame.core.network.platform.TokenCipher
import com.emm.mygame.core.network.platform.TokenStore
import com.emm.mygame.core.network.reminder.StudyAnswers
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakeStudyAnswerSink
import com.emm.mygame.core.testing.FakeTalkTakes
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.account.signin.SignInUiState
import com.emm.mygame.feature.account.signin.SignInViewModel
import java.io.File
import java.security.ProviderException
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UnreadableTokenTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    private val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    private val session: File by lazy { File(folder.root, "session") }

    private fun opened(): SignInViewModel {
        FakeTalkTakes(recorder).holdKept(TalkTask.Bug, Instant.parse("2026-12-24T09:00:00Z"))
        val tokens = TokenStore(session, FailingCipher)
        val repositories = ApiRepositories(
            baseUrl = "http://127.0.0.1:1/",
            tokenStore = tokens,
            languages = PlayerLanguages(tokens, onNamed = {}),
            sessionEnds = SessionEnds(),
            studyAnswers = StudyAnswers(tokens, FakeStudyAnswerSink()),
            ioDispatcher = Dispatchers.Main,
        )
        return SignInViewModel(repositories.sessions, recorder, isSessionEnded = false)
    }

    @Test
    fun `an app whose token cannot be read opens the form and keeps the takes and the token`() {
        session.writeText("sealed-session")

        val viewModel: SignInViewModel = opened()

        assertTrue("no form", viewModel.state.value is SignInUiState.Form)
        assertEquals(2 to "sealed-session", recorder.heldKeptTakes.size to session.takeIf(File::exists)?.readText())
    }

    @Test
    fun `an app with no token deletes them`() {
        val viewModel: SignInViewModel = opened()

        assertTrue("no form", viewModel.state.value is SignInUiState.Form)
        assertEquals(0, recorder.heldKeptTakes.size)
    }

    private object FailingCipher : TokenCipher {
        override fun encrypt(plain: ByteArray): ByteArray = plain

        override fun decrypt(sealed: ByteArray): ByteArray = throw ProviderException("The keystore could not decrypt")

        override fun replaceKey(): Unit = error("Reading a token never replaces its key")
    }
}
