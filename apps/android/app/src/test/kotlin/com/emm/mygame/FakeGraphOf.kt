package com.emm.mygame

import com.emm.mygame.navigation.screenBindings
import org.koin.core.KoinApplication
import org.koin.core.module.Module
import org.koin.dsl.koinApplication

fun fakeGraphOf(ports: Module): KoinApplication = koinApplication {
    allowOverride(false)
    modules(screenBindings, ports)
}
