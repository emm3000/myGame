package com.emm.mygame.feature.shell

import com.emm.mygame.feature.shell.ring.RetainedWordsViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val shellBindings: Module
    get() = module {
        viewModel { (doesScreenReadLearner: Boolean) ->
            RetainedWordsViewModel(learner = get(), doesScreenReadLearner = doesScreenReadLearner)
        }
    }
