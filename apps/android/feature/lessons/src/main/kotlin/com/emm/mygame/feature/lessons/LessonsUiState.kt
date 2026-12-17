package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import kotlin.time.Duration
import kotlin.time.Instant

sealed interface LessonsUiState {

    data object Loading : LessonsUiState

    data object Failed : LessonsUiState

    data class Content(
        val paths: List<TopicPath>,
        val now: PathNodeId?,
        val place: PathPlace,
        val start: LessonRequestStatus,
        val caughtUp: CaughtUp?,
    ) : LessonsUiState {

        val openPath: TopicPath
            get() = paths.first { path: TopicPath -> path.topic == place.topic }

        val nowElsewhere: PathNode?
            get() = paths.filterNot { path: TopicPath -> path.topic == place.topic }
                .flatMap(TopicPath::nodes)
                .firstOrNull { node: PathNode -> node.id == now }

        fun placeOn(topic: LearnerSnapshot.Topic): PathPlace {
            if (topic == place.topic) return place
            val isNowThere: Boolean = paths.any { path: TopicPath -> path.topic == topic && path.holds(now) }
            return PathPlace(openedOn = now, topic = topic, card = now.takeIf { isNowThere })
        }
    }

    data class PathPlace(val openedOn: PathNodeId?, val topic: LearnerSnapshot.Topic, val card: PathNodeId?) {

        fun withTapped(node: PathNodeId): PathPlace = copy(card = node.takeIf { card != node })
    }

    data class CaughtUp(val nextReview: NextReview?, val newestText: PathNode.Text?)

    data class NextReview(val remaining: Duration, val at: Instant)

    sealed interface LessonRequestStatus {

        data object Idle : LessonRequestStatus

        data object Waiting : LessonRequestStatus

        data class Refused(val lesson: LessonId, val refusal: StartRefusal) : LessonRequestStatus

        data class Unreachable(val lesson: LessonId) : LessonRequestStatus
    }

    enum class StartRefusal {
        LessonNotFound,
        LessonAlreadyStudied,
    }
}
