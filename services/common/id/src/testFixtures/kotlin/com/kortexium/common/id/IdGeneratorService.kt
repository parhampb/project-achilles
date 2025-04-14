package com.kortexium.common.id

import java.util.UUID

class FakeIdGeneratorService(
    private val fakeId: UUID,
): IdGeneratorService {

    override fun generate() = fakeId
}
