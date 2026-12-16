package com.emm.mygame

import android.app.Application
import com.emm.mygame.core.model.theme.ThemePick
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakeReportRepository
import com.emm.mygame.core.testing.FakeSessionRepository
import com.emm.mygame.core.testing.FakeThemeSettings
import com.emm.mygame.core.testing.FakeTownRepository
import org.koin.core.KoinApplication

class ReminderTapApplication : Application(), AppGraph {

    val sessions: FakeSessionRepository = FakeSessionRepository()

    val towns: FakeTownRepository = FakeTownRepository()

    val learner: FakeLearnerRepository = FakeLearnerRepository()

    val learning: FakeLearningRepository = FakeLearningRepository()

    val reports: FakeReportRepository = FakeReportRepository()

    val themes: FakeThemeSettings = FakeThemeSettings(ThemePick.System)

    override val graph: KoinApplication = fakeGraphOf(
        fakePortBindings(
            sessions = sessions,
            towns = towns,
            learner = learner,
            learning = learning,
            reports = reports,
            themes = themes,
        ),
    )
}
