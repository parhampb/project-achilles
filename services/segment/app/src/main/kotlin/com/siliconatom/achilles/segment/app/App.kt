package com.siliconatom.achilles.segment.app

import com.siliconatom.achilles.common.IdGeneratorServiceImpl
import com.siliconatom.achilles.common.TimeServiceImpl
import com.siliconatom.achilles.common.http.auth.FakeAuthHandler
import com.siliconatom.achilles.eventstore.api.InMemoryEventStore
import com.siliconatom.achilles.segment.domain.SegmentCommandHandler
import com.siliconatom.achilles.segment.domain.SegmentRepository
import com.siliconatom.achilles.segment.ktorhttp.SegmentController
import com.siliconatom.achilles.segment.ktorhttp.Server

fun main() {
    val timeService = TimeServiceImpl()
    val idGeneratorService = IdGeneratorServiceImpl()

    val eventStore = InMemoryEventStore()

    val contractRepository = SegmentRepository(eventStore, timeService)
    val commandHandler = SegmentCommandHandler(contractRepository, idGeneratorService)

    val contractController = SegmentController(
        FakeAuthHandler(),
        commandHandler,
    )

    val server = Server(
        Environment.servicePort.toUInt(),
        listOf(
            contractController,
        )
    )

    server.startup(true)
}
