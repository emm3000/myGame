package com.emm.mygame.core.network.platform

import java.net.InetAddress
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.SocketEffect
import okhttp3.Dns
import okhttp3.OkHttpClient

internal fun MockWebServer.twoAddressEndpoint(): ApiEndpoint {
    val apiAddress: InetAddress = socketAddress.address
    val resolvingTwice = Dns { listOf(apiAddress, apiAddress) }
    return ApiEndpoint(baseUrl = url("/api/").toString()) { OkHttpClient.Builder().dns(resolvingTwice) }
}

internal fun droppedBeforeTheAnswer(): MockResponse =
    MockResponse.Builder().onResponseStart(SocketEffect.CloseSocket()).build()
