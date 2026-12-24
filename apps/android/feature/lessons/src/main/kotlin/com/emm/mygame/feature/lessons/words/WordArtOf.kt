package com.emm.mygame.feature.lessons.words

import androidx.annotation.DrawableRes
import com.emm.mygame.core.designsystem.R as DesignSystemR

private val silhouettesByWord: Map<String, Int> = mapOf(
    "home" to DesignSystemR.drawable.designsystem_word_homes,
    "farm" to DesignSystemR.drawable.designsystem_word_farm,
    "factory" to DesignSystemR.drawable.designsystem_word_factory,
    "storage" to DesignSystemR.drawable.designsystem_word_storage,
    "school" to DesignSystemR.drawable.designsystem_word_school,
    "office" to DesignSystemR.drawable.designsystem_word_office,
)

@DrawableRes
internal fun wordArtOf(word: String): Int? = silhouettesByWord[word]
