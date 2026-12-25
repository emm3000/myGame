package com.emm.mygame

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import com.emm.mygame.core.designsystem.navigation.NAVIGATION_BAR

internal val inNavigationBar: SemanticsMatcher = hasAnyAncestor(hasTestTag(NAVIGATION_BAR))

internal fun barTab(said: String): SemanticsMatcher = hasText(said) and hasClickAction() and inNavigationBar
