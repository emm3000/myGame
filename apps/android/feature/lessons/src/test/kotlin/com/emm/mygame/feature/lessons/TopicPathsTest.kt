package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.testing.reviewsStepOf
import org.junit.Assert.assertEquals
import org.junit.Test

class TopicPathsTest {

    private val thirdLesson: LessonId = LessonId("lesson-3")

    private val workLesson: LessonId = LessonId("lesson-4")

    private fun learnerAt(
        nextStep: LearnerNextStep = LearnerNextStep.LessonToStudy(thirdLesson),
        texts: List<LearnerSnapshot.TextTitle> = emptyList(),
    ): LearnerSnapshot = learnerOf(
        lessons = listOf(
            learnerLessonOf(firstLesson, isStudied = true),
            learnerLessonOf(secondLesson, isStudied = true),
            learnerLessonOf(thirdLesson),
            learnerLessonOf(workLesson, topic = LearnerSnapshot.Topic.Work),
        ),
        texts = texts,
        nextStep = nextStep,
    )

    private fun reviewsStep(
        readFirst: List<LessonId> = emptyList(),
        nextLesson: LessonId? = thirdLesson,
    ): LearnerNextStep = reviewsStepOf(count = 5, readFirst = readFirst, nextLesson = nextLesson)

    private fun pathOf(topic: LearnerSnapshot.Topic, read: LearnerSnapshot): TopicPath =
        read.topicPaths().single { path: TopicPath -> path.topic == topic }

    private fun nodesOf(topic: LearnerSnapshot.Topic, read: LearnerSnapshot): List<PathNodeId> =
        pathOf(topic, read).nodes.map(PathNode::id)

    private fun lessonNode(lesson: LessonId, read: LearnerSnapshot): PathNode.Lesson = read.topicPaths()
        .flatMap(TopicPath::nodes)
        .filterIsInstance<PathNode.Lesson>()
        .single { node: PathNode.Lesson -> node.lesson == lesson }

    @Test
    fun `work comes before day to day, each with its own lessons`() {
        val lessons: List<Pair<LearnerSnapshot.Topic, List<PathNodeId>>> =
            learnerAt().topicPaths().map { path: TopicPath -> path.topic to path.nodes.map(PathNode::id) }

        assertEquals(
            listOf(
                LearnerSnapshot.Topic.Work to listOf(PathNodeId.Lesson(workLesson)),
                LearnerSnapshot.Topic.DayToDay to
                    listOf(firstLesson, secondLesson, thirdLesson).map(PathNodeId::Lesson),
            ),
            lessons,
        )
    }

    @Test
    fun `a lesson keeps its number in the whole curriculum on its topic's path`() {
        assertEquals(4, lessonNode(workLesson, learnerAt()).number)
    }

    @Test
    fun `a lesson of a topic this app does not know stands at work`() {
        val read: LearnerSnapshot = learnerOf(lessons = listOf(learnerLessonOf(topic = null)))

        assertEquals(listOf(PathNodeId.Lesson(firstLesson)), nodesOf(LearnerSnapshot.Topic.Work, read))
    }

    @Test
    fun `each topic says how many of its lessons are studied`() {
        val counts: List<Pair<Int, Int>> =
            learnerAt().topicPaths().map { path: TopicPath -> path.studiedCount to path.lessonCount }

        assertEquals(listOf(0 to 1, 2 to 3), counts)
    }

    @Test
    fun `a begun lesson whose words are unread is not counted as studied`() {
        val read: LearnerSnapshot = learnerAt(reviewsStep(readFirst = listOf(firstLesson, secondLesson)))

        assertEquals(0, pathOf(LearnerSnapshot.Topic.DayToDay, read).studiedCount)
    }

    @Test
    fun `a lesson that still owes a word is not done`() {
        val owing: LearnerSnapshot.Lesson = learnerLessonOf(firstLesson, isStudied = true).copy(enteringWordCount = 1)
        val read: LearnerSnapshot = learnerOf(
            lessons = listOf(owing, learnerLessonOf(secondLesson)),
            nextStep = LearnerNextStep.LessonToStudy(secondLesson),
        )

        assertEquals(LessonStep.Ahead, lessonNode(firstLesson, read).step)
    }

    @Test
    fun `an open text stands after the lesson it is written for`() {
        val text: LearnerSnapshot.TextTitle =
            LearnerSnapshot.TextTitle(TextId("text-1"), "A New Course", fromLesson = firstLesson)

        assertEquals(
            listOf(
                PathNodeId.Lesson(firstLesson),
                PathNodeId.Text(text.id),
                PathNodeId.Lesson(secondLesson),
                PathNodeId.Lesson(thirdLesson),
            ),
            nodesOf(LearnerSnapshot.Topic.DayToDay, learnerAt(texts = listOf(text))),
        )
    }

    @Test
    fun `the reviews' node stands before the lesson that would be next`() {
        assertEquals(
            listOf(
                PathNodeId.Lesson(firstLesson),
                PathNodeId.Lesson(secondLesson),
                PathNodeId.Reviews,
                PathNodeId.Lesson(thirdLesson),
            ),
            nodesOf(LearnerSnapshot.Topic.DayToDay, learnerAt(reviewsStep())),
        )
    }

    @Test
    fun `the reviews' node ends the last lesson's path when no lesson would be next`() {
        assertEquals(
            listOf(PathNodeId.Lesson(workLesson), PathNodeId.Reviews),
            nodesOf(LearnerSnapshot.Topic.Work, learnerAt(reviewsStep(nextLesson = null))),
        )
    }

    @Test
    fun `the reviews' node sends a learner with unread words to read them first`() {
        val read: LearnerSnapshot = learnerAt(reviewsStep(readFirst = listOf(secondLesson)))

        assertEquals(
            listOf(PathNode.Reviews(count = 5, readFirst = secondLesson)),
            pathOf(LearnerSnapshot.Topic.DayToDay, read).nodes.filterIsInstance<PathNode.Reviews>(),
        )
    }

    @Test
    fun `a lesson with a word to enter is studied, a begun one goes on and a done one is studied again`() {
        val read: LearnerSnapshot = learnerAt(reviewsStep(readFirst = listOf(secondLesson)))

        val actions: List<LessonAction> =
            listOf(firstLesson, secondLesson, thirdLesson, workLesson).map { lesson: LessonId ->
                lessonNode(lesson, read).action
            }

        assertEquals(
            listOf(LessonAction.StudyAgain, LessonAction.GoOn, LessonAction.Study, LessonAction.Study),
            actions,
        )
    }

    @Test
    fun `a lesson's words are named, and the ones near their review only counted`() {
        val words: List<LearnerSnapshot.Word> = listOf("team", null, "boss", null).mapIndexed { index, word: String? ->
            LearnerSnapshot.Word(WordId("word-$index"), word, LearnerSnapshot.WordStanding.Recognize)
        }
        val read: LearnerSnapshot = learnerOf(lessons = listOf(learnerLessonOf().copy(words = words)))

        val node: PathNode.Lesson = lessonNode(firstLesson, read)

        assertEquals(listOf("team", "boss") to 2, node.words to node.keptWordCount)
    }
}
