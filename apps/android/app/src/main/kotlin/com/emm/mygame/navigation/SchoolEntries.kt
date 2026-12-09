package com.emm.mygame.navigation

import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.feature.holdout.HoldoutCheckRow
import com.emm.mygame.feature.holdout.HoldoutCheckRowsRoute
import com.emm.mygame.feature.placement.PlacementOfferRoute
import com.emm.mygame.feature.school.words.LessonWalk
import com.emm.mygame.feature.school.words.LessonWordsNavigation
import com.emm.mygame.feature.school.words.LessonWordsRoute
import com.emm.mygame.feature.school.SchoolRoute
import com.emm.mygame.feature.school.text.SchoolTextNavigation
import com.emm.mygame.feature.school.text.SchoolTextRoute
import com.emm.mygame.feature.shell.FrameKind
import com.emm.mygame.feature.shell.bar.Tab
import com.emm.mygame.feature.shell.ring.RetainedWordsRing
import com.emm.mygame.voice.openAppSettings
import com.emm.mygame.voice.rememberRecordAsk

internal fun EntryProviderScope<NavKey>.schoolEntry(
    navigator: Navigator,
    onTaskAnswer: () -> Unit,
) {
    entry<Destination.School> {
        SignedInFrame(kind = FrameKind.Home, navigator = navigator) {
            SchoolRoute(
                onNoTown = navigator::townUnnamed,
                onLessonOpen = { lesson: LessonId -> navigator.openLesson(lesson, walked = emptyList()) },
                onLessonStart = onTaskAnswer,
                onTextOpen = { text: TextId -> navigator.openAbove(Destination.School, Destination.SchoolText(text)) },
                onReviewsOpen = navigator::openReviews,
                holdoutChecks = {
                    HoldoutCheckRowsRoute(
                        onHoldoutCheckOpen = { row: HoldoutCheckRow -> navigator.openHoldoutCheck(row.band, row.week) },
                    )
                },
                placement = {
                    PlacementOfferRoute(
                        onPlacementOpen = { navigator.openOnTab(Destination.Placement) },
                    )
                },
                ring = { RetainedWordsRing(doesScreenReadTown = true) },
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
                    onNoTown = navigator::townUnnamed,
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

internal fun EntryProviderScope<NavKey>.schoolTextEntry(navigator: Navigator) {
    entry<Destination.SchoolText> { shown: Destination.SchoolText ->
        SignedInFrame(kind = FrameKind.Door, navigator = navigator) {
            val context: Context = LocalContext.current
            SchoolTextRoute(
                text = shown.text,
                navigation = SchoolTextNavigation(
                    onNoTown = navigator::townUnnamed,
                    onSchoolOpen = { navigator.openTab(Tab.Learn) },
                    onRecordSettingsOpen = { context.openAppSettings() },
                ),
                rememberRecordAsk = { onAnswer: (Boolean) -> Unit -> rememberRecordAsk(onAnswer) },
            )
        }
    }
}
