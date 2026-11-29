package com.emm.mygame.feature.holdout

import com.emm.mygame.core.model.holdout.HoldoutCheckWeek
import com.emm.mygame.core.model.placement.PlacementBand
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val holdoutBindings: Module
    get() = module {
        viewModel { (band: PlacementBand, week: HoldoutCheckWeek) ->
            HoldoutCheckViewModel(holdoutChecks = get(), band = band, week = week)
        }
        viewModelOf(::HoldoutCheckRowsViewModel)
    }
