package com.emm.mygame.navigation

import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.feature.lessons.words.LessonWalk
import com.emm.mygame.feature.lessons.words.LessonWordsNavigation
import com.emm.mygame.feature.lessons.words.LessonWordsRoute
import com.emm.mygame.feature.lessons.LessonsRoute
import com.emm.mygame.feature.lessons.text.LessonsTextNavigation
import com.emm.mygame.feature.lessons.text.LessonsTextRoute
import com.emm.mygame.feature.placement.PlacementOfferRoute
import com.emm.mygame.feature.shell.FrameKind
import com.emm.mygame.feature.shell.bar.Tab
import com.emm.mygame.feature.shell.ring.RetainedWordsRing
import com.emm.mygame.voice.openAppSettings
import com.emm.mygame.voice.rememberRecordAsk

internal fun EntryProviderScope<NavKey>.lessonsEntry(navigator: Navigator) {
    entry<Destination.Lessons> {
        SignedInFrame(kind = FrameKind.Home, navigator = navigator) {
            LessonsRoute(
                onLessonOpen = { lesson: LessonId -> navigator.openLesson(lesson, walked = emptyList()) },
                onLessonStart = { lesson: LessonId -> navigator.openLesson(lesson, walked = emptyList()) },
                onTextOpen = { text: TextId ->
                    navigator.openAbove(Destination.Lessons, Destination.LessonsText(text))
                },
                onReviewsOpen = navigator::openReviews,
                placement = {
                    PlacementOfferRoute(
                        onPlacementOpen = { navigator.openOnTab(Destination.Placement) },
                    )
                },
                ring = { RetainedWordsRing(doesScreenReadLearner = true) },
            )
        }
    }
}

internal fun EntryProviderScope<NavKey>.lessonWordsEntry(navigator: Navigator) {
    entry<Destination.LessonWords> { shown: Destination.LessonWords ->
        SignedInFrame(kind = FrameKind.Task, navigator = navigator) {
            val context: Context = LocalContext.current
            LessonWordsRoute(
                walk = LessonWalk(shown.lesson, shown.walked),
                navigation = LessonWordsNavigation(
                    onLessonOpen = navigator::openLesson,
                    onReviewsOpen = navigator::openReviews,
                    onDone = navigator::back,
                    onRecordSettingsOpen = { context.openAppSettings() },
                ),
                rememberRecordAsk = { onAnswer: (Boolean) -> Unit -> rememberRecordAsk(onAnswer) },
            )
        }
    }
}

internal fun EntryProviderScope<NavKey>.lessonsTextEntry(navigator: Navigator) {
    entry<Destination.LessonsText> { shown: Destination.LessonsText ->
        SignedInFrame(kind = FrameKind.Door, navigator = navigator) {
            val context: Context = LocalContext.current
            LessonsTextRoute(
                text = shown.text,
                navigation = LessonsTextNavigation(
                    onLessonsOpen = { navigator.openTab(Tab.Learn) },
                    onRecordSettingsOpen = { context.openAppSettings() },
                ),
                rememberRecordAsk = { onAnswer: (Boolean) -> Unit -> rememberRecordAsk(onAnswer) },
            )
        }
    }
}
