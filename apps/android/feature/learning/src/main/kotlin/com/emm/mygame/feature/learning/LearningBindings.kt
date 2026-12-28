package com.emm.mygame.feature.learning

import com.emm.mygame.feature.learning.call.CallViewModel
import com.emm.mygame.feature.learning.me.MeViewModel
import com.emm.mygame.feature.learning.reviews.DealtReviews
import com.emm.mygame.feature.learning.reviews.ReviewViewModel
import com.emm.mygame.feature.learning.reviews.sitting.EndPorts
import com.emm.mygame.feature.learning.tab.ReviewTabViewModel
import com.emm.mygame.feature.learning.talk.TalkViewModel
import com.emm.mygame.feature.learning.wordlist.WordListViewModel
import com.emm.mygame.feature.learning.words.WordGroup
import java.time.ZoneId
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val learningBindings: Module
    get() = module {
        viewModelOf(::ReviewTabViewModel)
        viewModelOf(::MeViewModel)
        viewModelOf(::TalkViewModel)
        viewModelOf(::CallViewModel)
        factoryOf(::EndPorts)
        viewModel { (group: WordGroup) ->
            WordListViewModel(group = group, words = get(), learner = get(), voice = get(), clock = get())
        }
        viewModel { (dealt: DealtReviews) ->
            ReviewViewModel(
                dealt = dealt,
                learning = get(),
                endPorts = get(),
                phoneVoice = get(),
                clock = get(),
                zone = ZoneId::systemDefault,
            )
        }
    }
