package com.emm.mygame.feature.school.text

sealed interface SchoolTextEffect {

    data object NoTown : SchoolTextEffect

    data object AskToRecord : SchoolTextEffect

    data object OpenRecordSettings : SchoolTextEffect
}
