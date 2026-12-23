package com.emm.mygame.navigation

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.feature.lessons.words.LessonVisit
import com.emm.mygame.feature.lessons.words.LessonWordsNavigation
import com.emm.mygame.feature.lessons.words.LessonWordsRoute
import com.emm.mygame.feature.lessons.LessonsRoute
import com.emm.mygame.feature.lessons.text.LessonsTextNavigation
import com.emm.mygame.feature.lessons.text.LessonsTextRoute
import com.emm.mygame.feature.placement.PlacementOfferRoute
import com.emm.mygame.feature.shell.FrameKind
import com.emm.mygame.feature.shell.bar.Tab
import com.emm.mygame.voice.openAppSettings
import com.emm.mygame.voice.rememberRecordAsk

internal fun EntryProviderScope<NavKey>.homeEntry(navigator: Navigator) {
    entry<Destination.Home> {
        SignedInFrame(kind = FrameKind.Home, navigator = navigator) {
            PlacementOfferRoute(
                onPlacementOpen = { navigator.openOnTab(Destination.Placement) },
            ) { offer: (@Composable () -> Unit)? ->
                LessonsRoute(
                    onLessonOpen = navigator::openVisit,
                    onLessonStart = navigator::openLesson,
                    onTextOpen = { text: TextId ->
                        navigator.openAbove(Destination.Home, Destination.LessonsText(text))
                    },
                    onReviewsOpen = navigator::openReviews,
                    isOpen = { navigator.shown == Destination.Home },
                    placement = offer,
                )
            }
        }
    }
}

internal fun EntryProviderScope<NavKey>.lessonWordsEntry(navigator: Navigator) {
    entry<Destination.LessonWords> { shown: Destination.LessonWords ->
        LessonWordsEntry(shown = shown, visit = LessonVisit.Study(shown.lesson), navigator = navigator)
    }
}

internal fun EntryProviderScope<NavKey>.studyAgainEntry(navigator: Navigator) {
    entry<Destination.StudyAgain> { shown: Destination.StudyAgain ->
        LessonWordsEntry(
            shown = shown,
            visit = LessonVisit.Again(shown.lesson, number = shown.number, theme = shown.theme),
            navigator = navigator,
        )
    }
}

internal fun EntryProviderScope<NavKey>.practiceEntry(navigator: Navigator) {
    entry<Destination.Practice> {
        LessonWordsEntry(shown = Destination.Practice, visit = LessonVisit.Practice, navigator = navigator)
    }
}

internal fun EntryProviderScope<NavKey>.practiceMissedEntry(navigator: Navigator) {
    entry<Destination.PracticeMissed> { shown: Destination.PracticeMissed ->
        LessonWordsEntry(shown = shown, visit = LessonVisit.PracticeMissed(shown.words), navigator = navigator)
    }
}

@Composable
private fun LessonWordsEntry(shown: Destination, visit: LessonVisit, navigator: Navigator) {
    SignedInFrame(kind = FrameKind.Lesson, navigator = navigator) {
        val context: Context = LocalContext.current
        LessonWordsRoute(
            visit = visit,
            navigation = LessonWordsNavigation(
                onReviewsOpen = { navigator.openReviewsOf(visit) },
                onHomeOpen = { navigator.openTab(Tab.Home) },
                onClose = { navigator.close(shown) },
                onRecordSettingsOpen = { context.openAppSettings() },
            ),
            rememberRecordAsk = { onAnswer: (Boolean) -> Unit -> rememberRecordAsk(onAnswer) },
        )
    }
}

internal fun EntryProviderScope<NavKey>.lessonsTextEntry(navigator: Navigator) {
    entry<Destination.LessonsText> { shown: Destination.LessonsText ->
        SignedInFrame(kind = FrameKind.Door, navigator = navigator) {
            val context: Context = LocalContext.current
            LessonsTextRoute(
                text = shown.text,
                navigation = LessonsTextNavigation(
                    onLessonsOpen = { navigator.openTab(Tab.Home) },
                    onRecordSettingsOpen = { context.openAppSettings() },
                ),
                rememberRecordAsk = { onAnswer: (Boolean) -> Unit -> rememberRecordAsk(onAnswer) },
            )
        }
    }
}

private fun Navigator.openReviewsOf(visit: LessonVisit) {
    when (visit) {
        is LessonVisit.Study -> openLessonReviews(visit.lesson)
        is LessonVisit.Again, LessonVisit.Practice, is LessonVisit.PracticeMissed -> Unit
    }
}

private fun Navigator.openVisit(visit: LessonVisit.OfLesson) {
    when (visit) {
        is LessonVisit.Study -> openLesson(visit.lesson)
        is LessonVisit.Again -> openAbove(
            under = Destination.Home,
            shown = Destination.StudyAgain(visit.lesson, number = visit.number, theme = visit.theme),
        )
    }
}
