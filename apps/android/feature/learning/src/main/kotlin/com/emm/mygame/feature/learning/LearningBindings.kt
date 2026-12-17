package com.emm.mygame.feature.learning

import com.emm.mygame.feature.learning.reviews.DealtReviews
import com.emm.mygame.feature.learning.reviews.ReviewViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val learningBindings: Module
    get() = module {
        viewModel { (dealt: DealtReviews) ->
            ReviewViewModel(
                dealt = dealt,
                learning = get(),
                learner = get(),
                phoneVoice = get(),
                clock = get(),
            )
        }
    }
