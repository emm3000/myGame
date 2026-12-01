package com.emm.mygame

import org.koin.core.KoinApplication
import org.koin.core.module.Module

class FakeAppGraph(ports: Module = fakePortBindings()) : AppGraph {

    override val graph: KoinApplication = fakeGraphOf(ports)
}
