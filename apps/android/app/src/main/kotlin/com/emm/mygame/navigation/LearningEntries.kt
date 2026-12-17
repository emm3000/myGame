package com.emm.mygame.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.feature.learning.reviews.DealtReviews
import com.emm.mygame.feature.learning.reviews.ReviewRoute
import com.emm.mygame.feature.shell.FrameKind

internal fun EntryProviderScope<NavKey>.reviewEntry(navigator: Navigator) {
    entry<Destination.Review> {
        SignedInFrame(kind = FrameKind.Task, navigator = navigator) {
            ReviewRoute(dealt = DealtReviews.AllDue, onDone = navigator::back)
        }
    }
}

internal fun EntryProviderScope<NavKey>.lessonReviewsEntry(navigator: Navigator) {
    entry<Destination.LessonReviews> { shown: Destination.LessonReviews ->
        SignedInFrame(kind = FrameKind.Lesson, navigator = navigator) {
            ReviewRoute(dealt = DealtReviews.OfLesson(shown.lesson), onDone = navigator::back)
        }
    }
}
