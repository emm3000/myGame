package com.emm.mygame.feature.shell.bar

import androidx.annotation.StringRes
import com.emm.mygame.feature.shell.R

enum class Tab(@StringRes val label: Int) {
    Home(R.string.shell_navigation_home),
    Review(R.string.shell_navigation_review),
    Me(R.string.shell_navigation_me),
}
