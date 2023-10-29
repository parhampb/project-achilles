package com.siliconatom.achilles.segment.ktorhttp

import io.ktor.server.application.Application
import io.ktor.server.routing.Routing

interface Controller {
    fun setupCustomModules(application: Application)
    fun startup(routing: Routing)
}
