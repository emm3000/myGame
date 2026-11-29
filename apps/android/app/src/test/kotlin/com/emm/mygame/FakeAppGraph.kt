package com.emm.mygame

import com.emm.mygame.navigation.screenBindings
import org.koin.core.KoinApplication
import org.koin.core.module.Module
import org.koin.dsl.koinApplication

class FakeAppGraph(ports: Module = fakePortBindings()) : AppGraph {

    override val graph: KoinApplication = fakeGraphOf(ports)
}

fun fakeGraphOf(ports: Module): KoinApplication = koinApplication {
    allowOverride(false)
    modules(screenBindings, ports)
}
