package com.emm.mygame.core.testing

import com.emm.mygame.core.model.account.PlayerLanguage
import com.emm.mygame.core.model.account.PlayerLanguageReader
import com.emm.mygame.core.model.account.PlayerScaffold
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakePlayerLanguageReader(
    override val language: StateFlow<PlayerLanguage?> = MutableStateFlow(null),
    override val scaffold: StateFlow<PlayerScaffold?> = MutableStateFlow(null),
) : PlayerLanguageReader
