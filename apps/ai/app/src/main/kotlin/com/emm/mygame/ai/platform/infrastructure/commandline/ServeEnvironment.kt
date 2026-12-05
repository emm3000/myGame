package com.emm.mygame.ai.platform.infrastructure.commandline

private const val PORT_VARIABLE: String = "PORT"
private const val TOKEN_VARIABLE: String = "AI_SERVICE_TOKEN"
private const val LEAST_TOKEN_CHARACTERS: Int = 32
private const val MOST_PORT: Int = 65_535

data class ServeEnvironment(val port: Int, val serviceToken: String) {
    sealed interface Read {
        data class Accepted(val environment: ServeEnvironment) : Read

        data class Refused(val reason: String) : Read
    }

    companion object {
        fun read(environment: (String) -> String?): Read {
            val port: Int = environment(PORT_VARIABLE)?.toIntOrNull()?.takeIf { port: Int -> port in 0..MOST_PORT }
                ?: return Read.Refused("$PORT_VARIABLE must be a whole number from 0 to $MOST_PORT")
            val serviceToken: String = environment(TOKEN_VARIABLE)
                ?.takeIf { token: String -> token.isNotBlank() && token.length >= LEAST_TOKEN_CHARACTERS }
                ?: return Read.Refused("$TOKEN_VARIABLE must hold at least $LEAST_TOKEN_CHARACTERS characters")
            return Read.Accepted(ServeEnvironment(port = port, serviceToken = serviceToken))
        }
    }
}
