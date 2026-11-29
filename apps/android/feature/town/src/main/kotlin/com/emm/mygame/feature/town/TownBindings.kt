package com.emm.mygame.feature.town

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val townBindings: Module
    get() = module {
        viewModelOf(::TownViewModel)
    }
