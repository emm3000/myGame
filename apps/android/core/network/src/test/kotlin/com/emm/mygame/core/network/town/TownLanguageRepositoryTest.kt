package com.emm.mygame.core.network.town

import com.emm.mygame.core.model.account.PlayerChromePhase
import com.emm.mygame.core.model.account.PlayerLanguage
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.town.TownRepository
import com.emm.mygame.core.model.town.building.TownBuildingKind
import com.emm.mygame.core.network.account.LanguageAnswer
import com.emm.mygame.core.network.account.PlayerLanguages
import com.emm.mygame.core.network.account.ScaffoldVersion
import com.emm.mygame.core.network.apiRepositories
import com.emm.mygame.core.network.platform.TokenStore
import com.emm.mygame.core.network.platform.slowMachineEndpoint
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class TownLanguageRepositoryTest : TownRepositoryFixture() {

    private val spanishInBoth: PlayerLanguage = PlayerLanguage(PlayerScaffold.Spanish, PlayerChromePhase.Both)

    @Test
    fun `a town read moves neither the scaffold nor the chrome phase`() = runTest {
        val store: TokenStore = signedIn()
        val languages: PlayerLanguages = languagesHolding(spanishInBoth, store)
        api.enqueue(json(200, TOWN_IN_ENGLISH))

        townNaming(languages, store).read()

        assertEquals(spanishInBoth, languages.language.value)
    }

    @Test
    fun `a town change moves neither the scaffold nor the chrome phase`() = runTest {
        val store: TokenStore = signedIn()
        val languages: PlayerLanguages = languagesHolding(spanishInBoth, store)
        api.enqueue(json(200, TOWN_IN_ENGLISH))

        townNaming(languages, store).startWork(TownBuildingKind.Farm)

        assertEquals(spanishInBoth, languages.language.value)
    }

    private fun languagesHolding(held: PlayerLanguage, store: TokenStore): PlayerLanguages {
        val languages = PlayerLanguages(store, onNamed = {})
        languages.answered(
            languages.sending(),
            LanguageAnswer(held.scaffold, ScaffoldVersion(0), held.chromePhase),
        )
        return languages
    }

    private fun TestScope.townNaming(languages: PlayerLanguages, store: TokenStore): TownRepository = apiRepositories(
        endpoint = slowMachineEndpoint(api.url("/api/").toString()),
        tokenStore = store,
        languages = languages,
        sessionEnds = sessionEnds,
    ).towns

    private companion object {
        val TOWN_IN_ENGLISH: String = TOWN.replace(
            """"chromePhase":"scaffold","scaffold":"es","scaffoldVersion":0""",
            """"chromePhase":"english","scaffold":"none","scaffoldVersion":1""",
        )
    }
}
