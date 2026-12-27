package com.emm.mygame.ai.call.infrastructure

import com.emm.mygame.ai.call.domain.CallDataset
import com.emm.mygame.ai.call.domain.CallExample
import com.emm.mygame.ai.call.domain.CallPhrase
import com.emm.mygame.ai.call.domain.CallTurn
import com.emm.mygame.ai.call.domain.Exchange
import com.emm.mygame.ai.call.domain.ReplyKind
import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.infrastructure.DatasetFile
import com.emm.mygame.ai.run.infrastructure.Parsed
import com.emm.mygame.ai.run.infrastructure.allParsed
import com.emm.mygame.ai.run.infrastructure.filledTextAt
import com.emm.mygame.ai.run.infrastructure.filledTextsAt
import com.emm.mygame.ai.run.infrastructure.textAt
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.nio.file.Path

class CallDatasetReader(json: JsonMapper) {
    private val datasetFile: DatasetFile<CallExample, CallDataset> =
        DatasetFile(json, ::exampleOf, CallExample::id, ::CallDataset)

    fun read(file: Path): Outcome<CallDataset> = datasetFile.read(file)
}

private fun exampleOf(node: JsonNode, path: String): Parsed<CallExample> {
    val id: String = node.filledTextAt("id") ?: return Parsed.Refused("no id at $path")
    val kind: ReplyKind = node.textAt("kind")?.let(replyKindsByName::get)
        ?: return Parsed.Refused("no known kind of reply at $path")
    val phrases: List<CallPhrase> = when (val parsed: Parsed<List<CallPhrase>> = listAt(node, "phrases", ::phraseOf)) {
        is Parsed.Read -> parsed.value
        is Parsed.Refused -> return Parsed.Refused("${parsed.reason} of $path")
    }
    return when (val turn: Parsed<CallTurn> = turnOf(node, phrases)) {
        is Parsed.Read -> Parsed.Read(CallExample(ExampleId(id), kind, phrases, turn.value))
        is Parsed.Refused -> Parsed.Refused("${turn.reason} of $path")
    }
}

private fun turnOf(node: JsonNode, phrases: List<CallPhrase>): Parsed<CallTurn> {
    val reply: String = node.filledTextAt("reply") ?: return Parsed.Refused("no reply")
    val unsaid: List<String> = node.filledTextsAt("unsaid")
        ?.takeIf { texts: List<String> -> phrases.map(CallPhrase::text).containsAll(texts) }
        ?: return Parsed.Refused("no list of unsaid phrases, each one of the phrases")
    val isLast: Boolean = node.flagAt("isLast") ?: return Parsed.Refused("no true or false isLast")
    val unsaidPhrases: List<CallPhrase> = phrases.filter { phrase: CallPhrase -> phrase.text in unsaid }
    return when (val exchanges: Parsed<List<Exchange>> = listAt(node, "exchanges", ::exchangeOf)) {
        is Parsed.Read -> Parsed.Read(CallTurn(exchanges.value, reply, unsaidPhrases, isLast))
        is Parsed.Refused -> exchanges
    }
}

private fun phraseOf(node: JsonNode, path: String): Parsed<CallPhrase> {
    val text: String = node.filledTextAt("text") ?: return Parsed.Refused("no text at $path")
    val forms: List<String> = node.filledTextsAt("forms")?.takeIf(List<String>::isNotEmpty)
        ?: return Parsed.Refused("no list of forms, each text, at $path")
    val mayStandApart: Boolean = node.flagAt("mayStandApart")
        ?: return Parsed.Refused("no true or false mayStandApart at $path")
    return Parsed.Read(CallPhrase(text = text, forms = forms, mayStandApart = mayStandApart))
}

private fun exchangeOf(node: JsonNode, path: String): Parsed<Exchange> {
    val reply: String = node.filledTextAt("reply") ?: return Parsed.Refused("no reply at $path")
    val line: String = node.filledTextAt("line") ?: return Parsed.Refused("no line at $path")
    return Parsed.Read(Exchange(reply = reply, line = line))
}

private fun <T> listAt(node: JsonNode, field: String, parse: (JsonNode, String) -> Parsed<T>): Parsed<List<T>> {
    val list: JsonNode = node.get(field)?.takeIf(JsonNode::isArray) ?: return Parsed.Refused("no list of $field")
    return allParsed(list, field, parse)
}

private fun JsonNode.flagAt(field: String): Boolean? = get(field)?.takeIf(JsonNode::isBoolean)?.booleanValue()
