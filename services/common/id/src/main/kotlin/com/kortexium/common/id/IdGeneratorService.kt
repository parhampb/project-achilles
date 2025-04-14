package com.kortexium.common.id

import java.util.UUID

interface IdGeneratorService {
    fun generate(): UUID
}

class IdGeneratorServiceImpl: IdGeneratorService {

    override fun generate(): UUID = UUID.randomUUID()
}
