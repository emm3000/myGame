package com.emm.mygame.ai.sentencefeedback.infrastructure

import java.security.MessageDigest

private const val BEARER_PREFIX: String = "Bearer "

class ServiceBearer private constructor(private val expected: ByteArray) {
    fun admits(authorization: String?): Boolean {
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) return false
        val presented: ByteArray = authorization.removePrefix(BEARER_PREFIX).encodeToByteArray()
        return MessageDigest.isEqual(expected, presented)
    }

    companion object {
        fun of(token: String): ServiceBearer = ServiceBearer(token.encodeToByteArray())
    }
}
