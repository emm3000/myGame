package com.emm.mygame.navigation

import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination

internal enum class LearnerFollow {
    None,
    FromNextDue,
    FromOpen,
}

internal fun NavKey?.learnerFollow(): LearnerFollow = when (this as? Destination) {
    Destination.Settings -> LearnerFollow.FromNextDue
    is Destination.LessonsText -> LearnerFollow.FromOpen
    null,
    is Destination.SignIn,
    Destination.SignUp,
    Destination.ForgotPassword,
    is Destination.MailedLink,
    Destination.Today,
    Destination.Lessons,
    is Destination.LessonWords,
    is Destination.LessonReviews,
    Destination.Review,
    Destination.Placement,
    -> LearnerFollow.None
}
