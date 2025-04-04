package com.kortexium.ktorshared

import io.ktor.server.routing.Routing

interface Controller {
    fun startup(routing: Routing)
}