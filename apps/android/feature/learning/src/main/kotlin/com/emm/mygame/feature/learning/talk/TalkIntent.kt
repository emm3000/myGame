package com.emm.mygame.feature.learning.talk

import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.model.learning.talk.TalkTask

sealed interface TalkIntent {

    data object ScreenShown : TalkIntent

    data object ScreenHidden : TalkIntent

    data object ScreenRebuilding : TalkIntent

    data object SomethingElseTapped : TalkIntent

    data class TaskTapped(val task: TalkTask) : TalkIntent

    data object LastTalkTapped : TalkIntent

    data object RecordTapped : TalkIntent

    data class RecordAnswered(val isGranted: Boolean) : TalkIntent

    data object StopTapped : TalkIntent

    data object RecordSettingsTapped : TalkIntent

    data object CloseTapped : TalkIntent

    data object LeaveTapped : TalkIntent

    data object StayTapped : TalkIntent

    data class PlayTapped(val place: TalkPlace) : TalkIntent

    data object DoneTapped : TalkIntent

    data object DeleteTapped : TalkIntent

    data object DeleteConfirmed : TalkIntent

    data object KeepTapped : TalkIntent
}
