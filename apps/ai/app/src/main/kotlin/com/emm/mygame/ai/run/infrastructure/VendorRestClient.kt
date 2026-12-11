package com.emm.mygame.ai.run.infrastructure

import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.web.client.RestClient
import java.net.URI
import java.net.http.HttpClient
import java.time.Duration

internal fun vendorRestClient(baseUrl: URI, connectAndReadTimeout: Duration): RestClient = RestClient.builder()
    .baseUrl(baseUrl.toString())
    .requestFactory(
        JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(connectAndReadTimeout).build())
            .apply { setReadTimeout(connectAndReadTimeout) },
    )
    .build()
