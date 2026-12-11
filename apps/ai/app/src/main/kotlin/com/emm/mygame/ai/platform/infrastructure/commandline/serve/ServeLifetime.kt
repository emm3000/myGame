package com.emm.mygame.ai.platform.infrastructure.commandline.serve

import com.emm.mygame.ai.sentencefeedback.infrastructure.SentenceFeedbackServer

interface ServeLifetime {
    fun serveUntilStopped(server: SentenceFeedbackServer)
}
