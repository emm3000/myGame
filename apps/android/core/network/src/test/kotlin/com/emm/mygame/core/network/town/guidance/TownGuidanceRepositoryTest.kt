package com.emm.mygame.core.network.town.guidance

import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownRepository
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.guidance.TipKind
import com.emm.mygame.core.model.town.guidance.TownGuidanceResult
import com.emm.mygame.core.network.takeRequestWithin
import com.emm.mygame.core.network.town.TownRepositoryFixture
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Test

class TownGuidanceRepositoryTest : TownRepositoryFixture() {

    @Test
    fun `reads no tip when the api names none`() = runTest {
        api.enqueue(json(200, TOWN))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(null, read.tip)
    }

    @Test
    fun `reads the tip to show`() = runTest {
        api.enqueue(json(200, townWithTip("waitingList")))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(TipKind.WaitingList, read.tip)
    }

    @Test
    fun `reads no tip for a tip the client does not know`() = runTest {
        api.enqueue(json(200, townWithTip("harbor")))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(null, read.tip)
    }

    @Test
    fun `marks a tip seen by its name on the wire`() = runTest {
        val wireNames: Map<TipKind, String> = mapOf(
            TipKind.People to "people",
            TipKind.Seasons to "seasons",
            TipKind.WaitingList to "waitingList",
            TipKind.Office to "office",
            TipKind.Jobs to "jobs",
            TipKind.FullStore to "fullStore",
        )
        val repository: TownRepository = town()

        val paths: List<String?> = TipKind.entries.map { tip: TipKind ->
            api.enqueue(MockResponse.Builder().code(204).build())
            repository.markTipSeen(tip)
            val request: RecordedRequest = api.takeRequestWithin()
            "${request.method} ${request.url.encodedPath}"
        }

        val expected: List<String> = TipKind.entries.map { tip: TipKind ->
            "POST /api/town/tips/${wireNames.getValue(tip)}"
        }
        assertEquals(expected, paths)
    }

    @Test
    fun `answers marked when the api marks the tip seen`() = runTest {
        api.enqueue(MockResponse.Builder().code(204).build())

        assertEquals(TownGuidanceResult.Marked, town().markTipSeen(TipKind.Office))
    }

    @Test
    fun `answers unreachable when the api refuses the tip`() = runTest {
        api.enqueue(MockResponse.Builder().code(400).build())

        assertEquals(TownGuidanceResult.Unreachable, town().markTipSeen(TipKind.Office))
    }

    private fun townWithTip(tip: String): String = TOWN.replace(""""tip":null""", """"tip":"$tip"""")
}
