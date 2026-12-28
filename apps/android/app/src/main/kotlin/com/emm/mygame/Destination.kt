package com.emm.mygame

import androidx.navigation3.runtime.NavKey
import com.emm.mygame.core.model.account.EmailVerificationToken
import com.emm.mygame.core.model.account.PasswordResetToken
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.feature.learning.words.WordGroup
import kotlinx.serialization.Serializable

@Serializable
sealed interface Destination : NavKey {

    @Serializable
    data class SignIn(val isSessionEnded: Boolean) : Destination

    @Serializable
    data object SignUp : Destination

    @Serializable
    data object ForgotPassword : Destination

    @Serializable
    sealed interface MailedLink : Destination

    @Serializable
    data class ResetPassword(val token: PasswordResetToken?) : MailedLink

    @Serializable
    data class VerifyEmail(val token: EmailVerificationToken?) : MailedLink

    @Serializable
    data object Home : Destination

    @Serializable
    data object ReviewTab : Destination

    @Serializable
    data object Me : Destination

    @Serializable
    data object Settings : Destination

    @Serializable
    data class WordList(val group: WordGroup) : Destination

    @Serializable
    data object Review : Destination

    @Serializable
    data object Placement : Destination

    @Serializable
    data class LessonWords(val lesson: LessonId) : Destination

    @Serializable
    data class LessonReviews(val lesson: LessonId) : Destination

    @Serializable
    data class StudyAgain(val lesson: LessonId, val number: Int, val theme: String) : Destination

    @Serializable
    data object Practice : Destination

    @Serializable
    data class PracticeMissed(val words: List<WordId>) : Destination

    @Serializable
    data object Talk : Destination

    @Serializable
    data object Call : Destination

    @Serializable
    data class LessonsText(val text: TextId) : Destination
}
