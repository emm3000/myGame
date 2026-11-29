package com.emm.mygame.navigation

import com.emm.mygame.account.PlayerLanguageViewModel
import com.emm.mygame.feature.account.accountBindings
import com.emm.mygame.feature.holdout.holdoutBindings
import com.emm.mygame.feature.jobs.jobsBindings
import com.emm.mygame.feature.learning.learningBindings
import com.emm.mygame.feature.placement.placementBindings
import com.emm.mygame.feature.report.reportBindings
import com.emm.mygame.feature.school.schoolBindings
import com.emm.mygame.feature.shell.shellBindings
import com.emm.mygame.feature.today.todayBindings
import com.emm.mygame.feature.town.townBindings
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val screenBindings: Module
    get() = module {
        includes(
            accountBindings,
            holdoutBindings,
            jobsBindings,
            learningBindings,
            placementBindings,
            reportBindings,
            schoolBindings,
            shellBindings,
            todayBindings,
            townBindings,
        )
        viewModelOf(::PlayerLanguageViewModel)
        viewModelOf(::TownFollowViewModel)
    }
