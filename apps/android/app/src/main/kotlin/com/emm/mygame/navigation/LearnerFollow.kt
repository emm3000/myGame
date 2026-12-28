package com.emm.mygame.navigation

import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination

internal enum class LearnerFollow {
    None,
    FromOpen,
}

internal fun NavKey?.learnerFollow(): LearnerFollow = when (this as? Destination) {
    Destination.Me,
    Destination.Settings,
    is Destination.WordList,
    is Destination.LessonsText,
    -> LearnerFollow.FromOpen
    null,
    is Destination.SignIn,
    Destination.SignUp,
    Destination.ForgotPassword,
    is Destination.MailedLink,
    Destination.Home,
    Destination.ReviewTab,
    is Destination.LessonWords,
    is Destination.LessonReviews,
    is Destination.StudyAgain,
    Destination.Practice,
    is Destination.PracticeMissed,
    Destination.Talk,
    Destination.Call,
    Destination.Review,
    Destination.Placement,
    -> LearnerFollow.None
}
