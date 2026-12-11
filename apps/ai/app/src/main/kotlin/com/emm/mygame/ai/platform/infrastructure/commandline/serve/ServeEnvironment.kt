package com.emm.mygame.ai.platform.infrastructure.commandline.serve

import com.emm.mygame.ai.platform.infrastructure.commandline.Read

internal const val PORT_VARIABLE: String = "PORT"
internal const val TOKEN_VARIABLE: String = "AI_SERVICE_TOKEN"
private const val LEAST_TOKEN_CHARACTERS: Int = 32
private const val MOST_PORT: Int = 65_535

data class ServeEnvironment(val port: Int, val serviceToken: String) {
    companion object {
        fun read(environment: (String) -> String?): Read<ServeEnvironment> {
            val port: Int = environment(PORT_VARIABLE)?.toIntOrNull()?.takeIf { port: Int -> port in 0..MOST_PORT }
                ?: return Read.Refused("$PORT_VARIABLE must be a whole number from 0 to $MOST_PORT")
            val serviceToken: String = environment(TOKEN_VARIABLE)
                ?.takeIf { token: String -> token.isNotBlank() && token.length >= LEAST_TOKEN_CHARACTERS }
                ?: return Read.Refused("$TOKEN_VARIABLE must hold at least $LEAST_TOKEN_CHARACTERS characters")
            return Read.Accepted(ServeEnvironment(port = port, serviceToken = serviceToken))
        }
    }
}
