package com.emm.mygame.ai.platform.infrastructure.commandline.serve

import com.sun.net.httpserver.HttpServer
import java.util.concurrent.CountDownLatch

class UntilProcessEnds : ServeLifetime {
    private val processEnded: CountDownLatch = CountDownLatch(1)

    override fun serveUntilStopped(server: HttpServer) {
        processEnded.await()
    }
}
