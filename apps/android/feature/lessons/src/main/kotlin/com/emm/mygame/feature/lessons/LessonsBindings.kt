package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.feature.lessons.text.LessonsTextViewModel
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
        viewModel { (lesson: LessonId) ->
            LessonWordsViewModel(
                lesson = lesson,
                learner = get(),
                feedback = get(),
                voice = get(),
                recorder = get(),
                clock = get(),
            )
        }
    }
