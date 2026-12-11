package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.TokenUsage

fun briefFor(wordId: String, fromLessonId: String = "home-3"): Brief = Brief(
    wordId = WordId(wordId),
    lemma = wordId,
    partOfSpeech = "verb",
    glossEs = "dar",
    definition = "to hand something to someone",
    frames = listOf("Can you give me the keys?", "I'll give you a call."),
    fromLessonId = LessonId(fromLessonId),
    cardWords = listOf("keys", "call"),
    frameWords = listOf("can", "you", "me", "the"),
)

fun draftPromptOf(template: String): DraftPrompt =
    (DraftPrompt.of(PromptId("draft-test"), template) as Outcome.Success).value

fun draftsAnswer(model: ModelId, vararg sentences: String, usage: TokenUsage = TokenUsage.WithUsage(300)):
    Outcome<ModelDrafts> = Outcome.Success(ModelDrafts(sentences.toList(), model, usage))
