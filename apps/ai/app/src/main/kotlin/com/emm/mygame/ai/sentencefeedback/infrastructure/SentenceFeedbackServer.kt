package com.emm.mygame.ai.sentencefeedback.infrastructure

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

private const val REQUEST_THREADS: Int = 4
private const val DEFAULT_BACKLOG: Int = 0

class SentenceFeedbackServer private constructor(
    private val server: HttpServer,
    private val requests: ExecutorService,
) : AutoCloseable {
    val port: Int
        get() = server.address.port

    override fun close() {
        server.stop(0)
        requests.shutdownNow()
    }

    companion object {
        fun started(route: SentenceFeedbackRoute, port: Int): SentenceFeedbackServer {
            val requests: ExecutorService = Executors.newFixedThreadPool(REQUEST_THREADS)
            val server: HttpServer = HttpServer.create(InetSocketAddress(port), DEFAULT_BACKLOG)
            server.createContext(SENTENCE_FEEDBACK_PATH, route)
            server.executor = requests
            server.start()
            return SentenceFeedbackServer(server, requests)
        }
    }
}
