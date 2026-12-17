package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot

sealed interface LessonsIntent {

    data object ScreenShown : LessonsIntent

    data object ScreenHidden : LessonsIntent

    data object ScreenLeft : LessonsIntent

    data object RetryTapped : LessonsIntent

    data class TopicTapped(val topic: LearnerSnapshot.Topic) : LessonsIntent

    data class NodeTapped(val node: PathNodeId) : LessonsIntent

    data object NowTapped : LessonsIntent

    data class StudyTapped(val lesson: LessonId) : LessonsIntent
}
