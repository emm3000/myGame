package com.emm.mygame.navigation

import android.content.Context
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
            LessonsRoute(
                onLessonOpen = navigator::openLesson,
                onLessonStart = navigator::openLesson,
                onTextOpen = { text: TextId ->
                    navigator.openAbove(Destination.Home, Destination.LessonsText(text))
                },
                onReviewsOpen = navigator::openReviews,
                isOpen = { navigator.shown == Destination.Home },
                placement = {
                    PlacementOfferRoute(
                        onPlacementOpen = { navigator.openOnTab(Destination.Placement) },
                    )
                },
            )
        }
    }
}

internal fun EntryProviderScope<NavKey>.lessonWordsEntry(navigator: Navigator) {
    entry<Destination.LessonWords> { shown: Destination.LessonWords ->
        SignedInFrame(kind = FrameKind.Lesson, navigator = navigator) {
            val context: Context = LocalContext.current
            LessonWordsRoute(
                visit = LessonVisit.Study(shown.lesson),
                navigation = LessonWordsNavigation(
                    onReviewsOpen = { navigator.openLessonReviews(shown.lesson) },
                    onClose = navigator::back,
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
                    onLessonsOpen = { navigator.openTab(Tab.Home) },
                    onRecordSettingsOpen = { context.openAppSettings() },
                ),
                rememberRecordAsk = { onAnswer: (Boolean) -> Unit -> rememberRecordAsk(onAnswer) },
            )
        }
    }
}
