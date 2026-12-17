package com.emm.mygame.feature.learning

import com.emm.mygame.feature.learning.me.MeViewModel
import com.emm.mygame.feature.learning.reviews.DealtReviews
import com.emm.mygame.feature.learning.reviews.ReviewViewModel
import com.emm.mygame.feature.learning.tab.ReviewTabViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val learningBindings: Module
    get() = module {
        viewModelOf(::ReviewTabViewModel)
        viewModelOf(::MeViewModel)
        viewModel { (dealt: DealtReviews) ->
            ReviewViewModel(
                dealt = dealt,
                learning = get(),
                learner = get(),
                words = get(),
                phoneVoice = get(),
                clock = get(),
            )
        }
    }
