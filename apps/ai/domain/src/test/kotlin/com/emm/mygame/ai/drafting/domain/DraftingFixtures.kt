package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestEnd

fun briefFor(wordId: String, fromLessonId: String = "home-3"): Brief = Brief(
    wordId = wordId,
    lemma = wordId,
    partOfSpeech = "verb",
    glossEs = "dar",
    definition = "to hand something to someone",
    frames = listOf("Can you give me the keys?", "I'll give you a call."),
    fromLessonId = fromLessonId,
    cardWords = listOf("keys", "call"),
    frameWords = listOf("can", "you", "me", "the"),
)

fun draftPromptOf(template: String): DraftPrompt =
    (DraftPrompt.of(PromptId("draft-test"), template) as Outcome.Success).value

fun draftsAnswer(model: ModelId, vararg sentences: String, usage: RequestEnd = RequestEnd.WithUsage(300)):
    Outcome<ModelDrafts> = Outcome.Success(ModelDrafts(sentences.toList(), model, usage))
