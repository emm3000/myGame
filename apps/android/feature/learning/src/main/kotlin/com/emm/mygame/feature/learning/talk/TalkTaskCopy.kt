package com.emm.mygame.feature.learning.talk

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.feature.learning.R

@Immutable
internal data class TalkTaskCopy(
    @StringRes val title: Int,
    @StringRes val situation: Int,
    val questions: List<Int>,
    @StringRes val opening: Int,
)

@get:StringRes
internal val TalkUiState.LostTake.line: Int
    get() = when (this) {
        TalkUiState.LostTake.TooShort -> R.string.talk_too_short
        TalkUiState.LostTake.Cut -> R.string.talk_cut
        TalkUiState.LostTake.MicrophoneBusy -> R.string.talk_microphone_busy
        TalkUiState.LostTake.NoRoom -> R.string.talk_no_room
    }

internal fun copyOf(task: TalkTask): TalkTaskCopy = when (task) {
    TalkTask.DailyUpdate -> dailyCopy
    TalkTask.Bug -> bugCopy
    TalkTask.Help -> helpCopy
    TalkTask.Change -> changeCopy
    TalkTask.Yourself -> yourselfCopy
    TalkTask.HardProblem -> problemCopy
}

private val dailyCopy: TalkTaskCopy = TalkTaskCopy(
    title = R.string.talk_daily_title,
    situation = R.string.talk_daily_situation,
    questions = listOf(
        R.string.talk_daily_question_1,
        R.string.talk_daily_question_2,
        R.string.talk_daily_question_3,
    ),
    opening = R.string.talk_daily_opening,
)

private val bugCopy: TalkTaskCopy = TalkTaskCopy(
    title = R.string.talk_bug_title,
    situation = R.string.talk_bug_situation,
    questions = listOf(
        R.string.talk_bug_question_1,
        R.string.talk_bug_question_2,
        R.string.talk_bug_question_3,
    ),
    opening = R.string.talk_bug_opening,
)

private val helpCopy: TalkTaskCopy = TalkTaskCopy(
    title = R.string.talk_help_title,
    situation = R.string.talk_help_situation,
    questions = listOf(
        R.string.talk_help_question_1,
        R.string.talk_help_question_2,
        R.string.talk_help_question_3,
    ),
    opening = R.string.talk_help_opening,
)

private val changeCopy: TalkTaskCopy = TalkTaskCopy(
    title = R.string.talk_change_title,
    situation = R.string.talk_change_situation,
    questions = listOf(
        R.string.talk_change_question_1,
        R.string.talk_change_question_2,
        R.string.talk_change_question_3,
    ),
    opening = R.string.talk_change_opening,
)

private val yourselfCopy: TalkTaskCopy = TalkTaskCopy(
    title = R.string.talk_yourself_title,
    situation = R.string.talk_yourself_situation,
    questions = listOf(
        R.string.talk_yourself_question_1,
        R.string.talk_yourself_question_2,
        R.string.talk_yourself_question_3,
    ),
    opening = R.string.talk_yourself_opening,
)

private val problemCopy: TalkTaskCopy = TalkTaskCopy(
    title = R.string.talk_problem_title,
    situation = R.string.talk_problem_situation,
    questions = listOf(
        R.string.talk_problem_question_1,
        R.string.talk_problem_question_2,
        R.string.talk_problem_question_3,
    ),
    opening = R.string.talk_problem_opening,
)
