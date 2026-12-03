package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.Outcome

fun Example.grade(answer: Outcome<ModelVerdict>): Grade = when (answer) {
    is Outcome.Success -> if (answer.value.verdict == label) Grade.Match else Grade.Miss(answer.value.verdict)
    is Outcome.Failure -> Grade.Unanswered
}
