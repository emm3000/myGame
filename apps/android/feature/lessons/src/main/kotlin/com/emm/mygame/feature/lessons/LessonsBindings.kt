package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.feature.lessons.text.LessonsTextViewModel
import com.emm.mygame.feature.lessons.words.LessonVisit
import com.emm.mygame.feature.lessons.words.LessonWordsViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val lessonsBindings: Module
    get() = module {
        viewModelOf(::LessonsViewModel)
        viewModel { (text: TextId) ->
            LessonsTextViewModel(text = text, texts = get(), voice = get(), recorder = get(), clock = get())
        }
        viewModel { (visit: LessonVisit) ->
            LessonWordsViewModel(
                visit = visit,
                learner = get(),
                readings = get(),
                feedback = get(),
                voice = get(),
                recorder = get(),
                clock = get(),
            )
        }
    }
