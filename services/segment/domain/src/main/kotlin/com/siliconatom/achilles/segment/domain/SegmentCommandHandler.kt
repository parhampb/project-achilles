package com.siliconatom.achilles.segment.domain

import com.siliconatom.achilles.common.IdGeneratorService
import java.util.UUID

class SegmentCommandHandler<T>(
    private val repository: SegmentRepository<T>,
    private val idGenerationService: IdGeneratorService,
) {

    fun handle(command: CreateSegmentCommand): UUID {
        val id = idGenerationService.generate()

        val segment = SegmentConfiguration(id.toString())

        segment.create(command)

        repository.save(segment)

        return id
    }

}
