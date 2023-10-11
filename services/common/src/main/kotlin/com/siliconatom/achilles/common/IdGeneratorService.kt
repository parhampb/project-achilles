package com.siliconatom.achilles.common

import java.util.UUID

interface IdGeneratorService {
    fun generate(): UUID
}

class IdGeneratorServiceImpl: IdGeneratorService {

    override fun generate(): UUID = UUID.randomUUID()
}

class FakeIdGeneratorService(
    private val fakeId: UUID,
): IdGeneratorService {

    override fun generate() = fakeId
}
