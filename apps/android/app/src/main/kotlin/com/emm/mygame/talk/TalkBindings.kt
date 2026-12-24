package com.emm.mygame.talk

import com.emm.mygame.core.model.learning.talk.FinishedTalks
import java.io.File
import kotlinx.coroutines.Dispatchers
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module

val talkBindings: Module
    get() = module {
        single {
            FinishedTalksFile(
                file = File(androidContext().noBackupFilesDir, FINISHED_TALKS_FILE_NAME),
                dispatcher = Dispatchers.IO,
            )
        } bind FinishedTalks::class
    }

private const val FINISHED_TALKS_FILE_NAME: String = "finished-talks"
