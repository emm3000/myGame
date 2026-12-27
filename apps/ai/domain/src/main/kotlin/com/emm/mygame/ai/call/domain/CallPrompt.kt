package com.emm.mygame.ai.call.domain

import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId

private const val CONVERSATION_PLACEHOLDER: String = "{{conversation}}"
private const val UNSAID_PLACEHOLDER: String = "{{unsaid}}"
private const val GOODBYE_PLACEHOLDER: String = "{{goodbye}}"

private val placeholdersInOrder: List<String> =
    listOf(CONVERSATION_PLACEHOLDER, UNSAID_PLACEHOLDER, GOODBYE_PLACEHOLDER)

private val placeholder: Regex = Regex("""\{\{[^}]*}}""")

class CallPrompt private constructor(val id: PromptId, val template: String) {
    fun render(turn: CallTurn): String = template
        .replace(GOODBYE_PLACEHOLDER, if (turn.isLast) "yes" else "no")
        .replace(UNSAID_PLACEHOLDER, turn.unsaid.joinToString(", ", transform = CallPhrase::text).ifEmpty { "none" })
        .replace(CONVERSATION_PLACEHOLDER, conversationOf(turn))

    companion object {
        fun of(id: PromptId, template: String): Outcome<CallPrompt> {
            val placeholders: List<String> = placeholder.findAll(template).map(MatchResult::value).toList()
            val isGoodbyeLast: Boolean = template.trimEnd().endsWith(GOODBYE_PLACEHOLDER)
            if (placeholders != placeholdersInOrder || !isGoodbyeLast) return Outcome.Failure(CallFailure.TurnNotLast)
            return Outcome.Success(CallPrompt(id, template))
        }
    }
}

private fun conversationOf(turn: CallTurn): String {
    val past: List<String> = turn.exchanges.flatMap { exchange: Exchange ->
        listOf("Them: ${exchange.reply}", "Dana: ${exchange.line}")
    }
    return (past + "Them: ${turn.reply}").joinToString("\n")
}
