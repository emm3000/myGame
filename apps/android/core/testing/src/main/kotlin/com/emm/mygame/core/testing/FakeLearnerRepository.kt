package com.emm.mygame.core.testing

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import kotlinx.coroutines.channels.Channel

class FakeLearnerRepository : LearnerRepository {

    private val reads: Channel<LearnerReadResult> = Channel(Channel.UNLIMITED)

    private val starts: Channel<LessonStartResult> = Channel(Channel.UNLIMITED)

    private val _lessonStarts: MutableList<LessonId> = mutableListOf()

    val lessonStarts: List<LessonId>
        get() = _lessonStarts.toList()

    var readCount: Int = 0
        private set

    fun answerRead(result: LearnerReadResult) {
        reads.trySend(result)
    }

    fun answerStart(result: LessonStartResult) {
        starts.trySend(result)
    }

    override suspend fun read(): LearnerReadResult {
        readCount += 1
        return reads.receive()
    }

    override suspend fun startLesson(lesson: LessonId): LessonStartResult {
        _lessonStarts += lesson
        return starts.receive()
    }
}
