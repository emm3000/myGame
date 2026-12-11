package com.emm.mygame.ai.platform.infrastructure.commandline.serve

import com.sun.net.httpserver.HttpServer

interface ServeLifetime {
    fun serveUntilStopped(server: HttpServer)
}
