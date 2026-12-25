package com.emm.mygame.navigation

import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.feature.shell.bar.Tab
import kotlinx.coroutines.flow.Flow

internal class Navigator(
    private val backStack: MutableList<NavKey>,
    private val links: NavigationLinks,
    private val recorder: PhoneRecorder,
) {

    val areLinksEnabled: Boolean
        get() = links.areEnabled

    val shown: NavKey?
        get() = backStack.lastOrNull()

    val isOnTabRoot: Boolean
        get() = backStack.isOnTabRoot()

    val tabUnder: Tab
        get() = backStack.tabUnder()

    val openTab: Tab?
        get() = backStack.openTab()

    fun signingOut() {
        links.areEnabled = false
    }

    fun back() {
        if (!areLinksEnabled) return
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun close(task: Destination) {
        if (backStack.lastOrNull() == task) back()
    }

    fun openSignUp() {
        if (backStack.lastOrNull() is Destination.SignIn) backStack.add(Destination.SignUp)
    }

    fun openForgotPassword() {
        when (backStack.lastOrNull()) {
            is Destination.SignIn -> backStack.add(Destination.ForgotPassword)
            is Destination.ResetPassword ->
                backStack.showAlone(listOf(Destination.SignIn(isSessionEnded = false), Destination.ForgotPassword))
            else -> Unit
        }
    }

    fun openMailedLink(link: Destination.MailedLink) {
        backStack.showAlone(listOf(link))
    }

    fun openSignIn() {
        when (backStack.lastOrNull()) {
            Destination.SignUp, Destination.ForgotPassword -> back()
            is Destination.MailedLink -> backStack.showAlone(listOf(Destination.SignIn(isSessionEnded = false)))
            else -> Unit
        }
    }

    fun signedIn() {
        if (backStack.lastOrNull() is Destination.MailedLink) return
        backStack.showAlone(listOf(Destination.Home))
    }

    fun signedOut(isSessionEnded: Boolean) {
        recorder.deleteTakes()
        links.areEnabled = true
        backStack.showAlone(listOf(Destination.SignIn(isSessionEnded = isSessionEnded)))
    }

    suspend fun followSessionEnds(ended: Flow<Unit>) {
        ended.collect { signedOut(isSessionEnded = true) }
    }

    suspend fun followUnreadableTokens(unreadable: Flow<Unit>) {
        unreadable.collect { checkSessionAgain() }
    }

    fun openTab(tab: Tab) {
        if (!areLinksEnabled || !backStack.isSignedIn()) return
        backStack.showAlone(listOfNotNull(Destination.Home, tab.root.takeIf { tab != Tab.Home }))
    }

    fun openLesson(lesson: LessonId) {
        openAboveTab(Destination.LessonWords(lesson))
    }

    fun openLessonReviews(lesson: LessonId) {
        openInPlaceOf(left = Destination.LessonWords(lesson), shown = Destination.LessonReviews(lesson))
    }

    fun openInPlaceOf(left: Destination, shown: Destination) {
        if (!areLinksEnabled || backStack.lastOrNull() != left) return
        backStack[backStack.lastIndex] = shown
    }

    fun openAbove(under: Destination, shown: Destination) {
        if (!areLinksEnabled) return
        if (backStack.lastOrNull() == under) backStack.add(shown)
    }

    fun openOnTab(shownNext: Destination) {
        if (!areLinksEnabled || !backStack.isSignedIn()) return
        backStack.showAlone(listOfNotNull(Destination.Home, backStack.tabUnder().rootAboveHome(), shownNext))
    }

    fun openReviews() {
        openAboveTab(Destination.Review)
    }

    fun openReminder() {
        if (!areLinksEnabled || !backStack.isSignedIn()) return
        backStack.showAlone(listOf(Destination.Home))
    }

    private fun checkSessionAgain() {
        if (!areLinksEnabled || !backStack.isSignedIn()) return
        backStack.showAlone(listOf(Destination.SignIn(isSessionEnded = false)))
    }

    private fun openAboveTab(task: Destination) {
        if (!areLinksEnabled) return
        when (backStack.lastOrNull()) {
            Destination.Home, Destination.ReviewTab -> backStack.add(task)
            else -> Unit
        }
    }
}

private fun Tab.rootAboveHome(): Destination? = root.takeIf { this != Tab.Home }

private fun List<NavKey>.isSignedIn(): Boolean = firstOrNull() == Destination.Home

private fun MutableList<NavKey>.showAlone(destinations: List<Destination>) {
    if (this == destinations) return
    val replaced: Int = size
    addAll(destinations)
    repeat(replaced) { removeAt(0) }
}
