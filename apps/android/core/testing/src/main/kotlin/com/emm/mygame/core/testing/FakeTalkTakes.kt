package com.emm.mygame.core.testing

import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.voice.KeptTalk
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.core.model.voice.TalkTakes
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class FakeTalkTakes(private val recorder: FakePhoneRecorder) : TalkTakes {

    private val finishes: MutableMap<TalkTask, Instant> = mutableMapOf()

    var canKeep: Boolean = true

    fun holdKept(task: TalkTask, finishedAt: Instant, places: List<TalkPlace> = keptPlaces) {
        finishes[task] = finishedAt
        places.forEach { place: TalkPlace -> recorder.holdTake(TakeName.OfKeptTalk(task, place)) }
    }

    override suspend fun keep(task: TalkTask, finishedAt: Instant): Boolean = recorder.queue.answerOf {
        val taken: List<Int> = keptPlaces.mapNotNull { place: TalkPlace ->
            recorder.takes[TakeName.OfTalk(task, place)]
        }
        if (!canKeep || taken.size < keptPlaces.size) return@answerOf false
        dropTalkOf(task)
        keptPlaces.zip(taken).forEach { (place: TalkPlace, take: Int) ->
            recorder.takes[TakeName.OfKeptTalk(task, place)] = take
        }
        finishes[task] = finishedAt
        true
    }

    override suspend fun lastOf(task: TalkTask): KeptTalk? = recorder.queue.answerOf {
        val isWhole: Boolean = keptPlaces.all { place: TalkPlace -> TakeName.OfKeptTalk(task, place) in recorder.takes }
        finishes[task]?.takeIf { isWhole }?.let { finishedAt: Instant -> KeptTalk(finishedAt, firstLength, lastLength) }
    }

    override fun delete(take: TakeName.OfTalk) {
        recorder.queue.run { recorder.takes -= take }
    }

    override fun deleteUnfinished() {
        recorder.queue.run {
            recorder.dropTalkTake()
            TalkTask.entries.forEach(::dropTalkOf)
        }
    }

    override fun deleteKept(task: TalkTask) {
        recorder.queue.run {
            recorder.finishPlaying()
            TalkPlace.entries.forEach { place: TalkPlace -> recorder.takes -= TakeName.OfKeptTalk(task, place) }
        }
    }

    private fun dropTalkOf(task: TalkTask) {
        TalkPlace.entries.forEach { place: TalkPlace -> recorder.takes -= TakeName.OfTalk(task, place) }
    }

    companion object {
        val firstLength: Duration = 57.seconds
        val lastLength: Duration = 28.seconds
        private val keptPlaces: List<TalkPlace> = listOf(TalkPlace.First, TalkPlace.Last)
    }
}
