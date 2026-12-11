package com.emm.mygame.ai.platform.infrastructure.commandline.serve

import com.emm.mygame.ai.platform.infrastructure.commandline.Command
import com.emm.mygame.ai.platform.infrastructure.commandline.EXIT_USAGE
import com.emm.mygame.ai.platform.infrastructure.commandline.Read
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.sentencefeedback.application.MOST_SENTENCE_CHARACTERS
import com.emm.mygame.ai.sentencefeedback.application.ServeSentenceFeedback
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackCandidate
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackPrompt
import com.emm.mygame.ai.sentencefeedback.infrastructure.FeedbackPromptReader
import com.emm.mygame.ai.sentencefeedback.infrastructure.SENTENCE_FEEDBACK_PATH
import com.emm.mygame.ai.sentencefeedback.infrastructure.SentenceFeedbackRoute
import com.emm.mygame.ai.sentencefeedback.infrastructure.ServiceBearer
import com.sun.net.httpserver.HttpServer
import tools.jackson.databind.json.JsonMapper
import java.io.PrintStream
import java.net.InetSocketAddress
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

private const val EXIT_STOPPED: Int = 0
private const val EXIT_NOT_SERVED: Int = 1
private const val REQUEST_THREADS: Int = 4
private const val DEFAULT_BACKLOG: Int = 0

class ServeCommand(
    private val prompts: FeedbackPromptReader,
    private val admitting: (FeedbackCandidate, RequestsAndTokens) -> Outcome<ServeSentenceFeedback>,
    private val json: JsonMapper,
    private val environment: (String) -> String?,
    private val lifetime: ServeLifetime,
    private val output: PrintStream,
    private val errors: PrintStream,
) : Command {
    override fun run(arguments: List<String>): Int =
        when (val read: Read<ServeArguments> = ServeArguments.read(arguments, environment)) {
            is Read.Refused -> refuse(read.reason)
            is Read.Accepted -> serveOn(read.value)
        }

    private fun serveOn(arguments: ServeArguments): Int {
        val prompt: FeedbackPrompt = when (val read: Outcome<FeedbackPrompt> = prompts.read(arguments.prompt)) {
            is Outcome.Failure -> return failed(read.failure)
            is Outcome.Success -> read.value
        }
        val candidate = FeedbackCandidate(model = arguments.model, prompt = prompt, parameters = arguments.parameters)
        val serving: ServeSentenceFeedback =
            when (val admitted: Outcome<ServeSentenceFeedback> = admitting(candidate, arguments.cap)) {
                is Outcome.Failure -> return failed(admitted.failure)
                is Outcome.Success -> admitted.value
            }
        printServed(serving)
        val route = SentenceFeedbackRoute(serving, ServiceBearer.of(arguments.environment.serviceToken), json, errors)
        serveUntilStopped(route, arguments.environment.port)
        return EXIT_STOPPED
    }

    private fun serveUntilStopped(route: SentenceFeedbackRoute, port: Int) {
        val requests: ExecutorService = Executors.newFixedThreadPool(REQUEST_THREADS)
        val server: HttpServer = HttpServer.create(InetSocketAddress(port), DEFAULT_BACKLOG)
        server.createContext(SENTENCE_FEEDBACK_PATH, route)
        server.executor = requests
        server.start()
        output.println("listening on port ${server.address.port}")
        try {
            lifetime.serveUntilStopped(server)
        } finally {
            server.stop(0)
            requests.shutdownNow()
        }
    }

    private fun printServed(serving: ServeSentenceFeedback) {
        val candidate: FeedbackCandidate = serving.candidate
        output.println("serving ${candidate.model.value} with the prompt ${candidate.prompt.id.value}")
        output.println("parameters ${candidate.parameters}")
        output.println("cap ${serving.cap.requests} requests and ${serving.cap.tokens} tokens")
        output.println(
            "a request with $MOST_SENTENCE_CHARACTERS one-byte characters: " +
                "${serving.oneByteLongestRequestTokens} tokens at the row's bytes per token",
        )
    }

    private fun refuse(reason: String): Int {
        errors.println("refusing to serve: $reason")
        return EXIT_USAGE
    }

    private fun failed(failure: RunFailure): Int {
        errors.println("refusing to serve: $failure")
        return EXIT_NOT_SERVED
    }
}
