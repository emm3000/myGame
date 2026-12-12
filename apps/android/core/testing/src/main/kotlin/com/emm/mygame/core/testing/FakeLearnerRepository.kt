package com.emm.mygame.core.testing

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeLearnerRepository : LearnerRepository {

    private val _learner: MutableStateFlow<LearnerSnapshot?> = MutableStateFlow(null)

    override val learner: StateFlow<LearnerSnapshot?> = _learner.asStateFlow()

    private val reads: Channel<LearnerReadResult> = Channel(Channel.UNLIMITED)

    private val starts: Channel<LessonStartResult> = Channel(Channel.UNLIMITED)

    private val _lessonStarts: MutableList<LessonId> = mutableListOf()

    val lessonStarts: List<LessonId>
        get() = _lessonStarts.toList()

    var readCount: Int = 0
        private set

    fun hold(learner: LearnerSnapshot) {
        _learner.value = learner
    }

    fun answerRead(result: LearnerReadResult) {
        reads.trySend(result)
    }

    fun answerStart(result: LessonStartResult) {
        starts.trySend(result)
    }

    override suspend fun read(): LearnerReadResult {
        readCount += 1
        val answer: LearnerReadResult = reads.receive()
        if (answer is LearnerReadResult.Read) hold(answer.learner)
        return answer
    }

    override suspend fun startLesson(lesson: LessonId): LessonStartResult {
        _lessonStarts += lesson
        val answer: LessonStartResult = starts.receive()
        if (answer is LessonStartResult.Started) hold(answer.learner)
        return answer
    }
}
