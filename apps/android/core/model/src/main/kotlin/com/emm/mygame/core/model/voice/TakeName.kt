package com.emm.mygame.core.model.voice

import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.model.learning.talk.TalkTask

sealed interface TakeName {

    data class OfFrame(val frame: String) : TakeName

    data class OfTalk(val task: TalkTask, val place: TalkPlace) : TakeName
}

val everyTalkTake: Set<TakeName.OfTalk> = TalkTask.entries
    .flatMap { task: TalkTask -> TalkPlace.entries.map { place: TalkPlace -> TakeName.OfTalk(task, place) } }
    .toSet()
