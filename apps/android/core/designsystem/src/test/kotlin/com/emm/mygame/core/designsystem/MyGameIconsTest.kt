package com.emm.mygame.core.designsystem

import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.VectorPath
import com.emm.mygame.core.designsystem.art.MyGameIcons
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MyGameIconsTest {

    @Test
    fun `the forward icon mirrors the back icon on the 24 grid`() {
        val drawn: VectorPath = MyGameIcons.forward.root.single() as VectorPath

        assertEquals(PathParser().parsePathString("m9 6 6 6-6 6").toNodes(), drawn.pathData)
    }
}
