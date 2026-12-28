package com.emm.mygame.navigation

import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.feature.learning.call.CallRoute
import com.emm.mygame.feature.learning.me.MeNavigation
import com.emm.mygame.feature.learning.me.MeRoute
import com.emm.mygame.feature.learning.reviews.DealtReviews
import com.emm.mygame.feature.learning.reviews.ReviewNavigation
import com.emm.mygame.feature.learning.reviews.ReviewRoute
import com.emm.mygame.feature.learning.tab.ReviewTabNavigation
import com.emm.mygame.feature.learning.tab.ReviewTabRoute
import com.emm.mygame.feature.learning.talk.TalkNavigation
import com.emm.mygame.feature.learning.talk.TalkRoute
import com.emm.mygame.feature.learning.wordlist.WordListRoute
import com.emm.mygame.feature.learning.words.WordGroup
import com.emm.mygame.feature.shell.FrameKind
import com.emm.mygame.feature.shell.bar.Tab
import com.emm.mygame.voice.openAppSettings
import com.emm.mygame.voice.rememberRecordAsk
import kotlin.time.Instant

internal fun EntryProviderScope<NavKey>.reviewTabEntry(navigator: Navigator) {
    entry<Destination.ReviewTab> {
        SignedInFrame(kind = FrameKind.Home, navigator = navigator) {
            ReviewTabRoute(
                navigation = ReviewTabNavigation(
                    onReviewsOpen = navigator::openReviews,
                    onTalkOpen = { navigator.openAbove(Destination.ReviewTab, Destination.Talk) },
                    onPracticeOpen = { navigator.openAbove(Destination.ReviewTab, Destination.Practice) },
                    onLessonOpen = navigator::openLesson,
                    onTextOpen = { text: TextId ->
                        navigator.openAbove(Destination.ReviewTab, Destination.LessonsText(text))
                    },
                    onHomeOpen = { navigator.openTab(Tab.Home) },
                ),
            )
        }
    }
}

internal fun EntryProviderScope<NavKey>.talkEntry(navigator: Navigator) {
    entry<Destination.Talk> {
        SignedInFrame(kind = FrameKind.Lesson, navigator = navigator) {
            val context: Context = LocalContext.current
            TalkRoute(
                navigation = TalkNavigation(
                    onClose = { navigator.close(Destination.Talk) },
                    onRecordSettingsOpen = { context.openAppSettings() },
                ),
                rememberRecordAsk = { onAnswer: (Boolean) -> Unit -> rememberRecordAsk(onAnswer) },
            )
        }
    }
}

internal fun EntryProviderScope<NavKey>.callEntry(navigator: Navigator, serverNow: () -> Instant?) {
    entry<Destination.Call> {
        SignedInFrame(kind = FrameKind.Lesson, navigator = navigator) {
            CallRoute(serverNow = serverNow, onClose = { navigator.close(Destination.Call) })
        }
    }
}

internal fun EntryProviderScope<NavKey>.meEntry(navigator: Navigator) {
    entry<Destination.Me> {
        SignedInFrame(kind = FrameKind.Home, navigator = navigator) {
            MeRoute(
                navigation = MeNavigation(
                    onSettingsOpen = { navigator.openAbove(Destination.Me, Destination.Settings) },
                    onHomeOpen = { navigator.openTab(Tab.Home) },
                    onListOpen = { group: WordGroup ->
                        navigator.openAbove(Destination.Me, Destination.WordList(group))
                    },
                ),
            )
        }
    }
}

internal fun EntryProviderScope<NavKey>.wordListEntry(navigator: Navigator) {
    entry<Destination.WordList> { shown: Destination.WordList ->
        SignedInFrame(kind = FrameKind.Door, navigator = navigator) {
            WordListRoute(group = shown.group)
        }
    }
}

internal fun EntryProviderScope<NavKey>.reviewEntry(navigator: Navigator) {
    entry<Destination.Review> {
        SignedInFrame(kind = FrameKind.Task, navigator = navigator) {
            ReviewRoute(dealt = DealtReviews.AllDue, navigation = navigator.reviewNavigationFrom(Destination.Review))
        }
    }
}

internal fun EntryProviderScope<NavKey>.lessonReviewsEntry(navigator: Navigator) {
    entry<Destination.LessonReviews> { shown: Destination.LessonReviews ->
        SignedInFrame(kind = FrameKind.Lesson, navigator = navigator) {
            ReviewRoute(dealt = DealtReviews.OfLesson(shown.lesson), navigation = navigator.reviewNavigationFrom(shown))
        }
    }
}

private fun Navigator.reviewNavigationFrom(end: Destination): ReviewNavigation = ReviewNavigation(
    onPracticeOpen = { words: List<WordId> -> openAbove(under = end, shown = Destination.PracticeMissed(words)) },
    onLessonOpen = { lesson: LessonId -> openInPlaceOf(left = end, shown = Destination.LessonWords(lesson)) },
    onReviewsOpen = { openInPlaceOf(left = end, shown = Destination.Review) },
    onTalkOpen = { openAbove(under = end, shown = Destination.Talk) },
    onHomeOpen = { openTab(Tab.Home) },
    onClose = { close(end) },
)
