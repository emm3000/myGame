package com.emm.mygame.navigation

import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination

internal enum class LearnerFollow {
    None,
    FromNextDue,
    FromOpen,
}

internal fun NavKey?.learnerFollow(): LearnerFollow = when (this as? Destination) {
    Destination.Town,
    is Destination.Place,
    Destination.Settings,
    -> LearnerFollow.FromNextDue
    is Destination.SchoolText,
    Destination.Map,
    Destination.News,
    -> LearnerFollow.FromOpen
    null,
    is Destination.SignIn,
    Destination.SignUp,
    Destination.ForgotPassword,
    is Destination.MailedLink,
    Destination.Naming,
    Destination.Today,
    Destination.School,
    is Destination.LessonWords,
    Destination.Review,
    Destination.Placement,
    -> LearnerFollow.None
}
