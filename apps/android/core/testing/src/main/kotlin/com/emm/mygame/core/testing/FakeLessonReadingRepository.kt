package com.emm.mygame.core.testing

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.lessons.LessonReadingRepository
import com.emm.mygame.core.model.learning.lessons.LessonReadingResult
import kotlinx.coroutines.channels.Channel

class FakeLessonReadingRepository : LessonReadingRepository {

    private val answers: Channel<LessonReadingResult> = Channel(Channel.UNLIMITED)

    private val _reads: MutableList<LessonId> = mutableListOf()

    val reads: List<LessonId>
        get() = _reads.toList()

    fun answerLesson(result: LessonReadingResult) {
        answers.trySend(result)
    }

    override suspend fun readLesson(lesson: LessonId): LessonReadingResult {
        _reads += lesson
        return answers.receive()
    }
}
