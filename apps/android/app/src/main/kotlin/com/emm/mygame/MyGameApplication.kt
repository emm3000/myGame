package com.emm.mygame

import android.app.Application
import com.emm.mygame.core.network.reminder.StudyAnswers
import com.emm.mygame.reminder.StudyReminderStore
import org.koin.android.ext.koin.androidContext
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication

class MyGameApplication : Application(), AppGraph {

    override val graph: KoinApplication = koinApplication {
        allowOverride(false)
        androidContext(this@MyGameApplication)
        modules(appBindings)
    }

    override fun onCreate() {
        super.onCreate()
        graph.koin.get<StudyAnswers>()
        graph.koin.get<StudyReminderStore>().announce()
    }
}
