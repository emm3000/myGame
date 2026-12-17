package com.emm.mygame.navigation

import com.emm.mygame.account.PlayerLanguageViewModel
import com.emm.mygame.feature.account.accountBindings
import com.emm.mygame.feature.learning.learningBindings
import com.emm.mygame.feature.lessons.lessonsBindings
import com.emm.mygame.feature.placement.placementBindings
import com.emm.mygame.feature.shell.shellBindings
import com.emm.mygame.feature.today.todayBindings
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val screenBindings: Module
    get() = module {
        includes(
            accountBindings,
            learningBindings,
            lessonsBindings,
            placementBindings,
            shellBindings,
            todayBindings,
        )
        viewModelOf(::PlayerLanguageViewModel)
        viewModelOf(::ShellReadsViewModel)
    }
