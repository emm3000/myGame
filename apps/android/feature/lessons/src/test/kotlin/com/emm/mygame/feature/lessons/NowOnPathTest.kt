package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.testing.reviewsStepOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NowOnPathTest {

    private val begunLesson: LessonId = LessonId("lesson-2")

    private val nextLesson: LessonId = LessonId("lesson-3")

    private fun learnerAt(nextStep: LearnerNextStep): LearnerSnapshot = learnerOf(
        lessons = listOf(
            learnerLessonOf(firstLesson, isStudied = true),
            learnerLessonOf(begunLesson, isStudied = true),
            learnerLessonOf(nextLesson),
        ),
        nextStep = nextStep,
    )

    private fun lessonsAt(step: LessonStep, read: LearnerSnapshot): List<LessonId> = read.topicPaths()
        .flatMap(TopicPath::nodes)
        .filterIsInstance<PathNode.Lesson>()
        .filter { node: PathNode.Lesson -> node.step == step }
        .map(PathNode.Lesson::lesson)

    @Test
    fun `what is now on the path is what Today's first card names, a lesson whose words are unread`() {
        val read: LearnerSnapshot = learnerAt(
            reviewsStepOf(count = 5, readFirst = listOf(begunLesson), nextLesson = nextLesson),
        )

        assertEquals(PathNodeId.Lesson(begunLesson), read.nowOnPath())
        assertEquals(listOf(begunLesson), lessonsAt(LessonStep.Now, read))
    }

    @Test
    fun `what is now on the path is what Today's first card names, the reviews when every word was read`() {
        val read: LearnerSnapshot =
            learnerAt(reviewsStepOf(count = 5, nextLesson = nextLesson))

        assertEquals(PathNodeId.Reviews, read.nowOnPath())
        assertEquals(emptyList<LessonId>(), lessonsAt(LessonStep.Now, read))
    }

    @Test
    fun `what is now on the path is what Today's first card names, the lesson to study`() {
        val read: LearnerSnapshot = learnerAt(LearnerNextStep.LessonToStudy(nextLesson, text = null))

        assertEquals(PathNodeId.Lesson(nextLesson), read.nowOnPath())
        assertEquals(listOf(nextLesson), lessonsAt(LessonStep.Now, read))
    }

    @Test
    fun `what is now on the path is what Today's first card names, nothing for a learner who is caught up`() {
        val read: LearnerSnapshot = learnerAt(LearnerNextStep.CaughtUp(text = null))

        assertNull(read.nowOnPath())
        assertEquals(listOf(firstLesson, begunLesson), lessonsAt(LessonStep.Done, read))
    }
}
