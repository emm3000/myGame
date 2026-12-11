package com.emm.mygame.ai.platform.infrastructure.commandline.serve

import com.emm.mygame.ai.sentencefeedback.infrastructure.SentenceFeedbackServer
import java.util.concurrent.CountDownLatch

class UntilProcessEnds : ServeLifetime {
    private val processEnded: CountDownLatch = CountDownLatch(1)

    override fun serveUntilStopped(server: SentenceFeedbackServer) {
        processEnded.await()
    }
}
