package com.emm.mygame.call

import com.emm.mygame.core.model.learning.call.FinishedCalls
import java.io.File
import kotlinx.coroutines.Dispatchers
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module

val callBindings: Module
    get() = module {
        single {
            FinishedCallsFile(
                file = File(androidContext().noBackupFilesDir, FINISHED_CALLS_FILE_NAME),
                dispatcher = Dispatchers.IO,
            )
        } bind FinishedCalls::class
    }

private const val FINISHED_CALLS_FILE_NAME: String = "finished-calls"
