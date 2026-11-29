package com.emm.mygame.core.model.account

import kotlinx.coroutines.flow.StateFlow

interface PlayerLanguageReader {

    val language: StateFlow<PlayerLanguage?>

    val scaffold: StateFlow<PlayerScaffold?>
}
