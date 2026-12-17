package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.overview.LearnerSnapshot

data class TopicPath(
    val topic: LearnerSnapshot.Topic,
    val studiedCount: Int,
    val lessonCount: Int,
    val nodes: List<PathNode>,
) {

    fun holds(node: PathNodeId?): Boolean = nodes.any { held: PathNode -> held.id == node }
}
