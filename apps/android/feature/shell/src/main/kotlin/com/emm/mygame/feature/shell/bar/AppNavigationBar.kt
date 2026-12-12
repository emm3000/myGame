package com.emm.mygame.feature.shell.bar

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.emm.mygame.core.designsystem.art.MyGameIcons
import com.emm.mygame.core.designsystem.navigation.MyGameNavigationBar
import com.emm.mygame.core.designsystem.navigation.MyGameNavigationCount
import com.emm.mygame.core.designsystem.navigation.MyGameNavigationItem
import com.emm.mygame.core.designsystem.navigation.MyGameNavigationItems
import com.emm.mygame.core.designsystem.text.formatQuantity
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.feature.shell.R

@Composable
fun AppNavigationBar(
    open: Tab,
    learner: LearnerSnapshot?,
    onTabOpen: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy: PlayerCopy = rememberPlayerCopy()
    val reviewsDue: MyGameNavigationCount? = (learner?.nextStep as? LearnerNextStep.Reviews)?.count?.let { count: Int ->
        val drawn: String = formatQuantity(count.toLong())
        MyGameNavigationCount(
            drawn = drawn,
            label = copy.chrome(R.string.shell_navigation_reviews_due, "count" to drawn),
        )
    }
    MyGameNavigationBar(
        items = MyGameNavigationItems(
            Tab.entries.map { tab: Tab ->
                MyGameNavigationItem(
                    label = copy.chrome(tab.label),
                    icon = tab.icon,
                    isOpen = tab == open,
                    onClick = { onTabOpen(tab) },
                    count = reviewsDue.takeIf { tab == Tab.Learn },
                )
            },
        ),
        modifier = modifier,
    )
}

private val Tab.icon: ImageVector
    get() = when (this) {
        Tab.Today -> MyGameIcons.today
        Tab.Town -> MyGameIcons.town
        Tab.Learn -> MyGameIcons.learn
        Tab.Me -> MyGameIcons.me
    }
