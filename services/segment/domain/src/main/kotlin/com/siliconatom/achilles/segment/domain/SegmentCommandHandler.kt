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

    fun handle(command: SetSegmentGroupingKeysCommand) {
        val configuration = repository.load(command.segmentId.toString())

        configuration.setGroupingKey(command)

        repository.save(configuration)
    }

    fun handle(command: AddSegmentEntryConstraintsCommand) {
        val configuration = repository.load(command.segmentId.toString())

        command.addedConstraints.forEach {
            configuration.addEntryConstraint(it)
        }

        repository.save(configuration)
    }

    fun handle(command: AddSegmentExitConstraintsCommand) {
        val configuration = repository.load(command.segmentId.toString())

        command.addedConstraints.forEach {
            configuration.addExitConstraint(it)
        }

        repository.save(configuration)
    }

}
