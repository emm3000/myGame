package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot

internal val aguaOnTap: WordSupport =
    WordSupport(shown = WordSupport.Shown.OnTap, text = "agua", language = WordSupport.Language.Spanish)

internal val waterDefinitionOnTap: WordSupport = WordSupport(
    shown = WordSupport.Shown.OnTap,
    text = "clear liquid that people drink",
    language = WordSupport.Language.English,
)

internal val beberOnTap: WordSupport =
    WordSupport(shown = WordSupport.Shown.OnTap, text = "beber", language = WordSupport.Language.Spanish)

internal fun drinkWaterWord(ownSupport: WordSupport?): LearnerSnapshot.WordReading = LearnerSnapshot.WordReading(
    id = WordId("word-water"),
    word = "water",
    frame = listOf(
        FrameSpan(text = "I ", support = null),
        FrameSpan(text = "drink", support = beberOnTap),
        FrameSpan(text = " water.", support = null),
    ),
    support = ownSupport,
)
