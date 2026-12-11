package com.emm.mygame.ai.run.infrastructure

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch

data class StubReply(
    val status: Int,
    val headers: Map<String, String>,
    val body: String,
    val heldUntil: CountDownLatch?,
)

data class ReceivedRequest(
    val path: String,
    val authorization: String?,
    val apiKey: String?,
    val contentType: String?,
    val body: String,
)

class VendorStub(private val replies: List<StubReply>) : AutoCloseable {
    constructor(reply: StubReply) : this(listOf(reply))

    private val server: HttpServer = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
    private val received: MutableList<ReceivedRequest> = CopyOnWriteArrayList()

    val baseUrl: URI
        get() = URI("http://${server.address.hostString}:${server.address.port}")

    val requests: List<ReceivedRequest>
        get() = received.toList()

    init {
        server.createContext("/", ::answer)
        server.start()
    }

    private fun answer(exchange: HttpExchange) {
        exchange.use {
            val reply: StubReply = replies[minOf(received.size, replies.lastIndex)]
            received.add(
                ReceivedRequest(
                    path = exchange.requestURI.path,
                    authorization = exchange.requestHeaders.getFirst("Authorization"),
                    apiKey = exchange.requestHeaders.getFirst("x-goog-api-key"),
                    contentType = exchange.requestHeaders.getFirst("Content-Type"),
                    body = exchange.requestBody.readAllBytes().decodeToString(),
                ),
            )
            reply.heldUntil?.await()
            reply.headers.forEach { (name: String, value: String) -> exchange.responseHeaders.add(name, value) }
            exchange.responseHeaders.add("Content-Type", "application/json")
            val bytes: ByteArray = reply.body.encodeToByteArray()
            exchange.sendResponseHeaders(reply.status, bytes.size.toLong())
            exchange.responseBody.write(bytes)
        }
    }

    override fun close() {
        replies.forEach { reply: StubReply -> reply.heldUntil?.countDown() }
        server.stop(0)
    }
}
