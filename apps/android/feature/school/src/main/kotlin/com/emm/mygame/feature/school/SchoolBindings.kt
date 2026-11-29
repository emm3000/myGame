package com.emm.mygame.feature.school

import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.feature.school.text.SchoolTextViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val schoolBindings: Module
    get() = module {
        viewModelOf(::SchoolViewModel)
        viewModel { (text: TextId) -> SchoolTextViewModel(text = text, texts = get()) }
    }
