package com.emm.mygame

import android.app.Application
import com.emm.mygame.core.model.theme.ThemePick
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakeSessionRepository
import com.emm.mygame.core.testing.FakeThemeSettings
import org.koin.core.KoinApplication

class ReminderTapApplication : Application(), AppGraph {

    val sessions: FakeSessionRepository = FakeSessionRepository()

    val learner: FakeLearnerRepository = FakeLearnerRepository()

    val learning: FakeLearningRepository = FakeLearningRepository()

    val themes: FakeThemeSettings = FakeThemeSettings(ThemePick.System)

    override val graph: KoinApplication = fakeGraphOf(
        fakePortBindings(
            sessions = sessions,
            learner = learner,
            learning = learning,
            themes = themes,
        ),
    )
}
