package com.emm.mygame.core.designsystem.art

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.emm.mygame.core.designsystem.theme.MyGameStrokeWidths

object MyGameIcons {
    val back: ImageVector = strokedIcon(name = "back", "m15 6-6 6 6 6")
    val forward: ImageVector = strokedIcon(name = "forward", "m9 6 6 6-6 6")
    val lock: ImageVector = strokedIcon(
        name = "lock",
        "M6.5 11h11v9h-11z",
        "M9 11V8a3 3 0 0 1 6 0v3",
        "M12 14.5v2",
    )
    val alert: ImageVector = strokedIcon(
        name = "alert",
        "M12 3.9c4.5-.1 8.2 3.6 8.1 8.1-.1 4.4-3.7 8.1-8.2 8.1-4.4-.1-8-3.7-8-8.2.1-4.4 3.7-8 8.1-8z",
        "M12 7.6v5.6M12 16.2v.1",
    )
    val today: ImageVector = strokedIcon(
        name = "today",
        "M12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2M5.3 5.3l1.4 1.4M17.3 17.3l1.4 1.4M5.3 18.7l1.4-1.4M17.3 6.7l1.4-1.4",
        "M8 12a4 4 0 1 0 8 0 4 4 0 1 0-8 0",
    )
    val learn: ImageVector = strokedIcon(
        name = "learn",
        "M3.5 5.5c3-1 6-1 8.5.5 2.5-1.5 5.5-1.5 8.5-.5V19c-3-1-6-1-8.5.5-2.5-1.5-5.5-1.5-8.5-.5z",
        "M12 6v13.5",
    )
    val review: ImageVector = strokedIcon(
        name = "review",
        "M4.5 12a7.5 7.5 0 0 1 13-5.1l2 2.1",
        "M19.5 4.5V9H15",
        "M19.5 12a7.5 7.5 0 0 1-13 5.1l-2-2.1",
        "M4.5 19.5V15H9",
    )
    val me: ImageVector = strokedIcon(
        name = "me",
        "M8 8a4 4 0 1 0 8 0 4 4 0 1 0-8 0",
        "M4.5 20.5c1-3.5 4-5.5 7.5-5.5s6.5 2 7.5 5.5",
    )
    val check: ImageVector = strokedIcon(name = "check", "m5 12.5 4.5 4.5L19 7")
    val cross: ImageVector = strokedIcon(name = "cross", "m6 6 12 12M18 6 6 18")
}

private const val VIEWPORT: Float = 24f

private fun strokedIcon(name: String, vararg paths: String): ImageVector {
    val builder: ImageVector.Builder = ImageVector.Builder(
        name = name,
        defaultWidth = VIEWPORT.dp,
        defaultHeight = VIEWPORT.dp,
        viewportWidth = VIEWPORT,
        viewportHeight = VIEWPORT,
    )
    paths.forEach { path ->
        builder.addPath(
            pathData = PathParser().parsePathString(path).toNodes(),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = MyGameStrokeWidths.ICON,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
    return builder.build()
}
