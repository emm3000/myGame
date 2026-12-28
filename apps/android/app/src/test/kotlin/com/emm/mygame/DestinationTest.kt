package com.emm.mygame

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.feature.learning.words.WordGroup
import kotlinx.serialization.descriptors.elementNames
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class DestinationTest {

    @Test
    fun `keeps every signed-in destination through a serializer round trip`() {
        val signedIn: List<Destination> = listOf(
            Destination.Home,
            Destination.ReviewTab,
            Destination.Me,
            Destination.Settings,
            Destination.WordList(WordGroup.CanName),
            Destination.Review,
            Destination.LessonWords(LessonId("lesson-2")),
            Destination.LessonReviews(LessonId("lesson-2")),
            Destination.StudyAgain(LessonId("lesson-2"), number = 2, theme = "A new job"),
            Destination.Practice,
            Destination.PracticeMissed(listOf(WordId("lesson-2-1"), WordId("lesson-2-3"))),
            Destination.Talk,
            Destination.Call,
            Destination.LessonsText(TextId("text-31")),
            Destination.Placement,
        )

        val restored: List<Destination> = signedIn.map { destination: Destination ->
            Json.decodeFromString(Destination.serializer(), Json.encodeToString(Destination.serializer(), destination))
        }

        assertEquals(signedIn, restored)
    }

    @Test
    fun `pins the serial name of every destination`() {
        val pinned: Set<String> = setOf(
            "com.emm.mygame.Destination.SignIn",
            "com.emm.mygame.Destination.SignUp",
            "com.emm.mygame.Destination.ForgotPassword",
            "com.emm.mygame.Destination.ResetPassword",
            "com.emm.mygame.Destination.VerifyEmail",
            "com.emm.mygame.Destination.Home",
            "com.emm.mygame.Destination.ReviewTab",
            "com.emm.mygame.Destination.Me",
            "com.emm.mygame.Destination.Settings",
            "com.emm.mygame.Destination.WordList",
            "com.emm.mygame.Destination.Review",
            "com.emm.mygame.Destination.Placement",
            "com.emm.mygame.Destination.LessonWords",
            "com.emm.mygame.Destination.LessonReviews",
            "com.emm.mygame.Destination.StudyAgain",
            "com.emm.mygame.Destination.Practice",
            "com.emm.mygame.Destination.PracticeMissed",
            "com.emm.mygame.Destination.Talk",
            "com.emm.mygame.Destination.Call",
            "com.emm.mygame.Destination.LessonsText",
        )

        assertEquals(pinned, destinationSerialNames().toSet())
    }

    @Test
    fun `pins the class name every saved back stack holds`() {
        val pinned: Set<String> = setOf(
            "com.emm.mygame.Destination\$SignIn",
            "com.emm.mygame.Destination\$SignUp",
            "com.emm.mygame.Destination\$ForgotPassword",
            "com.emm.mygame.Destination\$ResetPassword",
            "com.emm.mygame.Destination\$VerifyEmail",
            "com.emm.mygame.Destination\$Home",
            "com.emm.mygame.Destination\$ReviewTab",
            "com.emm.mygame.Destination\$Me",
            "com.emm.mygame.Destination\$Settings",
            "com.emm.mygame.Destination\$WordList",
            "com.emm.mygame.Destination\$Review",
            "com.emm.mygame.Destination\$Placement",
            "com.emm.mygame.Destination\$LessonWords",
            "com.emm.mygame.Destination\$LessonReviews",
            "com.emm.mygame.Destination\$StudyAgain",
            "com.emm.mygame.Destination\$Practice",
            "com.emm.mygame.Destination\$PracticeMissed",
            "com.emm.mygame.Destination\$Talk",
            "com.emm.mygame.Destination\$Call",
            "com.emm.mygame.Destination\$LessonsText",
        )

        val notDestinations: List<String> = pinned.filterNot { className: String ->
            Destination::class.java.isAssignableFrom(Class.forName(className))
        }

        assertEquals(emptyList<String>(), notDestinations)
        assertEquals(destinationSerialNames().size, pinned.size)
    }

    @Test
    fun `keeps no Report among the destinations`() {
        val reports: List<String> = destinationSerialNames().filter { name: String -> name.endsWith(".Report") }

        assertEquals(emptyList<String>(), reports)
    }

    private fun destinationSerialNames(): List<String> =
        Destination.serializer().descriptor.getElementDescriptor(1).elementNames.toList()
}
