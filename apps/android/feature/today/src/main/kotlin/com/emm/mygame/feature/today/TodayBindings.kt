package com.emm.mygame.feature.today

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val todayBindings: Module
    get() = module {
        viewModelOf(::TodayViewModel)
    }
