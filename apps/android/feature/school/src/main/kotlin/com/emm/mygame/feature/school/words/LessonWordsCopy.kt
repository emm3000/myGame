package com.emm.mygame.feature.school.words

import androidx.compose.runtime.Composable
import com.emm.mygame.core.designsystem.control.MyGameButtonSound
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.durationLabelOf
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.feature.school.R
import com.emm.mygame.feature.school.schoolDurationCopy
import kotlin.time.Duration

@Composable
internal fun wayOnLabelOf(wayOn: LessonWordsUiState.WayOn): MyGameLabel = when (wayOn) {
    is LessonWordsUiState.WayOn.Lesson -> chromeResource(R.string.school_lesson_next)
    LessonWordsUiState.WayOn.Reviews -> chromeResource(R.string.school_start_reviews)
}

@Composable
internal fun stoppableSound(isSounding: Boolean): MyGameButtonSound = MyGameButtonSound(
    label = fixedLabel(R.string.school_lesson_word_record_stop),
    isRunning = isSounding,
    mark = MyGameButtonSound.Mark.Sounding,
)

@Composable
internal fun recordingSound(left: Duration?): MyGameButtonSound = MyGameButtonSound(
    label = fixedLabel(R.string.school_lesson_word_record_stop),
    isRunning = left != null,
    mark = MyGameButtonSound.Mark.Recording(
        timeLeft = rememberPlayerCopy().fixedCopy {
            durationLabelOf(left ?: PhoneRecorder.longestTake, schoolDurationCopy)
        },
    ),
)
