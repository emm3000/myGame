package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot

internal fun LearnerSnapshot.nowOnPath(): PathNodeId? = when (val step: LearnerNextStep = nextStep) {
    is LearnerNextStep.Reviews -> step.readFirst.firstOrNull()?.let(PathNodeId::Lesson) ?: PathNodeId.Reviews
    is LearnerNextStep.LessonToStudy -> PathNodeId.Lesson(step.lesson)
    is LearnerNextStep.CaughtUp -> null
}

internal fun LearnerSnapshot.topicPaths(): List<TopicPath> =
    LearnerSnapshot.Topic.entries.map { topic: LearnerSnapshot.Topic -> pathOf(topic) }

private fun LearnerSnapshot.pathOf(topic: LearnerSnapshot.Topic): TopicPath {
    val nodes: List<PathNode> = lessons.withIndex()
        .filter { (_: Int, lesson: LearnerSnapshot.Lesson) -> topicOf(lesson) == topic }
        .flatMap { (index: Int, lesson: LearnerSnapshot.Lesson) -> nodesAround(lesson, number = index + 1) }
    val lessonNodes: List<PathNode.Lesson> = nodes.filterIsInstance<PathNode.Lesson>()
    return TopicPath(
        topic = topic,
        studiedCount = lessonNodes.count { node: PathNode.Lesson -> node.step == LessonStep.Done },
        lessonCount = lessonNodes.size,
        nodes = nodes,
    )
}

internal fun LearnerSnapshot.lastTopic(): LearnerSnapshot.Topic =
    lessons.lastOrNull()?.let(::topicOf) ?: LearnerSnapshot.Topic.DayToDay

private fun topicOf(lesson: LearnerSnapshot.Lesson): LearnerSnapshot.Topic =
    lesson.topic ?: LearnerSnapshot.Topic.Work

private fun LearnerSnapshot.nodesAround(lesson: LearnerSnapshot.Lesson, number: Int): List<PathNode> {
    val reviews: LearnerNextStep.Reviews? = nextStep as? LearnerNextStep.Reviews
    val isLast: Boolean = number == lessons.size
    return listOfNotNull(
        reviews?.takeIf { it.nextLesson == lesson.id }?.let(::reviewsNodeOf),
        lessonNodeOf(lesson, number),
    ) + textNodesAfter(lesson) + listOfNotNull(
        reviews?.takeIf { it.nextLesson == null && isLast }?.let(::reviewsNodeOf),
    )
}

private fun reviewsNodeOf(reviews: LearnerNextStep.Reviews): PathNode.Reviews =
    PathNode.Reviews(count = reviews.count, readFirst = reviews.readFirst.firstOrNull())

private fun LearnerSnapshot.textNodesAfter(lesson: LearnerSnapshot.Lesson): List<PathNode.Text> = texts
    .filter { text: LearnerSnapshot.TextTitle -> text.fromLesson == lesson.id }
    .map(::textNodeOf)

internal fun textNodeOf(text: LearnerSnapshot.TextTitle): PathNode.Text =
    PathNode.Text(text = text.id, title = text.title)

private fun LearnerSnapshot.lessonNodeOf(lesson: LearnerSnapshot.Lesson, number: Int): PathNode.Lesson {
    val action: LessonAction = actionOf(lesson)
    val words: List<String> = lesson.words.mapNotNull(LearnerSnapshot.Word::word)
    return PathNode.Lesson(
        lesson = lesson.id,
        number = number,
        theme = lesson.theme,
        step = when {
            PathNodeId.Lesson(lesson.id) == nowOnPath() -> LessonStep.Now
            action == LessonAction.StudyAgain -> LessonStep.Done
            else -> LessonStep.Ahead
        },
        words = words,
        keptWordCount = lesson.words.size - words.size,
        action = action,
    )
}

private fun LearnerSnapshot.actionOf(lesson: LearnerSnapshot.Lesson): LessonAction = when {
    lesson.id in unreadLessons() -> LessonAction.GoOn
    lesson.enteringWordCount > 0 -> LessonAction.Study
    else -> LessonAction.StudyAgain
}

private fun LearnerSnapshot.unreadLessons(): List<LessonId> =
    (nextStep as? LearnerNextStep.Reviews)?.readFirst.orEmpty()
