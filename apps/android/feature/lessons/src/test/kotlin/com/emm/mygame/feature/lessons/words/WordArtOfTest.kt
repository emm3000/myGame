package com.emm.mygame.feature.lessons.words

import android.content.res.XmlResourceParser
import com.emm.mygame.core.designsystem.art.MyGameArt
import com.emm.mygame.core.designsystem.art.MyGameArtTint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.xmlpull.v1.XmlPullParser
import com.emm.mygame.core.designsystem.R as DesignSystemR

private const val ANDROID_NAMESPACE: String = "http://schemas.android.com/apk/res/android"
private const val ON_BLOCK: Int = 0xFF15141A.toInt()

@RunWith(RobolectricTestRunner::class)
class WordArtOfTest {

    @Test
    fun `draws a word's silhouette in on-block with no windows`() {
        val art: MyGameArt? = wordArtOf("station")

        assertEquals(MyGameArtTint.OnBlock to 0, art?.tint to art?.let(::windowsOf))
    }

    @Test
    fun `draws each of the seven words with the silhouette of its place`() {
        val drawables: List<Int?> = listOf("home", "farm", "factory", "station", "storage", "school", "office")
            .map { word: String -> wordArtOf(word)?.drawable }

        assertEquals(
            listOf(
                DesignSystemR.drawable.designsystem_word_homes,
                DesignSystemR.drawable.designsystem_word_farm,
                DesignSystemR.drawable.designsystem_word_factory,
                DesignSystemR.drawable.designsystem_word_power_station,
                DesignSystemR.drawable.designsystem_word_storage,
                DesignSystemR.drawable.designsystem_word_school,
                DesignSystemR.drawable.designsystem_word_office,
            ),
            drawables,
        )
    }

    @Test
    fun `leaves every other word without art`() {
        assertNull(wordArtOf("money"))
    }

    private fun windowsOf(art: MyGameArt): Int {
        val parser: XmlResourceParser = RuntimeEnvironment.getApplication().resources.getXml(art.drawable)
        var windows: Int = 0
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            val isPath: Boolean = parser.eventType == XmlPullParser.START_TAG && parser.name == "path"
            if (isPath && parser.getAttributeIntValue(ANDROID_NAMESPACE, "fillColor", 0) == ON_BLOCK) windows += 1
        }
        return windows
    }
}
