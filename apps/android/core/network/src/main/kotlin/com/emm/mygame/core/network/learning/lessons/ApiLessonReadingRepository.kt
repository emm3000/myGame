package com.emm.mygame.core.network.learning.lessons

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.lessons.LessonReading
import com.emm.mygame.core.model.learning.lessons.LessonReadingRepository
import com.emm.mygame.core.model.learning.lessons.LessonReadingResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.network.generated.apis.DefaultApi
import com.emm.mygame.core.network.generated.models.LessonReading as WireLessonReading
import com.emm.mygame.core.network.generated.models.ReadableWord
import com.emm.mygame.core.network.learning.toKeepGoingSpan
import com.emm.mygame.core.network.learning.toWordSupport
import java.io.IOException
import java.net.HttpURLConnection
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import retrofit2.Response

internal class ApiLessonReadingRepository(
    private val api: DefaultApi,
    private val ioDispatcher: CoroutineDispatcher,
) : LessonReadingRepository {

    override suspend fun readLesson(lesson: LessonId): LessonReadingResult = withContext(ioDispatcher) {
        try {
            lessonReadingResultOf(api.lessonsLessonIdGet(lessonId = lesson.value))
        } catch (expectedOutage: IOException) {
            LessonReadingResult.Unreachable
        } catch (expectedMalformedBody: SerializationException) {
            LessonReadingResult.Unreachable
        }
    }
}

private fun lessonReadingResultOf(response: Response<WireLessonReading>): LessonReadingResult {
    if (response.isSuccessful) {
        val reading: WireLessonReading = response.body() ?: return LessonReadingResult.Unreachable
        return LessonReadingResult.Read(reading.toLessonReading())
    }
    val isNotFound: Boolean = response.code() == HttpURLConnection.HTTP_NOT_FOUND
    return if (isNotFound) LessonReadingResult.LessonNotFound else LessonReadingResult.Unreachable
}

private fun WireLessonReading.toLessonReading(): LessonReading =
    LessonReading(words = words.map(::toWordReading), keptCount = keptCount)

private fun toWordReading(word: ReadableWord): LearnerSnapshot.WordReading = LearnerSnapshot.WordReading(
    id = WordId(word.wordId),
    word = word.word,
    frame = word.frame.map(::toKeepGoingSpan),
    support = word.support.toWordSupport(),
)
