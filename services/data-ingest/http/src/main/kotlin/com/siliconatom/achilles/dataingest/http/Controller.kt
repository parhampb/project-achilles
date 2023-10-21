package com.siliconatom.achilles.dataingest.http

import io.ktor.server.application.Application
import io.ktor.server.plugins.statuspages.StatusPagesConfig
import io.ktor.server.routing.Routing

interface Controller {
    fun setupCustomModules(application: Application)
    fun startup(routing: Routing)
}