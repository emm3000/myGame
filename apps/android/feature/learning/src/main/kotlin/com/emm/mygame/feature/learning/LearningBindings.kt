package com.emm.mygame.feature.learning

import com.emm.mygame.feature.learning.reviews.ReviewViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val learningBindings: Module
    get() = module {
        viewModelOf(::ReviewViewModel)
    }
